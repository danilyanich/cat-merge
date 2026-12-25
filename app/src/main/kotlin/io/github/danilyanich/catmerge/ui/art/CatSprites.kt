package io.github.danilyanich.catmerge.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.danilyanich.catmerge.game.CatTier
import kotlin.math.abs
import kotlin.math.ceil

/**
 * Renders the body layer of every cat level once per size and keeps the bitmap. The body holds the
 * expensive parts (gradients, clipped patterns, outlines); drawing a cached bitmap is cheap even on
 * the modest GPU of the tablet. One instance serves one size per level, so the stage, the next-cat
 * bubble, and the gallery each keep their own instance.
 */
internal class CatSprites {

  private class Entry(val radius: Float, val bitmap: ImageBitmap)

  private val entries = arrayOfNulls<Entry>(CatTier.entries.size)

  /** The body bitmap for [tier] at [radius] pixels; its center is the center of the cat. */
  fun body(tier: CatTier, radius: Float): ImageBitmap {
    val entry = entries[tier.ordinal]
    if (entry != null && abs(entry.radius - radius) < 0.5f) return entry.bitmap
    return render(tier, radius).also { entries[tier.ordinal] = Entry(radius, it) }
  }

  private fun render(tier: CatTier, radius: Float): ImageBitmap {
    val half = ceil(radius * CAT_DRAWING_EXTENT).toInt() + 2
    val bitmap = ImageBitmap(half * 2, half * 2)
    CanvasDrawScope().draw(PixelDensity, LayoutDirection.Ltr, Canvas(bitmap), Size(half * 2f, half * 2f)) {
      drawCatBody(tier, Offset(half.toFloat(), half.toFloat()), radius)
    }
    return bitmap
  }

  private companion object {
    /** Sprites draw in raw pixels. */
    val PixelDensity = Density(1f)
  }
}

/**
 * Draws a whole cat: the body from [sprites] (or as vectors when [sprites] is null) and the face on top.
 *
 * @param angle rotation in radians, counterclockwise like the physics world.
 */
internal fun DrawScope.drawCat(
  sprites: CatSprites?,
  tier: CatTier,
  center: Offset,
  radius: Float,
  angle: Float = 0f,
  face: CatFace = CatFace.Idle,
) {
  withTransform({
    translate(center.x, center.y)
    // Compose rotates clockwise for positive degrees, because the screen y points down.
    rotate(-angle * RADIANS_TO_DEGREES, pivot = Offset.Zero)
  }) {
    if (sprites != null) {
      val body = sprites.body(tier, radius)
      drawImage(body, topLeft = Offset(-body.width / 2f, -body.height / 2f))
    } else {
      drawCatBody(tier, Offset.Zero, radius)
    }
    drawCatFace(tier, Offset.Zero, radius, face)
  }
}

private const val RADIANS_TO_DEGREES = (180.0 / Math.PI).toFloat()
