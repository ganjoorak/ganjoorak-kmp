package net.ganjoorak.app.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import net.ganjoorak.app.ui.theme.MotionTokens

/**
 * Navigation transitions for [androidx.navigation3.ui.NavDisplay].
 *
 * Push, pop and sibling tab changes keep this app's own motion. The predictive
 * back gesture follows Twine's `NavigationTransitions`: the leaving page scales
 * down around the swipe edge (it tracks the finger, instead of sliding a
 * fraction of the width), the page underneath gets a scrim, and committing the
 * gesture fades the leaving page out. Corners, elevation and the vertical drag
 * come from the entry decorator.
 */
object PredictiveBackTransitions {
    const val UNDERLAY_SCALE = 0.88f
    const val UNDERLAY_SHIFT = 0.12f
    const val UNDERLAY_CORNER_DP = 32f

    private const val PREDICTIVE_MS = 350
    private const val COMMIT_FADE_MS = 140
    private const val SCRIM_FADE_MS = 180
    private const val EXIT_SCALE = 0.84f
    private const val COMMIT_EXIT_SCALE = 0.94f
    private const val SCRIM_ALPHA = 0.22f
    private val MaxCornerRadius = 32.dp
    private val MaxElevation = 24.dp
    private val MaxVerticalShift = 36.dp
    private val PredictiveEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

    private val slideSpring = spring<IntOffset>(dampingRatio = 0.9f, stiffness = 500f)

    private enum class Underlay { None, Pop }

    @Volatile private var underlay = Underlay.None

    fun push(): ContentTransform {
        underlay = Underlay.None
        return (
            slideInHorizontally(slideSpring) { it / 3 } +
                fadeIn(MotionTokens.fast())
        ) togetherWith (
            scaleOut(MotionTokens.spatial(), targetScale = 0.92f) +
                fadeOut(MotionTokens.fast())
        )
    }

    /**
     * A sibling tab change between two primary destinations: a short shared-axis slide
     * (an eighth of the width) instead of the full hierarchical [push].
     */
    fun sibling(forward: Boolean): ContentTransform {
        underlay = Underlay.None
        val enter = if (forward) -1 else 1
        val exit = if (forward) 1 else -1
        return (
            fadeIn(MotionTokens.fast()) +
                slideInHorizontally(MotionTokens.spatial()) { enter * it / 8 }
        ) togetherWith (
            fadeOut(MotionTokens.fast()) +
                slideOutHorizontally(MotionTokens.spatial()) { exit * it / 8 }
        )
    }

    fun pop(): ContentTransform {
        underlay = Underlay.Pop
        return ContentTransform(
            targetContentEnter =
                scaleIn(MotionTokens.spatial(), initialScale = UNDERLAY_SCALE) +
                    slideInHorizontally(MotionTokens.spatial()) {
                        -(it * UNDERLAY_SHIFT).toInt()
                    },
            initialContentExit =
                slideOutHorizontally(slideSpring) { it } +
                    scaleOut(MotionTokens.spatial(), targetScale = 0.95f),
            targetContentZIndex = -1f,
            sizeTransform = null,
        )
    }

