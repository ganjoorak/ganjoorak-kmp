package net.ganjoorak.app.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import net.ganjoorak.app.ui.components.playButtonShape
import net.ganjoorak.app.ui.theme.MotionTokens
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.player.PlayerController
import net.ganjoorak.app.player.PlayerState
import net.ganjoorak.app.player.SleepTimerOption
import net.ganjoorak.app.player.nextPlaybackSpeed
import net.ganjoorak.app.ui.theme.LocalPillColors

/** Twine's play-button spring (MediaControls.kt): bouncy, medium stiffness. */
private val PlayButtonScaleAnimationSpec =
    spring<Float>(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy)

/** Twine's idle scale: the big play button shrinks to 56/64 while paused. */
private const val PLAY_BUTTON_IDLE_SCALE = 56f / 64f

/**
 * Twine's full player (MediaControls + ReaderPanelPlayer), adapted to our
 * recitations: the scrubber on top, then the transport row — speed, −30s,
 * the big 64dp play/pause, +30s, sleep timer. It lives in the expanded
 * section of the unified poem bar and of the shell mini-player, above the
 * recitation queue; the chip below it stays the compact control. The
 * verse-follow eye sits at the end of the scrubber row (it lived in the
 * old player row); the clock opens the poem when the caller provides it.
 * Everything here is on the dark pill, so every colour is a pill colour.
 * The big button morphs circle ↔ squircle like the pill's play button —
 * Twine's cookie-9-sided shape needs the material3 shape library, which our
 * pinned material3 does not expose; the spring scale is Twine's.
 */
@Composable
fun ExpandedPlayer(
    player: PlayerController,
    state: PlayerState,
    onOpenPoem: ((PoemRef) -> Unit)?,
    modifier: Modifier = Modifier,
    playButtonModifier: Modifier = Modifier,
    onPlayClick: (() -> Unit)? = null,
) {
    val pill = LocalPillColors.current
    val haptic = LocalHapticFeedback.current
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    val settingsStore = AppGraph.instance.settings
    val settings by settingsStore.settings.collectAsState()
    val followVerses = settings.autoScrollWithAudio

    Column(
        modifier = modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Scrubber row, LTR like every media row in the app.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SeekSlider(
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    onSeek = player::seekTo,
                    onDarkPill = true,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${formatClock(state.positionMs)} / ${formatClock(state.durationMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.01.sp),
                    color = pill.contentVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clickable(enabled = state.poemRef != null && onOpenPoem != null) {
                            state.poemRef?.let { onOpenPoem?.invoke(it) }
                        }
                        .padding(horizontal = 4.dp),
                )
                if (followVerses) {
                    IconButton(
                        onClick = { settingsStore.update { it.copy(autoScrollWithAudio = false) } },
                        modifier = Modifier.size(36.dp),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = pill.content),
                    ) {
                        Icon(
                            Icons.Filled.Visibility,
                            contentDescription = "خاموش کردن دنبال کردن بیت‌ها",
                        )
                    }
                } else {
                    IconButton(
                        onClick = { settingsStore.update { it.copy(autoScrollWithAudio = true) } },
                        modifier = Modifier.size(36.dp),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = pill.contentVariant),
                    ) {
                        Icon(
                            Icons.Filled.VisibilityOff,
                            contentDescription = "دنبال کردن بیت‌ها هنگام خوانش",
                        )
                    }
                }
            }
        }

        // Transport row, LTR like Twine's: speed, −30s, big play, +30s, sleep timer.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    if (player.supportsPlaybackSpeed) {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                player.setPlaybackSpeed(nextPlaybackSpeed(state.playbackSpeed))
                            },
                        ) {
                            AnimatedContent(
                                targetState = state.playbackSpeed,
                                transitionSpec = {
                                    (fadeIn() + scaleIn() + slideInVertically()).togetherWith(
                                        (fadeOut() + scaleOut() + slideOutVertically { it / 2 }),
                                    )
                                },
                                label = "speed",
                            ) { speed ->
                                Text(
                                    text = formatSpeed(speed),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = pill.contentVariant,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            player.seekBy(-30_000)
                        },
                    ) {
                        Icon(Icons.Filled.Replay30, contentDescription = "۳۰ ثانیه به عقب")
                    }
                }

                BigPlayPauseButton(
                    player = player,
                    state = state,
                    modifier = playButtonModifier,
                    onPlayClick = onPlayClick,
                )

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            player.seekBy(30_000)
                        },
                    ) {
                        Icon(Icons.Filled.Forward30, contentDescription = "۳۰ ثانیه به جلو")
                    }
                    SleepTimerButton(
                        remainingMs = state.sleepTimerRemainingMs,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showSleepTimerSheet = true
                        },
                    )
                }
            }
        }
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            selectedOption = state.sleepTimer,
            onOptionSelected = {
                player.setSleepTimer(it)
                showSleepTimerSheet = false
            },
            onDismiss = { showSleepTimerSheet = false },
        )
    }
}

