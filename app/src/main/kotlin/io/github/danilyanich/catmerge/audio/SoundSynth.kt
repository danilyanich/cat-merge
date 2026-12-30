package io.github.danilyanich.catmerge.audio

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** The sounds that the game synthesizes itself, so they need no recordings. */
internal enum class SynthSound(val fileName: String) {
  Button("button"),
  Purr("purr"),
  /** A soft "plip" when a cat leaves the dropper. */
  Drop("drop"),
  /** A soft thump when a dropped cat lands. */
  Land("land"),
  /** A bubble pop at every merge. */
  Pop("pop"),
  Twinkle("twinkle"),
  /** A rising fanfare for a lion. */
  Chime("chime"),
  /** Two falling notes when a cat stays above the yarn line. */
  UhOh("uh_oh"),
  Relief("relief"),
  /** A slow falling melody when the cats fall asleep. */
  Lullaby("lullaby"),
}

/**
 * Synthesizes short mono sounds as 16-bit PCM. Pure Kotlin, so JVM tests can check every sound.
 * The random noise uses a fixed seed, so every build produces the same sounds.
 */
internal object SoundSynth {

  const val SAMPLE_RATE = 44_100

  fun render(sound: SynthSound): ShortArray =
    when (sound) {
      SynthSound.Button -> toPcm(sweep(0.075, from = 520.0, to = 760.0, decay = 0.014), peak = 0.42)
      SynthSound.Purr -> toPcm(purr(), peak = 0.65)
      SynthSound.Drop -> toPcm(sweep(0.08, from = 900.0, to = 450.0, decay = 0.022), peak = 0.55)
      SynthSound.Land -> toPcm(thump(), peak = 0.75)
      SynthSound.Pop -> toPcm(pop(), peak = 0.8)
      SynthSound.Twinkle -> toPcm(melody(listOf(659.25, 987.77), spacing = 0.095, decay = 0.13, length = 0.52), peak = 0.65)
      SynthSound.Chime -> toPcm(melody(listOf(C5, E5, G5, C6), spacing = 0.12, decay = 0.35, length = 1.1), peak = 0.8)
      SynthSound.UhOh -> toPcm(melody(listOf(E5, C5), spacing = 0.2, decay = 0.18, length = 0.6), peak = 0.5)
      SynthSound.Relief -> toPcm(sweep(0.35, from = 410.0, to = 820.0, decay = 0.075), peak = 0.5)
      // Leave space for the music fade and the last queued AudioTrack buffer.
      SynthSound.Lullaby -> ShortArray(samples(0.25)) +
        toPcm(melody(listOf(G4, E4, C4), spacing = 0.32, decay = 0.6, length = 1.7), peak = 0.7)
    }

