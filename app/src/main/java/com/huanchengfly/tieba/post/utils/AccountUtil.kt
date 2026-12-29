package com.huanchengfly.tieba.post.utils

import android.content.Context
import android.content.Intent
import android.webkit.CookieManager
import com.huanchengfly.tieba.post.toastShort
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.LoginBean
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.api.im.ImSession
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.services.MessageBadgeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.UUID

@Stable
object AccountUtil {
    const val TAG = "AccountUtil"
    const val ACTION_SWITCH_ACCOUNT = "com.huanchengfly.tieba.post.action.SWITCH_ACCOUNT"

    val LocalAccount = staticCompositionLocalOf<Account?> { null }
    val AllAccounts = staticCompositionLocalOf<List<Account>> { emptyList() }

    @Composable
    fun LocalAccountProvider(content: @Composable () -> Unit) {
        val account by mutableCurrentAccountState
        val allAccounts by mutableAllAccountsState
        CompositionLocalProvider(
            LocalAccount provides account,
            AllAccounts provides allAccounts
        ) {
            content()
        }
    }

    @set:Synchronized
    private var mutableCurrentAccountState: MutableState<Account?> = mutableStateOf(null)

    private var mutableAllAccountsState: MutableState<List<Account>> = mutableStateOf(emptyList())

    val currentAccount
        get() = mutableCurrentAccountState.value

    val allAccounts: List<Account>
        get() = mutableAllAccountsState.value

    // Phase 722: an account row only counts as logged in when it
    // carries the full credential triple. A missing row or a row
    // with blank uid/bduss/sToken (deleted account, partial write,
    // old migration) used to pass as logged in, so requests went
    // out with empty credentials and the server answered with its
    // own "not logged in" toast instead of the app showing a
    // clear logged-out state with a re-login entry.
    private fun Account?.hasValidCredentials(): Boolean =
        this != null && uid.isNotBlank() && bduss.isNotBlank() && sToken.isNotBlank()

    fun init(context: Context) {
        val preferences = context.getSharedPreferences("accountData", Context.MODE_PRIVATE)
        var clearNow = false
        val account = runCatching {
            val loginUser = preferences.getInt("now", -1)
            if (loginUser == -1) {
                null
            } else {
                // Definitive miss or incomplete credentials: drop the
                // stale pointer so the next launch does not retry it.
                // A thrown error (transient DB failure) keeps "now"
                // untouched and only logs out for this session.
                getAccountInfo(loginUser).also {
                    if (!it.hasValidCredentials()) clearNow = true
                }?.takeIf { it.hasValidCredentials() }
            }
        }.getOrNull()
        if (clearNow) {
            preferences.edit().remove("now").commit()
        }
        mutableCurrentAccountState.value = account
        mutableAllAccountsState.value = runBlocking(Dispatchers.IO) { DatabaseUtil.getAllAccounts() }
    }

    @JvmStatic
    fun getLoginInfo(): Account? {
        return currentAccount
    }

    @JvmStatic
    fun <T> getAccountInfo(getter: Account.() -> T): T? {
        return currentAccount?.getter()
    }

    fun newAccount(uid: String, account: Account, callback: (Long) -> Unit) {
        AppScope.launch(Dispatchers.IO) {
            val newId = DatabaseUtil.upsertAccountByUid(account)
            mutableAllAccountsState.value = DatabaseUtil.getAllAccounts()
            callback(newId)
        }
    }

    private fun getAccountInfo(accountId: Int): Account? {
        // Phase 722: no empty-Account fallback. A missing row is
        // null, so init can clear the stale "now" pointer and
        // switchAccount's existing null check actually fires.
        return runBlocking(Dispatchers.IO) { DatabaseUtil.getAccountById(accountId) }
    }

    @JvmStatic
    fun getAccountInfoByUid(uid: String): Account? {
        return runBlocking(Dispatchers.IO) { DatabaseUtil.getAccountByUid(uid) }
    }

    @JvmStatic
    fun getAccountInfoByBduss(bduss: String): Account {
        return runBlocking(Dispatchers.IO) { DatabaseUtil.getAccountByBduss(bduss) } ?: Account()
    }

    @JvmStatic
    fun isLoggedIn(): Boolean {
        return getLoginInfo().hasValidCredentials()
    }

    @JvmStatic
    fun switchAccount(context: Context, id: Int): Boolean {
        context.sendBroadcast(Intent().setAction(ACTION_SWITCH_ACCOUNT))
        val account = runCatching { getAccountInfo(id) }.getOrNull() ?: return false
        mutableCurrentAccountState.value = account
        // Phase 483: the old account's IM connection must
        // not keep pushing (its pushes would bump the new
        // account's unread counters), and the badge dot
        // republishes from the new account's own counts.
        // Private-message rows and counters themselves are
        // account-scoped now, so nothing is deleted here.
        MessageBadgeStore.onAccountSwitched()
        AppScope.launch {
            ImSession.invalidate()
            emitGlobalEvent(GlobalEvent.AccountSwitched)
        }
        return context.getSharedPreferences("accountData", Context.MODE_PRIVATE).edit()
            .putInt("now", id).commit()
    }

    private fun updateAccount(
        account: Account,
        loginBean: LoginBean,
    ) {
        account.apply {
            uid = loginBean.user.id
            name = loginBean.user.name
            portrait = loginBean.user.portrait
            tbs = loginBean.anti.tbs
            if (uuid.isNullOrBlank()) uuid = UUID.randomUUID().toString()
        }
    }

