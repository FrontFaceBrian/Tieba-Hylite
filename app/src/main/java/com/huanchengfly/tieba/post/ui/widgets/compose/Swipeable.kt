@file:OptIn(ExperimentalFoundationApi::class)

package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.debugInspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeableDefaults.AnimationSpec
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeableDefaults.VelocityThreshold
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeableDefaults.resistanceConfig
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.take
import kotlin.math.sign

/**
 * Material 2清零: this used to be a vendored copy of Material's
 * `swipeable` (still depending on Material's ThresholdConfig /
 * ResistanceConfig / ExperimentalMaterialApi). It is now backed by
 * foundation's [AnchoredDraggableState] / `Modifier.anchoredDraggable`,
 * keeping the previous public API and semantics:
 * - [confirmStateChange] may veto a settle target (the state animates
 *   back to the settled anchor instead), which PullToRefresh relies on;
 * - positional [ThresholdConfig]s and the velocity threshold decide
 *   the settle target exactly as before.
 *
 * Differences from the Material implementation: dragging is clamped
 * at the outermost anchors -- there is no resistance/overflow stretch
 * past the bounds ([overflow] is always 0 and [ResistanceConfig] is
 * retained only for source compatibility), and `reverseDirection` is
 * accepted but ignored (anchoredDraggable handles RTL itself).
 */
