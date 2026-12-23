package com.huanchengfly.tieba.post.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.Intent.ACTION_VIEW
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.MessageListBean
import com.huanchengfly.tieba.post.pendingIntentFlagImmutable
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AppIconUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Phase 204: one persisted home for everything that feeds
 * the messages-tab dot and the like / private-message
 * notifications.
 *
 * The server only hands out reply and @ counts (the legacy
 * /c/s/msg poll in [NotifyJobService]); likes and private
 * messages have no server-side unread counter in the APIs
 * this app speaks, so both are tracked locally:
 *
 * - Likes: the poll fetches page 1 of the agree list and
 *   counts the items newer than the newest item the user
 *   has actually seen (the marker moves when the agree
 *   list is opened, and only then).
 * - Private messages: the IM realtime push bumps a
 *   per-conversation counter; opening that chat clears it.
 *   Pushes that arrive while the process is dead cannot be
 *   counted -- there is no server-side PM unread source.
 *   Phase 484: the counter is keyed by peer, not group --
 *   every private message flows through ONE type-6 group,
 *   so the old group key made any non-private push (other
 *   IM groups, read receipts, system notices, own-message
 *   echoes from another client) bump a counter that
 *   opening a chat could never clear, leaving a stuck dot
 *   with no unread message behind it. Pushes are now
 *   verified against the pulled message before bumping,
 *   deduped by a msgId watermark, and reconciled against
 *   the conversation list (which also prunes pre-484
 *   group-keyed counters).
 *
 * Phase 483: every counter is scoped to the account that
 * earned it (keys prefixed with the uid). The store used
 * to be global, so the unread dot followed the user
 * across an account switch even though the new account
 * had no unread messages; each account now keeps its own
 * counts and switching back restores them.
 */
object MessageBadgeStore {
    private const val PREFS = "message_badge"
    private const val KEY_LIKE_MARKER = "like_marker"
    private const val KEY_LIKE_NOTIFIED = "like_notified_marker"
    private const val KEY_LIKE_NEW = "like_new"
    private const val KEY_REPLY = "reply_count"
    private const val KEY_AT = "at_count"
    private const val PM_PREFIX = "pm_unread_"

    // Phase 484: per-peer counters live under
    // pm_unread_p<peerId>; a bare pm_unread_<number> key is
    // a pre-484 group-keyed counter awaiting reconcile.
    private const val PM_PEER_PREFIX = "pm_unread_p"
    private const val KEY_PM_LAST_PUSH_MSG_ID = "pm_last_push_msg_id"

    /** Peer id of the chat currently on screen, if any. */
    @Volatile
    var activeChatPeerId: Long = 0L

