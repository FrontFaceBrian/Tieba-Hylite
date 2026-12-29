package com.huanchengfly.tieba.post.ui.page.login

import com.huanchengfly.tieba.post.ui.common.AppIcons

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.getScreenHeight
import com.huanchengfly.tieba.post.api.getScreenWidth
import com.huanchengfly.tieba.post.api.retrofit.RetrofitTiebaApi
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.ui.page.webview.MyWebChromeClient
import com.huanchengfly.tieba.post.ui.page.webview.MyWebViewClient
import com.huanchengfly.tieba.post.ui.page.webview.isInternalHost
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadingState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.HyperGlassIconVisual
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.WebView
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSaveableWebViewState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberWebViewNavigator
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AppLog
import com.huanchengfly.tieba.post.utils.AccountUtil.parseCookie
import com.huanchengfly.tieba.post.utils.ClientUtils
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

const val LOGIN_URL =
    "https://wappass.baidu.com/passport?login&u=https%3A%2F%2Ftieba.baidu.com%2Findex%2Ftbwise%2Fmine"

@SuppressLint("SetJavaScriptEnabled")
@Destination
@Composable
fun LoginPage(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val webViewState = rememberSaveableWebViewState()
    val webViewNavigator = rememberWebViewNavigator()
    var loaded by rememberSaveable {
        mutableStateOf(false)
    }
    var pageTitle by rememberSaveable {
        mutableStateOf("")
    }
    val displayPageTitle by remember {
        derivedStateOf {
            pageTitle.ifEmpty {
                context.getString(R.string.title_default)
            }
        }
    }
    val currentHost by remember {
        derivedStateOf {
            webViewState.lastLoadedUrl?.toUri()?.host.orEmpty().lowercase()
        }
    }
    val isExternalHost by remember {
        derivedStateOf {
            currentHost.isNotEmpty() && !isInternalHost(currentHost)
        }
    }

    DisposableEffect(Unit) {
        val job = coroutineScope.launch {
            snapshotFlow { webViewState.pageTitle }
                .filterNotNull()
                .filter { it.isNotEmpty() }
                .cancellable()
                .collect {
                    pageTitle = it
                }
        }
        onDispose {
            job.cancel()
        }
    }

    // Phase 730: wipe stale auth cookies before the login
    // page loads. Residual BDUSS/STOKEN from a previous
    // account (exit's removeAllCookies is async, and web
    // pages re-inject the current account's BDUSS) used to
    // satisfy the capture check while the user was still
    // on the captcha page, so the app grabbed the old
    // half-expired pair, jumped back as "logged in", and
    // the message stack then rejected it. After the wipe,
    // any BDUSS/STOKEN that appears was issued by this
    // login flow. Guarded by !loaded so a recreation
    // (rotation) mid-captcha does not wipe the in-flight
    // login's own cookies. The app account DB is
    // untouched; web pages re-inject BDUSS on demand.
    remember {
        if (!loaded) clearStaleAuthCookies()
        true
    }

    LazyLoad(loaded = loaded) {
        webViewNavigator.loadUrl(LOGIN_URL)
        loaded = true
    }

    val isLoading by remember {
        derivedStateOf {
            webViewState.loadingState is LoadingState.Loading
        }
    }

    val progress by remember {
        derivedStateOf {
            webViewState.loadingState.let {
                if (it is LoadingState.Loading) {
                    it.progress
                } else {
                    0f
                }
            }
        }
    }

    val animatedProgress by animateFloatAsState(targetValue = progress, label = "progress")

    // Phase 97: HyperOS chrome -- floating glass title
    // bar over the recorded web content (shared GlassChrome).
    val loginClient = remember(navigator) {
        LoginWebViewClient(navigator, coroutineScope)
    }
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    Box(modifier = Modifier.fillMaxSize()) {
        // Phase 97.2: the backdrop recording lives on its own
        // empty layer and must NOT contain the WebView -- recording
        // a surface-backed AndroidView into a layer backdrop
        // crashes natively while the page loads. The web content
        // never slides under the glass row (it is padded by the
        // top clearance), so recording the plain background loses
        // nothing visually.
        Box(modifier = Modifier.fillMaxSize().glassRecord(dualBackdrops))
    MyScaffold(
        backgroundColor = Color.Transparent,
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            WebView(
                state = webViewState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(top = topClearance),
                navigator = webViewNavigator,
                onCreated = {
                    it.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                    }
                },
                client = loginClient,
                chromeClient = remember { MyWebChromeClient(context, coroutineScope) }
            )

            if (isLoading) {
                LinearProgressIndicator(
                    progress = animatedProgress,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = topClearance),
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = MiuixTheme.colorScheme.primary,
                        // Material track was primary at 0.24 alpha.
                        backgroundColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.24f)
                    ),
                    // Material default height was 4dp (Miuix default 6dp).
                    height = 4.dp
                )
            }
        }
    }
        // Phase 485: stock GlassTopAppBar (373
        // wrapper); material pinned shown so the back
        // and menu buttons are always visible, page
        // title/host are the stock centred
        // title/subtitle. The stock progressive band
        // replaces ProgressiveBlurEdge (the recording
        // layer stays empty, 97.2).
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = displayPageTitle,
            subtitle = if (isExternalHost) currentHost else "",
            onBack = { navigator.navigateUp() },
            expandable = false,
            alwaysShowMaterial = true,
            modifier = Modifier.align(Alignment.TopCenter),
            trailing = {
            val menuState = rememberMenuState()
            ClickMenu(
                menuContent = {
                    DropdownImpl(
                        text = stringResource(id = R.string.title_refresh),
                        optionSize = 2,
                        isSelected = false,
                        index = 0,
                        dropdownColors = DropdownDefaults.dropdownColors(
                            containerColor = Color.Transparent,
                            selectedContainerColor = Color.Transparent,
                        ),
                        onSelectedIndexChange = {
                            // Phase 709: direct reload, see
                            // WebViewPage (navigator flow could
                            // drop the event).
                            val wv = webViewState.webView
                            if (wv?.url != null) {
                                wv.reload()
                            } else {
                                webViewNavigator.loadUrl(LOGIN_URL)
                            }
                            dismiss()
                        }
                    )
                    DropdownImpl(
                        text = stringResource(id = R.string.title_manual_login_complete),
                        optionSize = 2,
                        isSelected = false,
                        index = 1,
                        dropdownColors = DropdownDefaults.dropdownColors(
                            containerColor = Color.Transparent,
                            selectedContainerColor = Color.Transparent,
                        ),
                        onSelectedIndexChange = {
                            // Phase 707: manual completion lives in
                            // the overflow menu (was 705 FAB).
                            loginClient.manualComplete(webViewState.lastLoadedUrl)
                            dismiss()
                        }
                    )
                },
                menuState = menuState,
                triggerShape = CircleShape
            ) {
                HyperGlassIconVisual(
                    backdrop = dualBackdrops.miuix,
                    icon = AppIcons.MoreVertIcon,
                    contentDescription = stringResource(id = R.string.btn_more),
                )
            }
            },
        )
    }
}

