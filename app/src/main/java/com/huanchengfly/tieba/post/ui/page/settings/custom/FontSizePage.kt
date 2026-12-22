package com.huanchengfly.tieba.post.ui.page.settings.custom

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

private const val FONT_SCALE_MIN = 0.8f
private const val FONT_SCALE_STEP = 0.05f

private val SIZE_TEXT_MAPPING = mapOf(
    R.string.text_size_small to (0..1),
    R.string.text_size_little_small to (2..3),
    R.string.text_size_default to (4..4),
    R.string.text_size_little_large to (5..6),
    R.string.text_size_large to (7..8),
    R.string.text_size_very_large to (9..10)
)

// Guards the restart-on-exit below against firing twice
// when the restart itself tears this page down again.
private var fontRestartFired = false

/**
 * Phase 201: the font size page as a real in-app page,
 * built from scratch in Miuix style. It used to be a
 * standalone activity (View-era, then a Compose
 * activity), so it opened with the system activity
 * transition instead of the app's page transition and
 * its backdrop chain produced a washed monochrome
 * background. Behaviour is unchanged: the scale is
 * written live, and leaving the page with a changed
 * scale restarts the app so it applies everywhere.
 */
@Destination
@Composable
fun FontSizePage(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val initialProgress = remember {
        ((context.appPreferences.fontScale * 1000L - FONT_SCALE_MIN * 1000L).toInt()) /
            ((FONT_SCALE_STEP * 1000L).toInt())
    }
    var progress by remember { mutableIntStateOf(initialProgress.coerceIn(0, 10)) }
    val progressState = rememberUpdatedState(progress)
    val initialState = rememberUpdatedState(initialProgress.coerceIn(0, 10))
    LaunchedEffect(Unit) {
        fontRestartFired = false
    }
    DisposableEffect(Unit) {
        onDispose {
            if (!fontRestartFired && progressState.value != initialState.value) {
                fontRestartFired = true
                context.toastShort(R.string.toast_after_change_will_restart)
                App.INSTANCE.removeAllActivity()
                context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                    context.startActivity(it)
                }
            }
        }
    }
    val fontScale = FONT_SCALE_MIN + progress * FONT_SCALE_STEP
    val sizeLabelRes = SIZE_TEXT_MAPPING.entries.firstOrNull { progress in it.value }?.key
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val scrollState = rememberScrollState()
    val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
    Box(modifier = Modifier.fillMaxSize()) {
        MyScaffold(
            backgroundColor = Color.Transparent,
        ) { paddingValues ->
            // Phase 366: record the scroll column, not the
            // scaffold body (popup host outside, audit 8).
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .glassRecord(dualBackdrops)
                    .padding(paddingValues)
                    .nestedScroll(
                        topBarScrollBehavior.nestedScrollConnection,
                    )
                    .verticalScroll(scrollState)
                    .padding(horizontal = 12.dp)
            ) {
                Spacer(modifier = Modifier.height(glassTopClearance() + CollapseChromeDefaults.LargeTitleBlockHeight + 8.dp))
                MiuixCard(
                    // Phase 628: same card press as every other card.
                    pressFeedbackType = rememberCardPressFeedbackType(),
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
                    // Phase 628: same card press as every other card.
                    pressFeedbackType = rememberCardPressFeedbackType(),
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
                                    context.appPreferences.fontScale =
                                        FONT_SCALE_MIN + newProgress * FONT_SCALE_STEP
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
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_custom_font_size),
            scrollBehavior = topBarScrollBehavior,
            onBack = { navigator.navigateUp() },
            isContentScrolled = scrollState.value > 0,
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
