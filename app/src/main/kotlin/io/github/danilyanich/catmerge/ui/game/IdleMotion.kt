package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.Offset
import io.github.danilyanich.catmerge.ui.art.CatFace
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Reuse the same pose for every frame of this cat's life. */
internal class IdleMotion {
  var gaze = Offset.Zero
    private set
  var left = 0f
    private set
  var right = 0f
    private set
  var stretch = 0f
    private set

  fun reset() {
    gaze = Offset.Zero
    left = 0f
    right = 0f
    stretch = 0f
  }

  /** Different periods and offsets keep the eyes, ears and occasional gestures independent. */
  fun update(seed: Int, clock: Double, face: CatFace, target: Offset, angle: Float): CatFace {
    reset()
    val cycle = (clock + seed * 13.737) / 26.0
    val age = (cycle % 1.0) * 26.0
    if (age < 0.9) {
      val wave = sin(PI * age / 0.9).toFloat()
      when (cycle.toInt() % 3) {
        0 -> {
          stretch = wave * 0.045f
          return if (wave > 0.32f) CatFace.Yawn else face
        }
        1 -> {
          // A slow wind-up, a short sneeze and a quick return.
          stretch = when {
            age < 0.4 -> 0.05f * sin(PI * age / 0.4).toFloat()
            age < 0.65 -> -0.1f * sin(PI * (age - 0.4) / 0.25).toFloat()
            else -> 0f
          }
          return if (age in 0.34..0.66) CatFace.Blink else face
        }
        else -> {
          stretch = wave * 0.085f
          return if (wave > 0.5f) CatFace.Happy else face
        }
      }
    }

    left = flick((clock + seed * 3.17) % 8.3)
    right = flick((clock + seed * 5.41) % 10.7)
    val watch = (clock + seed * 2.71) % 4.9
    if (target != Offset.Zero && watch < 1.65 && face == CatFace.Idle) {
      // Rotate the gaze back into the cat's frame, even when the cat is upside down.
      val direction = target / target.getDistance().coerceAtLeast(1f)
      val c = cos(angle)
      val s = sin(angle)
      val weight = minOf(1.0, watch * 6, (1.65 - watch) * 6).toFloat()
      gaze = Offset(
        (direction.x * c - direction.y * s) * 0.36f,
        (direction.x * s + direction.y * c) * 0.23f,
      ) * weight
    }
    return face
  }

  private fun flick(age: Double) = if (age < 0.26) sin(PI * age / 0.26).toFloat() else 0f
}
