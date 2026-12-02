package net.ganjoorak.app.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import net.ganjoorak.app.ui.theme.MotionTokens

/**
 * Navigation transitions for [androidx.navigation3.ui.NavDisplay], one look on every screen:
 * a new page slides and fades in; going back (gesture or button) lifts the leaving page off
 * the one beneath it. During the predictive gesture the leaving page shrinks to 0.84 with
 * growing 32.dp corners and a shadow, follows the finger up to 36.dp vertically, and the
 * page underneath is dimmed by a 0.22 scrim. The numbers follow Twine's navigation
 * transitions; the code is written for this app.
 *
 * The gesture state lives in [PredictiveBackState], created once next to the NavDisplay, so
 * nothing is global.
 */
object PredictiveBackTransitions {
    private const val DURATION_MS = 350
    private const val COMMIT_FADE_MS = 140
    private const val SCRIM_FADE_MS = 180
    private const val POP_FADE_MS = 220
    private const val EXIT_SCALE = 0.84f
    private const val COMMIT_SCALE = 0.94f
    private const val SCRIM_ALPHA = 0.22f
    private const val VERTICAL_FOLLOW = 0.18f
    private val MaxCorner = 32.dp
    private val MaxElevation = 24.dp
    private val MaxVertical = 36.dp
    private val BackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

    fun push(): ContentTransform =
        (slideInHorizontally(MotionTokens.spatial()) { it / 3 } + fadeIn(MotionTokens.fast())) togetherWith
            fadeOut(MotionTokens.fast())

    /**
     * A sibling tab change between two primary destinations: a short shared-axis slide
     * (an eighth of the width). Pixel space, so the caller decides the direction.
     */
    fun sibling(forward: Boolean): ContentTransform {
        val enter = if (forward) -1 else 1
        val exit = if (forward) 1 else -1
        return (
            fadeIn(MotionTokens.fast()) + slideInHorizontally(MotionTokens.spatial()) { enter * it / 8 }
        ) togetherWith (
            fadeOut(MotionTokens.fast()) + slideOutHorizontally(MotionTokens.spatial()) { exit * it / 8 }
        )
    }

