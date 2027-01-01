package io.github.danilyanich.catmerge.audio

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEvent
import kotlin.random.Random

internal interface SoundOutput {
  fun music(mode: MusicMode)
  fun play(sound: SynthSound, volume: Float, rate: Float)
  fun meow(voice: Meow, volume: Float)
  fun stopMeow()
  fun release()
}

/** Maps events to cues. The clock measures elapsed milliseconds. */
internal class SoundDirector(private val output: SoundOutput, private val nowMillis: () -> Long) : GameSounds {
  private var nextMeow = 0L
  private var nextPet = 0L
  private var goldenPetUntil = 0L

  override fun onButton(back: Boolean) {
    if (!muted) play(SynthSound.Button, volume = 0.4f, rate = if (back) 0.8f else 1.1f)
  }

  override fun onRecordCrossed() {
    if (!muted) play(SynthSound.Twinkle, volume = 0.55f)
  }

  override var muted: Boolean = false
    set(value) {
      field = value
      if (value) {
        output.stopMeow()
        nextMeow = 0L
        nextPet = 0L
        goldenPetUntil = 0L
      }
    }

  override fun music(mode: MusicMode) = output.music(mode)

  override fun onEvent(event: GameEvent, intensity: Int) {
    if (muted) return
    when (event) {
      is GameEvent.Dropped -> play(SynthSound.Drop, volume = 0.45f, rate = 0.95f + Random.nextFloat() * 0.1f)
      is GameEvent.Landed ->
        play(SynthSound.Land, volume = (event.speed / 18f).coerceIn(0.15f, 0.7f), rate = thumpRate(event.tier))
      is GameEvent.Merged -> {
        play(SynthSound.Pop, volume = 0.6f, rate = POP_RATES[intensity.coerceIn(POP_RATES.indices)])
        meow(event.tier.voice)
        if (event.tier == CatTier.LION) play(SynthSound.Chime, volume = 0.8f)
      }
      is GameEvent.LionsVanished -> {
        play(SynthSound.Chime, volume = 0.9f)
        meow(Meow.Lion)
      }
      GameEvent.WarningStarted -> play(SynthSound.UhOh, volume = 0.6f)
      is GameEvent.GameOver -> play(SynthSound.Lullaby, volume = 0.8f)
      GameEvent.WarningEnded -> play(SynthSound.Relief, volume = 0.45f)
    }
  }

  override fun onNewBest() {
    if (!muted) play(SynthSound.Chime, volume = 0.9f)
  }

  override fun onPet(tier: CatTier) {
    if (muted) return
    val now = nowMillis()
    if (now < nextPet) return
    if (tier == CatTier.SIAMESE) {
      if (!meow(Meow.GoldenPetting, now)) return
    } else {
      play(SynthSound.Purr, volume = 0.55f, rate = 1.15f - (tier.level - 1) * 0.03f)
    }
    nextPet = now + 700L
  }

  override fun onDiscovery(tier: CatTier) {
    // Every lion merge already has a chime.
    if (!muted && tier != CatTier.LION) play(SynthSound.Chime, volume = 0.55f)
  }

  override fun onPoke(tier: CatTier) {
    if (tier == CatTier.PERSIAN) onPet(tier) else if (!muted) meow(tier.voice)
  }

  override fun release() {
    output.release()
  }

  /** A quick chain of merges pops every time but meows only now and then. */
  private fun meow(voice: Meow, now: Long = nowMillis()): Boolean {
    if (now < nextMeow) return false
    // A continuous stroke sends many events. Let the 2.66 s response finish.
    if (voice == Meow.GoldenPetting && now < goldenPetUntil) return false
    nextMeow = now + MEOW_GAP_MILLIS
    goldenPetUntil = if (voice == Meow.GoldenPetting) now + 2700L else 0L
    output.meow(voice, MEOW_VOLUME)
    return true
  }

  private fun play(sound: SynthSound, volume: Float, rate: Float = 1f) {
    output.play(sound, volume, rate.coerceIn(0.5f, 2f))
  }

  private companion object {
    // Major pentatonic intervals, up to SoundPool's octave limit.
    val POP_RATES = floatArrayOf(1f, 1.12246f, 1.25992f, 1.49831f, 1.68179f, 2f)
    const val MEOW_GAP_MILLIS = 150L
    const val MEOW_VOLUME = 0.85f
  }
}