    private val prefs by lazy {
        App.INSTANCE.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    /** Phase 234: unread counts per message category. */
    data class Counts(
        val reply: Int = 0,
        val at: Int = 0,
        val like: Int = 0,
        val pm: Int = 0,
    ) {
        val total: Int get() = reply + at + like + pm
    }

    private val _countsFlow = MutableStateFlow(Counts())
    val countsFlow: StateFlow<Counts> = _countsFlow

    private val _totalFlow = MutableStateFlow(0)
    val totalFlow: StateFlow<Int> = _totalFlow

    init {
        publish()
    }

    /** Phase 483: the account the counters belong to. */
    private fun ownerUid(): String = AccountUtil.getUid().orEmpty()

    private fun key(name: String): String {
        val uid = ownerUid()
        return if (uid.isEmpty()) name else "$uid:$name"
    }

    @Volatile
    private var legacyClaimedFor: String? = null

    /**
     * Phase 483: pre-483 counters are unscoped. The
     * account active at first use after the upgrade claims
     * them (same rule as the IM store); afterwards no
     * unscoped keys remain to leak across a switch.
     */
    private fun claimLegacyKeys() {
        val uid = ownerUid()
        if (uid.isEmpty() || legacyClaimedFor == uid) return
        synchronized(this) {
            if (legacyClaimedFor == uid) return
            val editor = prefs.edit()
            val legacyNames = listOf(
                KEY_LIKE_MARKER, KEY_LIKE_NOTIFIED, KEY_LIKE_NEW,
                KEY_REPLY, KEY_AT,
            )
            for (name in legacyNames) {
                val value = prefs.all[name] ?: continue
                if (!prefs.contains(key(name))) {
                    when (value) {
                        is Int -> editor.putInt(key(name), value)
                        is String -> editor.putString(key(name), value)
                    }
                }
                editor.remove(name)
            }
            for ((name, value) in prefs.all) {
                if (!name.startsWith(PM_PREFIX)) continue
                if (!prefs.contains(key(name)) && value is Int) {
                    editor.putInt(key(name), value)
                }
                editor.remove(name)
            }
            editor.apply()
            legacyClaimedFor = uid
        }
    }

    private fun computeCounts(): Counts {
        // Phase 483: logged out means no badge, whatever a
        // previous account left behind.
        if (ownerUid().isEmpty()) return Counts()
        claimLegacyKeys()
        return Counts(
            reply = prefs.getInt(key(KEY_REPLY), 0),
            at = prefs.getInt(key(KEY_AT), 0),
            like = prefs.getInt(key(KEY_LIKE_NEW), 0),
            pm = pmUnreadTotal(),
        )
    }

    /**
     * Phase 483: account switched (or logged out) -- drop
     * the on-screen chat marker and republish the new
     * account's own counts so the dot updates at once.
     */
    fun onAccountSwitched() {
        activeChatPeerId = 0L
        publish()
    }

    private fun publish(): Counts {
        val counts = computeCounts()
        _countsFlow.value = counts
        _totalFlow.value = counts.total
        return counts
    }

    /** Recompute and publish the badge counts. Returns total. */
    fun total(): Int = publish().total

    fun setReplyAt(reply: Int, at: Int) {
        prefs.edit()
            .putInt(key(KEY_REPLY), reply)
            .putInt(key(KEY_AT), at)
            .apply()
        publish()
    }

    /** Opening the reply list marks it read server-side. */
    fun clearReply() {
        prefs.edit().putInt(key(KEY_REPLY), 0).apply()
        publish()
    }

    fun clearAt() {
        prefs.edit().putInt(key(KEY_AT), 0).apply()
        publish()
    }

    // ---- likes ----

    private fun agreeKey(item: MessageListBean.AgreeInfoBean): String =
        "${item.time}|${item.threadId}|${item.postId}|${item.agreeer?.id}"

    /**
     * The poll saw page 1 of the agree list. Returns how
     * many items are newer than the seen marker. The first
     * ever poll only seeds the marker, so an old account
     * does not light up with its whole history.
     */
    fun onAgreePolled(list: List<MessageListBean.AgreeInfoBean>): Int {
        if (list.isEmpty()) {
            prefs.edit().putInt(key(KEY_LIKE_NEW), 0).apply()
            total()
            return 0
        }
        val marker = prefs.getString(key(KEY_LIKE_MARKER), null)
        val newest = agreeKey(list.first())
        val count = when {
            marker == null -> {
                prefs.edit().putString(key(KEY_LIKE_MARKER), newest).apply()
                0
            }
            marker == newest -> 0
            else -> {
                var n = 0
                for (item in list) {
                    if (agreeKey(item) == marker) break
                    n++
                }
                n
            }
        }
        prefs.edit().putInt(key(KEY_LIKE_NEW), count).apply()
        total()
        return count
    }

    /** The user opened the agree list: everything is seen. */
    fun onAgreeListSeen(list: List<MessageListBean.AgreeInfoBean>) {
        val newest = list.firstOrNull()?.let { agreeKey(it) }
        prefs.edit()
            .putString(
                key(KEY_LIKE_MARKER),
                newest ?: prefs.getString(key(KEY_LIKE_MARKER), null),
            )
            .putInt(key(KEY_LIKE_NEW), 0)
            .apply()
        total()
    }

    /** True once per batch of new likes. */
    fun shouldNotifyLike(list: List<MessageListBean.AgreeInfoBean>): Boolean {
        val newest = list.firstOrNull()?.let { agreeKey(it) } ?: return false
        return prefs.getInt(key(KEY_LIKE_NEW), 0) > 0 &&
            prefs.getString(key(KEY_LIKE_NOTIFIED), null) != newest
    }

    fun markLikeNotified(list: List<MessageListBean.AgreeInfoBean>) {
        val newest = list.firstOrNull()?.let { agreeKey(it) } ?: return
        prefs.edit().putString(key(KEY_LIKE_NOTIFIED), newest).apply()
    }

    // ---- private messages ----

    fun pmUnreadTotal(): Int {
        if (ownerUid().isEmpty()) return 0
        claimLegacyKeys()
        val prefix = key(PM_PREFIX)
        return prefs.all.entries
            .filter { it.key.startsWith(prefix) }
            .sumOf { (it.value as? Int) ?: 0 }
    }

    /**
     * Phase 484: highest push msgId already accounted for
     * (bumped, or verified as not-an-unread: own echo,
     * read receipt, system notice, the chat on screen).
     * Replayed/duplicate pushes at or below it never
     * re-bump. Private-group msgIds are monotonic, so one
     * watermark per account covers every conversation.
     */
    fun isPmPushAccounted(msgId: Long): Boolean {
        if (msgId <= 0L || ownerUid().isEmpty()) return false
        return msgId <= prefs.getLong(key(KEY_PM_LAST_PUSH_MSG_ID), 0L)
    }

    /** Mark a verified non-unread push as accounted for. */
    fun accountPmPush(msgId: Long) {
        if (msgId <= 0L || ownerUid().isEmpty()) return
        val prefKey = key(KEY_PM_LAST_PUSH_MSG_ID)
        if (msgId > prefs.getLong(prefKey, 0L)) {
            prefs.edit().putLong(prefKey, msgId).apply()
        }
    }

    /**
     * Phase 484: bump [peerId]'s counter for a verified
     * incoming message. Returns false when the push was
     * already accounted for (duplicate/replay).
     */
    fun bumpPmUnread(peerId: Long, msgId: Long): Boolean {
        if (peerId == 0L || ownerUid().isEmpty()) return false
        if (isPmPushAccounted(msgId)) return false
        accountPmPush(msgId)
        val prefKey = key(PM_PEER_PREFIX + peerId)
        prefs.edit().putInt(prefKey, prefs.getInt(prefKey, 0) + 1).apply()
        total()
        return true
    }

    fun clearPmUnread(peerId: Long) {
        if (peerId == 0L) return
        val editor = prefs.edit()
            .remove(key(PM_PEER_PREFIX + peerId))
        // Phase 484: placeholder counters (negative peer
        // id, from a push whose verification pull failed)
        // belong to no openable chat; any chat opening
        // clears them so they cannot stick.
        val peerPrefix = key(PM_PEER_PREFIX)
        for (name in prefs.all.keys) {
            if (name.startsWith(peerPrefix) &&
                (name.removePrefix(peerPrefix).toLongOrNull() ?: 0L) < 0L
            ) {
                editor.remove(name)
            }
        }
        editor.apply()
        total()
    }

    /**
     * Phase 484 self-heal: the conversation list just
     * loaded successfully and [visiblePeerIds] is what the
     * user can actually open. Drop every counter that
     * cannot correspond to a visible unread message:
     * pre-484 group-keyed counters (unverifiable, and the
     * stuck dot this phase fixes) and per-peer counters
     * whose conversation is gone/hidden. Counters for
     * visible conversations stay until that chat opens.
     */
    fun reconcilePmUnread(visiblePeerIds: Set<Long>) {
        if (ownerUid().isEmpty()) return
        claimLegacyKeys()
        val prefix = key(PM_PREFIX)
        val peerPrefix = key(PM_PEER_PREFIX)
        val editor = prefs.edit()
        var changed = false
        for (name in prefs.all.keys) {
            if (!name.startsWith(prefix)) continue
            val keep = name.startsWith(peerPrefix) &&
                name.removePrefix(peerPrefix).toLongOrNull()
                    ?.let { it in visiblePeerIds } == true
            if (!keep) {
                editor.remove(name)
                changed = true
            }
        }
        if (changed) {
            editor.apply()
            total()
        }
    }
}

/** Phase 204: posting for the two new notification kinds. */
object MessageNotifier {
    const val CHANNEL_LIKE = "4"
    const val CHANNEL_LIKE_NAME = "赞我的"
    const val CHANNEL_PM = "5"
    const val CHANNEL_PM_NAME = "私信"
    const val ID_LIKE = 22
    private const val ID_PM_BASE = 1000

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
        listOf(
            CHANNEL_LIKE to CHANNEL_LIKE_NAME,
            CHANNEL_PM to CHANNEL_PM_NAME,
        ).forEach { (id, name) ->
            val channel = NotificationChannel(
                id,
                name,
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            channel.group = NotifyJobService.CHANNEL_GROUP
            channel.setShowBadge(true)
            manager.createNotificationChannel(channel)
        }
    }

