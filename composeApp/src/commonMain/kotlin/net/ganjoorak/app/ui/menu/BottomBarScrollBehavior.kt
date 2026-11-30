/*
 * Copyright 2026 Sasikanth Miriyampalli
 *
 * Licensed under the GPL, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.gnu.org/licenses/gpl-3.0.en.html
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

// Copied verbatim from Twine (https://github.com/msasikanth/twine,
// shared/.../feeds/ui/pinned/PinnedSourcesBottomBarScrollBehavior.kt),
// GPL-3.0. Only the package and the `PinnedSources` prefix are renamed:
// the behaviour is generic — it knows nothing about feeds — and drives the
// hide-on-scroll of our phone bottom stack (destination pill + unified poem
// bar) exactly the way Twine hides its pinned-sources bar.

package net.ganjoorak.app.ui.menu

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

@Stable
internal class BottomBarState(
  initialHeightOffsetLimit: Float,
  initialHeightOffset: Float,
  initialContentOffset: Float,
) {
  private var _heightOffsetLimit by mutableFloatStateOf(initialHeightOffsetLimit)
  var heightOffsetLimit: Float
    get() = _heightOffsetLimit
    set(value) {
      _heightOffsetLimit = value
    }

  private var _heightOffset by mutableFloatStateOf(initialHeightOffset)
  var heightOffset: Float
    get() = _heightOffset
    set(value) {
      _heightOffset = value.coerceIn(heightOffsetLimit, 0f)
    }

  var contentOffset by mutableFloatStateOf(initialContentOffset)

  companion object {
    val Saver: Saver<BottomBarState, *> =
      listSaver(
        save = { listOf(it.heightOffsetLimit, it.heightOffset, it.contentOffset) },
        restore = {
          BottomBarState(
            initialHeightOffsetLimit = it[0],
            initialHeightOffset = it[1],
            initialContentOffset = it[2],
          )
        },
      )
  }
}

@Composable
internal fun rememberBottomBarState(
  initialHeightOffsetLimit: Float = -Float.MAX_VALUE,
  initialHeightOffset: Float = 0f,
  initialContentOffset: Float = 0f,
): BottomBarState {
  return rememberSaveable(saver = BottomBarState.Saver) {
    BottomBarState(initialHeightOffsetLimit, initialHeightOffset, initialContentOffset)
  }
}

@Stable
internal class BottomBarScrollBehavior(
  val state: BottomBarState,
  val snapAnimationSpec: AnimationSpec<Float>?,
  val flingAnimationSpec: DecayAnimationSpec<Float>?,
  val canScroll: () -> Boolean = { true },
) {
  val nestedScrollConnection =
    object : NestedScrollConnection {
      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (!canScroll()) return Offset.Zero
        state.contentOffset += consumed.y
        state.heightOffset += consumed.y
        return Offset.Zero
      }

      override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (
          available.y > 0f &&
            (state.heightOffset == 0f || state.heightOffset == state.heightOffsetLimit)
        ) {
          state.contentOffset = 0f
        }
        return settleBottomBar(
          state,
          available.y,
          flingAnimationSpec,
          snapAnimationSpec,
        )
      }
    }
}

@Composable
internal fun rememberBottomBarScrollBehavior(
  state: BottomBarState = rememberBottomBarState(),
  canScroll: () -> Boolean = { true },
  snapAnimationSpec: AnimationSpec<Float>? = spring(stiffness = Spring.StiffnessMediumLow),
  flingAnimationSpec: DecayAnimationSpec<Float>? = rememberSplineBasedDecay(),
): BottomBarScrollBehavior =
  remember(state, canScroll, snapAnimationSpec, flingAnimationSpec) {
    BottomBarScrollBehavior(
      state = state,
      snapAnimationSpec = snapAnimationSpec,
      flingAnimationSpec = flingAnimationSpec,
      canScroll = canScroll,
    )
  }

private suspend fun settleBottomBar(
  state: BottomBarState,
  velocity: Float,
  flingAnimationSpec: DecayAnimationSpec<Float>?,
  snapAnimationSpec: AnimationSpec<Float>?,
): Velocity {
  if (state.heightOffset == 0f || state.heightOffset == state.heightOffsetLimit) {
    return Velocity.Zero
  }
  var remainingVelocity = velocity
  if (flingAnimationSpec != null && abs(velocity) > 1f) {
    var lastValue = state.heightOffset
    AnimationState(initialValue = state.heightOffset, initialVelocity = velocity).animateDecay(
      flingAnimationSpec
    ) {
      val delta = value - lastValue
      val initialHeightOffset = state.heightOffset
      state.heightOffset = value
      lastValue = value
      remainingVelocity = this.velocity
      if (initialHeightOffset == state.heightOffset) {
        cancelAnimation()
      }
    }
  }
  if (snapAnimationSpec != null) {
    if (state.heightOffset != 0f && state.heightOffset != state.heightOffsetLimit) {
      val target =
        if (state.heightOffset > state.heightOffsetLimit / 2) 0f else state.heightOffsetLimit
      animate(
        initialValue = state.heightOffset,
        targetValue = target,
        animationSpec = snapAnimationSpec,
      ) { value, _ ->
        state.heightOffset = value
      }
    }
  }
  return Velocity(0f, velocity - remainingVelocity)
}
