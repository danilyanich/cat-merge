package io.github.danilyanich.catmerge.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.danilyanich.catmerge.audio.GameSounds
import io.github.danilyanich.catmerge.audio.NoSounds
import io.github.danilyanich.catmerge.game.GameEngine

/**
 * Owns the engine, so a configuration change never resets the pile. Mirrors the values that the
 * HUD shows into Compose state; the stage redraws on every [frame]. Game events go to the effects
 * and to [sounds].
 */
class GameViewModel(
  val engine: GameEngine = GameEngine(),
  private val sounds: GameSounds = NoSounds,
) : ViewModel() {

  /** Counts updates. The stage reads it while drawing, so it redraws after every update. */
  var frame by mutableLongStateOf(0L)
    private set

  var score by mutableIntStateOf(engine.score)
    private set

  var nextTier by mutableStateOf(engine.nextTier)
    private set

  var phase by mutableStateOf(engine.phase)
    private set

  /** Particles and landing squashes. */
  internal val effects = Effects()

  private var lastFrameNanos = 0L

  /** Called once per display frame with the frame time from the frame clock. */
  fun onFrame(frameTimeNanos: Long) {
    val seconds = if (lastFrameNanos == 0L) 0f else (frameTimeNanos - lastFrameNanos) / NANOS_PER_SECOND
    lastFrameNanos = frameTimeNanos
    if (seconds > 0f) engine.update(seconds)
    for (event in engine.drainEvents()) {
      effects.onEvent(event, engine)
      sounds.onEvent(event)
    }
    effects.update(seconds.coerceIn(0f, MAX_EFFECT_STEP), engine)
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
    effects.clear()
    publish()
  }

  override fun onCleared() {
    sounds.release()
  }

  private fun publish() {
    frame++
    score = engine.score
    nextTier = engine.nextTier
    phase = engine.phase
  }

  private companion object {
    const val NANOS_PER_SECOND = 1_000_000_000f

    /** Effects jump at most this far after a long pause. */
    const val MAX_EFFECT_STEP = 0.1f
  }
}
