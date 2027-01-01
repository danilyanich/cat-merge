package io.github.danilyanich.catmerge.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.danilyanich.catmerge.audio.GameSounds
import io.github.danilyanich.catmerge.audio.MusicMode
import io.github.danilyanich.catmerge.data.GameStore
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.game.GameState

/**
 * Owns the engine, navigation, collection, and saved game across configuration changes.
 * Game events go to the effects and to [sounds]; the stage redraws on every [frame].
 */
class GameViewModel(
  private val engine: GameEngine = GameEngine(),
  private val sounds: GameSounds,
  private val store: GameStore,
) : ViewModel() {

  enum class Screen {
    Menu,
    Gallery,
    Paused,
    Playing,
    GameOver,
  }

  /** Particles and landing squashes. */
  val state: GameState get() = engine
  internal val animations = CatAnimations()
  private val chain = MergeChain()
  internal val feedback = TouchFeedback()

  /** Counts updates. The stage reads it while drawing, so it redraws after every update. */
  var frame by mutableLongStateOf(0L)
    private set

  var screen by mutableStateOf(Screen.Menu)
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
  var musicOn by mutableStateOf(store.musicOn)
    private set
  private var visible = false

  /** Whether the last game beat the best score. */
  var isNewBest by mutableStateOf(false)
    private set

  var crownPop by mutableIntStateOf(0)
    private set

  /** Whether the box holds anything worth a restart. */
  var hasProgress by mutableStateOf(false)
    private set

  private var lastFrameNanos = 0L
  private var lastSaveTime = 0.0

  var collection by mutableStateOf(store.collection)
    private set

  init {
    store.savedGame?.let { saved ->
      engine.restore(saved)
      lastSaveTime = engine.time
      // Older builds saved the pile but had no collection. Recover visible cats without guessing counts.
      for (cat in saved.cats) collection = collection.discover(cat.tier)
      saved.biggestTier?.let { collection = collection.discover(it) }
      if (collection != store.collection) store.collection = collection
    }
    sounds.muted = !soundOn
    publish()
  }

  /** Called once per display frame with the frame time from the frame clock. */
  fun onFrame(frameTimeNanos: Long) {
    val seconds = if (lastFrameNanos == 0L) 0f else (frameTimeNanos - lastFrameNanos) / NANOS_PER_SECOND
    lastFrameNanos = frameTimeNanos
    if (screen == Screen.Playing && seconds > 0f) {
      engine.update(seconds)
      if (bestScore > 0 && score <= bestScore && engine.score > bestScore && !engine.isGameOver) {
        crownPop++
        sounds.onRecordCrossed()
      }
    }
    handleEvents()
    if (screen == Screen.Playing && engine.time - lastSaveTime >= SAVE_INTERVAL) save()
    animations.update(seconds.coerceIn(0f, MAX_EFFECT_STEP), engine)
    publish()
  }

  private fun handleEvents() {
    val before = collection
    for (event in engine.drainEvents()) {
      val previous = collection
      collection = previous.record(event)
      val intensity = if (event is GameEvent.Merged) chain.merge(lastFrameNanos) else 0
      if (event is GameEvent.Merged || event is GameEvent.LionsVanished) feedback.request(TouchFeedback.Pulse.Merge)
      animations.onEvent(event, engine, intensity)
      if (event == GameEvent.WarningStarted || event == GameEvent.WarningEnded) updateMusic()
      if (event is GameEvent.GameOver) sounds.music(MusicMode.Off)
      sounds.onEvent(event, intensity)
      if (collection.counts.size > previous.counts.size) {
        when (event) {
          is GameEvent.Dropped -> discover(event.tier, event.x, engine.config.dropY)
          is GameEvent.Merged -> discover(event.tier, event.x, event.y)
          else -> Unit
        }
      }
      if (event is GameEvent.GameOver) onGameOver()
    }
    if (collection != before) store.collection = collection
  }

  private fun discover(tier: CatTier, x: Float, y: Float) {
    feedback.request(TouchFeedback.Pulse.Discovery)
    animations.particles.sparkle(x, y, tier.radius)
    sounds.onDiscovery(tier)
  }

  fun play() {
    if (screen != Screen.Paused && screen != Screen.Menu) return
    if (engine.isGameOver) return restart()
    screen = Screen.Playing
    updateMusic()
    lastFrameNanos = 0L
  }

  fun home() {
    pause()
    screen = Screen.Menu
    updateMusic()
    lastFrameNanos = 0L
  }

  fun openGallery() {
    if (screen != Screen.Menu) return
    screen = Screen.Gallery
    if (collection.unseen) {
      collection = collection.copy(unseen = false)
      store.collection = collection
    }
  }

  fun pause() {
    if (screen != Screen.Playing) return
    screen = Screen.Paused
    chain.reset()
    feedback.clear()
    updateMusic()
    save()
  }

  /** The app went to the background: pause, save, and make sure the next frame does not jump. */
  fun onAppHidden() {
    visible = false
    sounds.muted = true
    updateMusic()
    pause()
    lastFrameNanos = 0L
  }

  fun onAppVisible() {
    visible = true
    sounds.muted = !soundOn
    updateMusic()
  }

  fun toggleMusic() {
    musicOn = !musicOn
    store.musicOn = musicOn
    updateMusic()
  }

  private fun updateMusic() {
    val mode = when {
      !visible || !musicOn || screen == Screen.GameOver -> MusicMode.Off
      screen != Screen.Playing -> MusicMode.Calm
      engine.isWarning -> MusicMode.Warning
      else -> MusicMode.Play
    }
    sounds.music(mode)
  }

  fun restart() {
    keepRecord()
    chain.reset()
    feedback.clear()
    engine.restart()
    lastSaveTime = 0.0
    animations.clear()
    store.savedGame = null
    isNewBest = false
    screen = Screen.Playing
    updateMusic()
    lastFrameNanos = 0L
    publish()
  }

  fun toggleSound() {
    // Keep an older install's initial music setting independent from now on.
    store.musicOn = musicOn
    soundOn = !soundOn
    store.soundOn = soundOn
    sounds.muted = !soundOn
  }

  fun pet(tier: CatTier) = sounds.onPet(tier)
  fun poke(tier: CatTier) = sounds.onPoke(tier)
  fun button(back: Boolean) = sounds.onButton(back)

  fun aim(worldX: Float) {
    if (screen == Screen.Playing) engine.aim(worldX)
  }

  fun drop() {
    // Record a drop even if Android pauses the app before the next frame.
    if (screen == Screen.Playing && engine.drop()) handleEvents()
  }

  override fun onCleared() {
    sounds.release()
  }

  private fun onGameOver() {
    screen = Screen.GameOver
    // The engine remembers merged tiers, even after a lion pair leaves. A drop can be larger.
    biggestTier = engine.cats.fold(engine.biggestTier) { largest, cat ->
      if (largest == null || cat.tier > largest) cat.tier else largest
    }
    store.savedGame = null
    if (keepRecord()) {
      isNewBest = true
      animations.particles.celebrate(engine.config.boxWidth / 2, engine.config.boxHeight)
      sounds.onNewBest()
    }
  }

  private fun keepRecord(): Boolean {
    if (engine.score <= bestScore) return false
    bestScore = engine.score
    store.bestScore = bestScore
    return true
  }

  private fun save() {
    lastSaveTime = engine.time
    store.savedGame = if (engine.hasProgress) engine.snapshot() else null
  }

  private fun publish() {
    frame++
    score = engine.score
    nextTier = engine.nextTier
    if (!engine.isGameOver) biggestTier = engine.biggestTier
    hasProgress = engine.hasProgress
  }

  private companion object {
    const val SAVE_INTERVAL = 20.0
    const val NANOS_PER_SECOND = 1_000_000_000f

    /** Effects jump at most this far after a long pause. */
    const val MAX_EFFECT_STEP = 0.1f
  }
}