    fun fetchAccountFlow(account: Account? = getLoginInfo()): Flow<Account> {
        // Logged out (or logged out between the caller's check and here):
        // nothing to fetch, complete empty instead of crashing.
        val current = account ?: return emptyFlow()
        return fetchAccountFlow(current.bduss, current.sToken, current.cookie)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun fetchAccountFlow(
        bduss: String,
        sToken: String,
        cookie: String? = null,
        // Phase 730: the login page vets the candidate on
        // the V22 message stack before saving, so it needs
        // the fetched account without the upsert below
        // persisting it first. Other callers keep the
        // persist-on-fetch behaviour.
        persist: Boolean = true
    ): Flow<Account> {
        return TiebaApi.getInstance()
            .loginFlow(bduss, sToken)
            .zip(TiebaApi.getInstance().initNickNameFlow(bduss, sToken)) { loginBean, _ ->
                getAccountInfoByUid(loginBean.user.id)?.apply {
                    this.bduss = bduss
                    this.sToken = sToken
                    this.cookie = cookie ?: getBdussCookie(bduss)
                    updateAccount(this, loginBean)
                } ?: Account(
                    uid = loginBean.user.id,
                    name = loginBean.user.name,
                    bduss = bduss,
                    tbs = loginBean.anti.tbs,
                    portrait = loginBean.user.portrait,
                    sToken = sToken,
                    cookie = cookie ?: getBdussCookie(bduss),
                )
            }
            .zip(SofireUtils.fetchZid()) { account, zid ->
                account.apply { this.zid = zid }
            }
            .flatMapConcat { account ->
                TiebaApi.getInstance()
                    .getUserInfoFlow(account.uid.toLong(), account.bduss, account.sToken)
                    .map { checkNotNull(it.data_?.user) }
                    .map { user ->
                        account.apply {
                            nameShow = user.nameShow
                            portrait = user.portrait
                        }
                    }
                    .catch {
                        emit(account)
                    }
            }
            .onEach { account ->
                if (persist) {
                    DatabaseUtil.upsertAccountByUid(account)
                    mutableAllAccountsState.value = DatabaseUtil.getAllAccounts()
                }
            }
            .flowOn(Dispatchers.IO)
    }

    fun parseCookie(cookie: String): Map<String, String> {
        return cookie
            .split(";")
            .map { it.trim().split("=") }
            .filter { it.size > 1 }
            .associate { it.first() to it.drop(1).joinToString("=") }
    }

    @JvmStatic
    fun updateLoginInfo(cookie: String): Boolean {
        val cookies = parseCookie(cookie).mapKeys { it.key.uppercase() }
        val bduss = cookies["BDUSS"]
        val sToken = cookies["STOKEN"]
        if (bduss != null && sToken != null) {
            val account = getAccountInfoByBduss(bduss)
            runBlocking(Dispatchers.IO) {
                DatabaseUtil.updateAccount(
                    account.apply {
                        this.sToken = sToken
                        this.cookie = cookie
                    }
                )
            }
            return true
        }
        return false
    }

    fun exit(context: Context) {
        val account = getLoginInfo() ?: return
        runBlocking(Dispatchers.IO) { DatabaseUtil.deleteAccount(account) }
        CookieManager.getInstance().removeAllCookies(null)
        // Phase 729: refresh allAccounts from the DB after the
        // delete before choosing who to switch to. The old
        // code re-read the stale in-memory list (deleted row
        // still in it) and switched to accounts[0] -- when the
        // exited account was first, switchAccount found no
        // row, returned false, and currentAccount stayed on
        // the deleted account, so every later request (and
        // the re-login that followed) ran against a ghost.
        val remaining = runBlocking(Dispatchers.IO) { DatabaseUtil.getAllAccounts() }
            .filter { it.id != account.id }
        mutableAllAccountsState.value = remaining
        val next = remaining.firstOrNull()
        if (next != null) {
            switchAccount(context, next.id)
            context.toastShort("退出登录成功，已切换至账号 " + next.nameShow)
            return
        }
        mutableCurrentAccountState.value = null
        // Phase 483: logged out -- no badge, no IM pushes
        // from the departed account (see switchAccount).
        MessageBadgeStore.onAccountSwitched()
        AppScope.launch {
            ImSession.invalidate()
            // Phase 729: notify listeners (home/notifications)
            // so they clear the departed account's data; the
            // switch-to-remaining path already emits via
            // switchAccount.
            emitGlobalEvent(GlobalEvent.AccountSwitched)
        }
        context.getSharedPreferences("accountData", Context.MODE_PRIVATE).edit().clear().commit()
        context.toastShort(R.string.toast_exit_account_success)
    }

    fun getSToken(): String? {
        val account = getLoginInfo()
        return account?.sToken
    }

    fun getCookie(): String? {
        val account = getLoginInfo()
        return account?.cookie
    }

    fun getUid(): String? {
        val account = getLoginInfo()
        return account?.uid
    }

    fun getBduss(): String? {
        val account = getLoginInfo()
        return account?.bduss
    }

    @JvmStatic
    fun getBdussCookie(): String? {
        val bduss = getBduss()
        return if (bduss != null) {
            getBdussCookie(bduss)
        } else null
    }

    fun getBdussCookie(bduss: String): String {
        return "BDUSS=$bduss; Path=/; Max-Age=315360000; Domain=.baidu.com; Httponly"
    }
}