@Stable
open class SwipeableState<T : Any>(
    initialValue: T,
    internal val animationSpec: AnimationSpec<Float> = AnimationSpec,
    internal val confirmStateChange: (newValue: T) -> Boolean = { true }
) {
    internal val anchored = AnchoredDraggableState(initialValue)

    /**
     * The last settled value. If a swipe or animation is in progress,
     * this is the anchor the swipe started from.
     */
    val currentValue: T get() = anchored.settledValue

    /** Whether the state is currently animating. */
    val isAnimationRunning: Boolean get() = anchored.isAnimationRunning

    /** The current position (in pixels), clamped to the anchors. */
    val offset: State<Float> = object : State<Float> {
        override val value: Float
            get() = anchored.offset.let { raw ->
                // AnchoredDraggableState.offset is NaN until anchors
                // are set; report the settled anchor (or 0) instead,
                // like the old implementation's initial offset.
                if (raw.isNaN()) anchors.entries.firstOrNull { it.value == currentValue }?.key ?: 0f else raw
            }
    }

    /**
     * Kept for source compatibility. AnchoredDraggable clamps at the
     * bounds instead of resisting, so this is always 0.
     */
    val overflow: State<Float> = object : State<Float> {
        override val value: Float get() = 0f
    }

    internal var anchors by mutableStateOf<Map<Float, T>>(emptyMap())
        private set

    internal var minBound = Float.NEGATIVE_INFINITY
        private set
    internal var maxBound = Float.POSITIVE_INFINITY
        private set

    internal var thresholds: (Float, Float) -> Float = { _, _ -> 0f }
    internal var velocityThresholdPx: Float = 0f
    internal var resistance: ResistanceConfig? = null

    internal fun updateAnchors(
        newAnchors: Map<Float, T>,
        newThresholds: (Float, Float) -> Float,
        newVelocityThresholdPx: Float,
        newResistance: ResistanceConfig?,
    ) {
        thresholds = newThresholds
        velocityThresholdPx = newVelocityThresholdPx
        resistance = newResistance
        if (newAnchors != anchors) {
            anchors = newAnchors
            minBound = newAnchors.keys.minOrNull() ?: Float.NEGATIVE_INFINITY
            maxBound = newAnchors.keys.maxOrNull() ?: Float.POSITIVE_INFINITY
            anchored.updateAnchors(
                DraggableAnchors {
                    newAnchors.forEach { (anchorOffset, value) -> value at anchorOffset }
                }
            )
        }
    }

    private suspend fun awaitAnchors(): Map<Float, T> {
        var result = anchors
        if (result.isEmpty()) {
            snapshotFlow { anchors }.filter { it.isNotEmpty() }.take(1).collect {
                result = it
            }
        }
        return result
    }

    /**
     * The value the state would settle to if the swipe finished now,
     * or the animation target while animating.
     */
    val targetValue: T
        get() {
            if (anchors.isEmpty()) return currentValue
            val target = computeTarget(
                offset = offset.value,
                lastValue = anchors.getOffset(currentValue) ?: offset.value,
                anchors = anchors.keys,
                thresholds = thresholds,
                velocity = 0f,
                velocityThreshold = Float.POSITIVE_INFINITY
            )
            return anchors[target] ?: currentValue
        }

    /** Information about the ongoing swipe or animation. */
    val progress: SwipeProgress<T>
        get() {
            val bounds = findBounds(offset.value, anchors.keys)
            val from: T
            val to: T
            val fraction: Float
            when (bounds.size) {
                0 -> {
                    from = currentValue
                    to = currentValue
                    fraction = 1f
                }
                1 -> {
                    from = anchors.getValue(bounds[0])
                    to = anchors.getValue(bounds[0])
                    fraction = 1f
                }
                else -> {
                    val (a, b) =
                        if (direction > 0f) {
                            bounds[0] to bounds[1]
                        } else {
                            bounds[1] to bounds[0]
                        }
                    from = anchors.getValue(a)
                    to = anchors.getValue(b)
                    fraction = (offset.value - a) / (b - a)
                }
            }
            return SwipeProgress(from, to, fraction)
        }

    /**
     * The direction of movement relative to [currentValue]:
     * 1f, -1f, or 0f when settled.
     */
    val direction: Float
        get() = anchors.getOffset(currentValue)?.let { sign(offset.value - it) } ?: 0f

    /** Set the state without any animation and suspend until it's set. */
    suspend fun snapTo(targetValue: T) {
        val currentAnchors = awaitAnchors()
        require(currentAnchors.getOffset(targetValue) != null) {
            "The target value must have an associated anchor."
        }
        anchored.snapTo(targetValue)
    }

    /** Animate to [targetValue]. */
    suspend fun animateTo(targetValue: T, anim: AnimationSpec<Float> = animationSpec) {
        val currentAnchors = awaitAnchors()
        require(currentAnchors.getOffset(targetValue) != null) {
            "The target value must have an associated anchor."
        }
        anchored.animateTo(targetValue, anim)
    }

    /**
     * The anchor offset a fling with [velocity] should settle at,
     * applying [confirmStateChange]: a vetoed target settles back at
     * the current anchor. Null when there are no anchors yet.
     */
    private fun settleTargetOffset(velocity: Float): Float? {
        if (anchors.isEmpty()) return null
        val lastAnchor = anchors.getOffset(currentValue) ?: return null
        val targetOffset = computeTarget(
            offset = offset.value,
            lastValue = lastAnchor,
            anchors = anchors.keys,
            thresholds = thresholds,
            velocity = velocity,
            velocityThreshold = velocityThresholdPx
        )
        val targetState = anchors[targetOffset]
        return if (targetState != null && confirmStateChange(targetState)) {
            targetOffset
        } else {
            lastAnchor
        }
    }

    /**
     * Perform fling with settling to one of the anchors, determined by
     * [velocity] and the positional thresholds. For nested-scroll
     * wrappers; regular drags settle through the modifier's
     * FlingBehavior.
     */
    suspend fun performFling(velocity: Float) {
        val targetOffset = settleTargetOffset(velocity) ?: return
        val targetState = anchors[targetOffset] ?: return
        anchored.animateTo(targetState, animationSpec)
    }

    /**
     * Settle after a drag ends, driving the offset through the
     * anchoredDraggable ScrollScope so the drag lock is respected.
     */
    internal suspend fun settleByScrolling(
        velocity: Float,
        scrollBy: (Float) -> Float,
    ) {
        val targetOffset = settleTargetOffset(velocity) ?: return
        var prevValue = offset.value
        Animatable(prevValue).animateTo(targetOffset, animationSpec) {
            scrollBy(value - prevValue)
            prevValue = value
        }
    }

    /**
     * Force consumption of a drag delta from outside the gesture flow
     * (nested scroll). Does not settle; call [performFling] after.
     *
     * @return the amount of [delta] consumed
     */
    fun performDrag(delta: Float): Float {
        if (anchors.isEmpty()) return 0f
        return anchored.dispatchRawDelta(delta)
    }

    companion object {
        /** The default [Saver] implementation for [SwipeableState]. */
        fun <T : Any> Saver(
            animationSpec: AnimationSpec<Float>,
            confirmStateChange: (T) -> Boolean
        ) = Saver<SwipeableState<T>, T>(
            save = { it.currentValue },
            restore = { SwipeableState(it, animationSpec, confirmStateChange) }
        )
    }
}

/** Information about an ongoing swipe or animation. See [SwipeableState.progress]. */
@Immutable
class SwipeProgress<T>(
    val from: T,
    val to: T,
    val fraction: Float
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SwipeProgress<*>) return false
        if (from != other.from) return false
        if (to != other.to) return false
        return fraction == other.fraction
    }

    override fun hashCode(): Int {
        var result = from?.hashCode() ?: 0
        result = 31 * result + (to?.hashCode() ?: 0)
        result = 31 * result + fraction.hashCode()
        return result
    }

    override fun toString(): String {
        return "SwipeProgress(from=$from, to=$to, fraction=$fraction)"
    }
}

