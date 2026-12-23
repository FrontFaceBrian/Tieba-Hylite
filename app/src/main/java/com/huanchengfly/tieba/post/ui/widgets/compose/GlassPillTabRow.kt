package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.huanchengfly.tieba.post.ui.common.AppIcons
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.TeakMorphMenuState
import kotlin.math.min
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassDefaults as MiuixGlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.ShaderBrushCache
import top.yukonga.miuix.kmp.material.drawGlassEdge
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication

/**
 * Phase 402/649: fork of Miuix GlassScrollableTabRow (0.9.5-rc06,
 * Apache-2.0) with one change — tabs in [dropdownIndices] show a
 * trailing CallOutMenu icon, since the original only takes text
 * labels. Defaults, material, colours and the shadow-padding
 * layout trick are the original's; surfaceAlpha is fixed at 1
 * (no call site drives it). Phase 649: extracted from
 * ForumPage so the hot page's six forum-ranking tabs can
 * reuse it -- the stock GlassSegmentedTabRow divided the row
 * equally and ellipsised every label; pills here size to
 * their text and the row scrolls.
 *
 * Phase 616: the row follows the selection as a whole -- when
 * a pager swipe (or a tap) lands on a tab whose pill sits
 * off-screen in the row, the row animates its own scroll just
 * far enough to bring the selected pill fully into view (with
 * a small margin), so the user can see which tab they landed
 * on; a pill already fully visible does not move the row, and
 * manual row scrolling is untouched (the follow only runs on
 * selection/geometry changes, and a finger drag cancels the
 * animation). This replaces 610's freeze, which pinned the
 * offset during swipes and left the selected pill off-screen.
 * The pills still take no focus, so the focus group's
 * bring-into-view cannot fight the explicit scroll.
 */
