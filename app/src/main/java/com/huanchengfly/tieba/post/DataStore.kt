package com.huanchengfly.tieba.post

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.preference.PreferenceDataStore
import com.huanchengfly.tieba.post.utils.AppLog
import com.huanchengfly.tieba.post.utils.AppScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object DataStoreConst {
    const val DATA_STORE_NAME = "app_preferences"
}

private val dataStoreInstance by lazy(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
    preferencesDataStore(
        name = DataStoreConst.DATA_STORE_NAME,
        produceMigrations = { context ->
            listOf(
                SharedPreferencesMigration(context, "settings"),
                object : DataMigration<Preferences> {
                    override suspend fun cleanUp() {}

                    override suspend fun migrate(currentData: Preferences): Preferences {
                        return currentData.toMutablePreferences().apply {
                            set(stringPreferencesKey("dark_theme"), "grey_dark")
                        }.toPreferences()
                    }

                    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
                        return currentData[stringPreferencesKey("dark_theme")] == "dark"
                    }
                }
            )
        }
    )
}

val Context.dataStore: DataStore<Preferences> by dataStoreInstance

/**
 * Phase 675: in-memory snapshot in front of the
 * preferences DataStore, replacing the seven
 * runBlocking getters below. Before this, every
 * synchronous read (each AppPreferencesUtils
 * delegate's first read, ThemeUtil, ForumPage sort
 * type, App.getResources via fontScale, ...) blocked
 * the calling thread on DataStore's flow; DataStore
 * itself caches after first load, so the block was
 * usually short, but it still parked the main thread
 * on a coroutine hand-off on hot paths.
 *
 * Semantics kept identical for callers:
 * - Cold start: the first synchronous read loads the
 *   whole snapshot with one runBlocking (same cost as
 *   the old first read, paid once instead of per
 *   property); [preloadPreferencesCache] from
 *   App.onCreate usually wins that race off-thread.
 * - Write-then-read: put* records the value in a
 *   pending overlay synchronously before the async
 *   edit is even queued, so an immediate get* sees
 *   the new value (the old code raced here: put was
 *   fire-and-forget and get could read the old value
 *   until the edit landed).
 * - Direct edit { } callers (settings pages,
 *   ThemeUtil, ...) bypass the overlay; a background
 *   collector mirrors every DataStore emission into
 *   the snapshot, so those writes become visible to
 *   get* as soon as DataStore commits them, same as
 *   the old runBlocking read would have seen.
 * - Keys and stored format are untouched.
 */
private object PreferencesCache {
    private val lock = Any()

    @Volatile
    private var snapshot: Preferences? = null

    private var collecting = false

    /**
     * Optimistic writes not yet reflected in [snapshot]:
     * key name -> (new value, value it replaced). A null
     * new value is a removal tombstone; [UNKNOWN_BASE]
     * marks a write made before the snapshot loaded, so
     * the collector's first emission (the pre-write
     * stored value) cannot drop it early. Guarded by
     * [lock].
     */
    private val pending = HashMap<String, Pair<Any?, Any?>>()

    private val UNKNOWN_BASE = Any()

    // Serializes async edits so rapid put* calls commit
    // in call order (the old MainScope+IO launches could
    // reorder); launch happens under [lock] so enqueue
    // order matches overlay update order.
    private val writeDispatcher = Dispatchers.IO.limitedParallelism(1)

    fun preload(store: DataStore<Preferences>) {
        if (snapshot != null) return
        AppScope.launch(Dispatchers.IO) { ensureLoaded(store) }
    }

