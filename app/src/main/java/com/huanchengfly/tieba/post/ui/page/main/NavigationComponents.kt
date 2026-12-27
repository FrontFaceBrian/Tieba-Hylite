package com.huanchengfly.tieba.post.ui.page.main

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationRail as MiuixNavigationRail
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.utils.MainNavigationContentPosition
import com.huanchengfly.tieba.post.ui.widgets.compose.AccountNavIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import kotlinx.collections.immutable.ImmutableList
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalDensity
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.advancedGlassTint
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.isTranslucentTheme
import com.huanchengfly.tieba.post.ui.common.G2Capsule

enum class LayoutType {
    HEADER, CONTENT
}

@Composable
fun PermanentNavigationDrawer(
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(modifier.fillMaxSize()) {
        drawerContent()
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

private val ActiveIndicatorHeight = 56.dp
private val ActiveIndicatorWidth = 240.dp

@Composable
fun NavigationDrawerItem(
    label: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    badge: (@Composable () -> Unit)? = null,
    // Was MaterialTheme.shapes.medium (Shapes.kt: 12dp).
    shape: Shape = RoundedCornerShape(12.dp),
    backgroundColor: Color = Color.Transparent,
    selectedBackgroundColor: Color = MiuixTheme.colorScheme.primary.copy(alpha = 0.25f),
    itemColor: Color = MiuixTheme.colorScheme.onSurface,
    selectedItemColor: Color = MiuixTheme.colorScheme.primary,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(ActiveIndicatorHeight)
            .fillMaxWidth()
            // Miuix Surface has no selected state; keep the
            // selected semantics the Material Surface provided.
            .semantics(mergeDescendants = true) {
                this.selected = selected
                role = Role.Tab
            },
        shape = shape,
        color = if (selected) selectedBackgroundColor else backgroundColor,
        contentColor = LocalContentColor.current,
        interactionSource = interactionSource,
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                val iconColor = if (selected) selectedItemColor else itemColor
                CompositionLocalProvider(LocalContentColor provides iconColor, content = icon)
                Spacer(Modifier.width(12.dp))
            }
            Box(Modifier.weight(1f)) {
                val labelColor = if (selected) selectedItemColor else itemColor
                CompositionLocalProvider(LocalContentColor provides labelColor, content = label)
            }
            if (badge != null) {
                Spacer(Modifier.width(12.dp))
                val badgeColor = if (selected) selectedItemColor else itemColor
                CompositionLocalProvider(LocalContentColor provides badgeColor, content = badge)
            }
        }
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun NavigationDrawerContent(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    navigationContentPosition: MainNavigationContentPosition
) {
    PositionLayout(
        modifier = Modifier
            .width(ActiveIndicatorWidth)
            .background(ExtendedTheme.colors.bottomBar)
            .padding(16.dp),
        content = {
            Column(
                modifier = Modifier
                    .layoutId(LayoutType.HEADER)
                    .windowInsetsPadding(
                        WindowInsets.systemBars.only(WindowInsetsSides.Top)
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp) // NavigationRailVerticalPadding
            ) {
                val account = LocalAccount.current
                if (account != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        AccountNavIcon(spacer = false, size = Sizes.Large)
                        Text(
                            text = account.nameShow ?: account.name,
                            style = MiuixTheme.textStyles.headline2,
                            fontWeight = FontWeight.Bold,
                            color = ExtendedTheme.colors.text
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(
                            data = R.drawable.ic_launcher_new_round,
                            size = Sizes.Small,
                            contentDescription = stringResource(id = R.string.app_name)
                        )
                        Text(
                            text = stringResource(id = R.string.app_name).uppercase(),
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.Medium,
                            color = ExtendedTheme.colors.primary
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .layoutId(LayoutType.CONTENT)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                navigationItems.fastForEachIndexed { index, navigationItem ->
                    NavigationDrawerItem(
                        selected = index == currentPosition,
                        onClick = {
                            if (index == currentPosition) {
                                onReselected(index)
                            } else {
                                onChangePosition(index)
                            }
                        },
                        label = { Text(text = navigationItem.title(index == currentPosition), style = MiuixTheme.textStyles.body2) },
                        icon = {
                            Box {
                                Icon(
                                    imageVector = navigationItem.icon(),
                                    contentDescription = navigationItem.title(index == currentPosition),
                                    modifier = Modifier.size(24.dp),
                                )
                                if (navigationItem.badge) {
                                    if (navigationItem.badgeText.isNullOrEmpty()) {
                                        // Phase 204: dot in the theme primary,
                                        // which follows dynamic color.
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .align(Alignment.TopEnd)
                                                .background(
                                                    color = MiuixTheme.colorScheme.primary,
                                                    shape = CircleShape
                                                ),
                                    )
                                    } else {
                                        // Fixed height, min-width circle
                                        // (bottom-bar badge style): the pill
                                        // grows sideways so 99+ fits instead
                                        // of clipping in a fixed 14dp circle.
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .height(16.dp)
                                                .widthIn(min = 16.dp)
                                                .clip(CircleShape)
                                                .background(MiuixTheme.colorScheme.primary)
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = navigationItem.badgeText ?: "",
                                                color = MiuixTheme.colorScheme.onPrimary,
                                                fontSize = 9.sp,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
        },
        navigationContentPosition = navigationContentPosition
    )
}

@Composable
private fun PositionLayout(
    navigationContentPosition: MainNavigationContentPosition,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = content,
        measurePolicy = { measurables, constraints ->
            lateinit var headerMeasurable: Measurable
            lateinit var contentMeasurable: Measurable
            measurables.forEach {
                when (it.layoutId) {
                    LayoutType.HEADER -> headerMeasurable = it
                    LayoutType.CONTENT -> contentMeasurable = it
                    else -> error("Unknown layoutId encountered!")
                }
            }

            val headerPlaceable = headerMeasurable.measure(constraints)
            val contentPlaceable = contentMeasurable.measure(
                constraints.offset(vertical = -headerPlaceable.height)
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                // Place the header, this goes at the top
                headerPlaceable.placeRelative(0, 0)

                // Determine how much space is not taken up by the content
                val nonContentVerticalSpace = constraints.maxHeight - contentPlaceable.height

                val contentPlaceableY = when (navigationContentPosition) {
                    // Figure out the place we want to place the content, with respect to the
                    // parent (ignoring the header for now)
                    MainNavigationContentPosition.TOP -> 0
                    MainNavigationContentPosition.CENTER -> nonContentVerticalSpace / 2
                }
                    // And finally, make sure we don't overlap with the header.
                    .coerceAtLeast(headerPlaceable.height)

                contentPlaceable.placeRelative(0, contentPlaceableY)
            }
        }
    )
}

/**
 * Icon-only rail item with the old Material NavigationRailItem
 * metrics (12dp vertical padding, Tab role, content color animated
 * between the rail color and that color at 0.6 alpha). The Miuix
 * NavigationRailItem cannot stand in here: it requires a String
 * label and an ImageVector, fixes the icon at 28dp with a selected
 * pill and its own tint, so it cannot host this 16dp icon with its
 * badge overlay or keep the existing colors.
 */
@Composable
private fun NavigationRailIconItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val baseColor = ExtendedTheme.colors.unselected
    val iconColor by animateColorAsState(
        targetValue = if (selected) baseColor else baseColor.copy(alpha = 0.6f),
        label = "NavigationRailIconColor",
    )
    Box(
        modifier = Modifier
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
            )
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides iconColor, content = icon)
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun NavigationRail(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    navigationContentPosition: MainNavigationContentPosition
) {
    MiuixNavigationRail(
        color = ExtendedTheme.colors.bottomBar,
        showDivider = false,
        // The modifier already applies the status-bar padding the
        // Material rail relied on; do not add Miuix's own insets.
        defaultWindowInsetsPadding = false,
        // Material rail minimum width; Miuix defaults to 80dp.
        minWidth = 72.dp,
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(
                WindowInsets.systemBars.only(WindowInsetsSides.Top)
            ),
        header = {
            AccountNavIcon(spacer = false)
        }
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = if (navigationContentPosition == MainNavigationContentPosition.TOP) Arrangement.Top else Arrangement.Center
        ) {
            navigationItems.forEachIndexed { index, navigationItem ->
                NavigationRailIconItem(
                    selected = index == currentPosition,
                    onClick = {
                        if (index == currentPosition) {
                            onReselected(index)
                        } else {
                            onChangePosition(index)
                        }
                    },
                    icon = {
                        Box {
                            Icon(
                                imageVector = navigationItem.icon(),
                                contentDescription = navigationItem.title(index == currentPosition),
                                modifier = Modifier.size(16.dp),
                            )
                            if (navigationItem.badge) {
                                if (navigationItem.badgeText.isNullOrEmpty()) {
                                    // Phase 204: dot in the theme primary,
                                    // which follows dynamic color.
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .align(Alignment.TopEnd)
                                            .background(
                                                color = MiuixTheme.colorScheme.primary,
                                                shape = CircleShape
                                            ),
                                )
                                } else {
                                    // Fixed height, min-width circle
                                    // (bottom-bar badge style): the pill
                                    // grows sideways so 99+ fits instead
                                    // of clipping in a fixed 14dp circle.
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .height(16.dp)
                                            .widthIn(min = 16.dp)
                                            .clip(CircleShape)
                                            .background(MiuixTheme.colorScheme.primary)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = navigationItem.badgeText ?: "",
                                            color = MiuixTheme.colorScheme.onPrimary,
                                            fontSize = 9.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun BottomNavigationDivider(
    themeColors: ExtendedColors = ExtendedTheme.colors
) {
    if (!themeColors.isNightMode) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(themeColors.divider)
        )
    }
}

/**
 * Bottom clearance for scrollable content under the floating capsule bars
 * (HyperOS 4 shell, phase 3): the bars are overlays, so lists extend to the
 * real screen bottom and use this as bottom content padding to let their
 * last item scroll clear of the capsule.
 */
val FloatingBarClearance: Dp = 104.dp

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun BottomNavigation(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    themeColors: ExtendedColors = ExtendedTheme.colors,
    backdrop: MiuixLayerBackdrop? = null
) {
    // Phase 54: rebuilt after QxTeak/bdFun's TeakFloatingTabBar (TeakUI,
    // GPL-3.0; the motion system lives in FloatingTabMotion.kt). Two
    // layers: an outer glass base (Capsule shape, backdrop blur + the
    // custom AGSL liquid lens in GlassMaterial.kt, shadow drawn outside
    // the glass clip) and an inner translucent slider driven by ONE
    // continuous Animatable position, moved only in the layout phase.
    // Phase 55/56 tried Miuix's own backdrop plumbing (bdFun port);
    // on the user's GPU its internal blur grading rendered a fixed
    // dusty gray that ignored every tint/saturation parameter, while
    // the Kyant pipeline beside it (search button) stayed vivid.
    // Phase 57 (user choice): back to Kyant Backdrop for the base,
    // keeping the advanced-material tint. Phase 58 (user call): the
    // refraction shader is gone -- its band edge read as a visible
    // seam across the bar; plain frosted glass only.
    // Classic fallback (backdrop == null or liquid glass switched
    // off): flat surface color + underline indicator, same motion and
    // gestures, no glass at all.
    val classic = backdrop == null
    val isDark = themeColors.text.luminance() > 0.5f
    val glassTint = advancedGlassTint(GlassDefaults.AdvancedTintAlpha)
    val selectedColor = MiuixTheme.colorScheme.primary
    val unselectedColor = if (isTranslucentTheme()) glassContentColor().copy(alpha = GlassDefaults.GlassTintAlphaStrong) else MiuixTheme.colorScheme.onSurfaceVariantSummary
    val density = LocalDensity.current
    val lensHeightPx = with(density) { 16.dp.toPx() }
    val lensAmountPx = with(density) { 26.dp.toPx() }
    val lensCornerPx = with(density) { 32.dp.toPx() }
    val lensChromaPx = with(density) { 1.dp.toPx() }
    val lensHighlightWidthPx = with(density) { 1.5.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    val barShape = G2Capsule

    val motion = remember { FloatingTabMotionState(currentPosition) }
    val motionScope = rememberCoroutineScope()
    val panelReturnOffset = remember { Animatable(0f) }
    var directPanelDragOffset by remember { mutableStateOf<Float?>(null) }

    val latestDispatch by rememberUpdatedState { index: Int ->
        if (index == currentPosition) {
            onReselected(index)
        } else {
            onChangePosition(index)
            navigationItems[index].onClick?.invoke()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    val curPositionState = rememberUpdatedState(currentPosition)

    LaunchedEffect(currentPosition) {
        motion.syncExternalSelection(currentPosition)
    }

    val indicatorPressScale by animateFloatAsState(
        targetValue = if (motion.isPressed) FloatingTabMotionDefaults.PressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "teakBarIndicatorPressScale",
    )

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val panelWidthPx = constraints.maxWidth.toFloat()
            val barWidth = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset {
                        val dragFraction = floatingTabPanelDragFraction(
                            directPanelDragOffset ?: panelReturnOffset.value, panelWidthPx,
                        )
                        val offsetPx = FloatingTabMotionDefaults.MaximumPanelOffsetDp.dp.toPx() *
                            sign(dragFraction) * EaseOut.transform(abs(dragFraction))
                        IntOffset(offsetPx.roundToInt(), 0)
                    }
                    .shadow(elevation = 8.dp, shape = barShape)
                    .then(
                        if (!classic && backdrop != null) {
                            // Phase 116: the recipe (was the
                            // Kyant frosted base). classic is
                            // backdrop == null, so the explicit
                            // check only adds the smart cast (and
                            // a flat-surface fallback).
                            Modifier.miuixRecipeGlass(
                                backdrop = backdrop,
                                shape = barShape,
                            )
                        } else {
                            Modifier.background(MiuixTheme.colorScheme.surfaceContainer, barShape)
                        }
                    )
                    .clip(barShape)
            ) {
                val itemWidth = barWidth / navigationItems.size
                val itemWidthPx = with(density) { itemWidth.toPx() }
                val stretch by animateFloatAsState(
                    targetValue = floatingTabStretch(motion.velocityPxPerSecond, itemWidthPx),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessHigh,
                    ),
                    label = "teakBarIndicatorStretch",
                )
                if (!classic) {
                    // Inner slider: translucent capsule (black 7.5% on
                    // light themes, white 13% on dark), positioned by
                    // the continuous motion value in the layout phase.
                    val indicatorColor = if (isDark) {
                        Color.White.copy(alpha = 0.13f)
                    } else {
                        Color.Black.copy(alpha = 0.075f)
                    }
                    Box(
                        modifier = Modifier
                            .offset {
                                val x = itemWidth * motion.visualPosition - 3.dp
                                IntOffset(x.roundToPx(), 0)
                            }
                            .width(itemWidth + 6.dp)
                            .fillMaxHeight()
                            .padding(horizontal = 3.dp, vertical = 5.dp)
                            .graphicsLayer {
                                scaleX = indicatorPressScale * (1f + stretch)
                                scaleY = indicatorPressScale
                                transformOrigin = TransformOrigin(
                                    floatingTabTransformOriginX(motion.velocityPxPerSecond, stretch),
                                    0.5f,
                                )
                            }
                            .clip(G2Capsule)
                            .background(indicatorColor)
                    )
                } else {
                    // Classic fallback indicator: a simple underline.
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset {
                                val x = itemWidth * motion.visualPosition +
                                    (itemWidth - 20.dp) / 2
                                IntOffset(x.roundToPx(), (-6).dp.roundToPx())
                            }
                            .width(20.dp)
                            .height(3.dp)
                            .clip(G2Capsule)
                            .background(selectedColor)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(navigationItems, itemWidthPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val indicatorStartPx = motion.visualPosition * itemWidthPx
                                if (down.position.x !in indicatorStartPx..(indicatorStartPx + itemWidthPx)) {
                                    return@awaitEachGesture
                                }
                                motion.press()
                                val downX = down.position.x
                                val startPosition = motion.visualPosition
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)
                                var dragging = false
                                var cancelled = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null) {
                                        cancelled = true
                                        break
                                    }
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val totalDragPx = change.position.x - downX
                                    if (!dragging && abs(totalDragPx) > viewConfiguration.touchSlop) {
                                        dragging = true
                                        motion.startDrag()
                                    }
                                    if (dragging) {
                                        change.consume()
                                        directPanelDragOffset = totalDragPx
                                        motion.dragTo(
                                            positionInTabs = startPosition + totalDragPx / itemWidthPx,
                                            tabCount = navigationItems.size,
                                            velocityPxPerSecond = velocityTracker.calculateVelocity().x,
                                        )
                                    }
                                    if (!change.pressed) break
                                }
                                if (dragging && !cancelled) {
                                    val targetIndex = resolveFloatingTabTarget(
                                        position = motion.visualPosition,
                                        tabCount = navigationItems.size,
                                        enabledIndices = navigationItems.indices.toList(),
                                    )
                                    motion.finishGesture(targetIndex)
                                    motionScope.launch { motion.settleTo(targetIndex) }
                                    latestDispatch(targetIndex)
                                } else {
                                    motion.cancelGesture()
                                    if (cancelled) {
                                        motionScope.launch { motion.settleTo(curPositionState.value) }
                                    }
                                }
                                val releasedPanelOffset = directPanelDragOffset ?: 0f
                                motionScope.launch {
                                    panelReturnOffset.snapTo(releasedPanelOffset)
                                    directPanelDragOffset = null
                                    panelReturnOffset.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                            visibilityThreshold = 0.5f,
                                        ),
                                    )
                                }
                            }
                        }
                        .selectableGroup(),
                ) {
                    navigationItems.fastForEachIndexed { index, navigationItem ->
                        val selected = index == currentPosition
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (isPressed) 0.82f else 1f,
                            animationSpec = spring(dampingRatio = 0.5f, stiffness = 600f),
                            label = "bottomBarItemPressScale",
                        )
                        val contentColor = if (selected) selectedColor else unselectedColor
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(
                                    selected = selected,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { latestDispatch(index) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box {
                                    Icon(
                                        imageVector = navigationItem.icon(),
                                        contentDescription = navigationItem.title(selected),
                                        tint = contentColor,
                                        modifier = Modifier.size(25.dp),
                                    )
                                    if (navigationItem.badge) {
                                        if (navigationItem.badgeText.isNullOrEmpty()) {
                                            // Phase 204: a small dot in
                                            // the theme primary, which
                                            // follows dynamic color.
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 6.dp, y = (-2).dp)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(MiuixTheme.colorScheme.primary),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 8.dp, y = (-2).dp)
                                                    // Phase 235: true
                                                    // circle, bdFun style.
                                                    .height(16.dp)
                                                    .widthIn(min = 16.dp)
                                                    .clip(CircleShape)
                                                    .background(MiuixTheme.colorScheme.primary)
                                                    .padding(horizontal = 4.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = navigationItem.badgeText ?: "",
                                                    color = MiuixTheme.colorScheme.onPrimary,
                                                    fontSize = 9.sp,
                                                    textAlign = TextAlign.Center,
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = navigationItem.title(selected),
                                    color = contentColor,
                                    style = MiuixTheme.textStyles.footnote2,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Immutable
data class NavigationItem @OptIn(ExperimentalAnimationGraphicsApi::class) constructor(
    val id: String,
    // Phase 11: plain ImageVector now (Miuix icon set); the old animated
    // drawables were only ever rendered as their static end frame here.
    val icon: @Composable () -> ImageVector,
    val title: @Composable (selected: Boolean) -> String,
    val badge: Boolean = false,
    val badgeText: String? = null,
    val onClick: (() -> Unit)? = null,
    val content: @Composable () -> Unit = {},
)

@Composable
fun FloatingSearchButton(
    onClick: () -> Unit,
    backdrop: MiuixLayerBackdrop? = null,
    modifier: Modifier = Modifier,
) {
    // HyperOS 4 shell (phase 10): a standalone frosted-glass search
    // circle floating beside the bottom bar, modelled on the reference
    // layout the user sent (bar + separate round search button). Same
    // glass recipe and press physics as the bar itself.
    val surfaceColor = MiuixTheme.colorScheme.surfaceContainer
    val glassTint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val lensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "floatingSearchButtonScale",
    )
    Box(
        modifier = modifier
            .size(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation = 8.dp, shape = G2Capsule)
            .then(
                if (backdrop != null) {
                    // Phase 116: the recipe (was Kyant).
                    Modifier.miuixRecipeGlass(
                        backdrop = backdrop,
                        shape = G2Capsule,
                    )
                } else {
                    Modifier.background(glassTintColor(GlassDefaults.GlassTintAlphaNearOpaque), G2Capsule)
                }
            )
            .clip(G2Capsule)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = AppIcons.SearchIcon,
            contentDescription = stringResource(id = R.string.title_search),
            tint = glassContentColor(),
            modifier = Modifier.size(28.dp),
        )
    }
}