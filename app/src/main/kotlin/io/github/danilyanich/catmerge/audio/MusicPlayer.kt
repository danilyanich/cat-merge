package io.github.danilyanich.catmerge.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.io.IOException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/** A single worker owns the track from creation through release. */
internal class MusicPlayer {
  val mode = MutableStateFlow(MusicMode.Off)

  suspend fun stream(cache: SoundCache) {
    mode.first { it != MusicMode.Off }
    val parts = Part.entries.associateWith {
      try {
        cache.music(it)
      } catch (_: IOException) {
        MusicSynth.render(it)
      }
    }
    val mixer = MusicMixer(parts)
    val buffer = ShortArray(512)
    val format = AudioFormat.Builder()
      .setSampleRate(MusicSynth.RATE)
      .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
      .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
      .build()
    val minBytes = AudioTrack.getMinBufferSize(MusicSynth.RATE, format.channelMask, format.encoding)
    if (minBytes <= 0) return
    try {
      val track = AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setAudioFormat(format)
        .setTransferMode(AudioTrack.MODE_STREAM)
        .setBufferSizeInBytes(maxOf(minBytes, buffer.size * 4))
        .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_POWER_SAVING)
        .build()
      try {
        while (currentCoroutineContext().isActive) {
          mode.first { it != MusicMode.Off }
          track.play()
          while (currentCoroutineContext().isActive && (mode.value != MusicMode.Off || !mixer.silent)) {
            mixer.fill(buffer, mode.value)
            var offset = 0
            while (offset < buffer.size) {
              val written = track.write(buffer, offset, buffer.size - offset)
              if (written <= 0) {
                Log.w("CatMergeAudio", "Music write failed: $written")
                return
              }
              offset += written
            }
          }
          track.stop()
        }
      } finally {
        track.release()
      }
    } catch (error: UnsupportedOperationException) {
      Log.w("CatMergeAudio", "Music output unavailable", error)
    } catch (error: IllegalStateException) {
      currentCoroutineContext().ensureActive()
      Log.w("CatMergeAudio", "Music playback stopped", error)
    }
  }
}