    /**
     * Predictive back. The leaving page scales toward the edge the finger
     * started on; the revealed page stays put (z below) and the decorator
     * paints its scrim. Seeking this tween is what makes the page follow
     * the finger — a slide that only moves a fraction of the width does not.
     */
    fun predictivePop(@NavigationEvent.SwipeEdge swipeEdge: Int): ContentTransform {
        underlay = Underlay.None
        val pivotX = when (swipeEdge) {
            NavigationEvent.EDGE_RIGHT -> 0.46f
            NavigationEvent.EDGE_LEFT -> 0.54f
            else -> 0.5f
        }
        val exit = scaleOut(
            targetScale = EXIT_SCALE,
            transformOrigin = TransformOrigin(pivotFractionX = pivotX, pivotFractionY = 0.54f),
            animationSpec = tween(PREDICTIVE_MS, easing = PredictiveEasing),
        )
        return ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = exit,
            targetContentZIndex = -1f,
            sizeTransform = null,
        )
    }

    @Stable
    class GestureState {
        var isInProgress by mutableStateOf(false)
            internal set
        var verticalDragOffsetPx by mutableFloatStateOf(0f)
            internal set
    }

    /** Live finger position for the decorator. A no-op where there is no dispatcher. */
    @Composable
    fun rememberGestureState(): GestureState {
        val owner = LocalNavigationEventDispatcherOwner.current
        val maxShift = with(androidx.compose.ui.platform.LocalDensity.current) { MaxVerticalShift.toPx() }
        val gesture = remember { GestureState() }
        LaunchedEffect(owner, maxShift) {
            val flow = owner?.navigationEventDispatcher?.transitionState ?: emptyFlow()
            var startY = Float.NaN
            flow.collectLatest { state ->
                when (state) {
                    is NavigationEventTransitionState.InProgress -> {
                        val y = state.latestEvent.touchY
                        if (startY.isNaN()) startY = y
                        gesture.isInProgress = true
                        gesture.verticalDragOffsetPx = ((y - startY) * 0.18f).coerceIn(-maxShift, maxShift)
                    }
                    is NavigationEventTransitionState.Idle -> {
                        startY = Float.NaN
                        gesture.isInProgress = false
                        gesture.verticalDragOffsetPx = 0f
                    }
                }
            }
        }
        return gesture
    }

    fun <T : Any> entryDecorator(
        backStack: List<*>,
        gesture: GestureState,
    ): NavEntryDecorator<T> = NavEntryDecorator { entry ->
        val onStack = backStack.any { it == entry.contentKey || it.toString() == entry.contentKey.toString() }
        PredictiveEntryFrame(onStack, gesture) { entry.Content() }
    }

    @Composable
    private fun PredictiveEntryFrame(
        onStack: Boolean,
        gesture: GestureState,
        content: @Composable () -> Unit,
    ) {
        val transition = LocalNavAnimatedContentScope.current.transition
        val inProgress = gesture.isInProgress
        var predictive by remember { mutableStateOf(false) }
        if (inProgress) {
            predictive = true
        } else if (transition.currentState == transition.targetState && !transition.isRunning) {
            predictive = false
        }

        val exitProgress by transition.animateFloat(
            transitionSpec = { tween(PREDICTIVE_MS, easing = PredictiveEasing) },
            label = "predictiveBackExit",
        ) { state ->
            if (state == EnterExitState.PostExit) 1f else 0f
        }

        var background by remember { mutableStateOf(inProgress && transition.currentState == EnterExitState.PreEnter) }
        if (predictive && transition.currentState == EnterExitState.PreEnter) background = true

        val scrimAlpha by animateFloatAsState(
            targetValue = if (background && inProgress) SCRIM_ALPHA else 0f,
            animationSpec = tween(SCRIM_FADE_MS),
            label = "predictiveBackScrim",
        )
        if (!inProgress && scrimAlpha <= 0f && !predictive) background = false

        val committed = predictive && !inProgress &&
            transition.targetState == EnterExitState.PostExit && !onStack
        val commitAlpha by animateFloatAsState(
            targetValue = if (committed) 0f else 1f,
            animationSpec = tween(COMMIT_FADE_MS, easing = LinearEasing),
            label = "predictiveBackCommitFade",
        )
        val commitScale by animateFloatAsState(
            targetValue = if (committed) COMMIT_EXIT_SCALE else 1f,
            animationSpec = tween(COMMIT_FADE_MS, easing = PredictiveEasing),
            label = "predictiveBackCommitScale",
        )
        val verticalOffset by animateFloatAsState(
            targetValue = if (inProgress) gesture.verticalDragOffsetPx else 0f,
            animationSpec = tween(COMMIT_FADE_MS),
            label = "predictiveBackVertical",
        )

        val popCorner by transition.animateFloat(
            transitionSpec = { MotionTokens.spatial() },
            label = "popUnderlayCorner",
        ) { state ->
            if (state == EnterExitState.PreEnter && underlay == Underlay.Pop && !predictive) {
                UNDERLAY_CORNER_DP
            } else {
                0f
            }
        }

        val density = androidx.compose.ui.platform.LocalDensity.current
        val maxRadius = with(density) { MaxCornerRadius.toPx() }
        val maxElevation = with(density) { MaxElevation.toPx() }
        val borderPx = with(density) { 1.dp.toPx() }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val leaving = predictive && exitProgress > 0f
                    if (leaving) {
                        val radius = maxRadius * exitProgress
                        shape = RoundedCornerShape(radius.toDp())
                        clip = true
                        shadowElevation = maxElevation * exitProgress
                        translationY = verticalOffset * exitProgress
                        scaleX = commitScale
                        scaleY = commitScale
                        alpha = commitAlpha
                    } else if (popCorner > 0f) {
                        shape = RoundedCornerShape(popCorner.dp)
                        clip = true
                        shadowElevation = 0f
                        translationY = 0f
                        scaleX = 1f
                        scaleY = 1f
                        alpha = 1f
                    } else {
                        clip = false
                        shadowElevation = 0f
                        translationY = 0f
                        scaleX = 1f
                        scaleY = 1f
                        alpha = 1f
                    }
                }
                .drawWithContent {
                    drawContent()
                    if (predictive && exitProgress > 0f) {
                        val radius = maxRadius * exitProgress
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.06f * exitProgress),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                            style = Stroke(width = borderPx),
                        )
                    } else if (scrimAlpha > 0f) {
                        drawRect(Color.Black.copy(alpha = scrimAlpha))
                    }
                },
        ) {
            content()
        }
    }
}
