package io.github.danilyanich.catmerge.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.danilyanich.catmerge.game.GameEngine

/**
 * Owns the engine, so a configuration change never resets the pile. Mirrors the values that the
 * HUD shows into Compose state; the stage redraws on every [frame].
 */
class GameViewModel(val engine: GameEngine = GameEngine()) : ViewModel() {

  /** Counts updates. The stage reads it while drawing, so it redraws after every update. */
  var frame by mutableLongStateOf(0L)
    private set

  var score by mutableIntStateOf(engine.score)
    private set

  var nextTier by mutableStateOf(engine.nextTier)
    private set

  var phase by mutableStateOf(engine.phase)
    private set

  private var lastFrameNanos = 0L

  /** Called once per display frame with the frame time from the frame clock. */
  fun onFrame(frameTimeNanos: Long) {
    if (lastFrameNanos != 0L) engine.update((frameTimeNanos - lastFrameNanos) / NANOS_PER_SECOND)
    lastFrameNanos = frameTimeNanos
    engine.drainEvents() // Sounds and effects will consume these events.
    publish()
  }

  /** The frame loop stops while the app is in the background. The next frame must not jump. */
  fun onLoopPaused() {
    lastFrameNanos = 0L
  }

  fun aim(worldX: Float) {
    engine.aim(worldX)
  }

  fun drop() {
    engine.drop()
  }

  fun restart() {
    engine.restart()
    publish()
  }

  private fun publish() {
    frame++
    score = engine.score
    nextTier = engine.nextTier
    phase = engine.phase
  }

  private companion object {
    const val NANOS_PER_SECOND = 1_000_000_000f
  }
}