/** Create and remember a [SwipeableState]. */
@Composable
fun <T : Any> rememberSwipeableState(
    initialValue: T,
    animationSpec: AnimationSpec<Float> = AnimationSpec,
    confirmStateChange: (newValue: T) -> Boolean = { true }
): SwipeableState<T> {
    return rememberSaveable(
        saver = SwipeableState.Saver(
            animationSpec = animationSpec,
            confirmStateChange = confirmStateChange
        )
    ) {
        SwipeableState(
            initialValue = initialValue,
            animationSpec = animationSpec,
            confirmStateChange = confirmStateChange
        )
    }
}

/**
 * Create and remember a [SwipeableState] kept in sync with [value]:
 * external changes animate the state, swipe changes are reported via
 * [onValueChange] and rolled back if the owner does not accept them.
 */
@Composable
internal fun <T : Any> rememberSwipeableStateFor(
    value: T,
    onValueChange: (T) -> Unit,
    animationSpec: AnimationSpec<Float> = AnimationSpec
): SwipeableState<T> {
    val swipeableState = remember {
        SwipeableState(
            initialValue = value,
            animationSpec = animationSpec,
            confirmStateChange = { true }
        )
    }
    val forceAnimationCheck = remember { mutableStateOf(false) }
    LaunchedEffect(value, forceAnimationCheck.value) {
        if (value != swipeableState.currentValue) {
            swipeableState.animateTo(value)
        }
    }
    DisposableEffect(swipeableState.currentValue) {
        if (value != swipeableState.currentValue) {
            onValueChange(swipeableState.currentValue)
            forceAnimationCheck.value = !forceAnimationCheck.value
        }
        onDispose { }
    }
    return swipeableState
}

/**
 * Enable swipe gestures between a set of predefined states, backed by
 * foundation's anchoredDraggable.
 *
 * @param state The state of the swipeable.
 * @param anchors Pairs of anchors (in pixels) and states.
 * @param thresholds Where the thresholds between states are, as a
 * [ThresholdConfig] per pair. The order of the states corresponds to
 * the swipe direction.
 * @param orientation The orientation in which it can be swiped.
 * @param enabled Whether it should react to the user's input.
 * @param reverseDirection Accepted for source compatibility; ignored,
 * anchoredDraggable handles direction/RTL itself.
 * @param interactionSource Optional interaction source passed to the
 * internal draggable.
 * @param resistance Accepted for source compatibility; ignored,
 * dragging is clamped at the outermost anchors.
 * @param velocityThreshold The end velocity (dp per second) that has
 * to be exceeded to animate to the next state even if the positional
 * threshold was not reached.
 */
fun <T : Any> Modifier.swipeable(
    state: SwipeableState<T>,
    anchors: Map<Float, T>,
    orientation: Orientation,
    enabled: Boolean = true,
    reverseDirection: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    thresholds: (from: T, to: T) -> ThresholdConfig = { _, _ -> FixedThreshold(56.dp) },
    resistance: ResistanceConfig? = resistanceConfig(anchors.keys),
    velocityThreshold: Dp = VelocityThreshold
) = composed(
    inspectorInfo = debugInspectorInfo {
        name = "swipeable"
        properties["state"] = state
        properties["anchors"] = anchors
        properties["orientation"] = orientation
        properties["enabled"] = enabled
        properties["reverseDirection"] = reverseDirection
        properties["interactionSource"] = interactionSource
        properties["thresholds"] = thresholds
        properties["resistance"] = resistance
        properties["velocityThreshold"] = velocityThreshold
    }
) {
    require(anchors.isNotEmpty()) {
        "You must have at least one anchor."
    }
    require(anchors.values.distinct().count() == anchors.size) {
        "You cannot have two anchors mapped to the same state."
    }
    val density = LocalDensity.current
    state.updateAnchors(
        newAnchors = anchors,
        newThresholds = { a, b ->
            val from = anchors.getValue(a)
            val to = anchors.getValue(b)
            with(thresholds(from, to)) { density.computeThreshold(a, b) }
        },
        newVelocityThresholdPx = with(density) { velocityThreshold.toPx() },
        newResistance = resistance,
    )
    val flingBehavior = remember(state) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                state.settleByScrolling(initialVelocity) { scrollBy(it) }
                return 0f
            }
        }
    }
    Modifier.anchoredDraggable(
        state = state.anchored,
        orientation = orientation,
        enabled = enabled,
        interactionSource = interactionSource,
        flingBehavior = flingBehavior,
    )
}

/**
 * Specifies where the threshold between two anchors is: the offset at
 * which a swipe settling from [fromValue] towards [toValue] switches
 * to targeting [toValue]. Same shape as the old Material interface.
 */
interface ThresholdConfig {
    fun Density.computeThreshold(fromValue: Float, toValue: Float): Float
}