class LoginWebViewClient(
    nativeNavigator: DestinationsNavigator? = null,
    val coroutineScope: CoroutineScope,
) : MyWebViewClient(nativeNavigator) {
    private var isLoadingAccount = false
    // Phase 706: track the in-flight fetch so a manual
    // tap can cancel a stuck auto attempt instead of
    // being silently swallowed by isLoadingAccount.
    private var fetchJob: Job? = null
    // Phase 702: Baidu no longer always lands on
    // /index/tbwise/mine after login -- users were
    // dropped on the Tieba web home page and the
    // hard-coded URL check never fired, so login
    // never jumped back. Accept any Tieba host page
    // once BDUSS+STOKEN cookies exist, but cap tries
    // per BDUSS so a stale/expired cookie on the web
    // home page cannot loop fetch+reload. Phase 703:
    // cap is 3, not 1 -- a transient fetch failure
    // returns to the login form in this same page,
    // and re-login must be able to retry.
    private val attemptCounts = mutableMapOf<String, Int>()
    // Phase 734: pending delayed landing recheck.
    private var landingJob: Job? = null
    private var landingUrl: String? = null

    override fun injectCookies(url: String) {}

    // Phase 730: a Tieba host alone is not "landed".
    // 702 accepted any Tieba page because Baidu stopped
    // landing on /index/tbwise/mine, but that also
    // fires on interstitials (captcha/verify/passport
    // paths) mid-login. Only auto-capture on pages a
    // finished login actually lands on: the web home,
    // tbwise, a forum or a thread. Anything else waits
    // for the real landing (or the manual menu entry).
    // Phase 734: /f tightened to the exact forum path --
    // startsWith("/f") also matched interstitial paths
    // beginning with f. A forum landing is /f?kw=...,
    // a thread landing is /p/<tid>.
    private fun isLandedUrl(url: String?): Boolean {
        if (url == null) {
            return false
        }
        val uri = url.toUri()
        val host = uri.host.orEmpty().lowercase()
        val isTiebaHost = host == "tieba.baidu.com" ||
            host.endsWith(".tieba.baidu.com") ||
            host == "tiebac.baidu.com"
        if (!isTiebaHost) {
            return false
        }
        val path = uri.path.orEmpty().lowercase()
        return path.isEmpty() || path == "/" ||
            path.startsWith("/index/tbwise") ||
            path == "/f" ||
            (path.startsWith("/p/") &&
                path.removePrefix("/p/").firstOrNull()?.isDigit() == true)
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        if (!isLandedUrl(url)) {
            // Navigated away from a landing page (e.g. the
            // redirect chain flashed home, then the captcha
            // took over -- reported in an app clone, where
            // 730 still jumped back mid-captcha). Cancel
            // any pending capture.
            landingJob?.cancel()
            landingJob = null
            landingUrl = null
            return
        }
        if (landingUrl == url && landingJob?.isActive == true) {
            return
        }
        // Phase 734: delayed recheck. A landed URL in the
        // redirect chain is not proof the login finished:
        // Baidu may still bounce to captcha/verify a
        // moment later, and capturing on the flash grabs
        // credentials issued before verification. Wait,
        // then capture only if the WebView is still on a
        // landed page.
        landingJob?.cancel()
        landingUrl = url
        landingJob = coroutineScope.launch {
            delay(1200L)
            landingJob = null
            landingUrl = null
            val currentUrl = view.url
            if (isLandedUrl(currentUrl)) {
                completeLogin(currentUrl, manual = false, view = view)
            }
        }
    }

    // Phase 705/707: manual completion from the overflow menu.
    // Bypasses the Tieba-host landing check and the
    // per-BDUSS attempt cap -- the user tapping it
    // is the signal that login finished.
    fun manualComplete(currentUrl: String?) {
        landingJob?.cancel()
        landingJob = null
        landingUrl = null
        // Phase 706: never silently swallow the tap. If an
        // auto attempt is stuck (fetch hung / completed
        // empty), cancel it and retry manually.
        if (isLoadingAccount) {
            fetchJob?.cancel()
            fetchJob = null
            isLoadingAccount = false
        }
        if (!completeLogin(currentUrl, manual = true, view = null)) {
            coroutineScope.launch {
                AppToast.showSnackbar(
                    context.getString(R.string.text_login_not_detected),
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    private fun completeLogin(
        url: String?,
        manual: Boolean,
        view: WebView?,
    ): Boolean {
        if (isLoadingAccount) {
            return false
        }
        val cookieManager = CookieManager.getInstance()
        cookieManager.flush()
        // Phase 730: BDUSS+STOKEN must come from the same
        // jar as a pair. The old merge took the first
        // non-empty value per name across five jars, which
        // can pair one session's BDUSS with another's
        // STOKEN (residual vs freshly issued) -- a pair the
        // old login stack may accept while the V22 message
        // stack rejects it. Pick the first jar (landing
        // page first) that carries both; BAIDUID rides
        // along from that jar, falling back to any jar.
        val jars = listOfNotNull(
            url?.let { cookieManager.getCookie(it) },
            cookieManager.getCookie("https://tieba.baidu.com/"),
            cookieManager.getCookie("https://www.baidu.com/"),
            cookieManager.getCookie("https://passport.baidu.com/"),
            cookieManager.getCookie("https://wappass.baidu.com/"),
        ).map { jar ->
            jar.split(";").map { it.trim() }
                .filter { it.contains("=") && it.substringAfter("=").isNotEmpty() }
                .distinctBy { it.substringBefore("=").uppercase() }
        }.filter { it.isNotEmpty() }
        val pairedJar = jars.firstOrNull { parts ->
            val names = parts.map { it.substringBefore("=").uppercase() }
            "BDUSS" in names && "STOKEN" in names
        } ?: return false
        val cookies = parseCookie(pairedJar.joinToString("; "))
            .mapKeys { it.key.uppercase() }
        val cookieStr = pairedJar.joinToString("; ")
        val bduss = cookies["BDUSS"]
        val sToken = cookies["STOKEN"]
        val baiduId = cookies["BAIDUID"] ?: jars.firstNotNullOfOrNull { parts ->
            parseCookie(parts.joinToString("; "))
                .mapKeys { it.key.uppercase() }["BAIDUID"]
        }
        if (bduss.isNullOrEmpty() || sToken.isNullOrEmpty()) {
            return false
        }
        if (!manual) {
            val attempts = (attemptCounts[bduss] ?: 0) + 1
            if (attempts > 3) {
                return false
            }
            attemptCounts[bduss] = attempts
        }
        isLoadingAccount = true
        if (!baiduId.isNullOrEmpty()) {
            // Phase 729: always overwrite BAIDUID on login.
            // It used to be saved only when empty, so after
            // exit + re-login the requests kept carrying the
            // previous session's BAIDUID next to the new
            // BDUSS/STOKEN -- a mismatched pair the message
            // stack rejects as not logged in, which is why
            // re-login stopped fixing the messages page.
            // Set the in-memory value synchronously so the
            // fetch below already sends the fresh id.
            ClientUtils.baiduId = baiduId
            coroutineScope.launch {
                ClientUtils.saveBaiduId(context, baiduId)
            }
        }
            coroutineScope.launch {
                AppToast.showSnackbar(
                    context.getString(R.string.text_please_wait),
                    duration = SnackbarDuration.Indefinite
                )
            }
            fetchJob = coroutineScope.launch {
                AccountUtil.fetchAccountFlow(bduss, sToken, cookieStr, persist = false)
                    .catch {
                        coroutineScope.launch {
                            AppToast.dismissCurrent()
                            AppToast.showSnackbar(
                                context.getString(
                                    R.string.text_login_failed,
                                    it.getErrorMessage()
                                ), duration = SnackbarDuration.Short
                            )
                        }
                        // Phase 736: do not reload LOGIN_URL
                        // on failure -- it threw away the
                        // page the user was on (e.g. a
                        // finished captcha) and restarted
                        // the whole flow. Stay put; the
                        // toast above says what failed.
                        isLoadingAccount = false
                    }
                    .onCompletion { isLoadingAccount = false }
                    .flowOn(Dispatchers.Main)
                    .collect { account ->
                        // Phase 730: vet the candidate on the
                        // V22 message stack before saving.
                        // fetchAccountFlow verifies on the old
                        // login stack, which half-expired or
                        // prematurely captured credentials can
                        // pass while messages reject them --
                        // saving those is what left users
                        // "logged in" with a dead messages
                        // page.
                        // Phase 734: probe with replyme, the
                        // exact request the messages page
                        // makes (the old /c/s/msg probe was
                        // lenient enough to pass credentials
                        // captured mid-captcha in an app
                        // clone), and fail closed: ANY probe
                        // failure -- signed-out, server error
                        // or network -- means do not persist,
                        // do not jump back. Stay on the page
                        // (the user may still be mid-captcha)
                        // and let the real landing capture
                        // again, so the attempt count is
                        // rolled back too. One retry after a
                        // short delay keeps a transient network
                        // blip from stranding a finished login;
                        // the manual menu entry remains as the
                        // explicit retry.
                        var probeFailure: Throwable? = null
                        for (probeAttempt in 0..1) {
                            if (probeAttempt > 0) {
                                delay(1000L)
                            }
                            probeFailure = runCatching {
                                RetrofitTiebaApi.MESSAGE_TIEBA_API
                                    .replyMeProbeFlow(
                                        uid = account.uid,
                                        bduss = bduss,
                                        sToken = sToken,
                                        // Phase 736: candidate's own
                                        // z_id (fetched with the
                                        // account), not whatever
                                        // the interceptor would
                                        // take from the current
                                        // account.
                                        zId = account.zid,
                                        scrDip = App.ScreenInfo.DENSITY.toString(),
                                        scrH = getScreenHeight().toString(),
                                        scrW = getScreenWidth().toString()
                                    )
                                    .first()
                            }.exceptionOrNull()
                            if (probeFailure == null) {
                                break
                            }
                        }
                        val failure = probeFailure
                        if (failure != null) {
                            AppLog.e("LoginPage", failure)
                            attemptCounts.remove(bduss)
                            isLoadingAccount = false
                            coroutineScope.launch {
                                AppToast.dismissCurrent()
                                // Phase 736: always surface
                                // the probe failure, not only
                                // on manual completion. The
                                // silent auto path left users
                                // staring at a finished
                                // captcha page with no idea
                                // login had been rejected.
                                AppToast.showSnackbar(
                                    context.getString(
                                        R.string.text_login_failed,
                                        failure.getErrorMessage()
                                    ), duration = SnackbarDuration.Short
                                )
                            }
                            return@collect
                        }
                        isLoadingAccount = false
                        AccountUtil.newAccount(account.uid, account) {
                            if (it >= 0) {
                                AccountUtil.switchAccount(context, it.toInt())
                                coroutineScope.launch {
                                    AppToast.dismissCurrent()
                                    AppToast.showSnackbar(
                                        context.getString(R.string.text_login_success),
                                        duration = SnackbarDuration.Short
                                    )
                                }
                                coroutineScope.launch {
                                    delay(1500L)
                                    nativeNavigator?.navigateUp()
                                }
                            } else {
                                coroutineScope.launch {
                                    AppToast.dismissCurrent()
                                    AppToast.showSnackbar(
                                        context.getString(R.string.text_database_failed_default),
                                        duration = SnackbarDuration.Short
                                    )
                                }
                                // Phase 736: stay on the page
                                // instead of reloading LOGIN_URL
                                // (see fetch failure above).
                            }
                        }
                    }
            }
        return true
    }
}

/**
 * Phase 730: expire the auth cookies a previous session may
 * have left in the WebView jars, so the login page only ever
 * captures credentials issued by its own flow. Both the
 * .baidu.com domain cookies and host-only variants are
 * expired; BAIDUID is left alone (it is a device/session id,
 * overwritten on login since 729, not a credential).
 */
private fun clearStaleAuthCookies() {
    val cookieManager = CookieManager.getInstance()
    val hosts = listOf(
        "https://tieba.baidu.com/",
        "https://tiebac.baidu.com/",
        "https://www.baidu.com/",
        "https://passport.baidu.com/",
        "https://wappass.baidu.com/",
    )
    val names = listOf("BDUSS", "STOKEN", "PTOKEN", "BDUSS_BFESS", "STOKEN_BFESS")
    for (host in hosts) {
        for (name in names) {
            cookieManager.setCookie(
                host,
                "$name=; Path=/; Max-Age=0; Domain=.baidu.com"
            )
            cookieManager.setCookie(host, "$name=; Path=/; Max-Age=0")
        }
    }
    cookieManager.flush()
}
