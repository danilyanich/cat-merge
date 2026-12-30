package io.github.danilyanich.catmerge.ui.gallery

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.art.CatFace
import kotlin.math.PI
import kotlin.math.abs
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
  var reactionAge = 1f
    private set
  private var active = false
  var lean = 0f
    private set
  val happy get() = active || smile > 0f
  val moving get() = happy || reactionAge < REACTION_SECONDS || hearts.isNotEmpty() || abs(lean) > 0.001f
  val squash get() = active && distance >= STROKE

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
    if (reactionAge >= REACTION_SECONDS) reactionAge = 0f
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
    if (poke) reactionAge = 0f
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
    reactionAge += seconds
    lean += (target - lean) * (1f - exp(-seconds * 15f))
    for (heart in hearts) heart.age += seconds
    hearts.removeAll { it.age >= 0.8f }
  }

  private companion object {
    const val STROKE = 0.055f
  }
}

/** Lift and sway are fractions of the portrait width. A tap and a long stroke use the same pose. */
internal data class PetPose(
  val lift: Float = 0f,
  val sway: Float = 0f,
  val angle: Float = 0f,
  val squash: Float = 0f,
  val leftEar: Float = 0f,
  val rightEar: Float = 0f,
  val face: CatFace = CatFace.Happy,
)

private const val REACTION_SECONDS = 0.64f
private val Still = PetPose()

internal fun lands(tier: CatTier, before: Float, after: Float): Boolean {
  fun crosses(time: Float) = before < time && after >= time
  return when (tier) {
    CatTier.BLACK_KITTEN -> crosses(REACTION_SECONDS / 2) || crosses(REACTION_SECONDS)
    CatTier.GINGER_TABBY, CatTier.TIGER -> crosses(REACTION_SECONDS)
    else -> crosses(0.15f)
  }
}

internal fun petPose(tier: CatTier, age: Float): PetPose {
  if (age >= REACTION_SECONDS) return Still
  val phase = age * PI / REACTION_SECONDS
  val wave = sin(phase).toFloat()
  val wobble = sin(phase * 4).toFloat() * wave
  return when (tier) {
    CatTier.BLACK_KITTEN -> PetPose(lift = 0.075f * abs(sin(phase * 2)).toFloat())
    CatTier.WHITE_KITTEN -> PetPose(sway = 0.045f * wave, angle = -0.22f * wave, face = CatFace.Blink)
    CatTier.GRAY_TABBY -> PetPose(angle = 0.33f * wobble)
    CatTier.GINGER_TABBY -> PetPose(lift = 0.085f * wave, angle = 0.1f * wave)
    CatTier.SIAMESE -> PetPose(angle = 0.32f * wave, face = CatFace.Expectant)
    CatTier.TUXEDO -> PetPose(squash = 0.15f * wave, angle = -0.09f * wave)
    CatTier.CALICO -> PetPose(sway = 0.065f * wobble, angle = -0.16f * wobble)
    CatTier.SPHYNX -> PetPose(leftEar = wave + 0.5f * wobble, rightEar = wave - 0.5f * wobble)
    CatTier.PERSIAN -> PetPose(squash = 0.055f * wave, face = CatFace.Blink)
    CatTier.TIGER -> PetPose(lift = 0.12f * wave * wave, squash = -0.07f * wave)
    CatTier.LION -> PetPose(lift = 0.035f * wave, squash = -0.08f * wave)
  }
}
