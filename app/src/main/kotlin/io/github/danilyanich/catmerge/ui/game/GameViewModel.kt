package io.github.danilyanich.catmerge.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.danilyanich.catmerge.audio.GameSounds
import io.github.danilyanich.catmerge.audio.NoSounds
import io.github.danilyanich.catmerge.data.GameStore
import io.github.danilyanich.catmerge.data.InMemoryGameStore
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent

/**
 * Owns the engine, so a configuration change never resets the pile. It runs the screens (paused,
 * playing, game over), remembers the best score and the sound setting, and saves the running game.
 * Game events go to the effects and to [sounds]; the stage redraws on every [frame].
 */
class GameViewModel(
  val engine: GameEngine = GameEngine(),
  private val sounds: GameSounds = NoSounds,
  private val store: GameStore = InMemoryGameStore(),
) : ViewModel() {

  enum class Screen {
    /** The start and pause screen: the game waits for the play button. */
    Paused,
    Playing,
    GameOver,
  }

  /** Particles and landing squashes. */
  internal val effects = Effects()

  /** Counts updates. The stage reads it while drawing, so it redraws after every update. */
  var frame by mutableLongStateOf(0L)
    private set

  var screen by mutableStateOf(Screen.Paused)
    private set

  var score by mutableIntStateOf(engine.score)
    private set

  var bestScore by mutableIntStateOf(store.bestScore)
    private set

  var nextTier by mutableStateOf(engine.nextTier)
    private set

  var biggestTier by mutableStateOf<CatTier?>(null)
    private set

  var soundOn by mutableStateOf(store.soundOn)
    private set

  /** Whether the last game beat the best score. */
  var isNewBest by mutableStateOf(false)
    private set

  /** Whether the box holds anything worth a restart. */
  var hasProgress by mutableStateOf(false)
    private set

  private var lastFrameNanos = 0L

  init {
    store.savedGame?.let(engine::restore)
    sounds.muted = !soundOn
    publish()
  }

  /** Called once per display frame with the frame time from the frame clock. */
  fun onFrame(frameTimeNanos: Long) {
    val seconds = if (lastFrameNanos == 0L) 0f else (frameTimeNanos - lastFrameNanos) / NANOS_PER_SECOND
    lastFrameNanos = frameTimeNanos
    if (screen == Screen.Playing && seconds > 0f) engine.update(seconds)
    for (event in engine.drainEvents()) {
      effects.onEvent(event, engine)
      sounds.onEvent(event)
      if (event is GameEvent.GameOver) onGameOver()
    }
    effects.update(seconds.coerceIn(0f, MAX_EFFECT_STEP), engine)
    publish()
  }

  fun play() {
    if (screen != Screen.Paused) return
    screen = Screen.Playing
    lastFrameNanos = 0L
  }

  fun pause() {
    if (screen != Screen.Playing) return
    screen = Screen.Paused
    save()
  }

  /** The app went to the background: pause, save, and make sure the next frame does not jump. */
  fun onAppHidden() {
    pause()
    if (screen == Screen.Paused) save()
    lastFrameNanos = 0L
  }

  fun restart() {
    engine.restart()
    effects.clear()
    store.savedGame = null
    isNewBest = false
    screen = Screen.Playing
    lastFrameNanos = 0L
    publish()
  }

  fun toggleSound() {
    soundOn = !soundOn
    store.soundOn = soundOn
    sounds.muted = !soundOn
  }

  fun aim(worldX: Float) {
    if (screen == Screen.Playing) engine.aim(worldX)
  }

  fun drop() {
    if (screen == Screen.Playing) engine.drop()
  }

  override fun onCleared() {
    sounds.release()
  }

  private fun onGameOver() {
    screen = Screen.GameOver
    store.savedGame = null
    if (engine.score > bestScore) {
      bestScore = engine.score
      store.bestScore = bestScore
      isNewBest = true
      effects.celebrate(engine.config.boxWidth / 2, engine.config.boxHeight)
      sounds.onNewBest()
    }
  }

  private fun save() {
    store.savedGame = if (engine.cats.isNotEmpty() || engine.score > 0) engine.snapshot() else null
  }

  private fun publish() {
    frame++
    score = engine.score
    nextTier = engine.nextTier
    biggestTier = engine.biggestTier
    hasProgress = engine.cats.isNotEmpty() || engine.score > 0
  }

  private companion object {
    const val NANOS_PER_SECOND = 1_000_000_000f

    /** Effects jump at most this far after a long pause. */
    const val MAX_EFFECT_STEP = 0.1f
  }
}
