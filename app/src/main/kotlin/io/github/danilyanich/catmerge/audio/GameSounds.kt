package io.github.danilyanich.catmerge.audio

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEvent
import kotlin.math.pow

/** Plays a sound for game events. The game screen talks only to this interface. */
interface GameSounds {
  /** While true, nothing plays. */
  var muted: Boolean

  fun onEvent(event: GameEvent)

  /** The game just ended with a new best score. */
  fun onNewBest()

  fun release()
}

/** Silence, for previews and tests. */
object NoSounds : GameSounds {
  override var muted: Boolean = true

  override fun onEvent(event: GameEvent) = Unit

  override fun onNewBest() = Unit

  override fun release() = Unit
}

/**
 * Playback rate of the meow for a cat level: a kitten meows high and fast, a lion low and slow.
 * The rates stay inside the range 0.5 to 2.0 that SoundPool supports.
 */
internal fun meowRate(tier: CatTier): Float {
  val progress = (tier.level - 1f) / (CatTier.entries.size - 1)
  return HIGHEST_MEOW * (LOWEST_MEOW / HIGHEST_MEOW).pow(progress)
}

/** Playback rate of the landing thump: small cats tap, big cats thud. */
internal fun thumpRate(tier: CatTier): Float = 1.25f - 0.5f * (tier.level - 1f) / (CatTier.entries.size - 1)

private const val HIGHEST_MEOW = 1.55f
private const val LOWEST_MEOW = 0.62f