    fun postLike(context: Context, count: Int) {
        ensureChannels(context)
        post(
            context = context,
            id = ID_LIKE,
            channel = CHANNEL_LIKE,
            channelName = CHANNEL_LIKE_NAME,
            title = context.getString(R.string.tips_message_like, count.toString()),
            targetTab = 2,
        )
    }

    fun postPm(context: Context, groupId: Long, peerName: String?) {
        ensureChannels(context)
        post(
            context = context,
            id = ID_PM_BASE + (groupId % 10000).toInt(),
            channel = CHANNEL_PM,
            channelName = CHANNEL_PM_NAME,
            title = peerName?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.title_private_messages),
            text = context.getString(R.string.tips_message_pm),
            targetTab = 3,
        )
    }

    private fun post(
        context: Context,
        id: Int,
        channel: String,
        channelName: String,
        title: String,
        targetTab: Int,
        text: String = context.getString(R.string.tip_touch_to_view),
    ) {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
        // Phase 644: explicit component + task flags.
        // The old implicit ACTION_VIEW intent relied on
        // scheme resolution from the notification shade,
        // which HyperOS/Android 14+ may drop for implicit
        // PendingIntents -- tapping did nothing. Point
        // straight at MainActivityV2 (singleTask) and keep
        // the tblite data so onNewIntent/handleDeepLink
        // still lands on the right notifications tab.
        // Phase 648: target the currently enabled launcher
        // component -- a non-default icon disables
        // MainActivityV2 itself, so pointing at it (644)
        // still tapped to nothing.
        val intent = Intent().apply {
            component = AppIconUtil.enabledLauncherComponent(context)
            action = ACTION_VIEW
            data = Uri.parse("tblite://notifications/$targetTab")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val notification = NotificationCompat.Builder(context, channel)
            .setSubText(channelName)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_round_drafts)
            .setWhen(System.currentTimeMillis())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    id,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or pendingIntentFlagImmutable(),
                )
            )
            .setColor(ThemeUtils.getColorByAttr(context, R.attr.colorPrimary))
            .build()
        manager.notify(id, notification)
    }
}
