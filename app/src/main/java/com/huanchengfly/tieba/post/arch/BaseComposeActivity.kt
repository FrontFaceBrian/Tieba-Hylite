package com.huanchengfly.tieba.post.arch

import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.stoyanvuchev.systemuibarstweaker.SystemBarStyle
import com.stoyanvuchev.systemuibarstweaker.SystemUIBarsTweaker
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import com.huanchengfly.tieba.post.activities.BaseActivity
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.AppToastHost
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTeakMorphMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.TeakMorphMenuOverlay
import com.huanchengfly.tieba.post.ui.widgets.compose.TeakMorphMenuProvider
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.calculateWindowSizeClass
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccountProvider
import com.huanchengfly.tieba.post.utils.ThemeUtil

abstract class BaseComposeActivityWithParcelable<DATA : Parcelable> : BaseComposeActivityWithData<DATA>() {
    abstract val dataExtraKey: String

    override fun parseData(intent: Intent): DATA? {
        return intent.extras?.getParcelable(dataExtraKey)
    }
}

abstract class BaseComposeActivityWithData<DATA> : BaseComposeActivity() {
    var data: DATA? = null

    abstract fun parseData(intent: Intent): DATA?

    override fun onCreate(savedInstanceState: Bundle?) {
        data = parseData(intent)
        super.onCreate(savedInstanceState)
    }

    @Composable
    final override fun Content() {
        data?.let { data ->
            Content(data)
        }
    }

    @Composable
    abstract fun Content(data: DATA)
}

abstract class BaseComposeActivity : BaseActivity<Nothing>() {
    override val isNeedImmersionBar: Boolean = false
    override val isNeedFixBg: Boolean = false
    override val isNeedSetTheme: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            TiebaLiteTheme {
                val systemUIBarsTweaker = rememberSystemUIBarsTweaker()
                SideEffect {
                    val statusBarDarkIcons = ThemeUtil.isStatusBarFontDark()
                    val navigationBarDarkIcons = ThemeUtil.isNavigationBarFontDark()

                    systemUIBarsTweaker.tweakStatusBarStyle(
                        SystemBarStyle(
                            color = Color.Transparent,
                            darkIcons = statusBarDarkIcons
                        )
                    )
                    systemUIBarsTweaker.tweakNavigationBarStyle(
                        SystemBarStyle(
                            color = Color.Transparent,
                            darkIcons = navigationBarDarkIcons
                        )
                    )
                }

                LaunchedEffect(key1 = "onCreateContent") {
                    onCreateContent(systemUIBarsTweaker)
                }

                LocalAccountProvider {
                    CompositionLocalProvider(
                        LocalWindowSizeClass provides calculateWindowSizeClass(activity = this)
                    ) {
                        // Phase 61: one morph-menu controller + overlay
                        // per activity, at the very root -- outside
                        // every page's backdrop recording layers.
                        TeakMorphMenuProvider {
                            // Phase 362: root Miuix Scaffold as the
                            // popup/dialog host for the whole
                            // activity. GlassDialog/GlassBottomSheet
                            // register with the outermost Scaffold
                            // (renderInRootScaffold default); without
                            // one here, dialogs composed inside page
                            // scaffolds (or scrolling columns) had
                            // no full-screen host. Transparent, no
                            // bars, zero insets: layout unchanged.
                            MiuixScaffold(
                                modifier = Modifier.fillMaxSize(),
                                containerColor = Color.Transparent,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            ) { _ ->
                            Box(modifier = Modifier.fillMaxSize()) {
                                Content()
                                val morphController = LocalTeakMorphMenu.current
                                if (morphController != null) {
                                    // Phase 64: the overlay lives at the
                                    // activity root, outside every page's
                                    // own wrappers, so give it the app's
                                    // Miuix colors explicitly. Phase 90:
                                    // TiebaLiteTheme provides the engine
                                    // MiuixTheme at the root; re-provide
                                    // the ambient scheme here.
                                    MiuixTheme(
                                        colors = MiuixTheme.colorScheme
                                    ) {
                                        TeakMorphMenuOverlay(
                                            controller = morphController,
                                            backdrop = morphController.backdrop,
                                        )
                                    }
                                }
                                AppToastHost()
                            }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 在创建内容前执行
     *
     * @param systemUIBarsTweaker SystemUIBarsTweaker
     */
    open fun onCreateContent(
        systemUIBarsTweaker: SystemUIBarsTweaker
    ) {}

    @Composable
    abstract fun Content()

    fun handleCommonEvent(event: CommonUiEvent) {
        when (event) {
            is CommonUiEvent.Toast -> {
                AppToast.show(this, event.message, event.length == Toast.LENGTH_LONG)
            }

            else -> {}
        }
    }

    companion object {
        val LocalWindowSizeClass =
            staticCompositionLocalOf<WindowSizeClass> {
                WindowSizeClass.calculateFromSize(DpSize(0.dp, 0.dp))
            }
    }
}



sealed interface CommonUiEvent : UiEvent {
    object ScrollToTop : CommonUiEvent

    object NavigateUp : CommonUiEvent

    data class Toast(
        val message: CharSequence,
        val length: Int = android.widget.Toast.LENGTH_SHORT
    ) : CommonUiEvent

    @Composable
    fun BaseViewModel<*, *, *, *>.bindScrollToTopEvent(lazyListState: LazyListState) {
        onEvent<ScrollToTop> {
            lazyListState.scrollToItem(0, 0)
        }
    }
}