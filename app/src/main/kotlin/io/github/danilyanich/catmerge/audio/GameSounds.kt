package io.github.danilyanich.catmerge.audio

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEvent
import kotlin.math.pow

/** Plays a sound for game events. The game screen talks only to this interface. */
interface GameSounds {
  /** While true, effects are muted. Music has its own switch. */
  var muted: Boolean
  fun music(mode: MusicMode)

  fun onEvent(event: GameEvent, intensity: Int = 0)

  /** The game just ended with a new best score. */
  fun onNewBest()
  fun onRecordCrossed()

  fun onPet(tier: CatTier)
  fun onDiscovery(tier: CatTier)
  fun onPoke(tier: CatTier)
  fun onButton(back: Boolean)

  fun release()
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