  /** Wraps PCM samples in a WAV file (RIFF, mono, 16 bit). */
  fun wav(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
    val dataSize = samples.size * 2
    val header =
      ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray())
        putInt(36 + dataSize)
        put("WAVE".toByteArray())
        put("fmt ".toByteArray())
        putInt(16) // Size of the format chunk.
        putShort(1) // PCM.
        putShort(1) // Mono.
        putInt(sampleRate)
        putInt(sampleRate * 2) // Bytes per second.
        putShort(2) // Bytes per sample frame.
        putShort(16) // Bits per sample.
        put("data".toByteArray())
        putInt(dataSize)
      }
    val data = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
    samples.forEach { data.putShort(it) }
    return ByteArrayOutputStream(44 + dataSize).apply {
      write(header.array())
      write(data.array())
    }.toByteArray()
  }

  /** A sine whose frequency glides exponentially from [from] to [to] hertz while it fades out. */
  private fun sweep(seconds: Double, from: Double, to: Double, decay: Double): DoubleArray {
    val count = samples(seconds)
    val out = DoubleArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / SAMPLE_RATE
      val frequency = from * exp(ln(to / from) * t / seconds)
      phase += 2 * PI * frequency / SAMPLE_RATE
      out[i] = (sin(phase) + 0.2 * sin(2 * phase)) * envelope(t, attack = 0.002, decay = decay)
    }
    return out
  }

  /** A soft rumble with a pulsing breath and a smooth attack and release. */
  private fun purr(): DoubleArray {
    val noise = Random(23)
    var breath = 0.0
    var lower = 0.0
    var upper = 0.0
    return DoubleArray(samples(0.8)) { i ->
      val t = i.toDouble() / SAMPLE_RATE
      val air = noise.nextDouble(-1.0, 1.0)
      breath += 0.06 * (air - breath)
      // Difference of two low passes, with corners near 1 and 4 kHz.
      lower += 0.133 * (air - lower)
      upper += 0.434 * (air - upper)
      val pulse = 2 * PI * 25 * t + 0.35 * sin(2 * PI * 2 * t)
      val rumble = sin(5 * pulse) + 0.4 * sin(8 * pulse)
      val swell = minOf(1.0, t / 0.08, (0.8 - t) / 0.14)
      val rasp = (upper - lower) * maxOf(0.0, sin(pulse))
      (rumble + 1.8 * breath + rasp) * (0.58 + 0.42 * sin(pulse)) * swell
    }
  }

  /** A bubble pop: a quick upward glide plus a tiny click. */
  private fun pop(): DoubleArray {
    val out = sweep(0.09, from = 380.0, to = 1100.0, decay = 0.025)
    val noise = Random(7)
    for (i in 0 until samples(0.005)) out[i] += (noise.nextDouble() * 2 - 1) * 0.25 * (1 - i / samples(0.005).toDouble())
    return out
  }

  /** A low, soft thump with a puff of filtered noise. */
  private fun thump(): DoubleArray {
    val out = sweep(0.14, from = 150.0, to = 70.0, decay = 0.04)
    val noise = Random(11)
    var filtered = 0.0
    for (i in out.indices) {
      val t = i.toDouble() / SAMPLE_RATE
      filtered += 0.08 * ((noise.nextDouble() * 2 - 1) - filtered) // A simple one-pole low-pass filter.
      out[i] += filtered * 1.2 * envelope(t, attack = 0.001, decay = 0.02)
      out[i] += 0.36 * sin(2 * PI * 1100 * t) * envelope(t, attack = 0.001, decay = 0.009)
    }
    return out
  }

  /** Bell-like notes, one after another, that ring out and overlap. */
  private fun melody(notes: List<Double>, spacing: Double, decay: Double, length: Double): DoubleArray {
    val out = DoubleArray(samples(length))
    notes.forEachIndexed { index, frequency ->
      val start = samples(index * spacing)
      for (i in start until out.size) {
        val t = (i - start).toDouble() / SAMPLE_RATE
        val phase = 2 * PI * frequency * t
        val bell = sin(phase) + 0.35 * sin(2 * phase) + 0.15 * sin(3 * phase)
        out[i] += bell * envelope(t, attack = 0.004, decay = decay)
      }
    }
    // A short fade at the very end avoids a click when the sound stops.
    val fade = samples(0.03)
    for (i in 0 until fade) out[out.size - 1 - i] *= i.toDouble() / fade
    return out
  }

  private fun envelope(t: Double, attack: Double, decay: Double): Double =
    if (t < attack) t / attack else exp(-(t - attack) / decay)

  /** Scales the signal so its loudest sample reaches [peak] of full scale. */
  private fun toPcm(signal: DoubleArray, peak: Double): ShortArray {
    val loudest = signal.maxOf { abs(it) }.coerceAtLeast(1e-9)
    val gain = peak * Short.MAX_VALUE / loudest
    return ShortArray(signal.size) { (signal[it] * gain).roundToInt().toShort() }
  }

  private fun samples(seconds: Double) = (seconds * SAMPLE_RATE).roundToInt()

  private const val C4 = 261.63
  private const val E4 = 329.63
  private const val G4 = 392.0
  private const val C5 = 523.25
  private const val E5 = 659.25
  private const val G5 = 783.99
  private const val C6 = 1046.5
}
