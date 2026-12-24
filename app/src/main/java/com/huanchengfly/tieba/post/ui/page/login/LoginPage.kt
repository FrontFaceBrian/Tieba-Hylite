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
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.FloatingActionButton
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
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.ui.page.webview.MyWebChromeClient
import com.huanchengfly.tieba.post.ui.page.webview.MyWebViewClient
import com.huanchengfly.tieba.post.ui.page.webview.isInternalHost
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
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
import kotlinx.coroutines.flow.flowOn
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
    val cookieDialogState = rememberDialogState()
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
                            webViewNavigator.reload()
                            dismiss()
                        }
                    )
                    DropdownImpl(
                        text = stringResource(id = R.string.title_cookie_login),
                        optionSize = 2,
                        isSelected = false,
                        index = 1,
                        dropdownColors = DropdownDefaults.dropdownColors(
                            containerColor = Color.Transparent,
                            selectedContainerColor = Color.Transparent,
                        ),
                        onSelectedIndexChange = {
                            cookieDialogState.show()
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
        // Phase 705: manual-complete FAB (stock Miuix
        // FloatingActionButton, pill shape). Auto
        // detection can still miss a landing page, so
        // this bypasses the host check and the
        // per-BDUSS attempt cap and grabs cookies now.
        FloatingActionButton(
            onClick = { loginClient.manualComplete(webViewState.lastLoadedUrl) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 24.dp),
            shape = RoundedCornerShape(50),
            minWidth = 0.dp,
            minHeight = 48.dp,
        ) {
            Text(
                text = stringResource(id = R.string.title_manual_login_complete),
                color = MiuixTheme.colorScheme.onPrimary,
                style = MiuixTheme.textStyles.button,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        // Phase 704: paste-cookie login. Same account
        // fetch/store path as the WebView flow; the
        // pasted text only supplies BDUSS+STOKEN.
        PromptDialog(
            onConfirm = { pasted ->
                val parsed = parsePastedCookie(pasted)
                if (parsed == null) {
                    coroutineScope.launch {
                        AppToast.showSnackbar(
                            context.getString(R.string.text_cookie_invalid),
                            duration = SnackbarDuration.Short
                        )
                    }
                } else {
                    val (bduss, sToken) = parsed
                    coroutineScope.launch {
                        AppToast.showSnackbar(
                            context.getString(R.string.text_please_wait),
                            duration = SnackbarDuration.Indefinite
                        )
                    }
                    coroutineScope.launch {
                        AccountUtil.fetchAccountFlow(
                            bduss,
                            sToken,
                            "BDUSS=$bduss; STOKEN=$sToken"
                        )
                            .catch {
                                AppToast.dismissCurrent()
                                AppToast.showSnackbar(
                                    context.getString(
                                        R.string.text_login_failed,
                                        it.getErrorMessage()
                                    ), duration = SnackbarDuration.Short
                                )
                            }
                            .flowOn(Dispatchers.Main)
                            .collect { account ->
                                AccountUtil.newAccount(account.uid, account) {
                                    if (it >= 0) {
                                        AccountUtil.switchAccount(context, it.toInt())
                                        coroutineScope.launch {
                                            AppToast.dismissCurrent()
                                            AppToast.showSnackbar(
                                                context.getString(R.string.text_login_success),
                                                duration = SnackbarDuration.Short
                                            )
                                            delay(1500L)
                                            navigator.navigateUp()
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            AppToast.dismissCurrent()
                                            AppToast.showSnackbar(
                                                context.getString(R.string.text_database_failed_default),
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    }
                                }
                            }
                    }
                }
            },
            dialogState = cookieDialogState,
            confirmText = stringResource(id = R.string.button_sure_default),
            title = {
                Text(
                    text = stringResource(id = R.string.title_cookie_login),
                    style = MiuixTheme.textStyles.title3,
                )
            }
        ) {
            Text(
                text = stringResource(id = R.string.text_cookie_login_hint),
                style = MiuixTheme.textStyles.body2,
            )
        }
    }
}

// Phase 704: accept "BDUSS=..; STOKEN=..", whitespace/
// newline separated pairs, JSON-ish "BDUSS":"..", or two
// bare values (BDUSS first, STOKEN second).
internal fun parsePastedCookie(pasted: String): Pair<String, String>? {
    fun extract(name: String): String? =
        Regex("""(?i)$name\s*["']?\s*[:=]\s*["']?([^"';\s,}]+)""")
            .find(pasted)?.groupValues?.getOrNull(1)
            ?.trim()?.trim('"', '\'')
            ?.takeIf { it.isNotEmpty() }
    val bduss = extract("BDUSS")
    val sToken = extract("STOKEN")
    if (!bduss.isNullOrEmpty() && !sToken.isNullOrEmpty()) {
        return bduss to sToken
    }
    val bare = pasted.trim().split(Regex("""[\s;]+"""))
        .map { it.trim().trim('"', '\'', ',') }
        .filter { it.isNotEmpty() && !it.contains("=") }
    if (bduss.isNullOrEmpty() && sToken.isNullOrEmpty() && bare.size == 2) {
        return bare[0] to bare[1]
    }
    return null
}

class LoginWebViewClient(
    nativeNavigator: DestinationsNavigator? = null,
    val coroutineScope: CoroutineScope,
) : MyWebViewClient(nativeNavigator) {
    private var isLoadingAccount = false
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

    override fun injectCookies(url: String) {}

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        if (url == null) {
            return
        }
        val host = url.toUri().host.orEmpty().lowercase()
        val isTiebaHost = host == "tieba.baidu.com" ||
            host.endsWith(".tieba.baidu.com") ||
            host == "tiebac.baidu.com"
        if (!isTiebaHost) {
            return
        }
        completeLogin(url, manual = false, view = view)
    }

    // Phase 705: manual completion from the FAB.
    // Bypasses the Tieba-host landing check and the
    // per-BDUSS attempt cap -- the user tapping it
    // is the signal that login finished.
    fun manualComplete(currentUrl: String?) {
        if (isLoadingAccount) {
            return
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
        // Merge cookies across hosts: BDUSS/STOKEN are
        // .baidu.com cookies but which host's jar returns
        // them varies with the landing page.
        val cookieManager = CookieManager.getInstance()
        val cookieParts = listOfNotNull(
            url?.let { cookieManager.getCookie(it) },
            cookieManager.getCookie("https://tieba.baidu.com/"),
            cookieManager.getCookie("https://www.baidu.com/"),
        ).flatMap { it.split(";") }.map { it.trim() }
            .filter { it.contains("=") }
            .distinctBy { it.substringBefore("=").uppercase() }
        if (cookieParts.isEmpty()) {
            return false
        }
        val cookieStr = cookieParts.joinToString("; ")
        val cookies = parseCookie(cookieStr).mapKeys { it.key.uppercase() }
        val bduss = cookies["BDUSS"]
        val sToken = cookies["STOKEN"]
        val baiduId = cookies["BAIDUID"]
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
        if (!baiduId.isNullOrEmpty() && ClientUtils.baiduId.isNullOrEmpty()) {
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
            coroutineScope.launch {
                AccountUtil.fetchAccountFlow(bduss, sToken, cookieStr)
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
                        navigator.loadUrl(LOGIN_URL)
                        isLoadingAccount = false
                    }
                    .flowOn(Dispatchers.Main)
                    .collect { account ->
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
                                view?.loadUrl(LOGIN_URL) ?: navigator.loadUrl(LOGIN_URL)
                            }
                        }
                    }
            }
        return true
    }
}
