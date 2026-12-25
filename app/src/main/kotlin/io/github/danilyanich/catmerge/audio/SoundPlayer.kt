package io.github.danilyanich.catmerge.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import io.github.danilyanich.catmerge.R
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEvent
import java.io.File
import kotlin.random.Random

/**
 * [GameSounds] on top of SoundPool. The two meows are public-domain recordings (see CREDITS.md);
 * everything else comes from [SoundSynth] and lives as WAV files in the cache.
 */
class SoundPlayer(context: Context) : GameSounds {

  private val pool =
    SoundPool.Builder()
      .setMaxStreams(MAX_STREAMS)
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()
      )
      .build()

  private val meows = listOf(pool.load(context, R.raw.meow_soft, 1), pool.load(context, R.raw.meow_young, 1))
  private val synth: Map<SynthSound, Int> =
    SynthSound.entries.associateWith { pool.load(synthFile(context, it).path, 1) }
  private var lastMeow = 0L

  override var muted: Boolean = false

  override fun onEvent(event: GameEvent) {
    if (muted) return
    when (event) {
      is GameEvent.Dropped -> play(SynthSound.Drop, volume = 0.45f, rate = 0.95f + Random.nextFloat() * 0.1f)
      is GameEvent.Landed ->
        play(SynthSound.Land, volume = (event.speed / 18f).coerceIn(0.15f, 0.7f), rate = thumpRate(event.tier))
      is GameEvent.Merged -> {
        play(SynthSound.Pop, volume = 0.6f, rate = 1.25f - 0.04f * event.tier.level)
        meow(event.tier)
        if (event.tier == CatTier.LION) play(SynthSound.Chime, volume = 0.8f)
      }
      is GameEvent.LionsVanished -> {
        play(SynthSound.Chime, volume = 0.9f)
        meow(CatTier.LION, rate = 0.5f)
      }
      GameEvent.WarningStarted -> play(SynthSound.UhOh, volume = 0.6f)
      is GameEvent.GameOver -> play(SynthSound.Lullaby, volume = 0.8f)
      GameEvent.WarningEnded -> Unit
    }
  }

  override fun onNewBest() {
    if (!muted) play(SynthSound.Chime, volume = 0.9f)
  }

  override fun release() {
    pool.release()
  }

  /** One meow at a time: a quick chain of merges pops every time but meows only now and then. */
  private fun meow(tier: CatTier, rate: Float = meowRate(tier)) {
    val now = SystemClock.uptimeMillis()
    if (now - lastMeow < MEOW_GAP_MILLIS) return
    lastMeow = now
    pool.play(meows.random(), MEOW_VOLUME, MEOW_VOLUME, 1, 0, rate)
  }

  private fun play(sound: SynthSound, volume: Float, rate: Float = 1f) {
    val id = synth[sound] ?: return
    pool.play(id, volume, volume, 0, 0, rate.coerceIn(0.5f, 2f))
  }

  private companion object {
    const val MAX_STREAMS = 8
    const val MEOW_GAP_MILLIS = 150L
    const val MEOW_VOLUME = 0.85f

    /** A new folder whenever the synthesized sounds change, so old files never stay around. */
    const val SYNTH_VERSION = 1

    fun synthFile(context: Context, sound: SynthSound): File {
      val folder = File(context.cacheDir, "sounds/v$SYNTH_VERSION").apply { mkdirs() }
      val file = File(folder, "${sound.fileName}.wav")
      if (!file.exists()) {
        // Write to a temporary file first, so an interrupted write never leaves a broken sound behind.
        val partial = File(folder, "${sound.fileName}.partial")
        partial.writeBytes(SoundSynth.wav(SoundSynth.render(sound)))
        partial.renameTo(file)
      }
      return file
    }
  }
}