private fun formatSpeed(speed: Float): String {
    val whole = speed.toInt()
    return if (speed == whole.toFloat()) "$whole×" else "$speed×"
}

/**
 * Twine's big play/pause (MediaTransportControls): 64dp on the pill's accent,
 * shrinking to 56/64 on the bouncy spring while paused, a spinner while
 * buffering. A circle while paused, a squircle while playing, squeezed
 * further on press ([net.ganjoorak.app.ui.components.playButtonShape]).
 */
@Composable
private fun BigPlayPauseButton(
    player: PlayerController,
    state: PlayerState,
    modifier: Modifier = Modifier,
    onPlayClick: (() -> Unit)? = null,
) {
    val pill = LocalPillColors.current
    val haptic = LocalHapticFeedback.current
    val isPlaying = state.isPlaying || state.isBuffering
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val buttonScale by
        animateFloatAsState(
            targetValue = if (isPlaying) 1f else PLAY_BUTTON_IDLE_SCALE,
            animationSpec = PlayButtonScaleAnimationSpec,
            label = "playButtonScale",
        )

    Box(
        modifier =
            modifier.size(64.dp)
                .graphicsLayer {
                    scaleX = buttonScale
                    scaleY = buttonScale
                }
                .clip(playButtonShape(playing = isPlaying, pressed = pressed))
                .background(pill.accent)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = pill.onAccent),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        (onPlayClick ?: player::toggle).invoke()
                    },
                )
                .semantics {
                    role = Role.Button
                    contentDescription = if (state.isPlaying) "توقف" else "پخش"
                },
        contentAlignment = Alignment.Center,
    ) {
        if (state.isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = pill.onAccent,
                strokeWidth = 2.dp,
            )
        } else {
            AnimatedContent(
                targetState = state.isPlaying,
                transitionSpec = {
                    (scaleIn(MotionTokens.fast(), initialScale = 0.6f) + fadeIn(tween(120))) togetherWith
                        (scaleOut(MotionTokens.fast(), targetScale = 0.6f) + fadeOut(tween(90)))
                },
                label = "bigPlayIcon",
            ) { playing ->
                Icon(
                    modifier = Modifier.size(32.dp),
                    imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = pill.onAccent,
                )
            }
        }
    }
}

/**
 * Twine's SleepTimerButton: a plain timer icon while the timer is off; once
 * set, the icon plus the remaining time (or «پایان خوانش» for EndOfTrack)
 * in a small primary pill. Tap opens the sleep-timer sheet either way.
 */
@Composable
private fun SleepTimerButton(remainingMs: Long?, onClick: () -> Unit) {
    val pill = LocalPillColors.current
    val activeLabel =
        when {
            remainingMs != null && remainingMs > 0L -> formatClock(remainingMs)
            remainingMs == -1L -> "پایان خوانش"
            else -> null
        }

    if (activeLabel != null) {
        Column(
            modifier =
                Modifier.clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onClick)
                    .semantics {
                        role = Role.Button
                        contentDescription = activeLabel
                    }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = null,
                tint = pill.innerActiveContent,
                modifier = Modifier.size(18.dp),
            )
            Box(
                modifier =
                    Modifier.background(pill.innerActive, CircleShape)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = pill.innerActiveContent,
                    maxLines = 1,
                )
            }
        }
    } else {
        IconButton(onClick = onClick) {
            Icon(Icons.Filled.Timer, contentDescription = "تایمر خواب")
        }
    }
}