@Composable
fun GlassPillTabRow(
    tabs: List<String>,
    dropdownIndices: Set<Int> = emptySet(),
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    morphStateFor: (Int) -> TeakMorphMenuState? = { null },
    backdrop: MiuixLayerBackdrop?,
    shadowEnabled: Boolean = true,
    // Phase 657: compact sizing for the hot page's six
    // ranking tabs; the forum plate keeps the stock size.
    compact: Boolean = false,
) {
    if (tabs.isEmpty()) return
    val height = if (compact) 36.dp else 44.dp
    val tabGap = if (compact) 6.dp else 8.dp
    val minTabWidth = if (compact) 52.dp else 64.dp
    val tabPaddingHorizontal =
        if (compact) 12.dp
        else GlassTabRowDefaults.TabPaddingHorizontal
    val selectedTextStyle =
        if (compact) MiuixTheme.textStyles.body2
        else MiuixTheme.textStyles.subtitle
    val unselectedTextStyle =
        if (compact) MiuixTheme.textStyles.footnote1
        else MiuixTheme.textStyles.body2
    val index = selectedIndex.coerceIn(0, tabs.lastIndex)
    val shape = GlassTabRowDefaults.shape(height)
    val stroke = GlassTabRowDefaults.stroke()
    val material = GlassTabRowDefaults.material()
    val colors = GlassTabRowDefaults.primaryColors(
        selectedContainerColor = ExtendedTheme.colors.primary,
    )
    val rampState = animateFloatAsState(
        targetValue = if (backdrop != null) 1f else 0f,
        animationSpec = tween(450, easing = LinearEasing),
        label = "forumGlassTabRamp",
    )
    val showGlass = backdrop != null && rampState.value > 0.001f
    val shadow = if (shadowEnabled) GlassShadows.Float else null
    val horizontalShadowPadding = if (shadow == null) {
        0.dp
    } else {
        ((shadow.radius + kotlin.math.abs(shadow.offsetX)) /
            MiuixGlassDefaults.SourceDensity).dp
    }
    val verticalShadowPadding = 20.dp

    // Phase 616: follow the selected pill. Pill widths are
    // measured per position (onSizeChanged below); the
    // selected pill's content offset is the shadow padding
    // plus the widths/gaps before it. Reading the map here
    // subscribes this composition, so the effect re-runs when
    // measurement lands or the tab list grows.
    val tabScrollState = rememberScrollState()
    val tabWidthsPx = remember { mutableStateMapOf<Int, Int>() }
    var tabViewportWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val tabGapPx = with(density) { tabGap.roundToPx() }
    val shadowPaddingPx =
        with(density) { horizontalShadowPadding.roundToPx() }
    val followMarginPx = with(density) { 16.dp.roundToPx() }
    val selectedWidthPx = tabWidthsPx[index]
    var selectedLeftPx: Int? = shadowPaddingPx
    for (position in 0 until index) {
        val width = tabWidthsPx[position]
        if (width == null) {
            selectedLeftPx = null
            break
        }
        selectedLeftPx = (selectedLeftPx ?: 0) + width + tabGapPx
    }
    LaunchedEffect(
        index,
        tabViewportWidthPx,
        selectedLeftPx,
        selectedWidthPx,
    ) {
        val left = selectedLeftPx ?: return@LaunchedEffect
        val width = selectedWidthPx ?: return@LaunchedEffect
        if (tabViewportWidthPx <= 0) return@LaunchedEffect
        if (tabScrollState.maxValue == Int.MAX_VALUE) {
            return@LaunchedEffect
        }
        val right = left + width
        // The shadow-padding layout trick shifts the row by
        // -shadowPaddingPx inside the reported viewport, so
        // the visible content window starts that far into
        // the scroll range.
        val visibleLeft = tabScrollState.value + shadowPaddingPx
        val visibleRight = visibleLeft + tabViewportWidthPx
        val target = when {
            left - followMarginPx < visibleLeft ->
                left - followMarginPx - shadowPaddingPx
            right + followMarginPx > visibleRight ->
                right + followMarginPx - tabViewportWidthPx -
                    shadowPaddingPx
            else -> tabScrollState.value
        }.coerceIn(0, tabScrollState.maxValue)
        if (target != tabScrollState.value) {
            tabScrollState.animateScrollTo(
                target,
                animationSpec = tween(
                    durationMillis = 250,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }

    // Expand the scroll clip around the reported bounds so the
    // shadow padding doesn't inset the tabs (original trick).
    Box(
        modifier = Modifier
            // Phase 616: reported width = the visible
            // viewport the follow math above works in.
            .onSizeChanged { tabViewportWidthPx = it.width }
            .layout { measurable, constraints ->
            val horizontalPx = horizontalShadowPadding.roundToPx()
            val verticalPx = verticalShadowPadding.roundToPx()
            val placeable = measurable.measure(
                constraints.copy(minHeight = 0)
                    .offset(horizontal = horizontalPx * 2, vertical = verticalPx * 2),
            )
            val layoutWidth = (placeable.width - horizontalPx * 2).coerceAtLeast(0)
            val layoutHeight = (placeable.height - verticalPx * 2).coerceAtLeast(0)
            layout(layoutWidth, layoutHeight) {
                placeable.placeRelative(-horizontalPx, -verticalPx)
            }
        },
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(tabScrollState)
                .padding(
                    horizontal = horizontalShadowPadding,
                    vertical = verticalShadowPadding,
                )
                .height(height)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(tabGap),
        ) {
            tabs.forEachIndexed { position, label ->
                key(label) {
                    val selected = position == index
                    val hasDropdown = position in dropdownIndices
                    val interactionSource = remember { MutableInteractionSource() }
                    val edgeBrushCache = remember { ShaderBrushCache() }
                    val target = animateColorAsState(
                        targetValue = if (selected) {
                            colors.selectedContainerColor
                        } else {
                            colors.containerColor
                        },
                        animationSpec = GlassMotion.navContent(),
                        label = "forumGlassTabContainer",
                    )
                    val contentColorState = animateColorAsState(
                        targetValue = if (selected) {
                            colors.selectedContentColor
                        } else {
                            colors.contentColor
                        },
                        animationSpec = GlassMotion.navContent(),
                        label = "forumGlassTabContent",
                    )
                    val contentColorProducer =
                        remember { ColorProducer { contentColorState.value } }
                    val rim = animateFloatAsState(
                        targetValue = if (selected) {
                            0f
                        } else {
                            colors.restingStrokeAlpha
                        },
                        animationSpec = GlassMotion.navContentFloat(),
                        label = "forumGlassTabRim",
                    )

                    fun containerColor(): Color {
                        val settled = target.value
                        return if (selected) {
                            settled
                        } else {
                            lerp(
                                colors.restingContainerColor,
                                settled,
                                if (backdrop != null) rampState.value else 0f,
                            )
                        }
                    }

                    val morphState = morphStateFor(position)
                    // Phase 419: register the pill's label as the
                    // morph anchor copy so it dissolves back in
                    // while the panel collapses into the pill
                    // (414 had no copy: empty endpoint, then the
                    // pill popped back at the end).
                    if (morphState != null) {
                        val copyLabel = label
                        val copyColor = contentColorState.value
                        val pillCopy = remember(copyLabel, copyColor) {
                            @Composable {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment =
                                            Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = copyLabel,
                                            color = copyColor,
                                            style = selectedTextStyle,
                                            maxLines = 1,
                                            overflow =
                                                TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Icon(
                                            imageVector =
                                                AppIcons.CallOutMenuIcon,
                                            contentDescription = null,
                                            tint = copyColor,
                                            modifier = Modifier.size(
                                                width = 10.dp,
                                                height = 18.dp,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                        SideEffect {
                            morphState.registerTriggerContent(pillCopy)
                        }
                    }
                    Box(
                        modifier = Modifier
                            // Phase 610/616: no focus on
                            // the pills -- the focus group's
                            // bring-into-view must not fight
                            // the explicit follow scroll
                            // above. Semantics (selected/
                            // role/onClick) stay.
                            .focusProperties { canFocus = false }
                            // Phase 616: measured width
                            // feeds the follow math.
                            .onSizeChanged {
                                tabWidthsPx[position] = it.width
                            }
                            .fillMaxHeight()
                            .widthIn(min = minTabWidth)
                            .then(
                                if (morphState != null) {
                                    Modifier.glassPopupAnchor(
                                        morphState.anchor,
                                        cornerRadius = height / 2,
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .glassShadow(
                                shape,
                                shadow,
                                if (backdrop != null) rampState.value else 1f,
                            )
                            .clip(shape)
                            .drawBehind {
                                if (!selected) {
                                    drawRect(colors.restingContainerColor)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (backdrop != null) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        alpha = if (showGlass) rampState.value else 0f
                                    }
                                    .glass(
                                        backdrop = backdrop,
                                        shape = shape,
                                        material = material,
                                        stroke = stroke,
                                        enabled = showGlass,
                                        shading = false,
                                    ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(min = minTabWidth)
                                .drawBehind {
                                    val settled = target.value
                                    val currentRamp =
                                        if (backdrop != null) rampState.value else 0f
                                    if (selected) {
                                        drawRect(settled)
                                    } else if (settled.alpha > 0f) {
                                        val fillAlpha =
                                            if (settled != colors.containerColor) {
                                                1f
                                            } else {
                                                currentRamp
                                            }
                                        if (fillAlpha > 0f) {
                                            drawRect(
                                                settled.copy(
                                                    alpha = settled.alpha * fillAlpha,
                                                ),
                                            )
                                        }
                                    }
                                }
                                .drawWithContent {
                                    drawContent()
                                    val currentRamp =
                                        if (backdrop != null) rampState.value else 0f
                                    val restingRim =
                                        (1f - currentRamp) * rim.value
                                    if (restingRim > 0.001f) {
                                        drawGlassEdge(
                                            shape,
                                            stroke,
                                            MiuixGlassDefaults.Style,
                                            containerColor(),
                                            restingRim,
                                            brushCache = edgeBrushCache,
                                        )
                                    }
                                }
                                .selectable(
                                    selected = selected,
                                    onClick = { onSelect(position) },
                                    role = Role.Tab,
                                    interactionSource = interactionSource,
                                    indication = remember { MiuixIndication() },
                                )
                                .padding(
                                    start = tabPaddingHorizontal,
                                    end = if (hasDropdown) {
                                        10.dp
                                    } else {
                                        tabPaddingHorizontal
                                    },
                                    top = GlassTabRowDefaults.TabPaddingVertical,
                                    bottom = GlassTabRowDefaults.TabPaddingVertical,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Reserve the selected (subtitle) width
                            // so pills don't resize on selection,
                            // as the original does.
                            if (!selected) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.alpha(0f),
                                ) {
                                    Text(
                                        text = label,
                                        style = selectedTextStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (hasDropdown) {
                                        Spacer(Modifier.width(2.dp))
                                        Icon(
                                            imageVector = AppIcons.CallOutMenuIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(width = 10.dp, height = 18.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    color = contentColorProducer,
                                    style = if (selected) {
                                        selectedTextStyle
                                    } else {
                                        unselectedTextStyle
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (hasDropdown) {
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        imageVector = AppIcons.CallOutMenuIcon,
                                        contentDescription = null,
                                        tint = contentColorState.value,
                                        modifier = Modifier.size(width = 10.dp, height = 18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
