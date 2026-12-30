package io.github.danilyanich.catmerge.ui.game

import io.github.danilyanich.catmerge.game.Cat
import io.github.danilyanich.catmerge.game.CatView
import io.github.danilyanich.catmerge.ui.art.CatFace
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/** How long a freshly merged cat smiles. */
internal const val HAPPY_SECONDS = 0.9

/** A cat that rests this long falls asleep. */
internal const val SLEEP_AFTER_SECONDS = 10.0

/** A cat that falls faster than this (units per second) looks surprised. */
internal const val SURPRISED_FALL_SPEED = 5f

private const val BLINK_SECONDS = 0.14

/** A cat that holds the pile above the yarn needs to stand out even if it just merged. */
internal fun catFace(
  cat: CatView,
  time: Double,
  inDanger: Boolean,
  isGameOver: Boolean,
  idleTime: Double = time,
  relieved: Boolean = false,
  landing: Boolean = false,
  anticipating: Boolean = false,
  startled: Boolean = false,
): CatFace =
  when {
    isGameOver -> CatFace.Sleepy
    inDanger -> CatFace.Worried
    cat.origin == Cat.Origin.Merged && time - cat.bornAt < HAPPY_SECONDS -> CatFace.Happy
    cat.vy < -SURPRISED_FALL_SPEED -> CatFace.Surprised
    landing -> CatFace.Blink
    anticipating -> CatFace.Expectant
    relieved -> CatFace.Happy
    startled -> CatFace.Surprised
    !cat.restingSince.isNaN() && time - cat.restingSince > SLEEP_AFTER_SECONDS -> CatFace.Sleepy
    isBlinking(cat.id, idleTime) -> CatFace.Blink
    else -> CatFace.Idle
  }

/** Every cat blinks briefly every 3 to 5.5 seconds, each one at its own rhythm. */
private fun blinkPeriod(seed: Int) = 3.0 + (seed * GOLDEN_RATIO_FRACTION % 1.0) * 2.5
private fun blinkPhase(seed: Int, time: Double, period: Double) = (time + (seed * 1.37 % period)) % period

internal fun isBlinking(seed: Int, time: Double) = blinkPhase(seed, time, blinkPeriod(seed)) < BLINK_SECONDS

/** Time of the next eye change, either closing or opening. */
internal fun nextBlinkAt(seed: Int, time: Double): Double {
  val period = blinkPeriod(seed)
  val phase = blinkPhase(seed, time, period)
  return time + (if (phase < BLINK_SECONDS) BLINK_SECONDS else period) - phase
}

private const val GOLDEN_RATIO_FRACTION = 0.6180339887

/** How long a freshly merged cat pops. */
internal const val POP_SECONDS = 0.6f

/** How long a landing squash lasts. */
internal const val SQUASH_SECONDS = 0.35f

/** Scale of a freshly merged cat: it pops up from small, overshoots a little, and settles at 1. */
internal fun popScale(age: Float): Float {
  if (age >= POP_SECONDS) return 1f
  val progress = (age / POP_SECONDS).coerceAtLeast(0f).toDouble()
  // The "elastic out" easing curve.
  val elastic = 2.0.pow(-10 * progress) * sin((progress * 10 - 0.75) * (2 * PI / 3)) + 1
  return 0.55f + 0.45f * elastic.toFloat()
}

/** Width factor of a cat that landed [age] seconds ago; [strength] from 0 to 1 comes from the impact speed. */
internal fun squashX(age: Float, strength: Float): Float = 1f + 0.7f * squashAmount(age, strength)

/** Height factor of a cat that landed [age] seconds ago: flatter first, then a small bounce back. */
internal fun squashY(age: Float, strength: Float): Float = 1f - squashAmount(age, strength)

private fun squashAmount(age: Float, strength: Float): Float {
  if (age < 0f || age >= SQUASH_SECONDS) return 0f
  return strength.coerceIn(0f, 1f) * 0.16f * exp(-age * 14f) * cos(age * 30f)
}
