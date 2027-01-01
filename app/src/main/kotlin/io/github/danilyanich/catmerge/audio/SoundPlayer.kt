package io.github.danilyanich.catmerge.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import io.github.danilyanich.catmerge.R
import java.io.IOException
import kotlinx.coroutines.*

/** Android playback for synthesized cues and the recordings in CREDITS.md. */
internal class SoundPlayer(context: Context) : SoundOutput {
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

  init {
    pool.setOnLoadCompleteListener { _, id, status ->
      if (status != 0) Log.w(TAG, "Sound $id failed to load: $status")
    }
  }

  private val meows = Meow.entries.associateWith { voice ->
    val resource = when (voice) {
      Meow.YellowKitten -> R.raw.meow_yellow_kitten
      Meow.PinkKitten -> R.raw.meow_pink_kitten
      Meow.LavenderKitten -> R.raw.meow_lavender_kitten
      Meow.Ginger -> R.raw.meow_ginger
      Meow.Golden -> R.raw.meow_golden
      Meow.GoldenPetting -> R.raw.meow_golden_petting
      Meow.Blue -> R.raw.meow_blue
      Meow.Calico -> R.raw.meow_calico
      Meow.Red -> R.raw.meow_red
      Meow.Swirl -> R.raw.meow_swirl
      Meow.Tiger -> R.raw.meow_tiger
      Meow.Lion -> R.raw.meow_lion
    }
    pool.load(context, resource, 1)
  }
  private var meowStream = 0
  private val synth = mutableMapOf<SynthSound, Int>()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val player = MusicPlayer()

  override fun music(mode: MusicMode) {
    player.mode.value = mode
  }

  init {
    scope.launch(Dispatchers.IO) {
      @Suppress("DEPRECATION")
      val updated = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
      val cache = SoundCache(context.cacheDir, updated)
      launch { player.stream(cache) }
      for (sound in SynthSound.entries) {
        try {
          val path = cache.file(sound).path
          withContext(Dispatchers.Main) {
            val id = pool.load(path, 1)
            if (id == 0) Log.w(TAG, "Cannot load $sound") else synth[sound] = id
          }
        } catch (error: IOException) {
          Log.w(TAG, "Cannot cache $sound", error)
        }
      }
    }
  }

  override fun meow(voice: Meow, volume: Float) {
    // Keep a single voice above the pops. Each recording already has its own pitch.
    stopMeow()
    meowStream = pool.play(meows.getValue(voice), volume, volume, 1, 0, 1f)
  }

  override fun stopMeow() {
    if (meowStream != 0) pool.stop(meowStream)
    meowStream = 0
  }

  override fun play(sound: SynthSound, volume: Float, rate: Float) {
    val id = synth[sound] ?: return
    pool.play(id, volume, volume, 0, 0, rate)
  }

  override fun release() {
    scope.cancel()
    pool.release()
  }

  private companion object {
    const val TAG = "CatMergeAudio"
    const val MAX_STREAMS = 8
  }
}
