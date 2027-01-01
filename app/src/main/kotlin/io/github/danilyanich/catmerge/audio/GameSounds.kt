package io.github.danilyanich.catmerge.audio

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEvent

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

/** Playback rate of the landing thump: small cats tap, big cats thud. */
internal fun thumpRate(tier: CatTier): Float = 1.25f - 0.5f * (tier.level - 1f) / (CatTier.entries.size - 1)