    /** Back by button or key: the page underneath is already there, the leaving one fades off it. */
    fun pop(): ContentTransform =
        ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = fadeOut(tween(POP_FADE_MS)),
            targetContentZIndex = -1f,
            sizeTransform = null,
        )

    /**
     * Back by gesture. [swipeEdge] is physical (left or right of the screen, whatever the
     * layout direction), so the leaving page shrinks toward the side the finger came from.
     */
    fun predictivePop(@NavigationEvent.SwipeEdge swipeEdge: Int): ContentTransform {
        val pivotX = when (swipeEdge) {
            NavigationEvent.EDGE_RIGHT -> 0.46f
            NavigationEvent.EDGE_LEFT -> 0.54f
            else -> 0.5f
        }
        return ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = scaleOut(
                targetScale = EXIT_SCALE,
                transformOrigin = TransformOrigin(pivotFractionX = pivotX, pivotFractionY = 0.54f),
                animationSpec = tween(DURATION_MS, easing = BackEasing),
            ),
            targetContentZIndex = -1f,
            sizeTransform = null,
        )
    }

    /** Wraps every entry so the page leaving by gesture gets corners, shadow and lift, and the one beneath a scrim. */
    fun entryDecorator(state: PredictiveBackState, backStack: List<NavKey>): NavEntryDecorator<NavKey> =
        NavEntryDecorator { entry ->
            val transition = LocalNavAnimatedContentScope.current.transition
            val inProgress = state.inProgress
            var predictive by remember { mutableStateOf(false) }
            if (inProgress) {
                predictive = true
            } else if (transition.currentState == transition.targetState && !transition.isRunning) {
                predictive = false
            }

            val exitProgress by transition.animateFloat(
                transitionSpec = { tween(DURATION_MS, easing = BackEasing) },
                label = "backExitProgress",
            ) { if (it == EnterExitState.PostExit) 1f else 0f }

            var beneath by remember { mutableStateOf(inProgress && transition.currentState == EnterExitState.PreEnter) }
            if (predictive && transition.currentState == EnterExitState.PreEnter) beneath = true
            val scrim by animateFloatAsState(
                targetValue = if (beneath && inProgress) SCRIM_ALPHA else 0f,
                animationSpec = tween(SCRIM_FADE_MS),
                label = "backScrim",
            )
            if (!inProgress && scrim <= 0f && !predictive) beneath = false

            val stillOnStack = backStack.any { it == entry.contentKey || it.toString() == entry.contentKey.toString() }
            val committed = predictive && !inProgress &&
                transition.targetState == EnterExitState.PostExit && !stillOnStack
            val commitAlpha by animateFloatAsState(
                targetValue = if (committed) 0f else 1f,
                animationSpec = tween(COMMIT_FADE_MS, easing = LinearEasing),
                label = "backCommitFade",
            )
            val commitScale by animateFloatAsState(
                targetValue = if (committed) COMMIT_SCALE else 1f,
                animationSpec = tween(COMMIT_FADE_MS, easing = BackEasing),
                label = "backCommitScale",
            )
            val lift by animateFloatAsState(
                targetValue = if (inProgress) state.verticalPx else 0f,
                animationSpec = tween(COMMIT_FADE_MS),
                label = "backLift",
            )

            val density = LocalDensity.current
            val maxCornerPx = with(density) { MaxCorner.toPx() }
            val maxElevationPx = with(density) { MaxElevation.toPx() }
            val hairlinePx = with(density) { 1.dp.toPx() }
            val cardShape = remember(maxCornerPx) {
                CardShape { if (predictive && exitProgress > 0f) maxCornerPx * exitProgress else 0f }
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (predictive && exitProgress > 0f) {
                            shape = cardShape
                            clip = true
                            shadowElevation = maxElevationPx * exitProgress
                            translationY = lift * exitProgress
                            scaleX = commitScale
                            scaleY = commitScale
                            alpha = commitAlpha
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
                            val radius = maxCornerPx * exitProgress
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.06f * exitProgress),
                                cornerRadius = CornerRadius(radius, radius),
                                style = Stroke(width = hairlinePx),
                            )
                        } else if (scrim > 0f) {
                            drawRect(Color.Black.copy(alpha = scrim))
                        }
                    },
            ) {
                entry.Content()
            }
        }

    /** The corner radius is read at draw time, so it animates without recomposing. */
    private class CardShape(private val radiusPx: () -> Float) : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            val radius = radiusPx().coerceIn(0f, minOf(size.width, size.height) / 2f)
            if (radius <= 0f) return Outline.Rectangle(Rect(Offset.Zero, size))
            return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius, radius)))
        }
    }

    /** Whether a gesture is in flight and how far the finger has moved vertically (px, clamped to 36.dp). */
    @Stable
    class PredictiveBackState {
        var inProgress by mutableStateOf(false)
            internal set
        var verticalPx by mutableFloatStateOf(0f)
            internal set
    }

    @Composable
    fun rememberState(): PredictiveBackState {
        val owner = LocalNavigationEventDispatcherOwner.current
        val maxPx = with(LocalDensity.current) { MaxVertical.toPx() }
        val state = remember { PredictiveBackState() }
        LaunchedEffect(owner, maxPx) {
            val flow = owner?.navigationEventDispatcher?.transitionState ?: emptyFlow()
            var startY = Float.NaN
            flow.collectLatest { s ->
                when (s) {
                    is NavigationEventTransitionState.InProgress -> {
                        val y = s.latestEvent.touchY
                        if (startY.isNaN()) startY = y
                        state.inProgress = true
                        state.verticalPx = ((y - startY) * VERTICAL_FOLLOW).coerceIn(-maxPx, maxPx)
                    }
                    is NavigationEventTransitionState.Idle -> {
                        startY = Float.NaN
                        state.inProgress = false
                        state.verticalPx = 0f
                    }
                }
            }
        }
        return state
    }
}
