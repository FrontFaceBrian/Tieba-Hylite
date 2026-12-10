package com.huanchengfly.tieba.post.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCollapseScrollState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.stoyanvuchev.systemuibarstweaker.SystemBarStyle
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * Phase 200: the font size page rebuilt in the Miuix
 * glass style. It used to be a View-era page (XML
 * SeekBar, chat-bubble RecyclerView, Material collapsing
 * toolbar) that clashed with the rest of the app; the
 * behaviour is unchanged -- the scale is written live
 * and leaving the page with a changed scale restarts
 * the app so the new scale applies everywhere.
 */
class AppFontSizeActivity : BaseActivity<Nothing>() {
    companion object {
        const val FONT_SCALE_MIN = 0.8f
        const val FONT_SCALE_MAX = 1.3f
        const val FONT_SCALE_STEP = 0.05f

        val SIZE_TEXT_MAPPING = mapOf(
            R.string.text_size_small to (0..1),
            R.string.text_size_little_small to (2..3),
            R.string.text_size_default to (4..4),
            R.string.text_size_little_large to (5..6),
            R.string.text_size_large to (7..8),
            R.string.text_size_very_large to (9..10)
        )
    }

    private var oldFontSize: Float = 0f
    private var finished: Boolean = false

    override val isNeedImmersionBar: Boolean
        get() = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        oldFontSize = appPreferences.fontScale
        val initialProgress =
            ((appPreferences.fontScale * 1000L - FONT_SCALE_MIN * 1000L).toInt()) /
                ((FONT_SCALE_STEP * 1000L).toInt())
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
                FontSizePageContent(
                    initialProgress = initialProgress,
                    onProgressChange = { progress ->
                        appPreferences.fontScale =
                            FONT_SCALE_MIN + progress * FONT_SCALE_STEP
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    override fun finish() {
        if (!finished && oldFontSize != appPreferences.fontScale) {
            finished = true
            toastShort(R.string.toast_after_change_will_restart)
            App.INSTANCE.removeAllActivity()
            packageManager.getLaunchIntentForPackage(packageName)?.let {
                startActivity(it)
            }
        }
        super.finish()
    }
}

@Composable
private fun FontSizePageContent(
    initialProgress: Int,
    onProgressChange: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val scrollState = rememberScrollState()
    val collapseState = rememberCollapseScrollState(scrollState)
    var progress by remember { mutableIntStateOf(initialProgress.coerceIn(0, 10)) }
    val fontScale = AppFontSizeActivity.FONT_SCALE_MIN +
        progress * AppFontSizeActivity.FONT_SCALE_STEP
    val sizeLabelRes = AppFontSizeActivity.SIZE_TEXT_MAPPING
        .entries.firstOrNull { progress in it.value }?.key
    Box(modifier = Modifier.fillMaxSize()) {
        MyScaffold(
            modifier = Modifier.glassRecord(dualBackdrops),
            backgroundColor = Color.Transparent,
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 12.dp)
            ) {
                Spacer(modifier = Modifier.height(glassTopClearance() + 8.dp))
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = hyperCardColors(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        FontSizeBubble(
                            text = stringResource(id = R.string.bubble_want_change_font_size),
                            fontScale = fontScale,
                            isSelf = true,
                            modifier = Modifier.align(Alignment.End)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FontSizeBubble(
                            text = stringResource(id = R.string.bubble_change_font_size),
                            fontScale = fontScale,
                            isSelf = false,
                            modifier = Modifier.align(Alignment.Start)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = hyperCardColors(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (sizeLabelRes != null) {
                            MiuixText(
                                text = stringResource(id = sizeLabelRes),
                                fontSize = with(LocalDensity.current) {
                                    (16 * fontScale).dp.toSp()
                                },
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = progress.toFloat(),
                            onValueChange = { value ->
                                val newProgress = value.roundToInt().coerceIn(0, 10)
                                if (newProgress != progress) {
                                    progress = newProgress
                                    onProgressChange(newProgress)
                                }
                            },
                            valueRange = 0f..10f,
                            steps = 9,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        CollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_custom_font_size),
            scrollState = collapseState,
            onBack = onBack,
        )
    }
}

@Composable
private fun FontSizeBubble(
    text: String,
    fontScale: Float,
    isSelf: Boolean,
    modifier: Modifier = Modifier,
) {
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isSelf) 16.dp else 4.dp,
        bottomEnd = if (isSelf) 4.dp else 16.dp
    )
    Box(
        modifier = modifier
            .widthIn(max = 280.dp)
            .clip(bubbleShape)
            .background(
                if (isSelf) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.surfaceContainer
                }
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        MiuixText(
            text = text,
            fontSize = with(LocalDensity.current) { (15 * fontScale).dp.toSp() },
            color = if (isSelf) {
                MiuixTheme.colorScheme.onPrimary
            } else {
                MiuixTheme.colorScheme.onSurface
            }
        )
    }
}
