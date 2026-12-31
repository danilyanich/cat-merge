package io.github.danilyanich.catmerge.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch
import io.github.danilyanich.catmerge.ui.drawing.Print
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** The stage, bubble and portraits each keep one size per level. Only the art study unfolds the
 * very long marks that extend into neighboring drawings on the original pages. */
internal class CatSprites(private val unfolded: Boolean = false) {
  private val entries = arrayOfNulls<Sprite>(CatTier.entries.size)

  private fun cached(tier: CatTier, radius: Float) =
    entries[tier.ordinal]?.takeIf { abs(it.radius - radius) < 0.5f }

  fun sprite(tier: CatTier, radius: Float): Sprite =
    cached(tier, radius) ?: Sprite(tier.drawing, radius, unfolded).also { entries[tier.ordinal] = it }

  /** Only the printing runs on a worker. Reads, publication and expression changes stay on the
   * UI thread. A draw that got there first keeps its own sprite and any faces it has made. */
  suspend fun prepare(tier: CatTier, radius: Float) {
    val previous = entries[tier.ordinal]
    if (cached(tier, radius) != null) return
    val sprite = withContext(Dispatchers.Default) { Sprite(tier.drawing, radius, unfolded) }
    if (entries[tier.ordinal] === previous) entries[tier.ordinal] = sprite
  }
}

/** Print the expensive pencil work once. Each ear turns about its own root. Expressions only
 * need small transparent pieces, shared by every cat of the same level. */
internal class Sprite(private val cat: CatDrawing, val radius: Float, unfolded: Boolean) {
  private val scale = radius / cat.radius
  private val back = cat.behind?.let { PencilSketch(cat.grain) { it(unfolded) }.print(cat.center, scale) }
  private val left = PencilSketch(cat.grain, cat.leftEar.draw).print(cat.center, scale)
  private val right = PencilSketch(cat.grain, cat.rightEar.draw).print(cat.center, scale)
  private val body = PencilSketch(cat.grain, cat.body).print(cat.center, scale)
  private val eyes = arrayOfNulls<Pair<Print, Print>>(CatFace.entries.size)
  private val mouths = arrayOfNulls<Print>(CatFace.entries.size)

  fun drawBack(scope: DrawScope, l: Float, r: Float, tint: ColorFilter?) = with(scope) {
    back?.let { drawImage(it.image, it.offset, colorFilter = tint) }
    rotate(-l * 19f, (cat.leftEar.pivot - cat.center) * scale) {
      drawImage(left.image, left.offset, colorFilter = tint)
    }
    rotate(r * 19f, (cat.rightEar.pivot - cat.center) * scale) {
      drawImage(right.image, right.offset, colorFilter = tint)
    }
  }

  fun drawFront(scope: DrawScope, face: CatFace, gaze: Offset, tint: ColorFilter?) = with(scope) {
    drawImage(body.image, body.offset, colorFilter = tint)
    if (tint != null) return@with

    val lids = if (face == CatFace.Surprised) CatFace.Idle else face
    val pair = eyes[lids.ordinal] ?: Pair(
      cat.eyeSketch(cat.leftEye, -1, lids).print(cat.leftEye.center, scale),
      cat.eyeSketch(cat.rightEye, 1, lids).print(cat.rightEye.center, scale),
    ).also { eyes[lids.ordinal] = it }
    val look = when (face) {
      CatFace.Idle -> gaze
      CatFace.Expectant -> Offset(0f, -0.25f)
      else -> Offset.Zero
    }
    drawEye(cat.leftEye, pair.first, look, face)
    drawEye(cat.rightEye, pair.second, look, face)

    val lips = if (cat.angular || face == CatFace.Blink || face == CatFace.Sleepy) CatFace.Idle else face
    val mouth = mouths[lips.ordinal] ?: cat.mouthSketch(lips).print(cat.center, scale)
      .also { mouths[lips.ordinal] = it }
    if (cat.angular) {
      // The large, nested triangles are the mouth itself. Keep all the little marks inside them.
      val height = when (face) {
        CatFace.Happy -> 0.58f
        CatFace.Surprised -> 1.09f
        CatFace.Expectant -> 0.82f
        CatFace.Worried -> 0.72f
        CatFace.Yawn -> 1.14f
        else -> 1f
      }
      val pivot = (Offset(cat.mouth.x.toFloat(), cat.mouth.y.toFloat()) - cat.center) * scale
      withTransform({ scale(1f, height, pivot) }) { drawImage(mouth.image, mouth.offset) }
    } else {
      drawImage(mouth.image, mouth.offset)
    }
  }

  private fun DrawScope.drawEye(eye: Eye, print: Print, gaze: Offset, face: CatFace) {
    val point = (eye.center - cat.center + gaze * eye.w.toFloat()) * scale
    val zoom = when (face) {
      CatFace.Surprised -> 1.35f
      CatFace.Expectant -> 1.16f
      else -> 1f
    }
    if (zoom == 1f) drawImage(print.image, point + print.offset)
    else withTransform({ scale(zoom, zoom, point) }) { drawImage(print.image, point + print.offset) }
  }
}

/** In the pile, even the longest ear goes behind the neighboring faces. */
internal enum class CatLayer { Back, Front, Both }

/**
 * [angle] is counterclockwise in radians, like the physics world. Squash and stretch use the
 * screen axes. [pivotY] is in radii below the center: 0 for a pop, 1 for a landing.
 */
internal fun DrawScope.drawCat(
  sprites: CatSprites,
  tier: CatTier,
  center: Offset,
  radius: Float,
  angle: Float = 0f,
  face: CatFace = CatFace.Idle,
  scaleX: Float = 1f,
  scaleY: Float = 1f,
  pivotY: Float = 0f,
  gaze: Offset = Offset.Zero,
  leftEar: Float = 0f,
  rightEar: Float = 0f,
  silhouette: ColorFilter? = null,
  layer: CatLayer = CatLayer.Both,
) {
  withTransform({
    translate(center.x, center.y)
    if (scaleX != 1f || scaleY != 1f) scale(scaleX, scaleY, pivot = Offset(0f, pivotY * radius))
    rotate(-angle * RADIANS_TO_DEGREES, pivot = Offset.Zero)
  }) {
    val sprite = sprites.sprite(tier, radius)
    if (layer != CatLayer.Front) sprite.drawBack(this, leftEar, rightEar, silhouette)
    if (layer != CatLayer.Back) sprite.drawFront(this, face, gaze, silhouette)
  }
}

private const val RADIANS_TO_DEGREES = (180.0 / Math.PI).toFloat()
