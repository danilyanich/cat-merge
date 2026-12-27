package io.github.danilyanich.catmerge.audio

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE

/** Each APK update gets fresh WAVs. Only this cache owns the sounds directory. */
internal class SoundCache(cacheDir: File, updated: Long) {
  private val root = File(cacheDir, "sounds")
  private val folder = File(root, updated.toString())

  init {
    root.listFiles()?.filter { it.isDirectory && it != folder }?.forEach { it.deleteRecursively() }
  }

  fun file(sound: SynthSound) = cached("${sound.fileName}.wav") { SoundSynth.wav(SoundSynth.render(sound)) }

  fun music(part: Part): ShortArray {
    val bytes = cached("${part.name}.pcm") {
      val buffer = ByteBuffer.allocate(MusicSynth.LENGTH * 2).order(ByteOrder.LITTLE_ENDIAN)
      buffer.asShortBuffer().put(MusicSynth.render(part))
      buffer.array()
    }.readBytes()
    if (bytes.size != MusicSynth.LENGTH * 2) return MusicSynth.render(part)
    val samples = ShortArray(MusicSynth.LENGTH)
    ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples)
    return samples
  }

  private fun cached(name: String, render: () -> ByteArray): File {
    val target = File(folder, name)
    if (target.isFile) return target
    Files.createDirectories(folder.toPath())
    val partial = File.createTempFile(name, ".partial", folder)
    try {
      partial.writeBytes(render())
      Files.move(partial.toPath(), target.toPath(), ATOMIC_MOVE)
    } finally {
      partial.delete()
    }
    return target
  }
}
