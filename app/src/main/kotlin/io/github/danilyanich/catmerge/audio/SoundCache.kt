package io.github.danilyanich.catmerge.audio

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE

/** Each APK update gets fresh WAVs. Only this cache owns the sounds directory. */
internal class SoundCache(cacheDir: File, updated: Long) {
  private val root = File(cacheDir, "sounds")
  private val folder = File(root, updated.toString())

  init {
    root.listFiles()?.filter { it.isDirectory && it != folder }?.forEach { it.deleteRecursively() }
  }

  fun file(sound: SynthSound): File {
    val target = File(folder, "${sound.fileName}.wav")
    if (target.isFile) return target
    Files.createDirectories(folder.toPath())
    val partial = File.createTempFile(sound.fileName, ".partial", folder)
    try {
      partial.writeBytes(SoundSynth.wav(SoundSynth.render(sound)))
      Files.move(partial.toPath(), target.toPath(), ATOMIC_MOVE)
    } finally {
      partial.delete()
    }
    return target
  }
}
