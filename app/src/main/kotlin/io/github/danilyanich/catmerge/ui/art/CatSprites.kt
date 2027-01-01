package io.github.danilyanich.catmerge.ui.art

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch
import io.github.danilyanich.catmerge.ui.drawing.Print
import io.github.danilyanich.catmerge.ui.drawing.printDispatcher
import kotlinx.coroutines.withContext

/** One size per level. A live draw can only look up finished layers. Only the standalone previews
 * print synchronously, including the unfolded strokes in the study of the original sheets. */
internal class CatSprites(private val first: FirstCats? = null, private val unfolded: Boolean = false) {
  private val entries = Array(CatTier.entries.size) { mutableStateOf(first?.get(CatTier.entries[it])) }
  private val previews = if (first == null) arrayOfNulls<Sprite>(CatTier.entries.size) else null

  fun sprite(tier: CatTier, radius: Float): Sprite {
    if (previews == null) return checkNotNull(entries[tier.ordinal].value)
    val cached = previews[tier.ordinal]
    if (cached?.radius == radius) return cached
    return Sprite(tier.drawing, radius, unfolded).also { previews[tier.ordinal] = it }
  }

  /** A restart can leave the largest, most expensive layers from the previous round. */
  fun releaseAbove(last: CatTier) {
    if (first == null) return
    for (tier in CatTier.entries) {
      if (tier > last) entries[tier.ordinal].value = first[tier]
    }
  }

  /** Publish all the expressions together. Only canvases that read this level need to redraw. */
  suspend fun prepare(tier: CatTier, radius: Float, faces: List<CatFace> = CatFace.entries) {
    if (first == null || radius <= 0f) return
    val entry = entries[tier.ordinal]
    // The tablet's largest cat is ~360 px in radius. Larger windows can scale that print.
    val target = radius.coerceAtMost(384f)
    val current = checkNotNull(entry.value)
    if (current.radius == target && current.hasFaces(faces)) return
    entry.value = if (first[tier].radius == target) first[tier] else withContext(printDispatcher) {
      val cat = tier.drawing
      Sprite(cat, target, faces = faces) { origin, sketch ->
        val layer = sketch().print(origin, target / cat.radius)
        // Ask RenderThread to start the large texture uploads before the next frame needs them.
        if (layer.image.width * layer.image.height >= 128 * 128) layer.image.prepareToDraw()
        layer
      }
    }
  }
}

@Composable
internal fun portraitSprites(tier: CatTier, radius: Float): CatSprites {
  val first = LocalFirstCats.current
  val sprites = remember(first, tier) { CatSprites(first) }
  LaunchedEffect(sprites, radius) { sprites.prepare(tier, radius, listOf(CatFace.Happy)) }
  return sprites
}

/** The starter pack and the full-size painter supply the same parts in the same order. Only
 * the painter evaluates [sketch]. A finished sprite is read-only, even on the first blink. */
internal fun interface CatPrinter {
  fun print(origin: Offset, sketch: () -> PencilSketch): Print
}

internal class Sprite(
  private val cat: CatDrawing,
  val radius: Float,
  unfolded: Boolean = false,
  faces: List<CatFace> = CatFace.entries,
  printer: CatPrinter = CatPrinter { origin, sketch -> sketch().print(origin, radius / cat.radius) },
) {
  private val scale = radius / cat.radius
  private val back = cat.behind?.let { printer.print(cat.center) { PencilSketch(cat.grain) { it(unfolded) } } }
  private val left = printer.print(cat.center) { PencilSketch(cat.grain, cat.leftEar.draw) }
  private val right = printer.print(cat.center) { PencilSketch(cat.grain, cat.rightEar.draw) }
  private val body = printer.print(cat.center) { PencilSketch(cat.grain, cat.body) }
  private val eyes = arrayOfNulls<Pair<Print, Print>>(CatFace.entries.size)
  private val mouths = arrayOfNulls<Print>(CatFace.entries.size)

  init {
    for (face in faces) {
      val lids = if (face == CatFace.Surprised) CatFace.Idle else face
      val lips = if (cat.angular || face == CatFace.Blink || face == CatFace.Sleepy) CatFace.Idle else face
      val pair = eyes[lids.ordinal] ?: Pair(
        printer.print(cat.leftEye.center) { cat.eyeSketch(cat.leftEye, -1, lids) },
        printer.print(cat.rightEye.center) { cat.eyeSketch(cat.rightEye, 1, lids) },
      )
      val mouth = mouths[lips.ordinal] ?: printer.print(cat.center) { cat.mouthSketch(lips) }
      eyes[lids.ordinal] = pair
      eyes[face.ordinal] = pair
      mouths[lips.ordinal] = mouth
      mouths[face.ordinal] = mouth
    }
  }

  fun hasFaces(faces: List<CatFace>) = faces.all { eyes[it.ordinal] != null && mouths[it.ordinal] != null }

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

    val pair = checkNotNull(eyes[face.ordinal])
    val look = when (face) {
      CatFace.Idle -> gaze
      CatFace.Expectant -> Offset(0f, -0.25f)
      else -> Offset.Zero
    }
    drawEye(cat.leftEye, pair.first, look, face)
    drawEye(cat.rightEye, pair.second, look, face)

    val mouth = checkNotNull(mouths[face.ordinal])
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
  val sprite = sprites.sprite(tier, radius)
  withTransform({
    translate(center.x, center.y)
    if (scaleX != 1f || scaleY != 1f) scale(scaleX, scaleY, pivot = Offset(0f, pivotY * radius))
    if (angle != 0f) rotate(-angle * RADIANS_TO_DEGREES, pivot = Offset.Zero)
    if (sprite.radius != radius) {
      val ratio = radius / sprite.radius
      scale(ratio, ratio, Offset.Zero)
    }
  }) {
    if (layer != CatLayer.Front) sprite.drawBack(this, leftEar, rightEar, silhouette)
    if (layer != CatLayer.Back) sprite.drawFront(this, face, gaze, silhouette)
  }
}

private const val RADIANS_TO_DEGREES = (180.0 / Math.PI).toFloat()
