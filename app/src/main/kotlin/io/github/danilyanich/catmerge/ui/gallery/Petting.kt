package io.github.danilyanich.catmerge.ui.gallery

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

/** One independent gesture per portrait. Positions are fractions of its width and height. */
internal class Petting {
  class Heart(val x: Float, val y: Float, var age: Float = 0f)

  val hearts = mutableListOf<Heart>()
  private var distance = 0f
  private var nextHeart = 0f
  private var target = 0f
  private var smile = 0f
  private var hopAge = 1f
  private var active = false
  var lean = 0f
    private set
  val happy get() = active || smile > 0f
  val moving get() = happy || hopAge < 0.32f || hearts.isNotEmpty() || kotlin.math.abs(lean) > 0.001f
  val squash get() = active && distance >= STROKE
  val hop get() = if (hopAge < 0.32f) sin(hopAge * Math.PI / 0.32).toFloat() else 0f

  fun begin() {
    active = true
    distance = 0f
    nextHeart = STROKE
  }

  /** Returns true while a moving finger strokes the cat. */
  fun move(x: Float, y: Float, dx: Float, dy: Float): Boolean {
    if (!active || (dx == 0f && dy == 0f)) return false
    distance += hypot(dx, dy)
    if (distance < STROKE || x !in 0f..1f || y !in 0f..1f) return false
    target = (x - 0.5f) * 2
    if (distance >= nextHeart) {
      nextHeart = distance + 0.11f
      if (hearts.size >= 16) hearts.removeAt(0)
      hearts += Heart(x, y)
    }
    return true
  }

  /** A short touch without a stroke is a poke. */
  fun end(durationMillis: Long): Boolean {
    val poke = active && distance < STROKE && durationMillis < 350
    if (poke) hopAge = 0f
    smile = 0.65f
    cancel()
    return poke
  }

  fun cancel() {
    active = false
    target = 0f
  }

  fun advance(seconds: Float) {
    smile -= seconds
    hopAge += seconds
    lean += (target - lean) * (1f - exp(-seconds * 15f))
    for (heart in hearts) heart.age += seconds
    hearts.removeAll { it.age >= 0.8f }
  }

  private companion object {
    const val STROKE = 0.055f
  }
}