    private fun ensureLoaded(store: DataStore<Preferences>): Preferences {
        snapshot?.let { return it }
        synchronized(lock) {
            snapshot?.let { return it }
            val loaded = runBlocking { store.data.first() }
            snapshot = loaded
            if (!collecting) {
                collecting = true
                AppScope.launch {
                    store.data.collect { prefs ->
                        synchronized(lock) {
                            snapshot = prefs
                            // Drop overlay entries DataStore has
                            // caught up with: either our write
                            // landed (emitted == new) or a later
                            // direct edit overwrote it (emitted
                            // moved away from the replaced base).
                            // Entries still at base stay: our edit
                            // is still in flight.
                            if (pending.isNotEmpty()) {
                                // asMap lookup by name: a typed
                                // Key<String> get would checkcast
                                // non-String values and crash.
                                val emittedByName = prefs.asMap().entries
                                    .associate { it.key.name to it.value }
                                pending.entries.removeAll { (name, write) ->
                                    val emitted = emittedByName[name]
                                    emitted == write.first ||
                                        (write.second !== UNKNOWN_BASE && emitted != write.second)
                                }
                            }
                        }
                    }
                }
            }
            return loaded
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> get(store: DataStore<Preferences>, key: Preferences.Key<T>): T? {
        ensureLoaded(store)
        synchronized(lock) {
            if (pending.containsKey(key.name)) {
                return pending[key.name]?.first as T?
            }
            return snapshot?.get(key)
        }
    }

    fun <T> put(store: DataStore<Preferences>, key: Preferences.Key<T>, value: T?) {
        // Copy sets so caller-side mutation cannot leak
        // into the overlay (getStringSet also copies out,
        // matching the old getter).
        val storedValue: Any? = if (value is Set<*>) value.toSet() else value
        synchronized(lock) {
            val base = when {
                pending.containsKey(key.name) -> pending[key.name]?.first
                snapshot != null -> snapshot?.get(key)
                else -> UNKNOWN_BASE
            }
            pending[key.name] = storedValue to base
            AppScope.launch(writeDispatcher) {
                try {
                    store.edit {
                        if (storedValue == null) {
                            it.remove(key)
                        } else {
                            @Suppress("UNCHECKED_CAST")
                            it[key] = storedValue as T
                        }
                    }
                    // Committed. Rebase the overlay entry on
                    // its own value so the next collector
                    // emission (this commit or a later direct
                    // edit) always retires it, even when the
                    // base was unknown at put time.
                    synchronized(lock) {
                        val current = pending[key.name]
                        if (current != null && current.first == storedValue) {
                            pending[key.name] = storedValue to storedValue
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Edit never landed: drop the overlay so
                    // reads fall back to the stored value
                    // instead of masking it forever.
                    AppLog.e("PreferencesCache", e)
                    synchronized(lock) {
                        if (pending[key.name]?.first == storedValue) {
                            pending.remove(key.name)
                        }
                    }
                }
            }
        }
    }
}

/** Warm the snapshot off-thread; see [PreferencesCache]. */
fun DataStore<Preferences>.preloadPreferencesCache() {
    PreferencesCache.preload(this)
}

/**
 * Cache-aware write for typed keys (settings state
 * holders); synchronous overlay + async edit, same
 * as the put* extensions below.
 */
fun <T> DataStore<Preferences>.putPreference(key: Preferences.Key<T>, value: T) {
    PreferencesCache.put(this, key, value)
}

@Composable
fun <T> rememberPreferenceAsMutableState(
    key: Preferences.Key<T>,
    defaultValue: T
): MutableState<T> {
    val dataStore = LocalContext.current.dataStore
    val state = remember { mutableStateOf(defaultValue) }

    LaunchedEffect(Unit) {
        dataStore.data.map { it[key] ?: defaultValue }.distinctUntilChanged()
            .collect { state.value = it }
    }

    LaunchedEffect(state.value) {
        // Phase 675: cache-aware write so synchronous
        // readers see the new value immediately.
        dataStore.putPreference(key, state.value)
    }

    return state
}

@Composable
fun <T> rememberPreferenceAsState(
    key: Preferences.Key<T>,
    defaultValue: T
): State<T> {
    val dataStore = LocalContext.current.dataStore
    val state = remember { mutableStateOf(defaultValue) }

    LaunchedEffect(Unit) {
        dataStore.data.map { it[key] ?: defaultValue }.distinctUntilChanged()
            .collect { state.value = it }
    }

    LaunchedEffect(state.value) {
        // Phase 675: cache-aware write so synchronous
        // readers see the new value immediately.
        dataStore.putPreference(key, state.value)
    }

    return state
}

@SuppressLint("FlowOperatorInvokedInComposition")
@Composable
fun <T> DataStore<Preferences>.collectPreferenceAsState(
    key: Preferences.Key<T>,
    defaultValue: T
): State<T> {
    return data.map { it[key] ?: defaultValue }.collectAsState(initial = defaultValue)
}

// Phase 675: put* update the in-memory overlay
// synchronously and edit DataStore asynchronously
// (serialized, in call order); get* read the snapshot
// and never block once it is loaded. Signatures and
// defaults are unchanged from the runBlocking era.

fun DataStore<Preferences>.putString(key: String, value: String? = null) {
    PreferencesCache.put(this, stringPreferencesKey(key), value)
}

fun DataStore<Preferences>.putBoolean(key: String, value: Boolean) {
    PreferencesCache.put(this, booleanPreferencesKey(key), value)
}

fun DataStore<Preferences>.putInt(key: String, value: Int) {
    PreferencesCache.put(this, intPreferencesKey(key), value)
}

fun DataStore<Preferences>.putLong(key: String, value: Long) {
    PreferencesCache.put(this, longPreferencesKey(key), value)
}

fun DataStore<Preferences>.putFloat(key: String, value: Float) {
    PreferencesCache.put(this, floatPreferencesKey(key), value)
}

fun DataStore<Preferences>.putStringSet(key: String, values: MutableSet<String>?) {
    PreferencesCache.put(this, stringSetPreferencesKey(key), values)
}

fun DataStore<Preferences>.getInt(key: String, defaultValue: Int): Int {
    return PreferencesCache.get(this, intPreferencesKey(key)) ?: defaultValue
}

fun DataStore<Preferences>.getString(key: String): String? {
    return PreferencesCache.get(this, stringPreferencesKey(key))
}

fun DataStore<Preferences>.getString(key: String, defaultValue: String): String {
    return PreferencesCache.get(this, stringPreferencesKey(key)) ?: defaultValue
}

fun DataStore<Preferences>.getStringSet(
    key: String,
    defaultValues: MutableSet<String>? = null
): MutableSet<String>? {
    return PreferencesCache.get(this, stringSetPreferencesKey(key))
        ?.toMutableSet() ?: defaultValues
}

fun DataStore<Preferences>.getBoolean(key: String, defaultValue: Boolean): Boolean {
    return PreferencesCache.get(this, booleanPreferencesKey(key)) ?: defaultValue
}

fun DataStore<Preferences>.getFloat(key: String, defaultValue: Float): Float {
    return PreferencesCache.get(this, floatPreferencesKey(key)) ?: defaultValue
}

fun DataStore<Preferences>.getLong(key: String, defaultValue: Long): Long {
    return PreferencesCache.get(this, longPreferencesKey(key)) ?: defaultValue
}


class DataStorePreference : PreferenceDataStore() {
    // Phase 675: writes go through the cache-aware
    // put* extensions (synchronous overlay + async
    // serialized edit) instead of fire-and-forget
    // MainScope launches, so PreferenceDataStore
    // write-then-read is consistent too.
    override fun putString(key: String, value: String?) {
        App.INSTANCE.dataStore.putString(key, value)
    }

    override fun putStringSet(key: String, values: MutableSet<String>?) {
        App.INSTANCE.dataStore.putStringSet(key, values)
    }

    override fun putInt(key: String, value: Int) {
        App.INSTANCE.dataStore.putInt(key, value)
    }

    override fun putLong(key: String, value: Long) {
        App.INSTANCE.dataStore.putLong(key, value)
    }

    override fun putFloat(key: String, value: Float) {
        App.INSTANCE.dataStore.putFloat(key, value)
    }

    override fun putBoolean(key: String, value: Boolean) {
        App.INSTANCE.dataStore.putBoolean(key, value)
    }

    override fun getString(key: String, defValue: String?): String? {
        return App.INSTANCE.dataStore.getString(key) ?: defValue
    }

    override fun getStringSet(
        key: String,
        defValues: MutableSet<String>?
    ): MutableSet<String>? {
        return App.INSTANCE.dataStore.getStringSet(key, defValues)
    }

    override fun getInt(key: String, defValue: Int): Int {
        return App.INSTANCE.dataStore.getInt(key, defValue)
    }

    override fun getLong(key: String, defValue: Long): Long {
        return App.INSTANCE.dataStore.getLong(key, defValue)
    }

    override fun getFloat(key: String, defValue: Float): Float {
        return App.INSTANCE.dataStore.getFloat(key, defValue)
    }

    override fun getBoolean(key: String, defValue: Boolean): Boolean {
        return App.INSTANCE.dataStore.getBoolean(key, defValue)
    }
}
