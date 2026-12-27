package io.github.danilyanich.catmerge.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import io.github.danilyanich.catmerge.R
import java.io.IOException
import kotlinx.coroutines.*

/** Android playback for synthesized cues and the two CC0 recordings in CREDITS.md. */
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

  private val meows = listOf(pool.load(context, R.raw.meow_soft, 1), pool.load(context, R.raw.meow_young, 1))
  private val synth = mutableMapOf<SynthSound, Int>()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val player = MusicPlayer()

  override fun music(mode: MusicMode) {
    player.mode.value = mode
  }

  init {
    pool.setOnLoadCompleteListener { _, id, status ->
      if (status != 0) Log.w(TAG, "Sound $id failed to load: $status")
    }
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

  override fun meow(volume: Float, rate: Float) {
    pool.play(meows.random(), volume, volume, 1, 0, rate)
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