/** A fixed threshold at [offset] away from the first anchor. */
@Immutable
data class FixedThreshold(private val offset: Dp) : ThresholdConfig {
    override fun Density.computeThreshold(fromValue: Float, toValue: Float): Float {
        return fromValue + offset.toPx() * sign(toValue - fromValue)
    }
}

/**
 * A threshold at [fraction] of the distance between the two anchors
 * (0.5 = halfway). Replaces Material's FractionalThreshold.
 */
@Immutable
data class FractionalThreshold(private val fraction: Float) : ThresholdConfig {
    override fun Density.computeThreshold(fromValue: Float, toValue: Float): Float {
        return fromValue + fraction * (toValue - fromValue)
    }
}

/**
 * Retained for source compatibility with the old Material API.
 * AnchoredDraggable clamps at the bounds, so resistance is not
 * applied; [computeResistance] is a plain linear approximation.
 */
@Immutable
class ResistanceConfig(
    val basis: Float,
    val factorAtMin: Float,
    val factorAtMax: Float,
) {
    fun computeResistance(overflow: Float): Float {
        val factor = if (overflow > 0f) factorAtMax else factorAtMin
        return if (factor == 0f) 0f else overflow / factor
    }
}

private fun findBounds(
    offset: Float,
    anchors: Set<Float>
): List<Float> {
    val a = anchors.filter { it <= offset + 0.001 }.maxOrNull()
    val b = anchors.filter { it >= offset - 0.001 }.minOrNull()

    return when {
        a == null -> listOfNotNull(b)
        b == null -> listOf(a)
        a == b -> listOf(a)
        else -> listOf(a, b)
    }
}

private fun computeTarget(
    offset: Float,
    lastValue: Float,
    anchors: Set<Float>,
    thresholds: (Float, Float) -> Float,
    velocity: Float,
    velocityThreshold: Float
): Float {
    val bounds = findBounds(offset, anchors)
    return when (bounds.size) {
        0 -> lastValue
        1 -> bounds[0]
        else -> {
            val lower = bounds[0]
            val upper = bounds[1]
            if (lastValue <= offset) {
                // Swiping from lower to upper (positive).
                if (velocity >= velocityThreshold) {
                    return upper
                } else {
                    val threshold = thresholds(lower, upper)
                    if (offset < threshold) lower else upper
                }
            } else {
                // Swiping from upper to lower (negative).
                if (velocity <= -velocityThreshold) {
                    return lower
                } else {
                    val threshold = thresholds(upper, lower)
                    if (offset > threshold) upper else lower
                }
            }
        }
    }
}

private fun <T : Any> Map<Float, T>.getOffset(state: T): Float? {
    return entries.firstOrNull { it.value == state }?.key
}

/** Contains useful defaults for [swipeable] and [SwipeableState]. */
object SwipeableDefaults {
    /** The default animation used by [SwipeableState]. */
    val AnimationSpec = SpringSpec<Float>()

    /** The default velocity threshold used by [swipeable]. */
    val VelocityThreshold = 125.dp

    /** A stiff resistance factor. Retained for source compatibility. */
    const val StiffResistanceFactor = 20f

    /** A standard resistance factor. Retained for source compatibility. */
    const val StandardResistanceFactor = 10f

    /**
     * The default resistance config for [swipeable]. Returns null for
     * a single anchor. Retained for source compatibility; resistance
     * is not applied by the AnchoredDraggable backing.
     */
    fun resistanceConfig(
        anchors: Set<Float>,
        factorAtMin: Float = StandardResistanceFactor,
        factorAtMax: Float = StandardResistanceFactor
    ): ResistanceConfig? {
        if (anchors.size <= 1) {
            return null
        }
        val max = anchors.maxOrNull()
        val min = anchors.minOrNull()
        return if (max == null || min == null) {
            null
        } else {
            ResistanceConfig(max - min, factorAtMin, factorAtMax)
        }
    }
}

// Default nested scroll connection for swipeables which desire as an opt in.
internal val <T : Any> SwipeableState<T>.PreUpPostDownNestedScrollConnection: NestedScrollConnection
    get() = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val delta = available.toFloat()
            return if (delta < 0 && source == NestedScrollSource.Drag) {
                performDrag(delta).toOffset()
            } else {
                Offset.Zero
            }
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            return if (source == NestedScrollSource.Drag) {
                performDrag(available.toFloat()).toOffset()
            } else {
                Offset.Zero
            }
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            val toFling = Offset(available.x, available.y).toFloat()
            return if (toFling < 0 && offset.value > minBound) {
                performFling(velocity = toFling)
                available
            } else {
                Velocity.Zero
            }
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            performFling(velocity = Offset(available.x, available.y).toFloat())
            return available
        }

        private fun Float.toOffset(): Offset = Offset(0f, this)

        private fun Offset.toFloat(): Float = this.y
    }
