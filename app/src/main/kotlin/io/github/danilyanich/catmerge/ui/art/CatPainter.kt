package io.github.danilyanich.catmerge.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import io.github.danilyanich.catmerge.game.CatTier
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The expressions of every cat. */
internal enum class CatFace {
  Idle,
  Blink,
  Surprised,
  Happy,
  Worried,
  Sleepy,
  Yawn,
  Expectant,
}

/**
 * How far the drawing of a cat reaches beyond its radius (the tall sphynx ears plus the outline).
 * Sprites use it for their size.
 */
internal const val CAT_DRAWING_EXTENT = 1.56f

/** Positions in units of the cat radius around the center; y points down like on the screen. */
private class CatFrame(val center: Offset, val r: Float) {
  fun p(x: Float, y: Float) = Offset(center.x + x * r, center.y + y * r)

  fun len(value: Float) = value * r

  fun circle(x: Float, y: Float, radius: Float) = Path().apply { addOval(Rect(p(x, y), len(radius))) }

  fun oval(x: Float, y: Float, radiusX: Float, radiusY: Float, path: Path = Path()) =
    path.apply {
      rewind()
      addOval(Rect(p(x - radiusX, y - radiusY), p(x + radiusX, y + radiusY)))
    }

  /** A point at [degrees] clockwise from straight up, at [distance] from the center. */
  fun polar(degrees: Float, distance: Float): Offset {
    val radians = degrees * PI.toFloat() / 180f
    return p(sin(radians) * distance, -cos(radians) * distance)
  }
}

/** One line weight for every cat: it grows slowly with the size, like a sticker outline. */
private fun lineWidth(r: Float) = 1.6f + 0.022f * r

/** Face geometry, shared by the static body layer and the changing face layer. */
private val faces = CatTier.entries.map { FaceGeometry(it.look) }
private class FaceGeometry(look: CatLook) {
  val scale = look.faceScale
  val eyeX = (if (look.isKitten) 0.36f else 0.34f) * scale
  val eyeY =
    when {
      look.isKitten -> 0.04f
      look.pattern == FurPattern.Fluffy -> -0.01f
      else -> -0.03f
    } * scale
  val eyeRadius = (if (look.isKitten) 0.19f else 0.15f) * look.eyeScale * scale
  val noseY =
    when {
      look.isKitten -> 0.22f
      look.pattern == FurPattern.Fluffy -> 0.13f
      else -> 0.16f
    } * scale
  val mouthY = noseY + 0.085f * scale
}

// ---------------------------------------------------------------------------------------------
// Body: everything that never changes. Sprites cache this layer.
// ---------------------------------------------------------------------------------------------

/** Draws the ears, the fur with its pattern, the outline, the whiskers, and the nose. */
internal fun DrawScope.drawCatBody(tier: CatTier, center: Offset, r: Float) {
  val look = tier.look
  val frame = CatFrame(center, r)
  val face = faces[tier.ordinal]
  val head = headPath(look, frame)
  val leftEar = earPath(look, frame, side = -1, inner = false)
  val rightEar = earPath(look, frame, side = 1, inner = false)

  if (look.pattern == FurPattern.Mane) drawMane(look, frame)

  drawPath(leftEar, look.leftEar)
  drawPath(rightEar, look.rightEar)
  drawPath(earPath(look, frame, side = -1, inner = true), look.innerEar)
  drawPath(earPath(look, frame, side = 1, inner = true), look.innerEar)

  drawPath(head, look.fur)
  clipPath(head) {
    drawPattern(look, frame)
    look.muzzle?.let { drawMuzzle(it, frame, face) }
    // Soft light from the top left gives every cat some volume.
    drawCircle(
      brush =
        Brush.radialGradient(
          0f to Color.White.copy(alpha = 0.22f),
          0.4f to Color.Transparent,
          1f to Color.Black.copy(alpha = 0.16f),
          center = frame.p(-0.32f, -0.38f),
          radius = frame.len(1.75f),
        ),
      radius = frame.len(1.1f),
      center = center,
    )
  }

  val stroke = Stroke(width = lineWidth(r), join = StrokeJoin.Round)
  if (look.pattern == FurPattern.Mane) {
    drawPath(head, look.outline.copy(alpha = 0.6f), style = Stroke(width = lineWidth(r) * 0.7f))
  } else {
    val ears = Path().apply { op(leftEar, rightEar, PathOperation.Union) }
    drawPath(Path().apply { op(head, ears, PathOperation.Union) }, look.outline, style = stroke)
  }

  drawBlush(look, frame, face)
  look.whiskers?.let { drawWhiskers(it, frame, face) }
  drawNose(look, frame, face)
}

private fun headPath(look: CatLook, frame: CatFrame): Path =
  when (look.pattern) {
    FurPattern.Fluffy -> scallopedPath(frame, lobes = 22, inner = 0.95f, outer = 1.07f)
    FurPattern.Mane -> frame.circle(0f, 0f, look.faceScale)
    else -> frame.circle(0f, 0f, 1f)
  }

/** Only a twitch needs these paths. The cached fur, markings and shading stay in place. */
internal class Twitch(tier: CatTier, radius: Float) {
  private val look = tier.look
  private val frame = CatFrame(Offset.Zero, radius)
  private val head = headPath(look, frame)
  private val stroke = Stroke(width = lineWidth(radius), join = StrokeJoin.Round)
  private val mane = look.pattern == FurPattern.Mane
  private val ears = listOf(-1, 1).map { side ->
    earPath(look, frame, side, false) to earPath(look, frame, side, true)
  }

  fun draw(scope: DrawScope, left: Float, right: Float, body: DrawScope.() -> Unit) = with(scope) {
    // The lion's round ears sit on its mane. Cover the originals with the mane first.
    if (mane) drawMane(look, frame)
    ears.forEachIndexed { index, (outer, inner) ->
      val side = if (index == 0) -1 else 1
      val angle = if (index == 0) -left else right
      rotate(angle * 19f, frame.polar(38f * side, if (mane) 0.5f else 0.8f)) {
        drawPath(outer, if (index == 0) look.leftEar else look.rightEar)
        if (!mane) drawPath(outer, look.outline, style = stroke)
        drawPath(inner, look.innerEar)
      }
    }
    clipPath(head) { body() }
    if (!mane) drawPath(head, look.outline, style = stroke)
  }
}

/** A circle with bumps all around, like fluffy fur or a mane. */
private fun scallopedPath(frame: CatFrame, lobes: Int, inner: Float, outer: Float): Path {
  val step = 360f / lobes
  return Path().apply {
    val start = frame.polar(0f, inner)
    moveTo(start.x, start.y)
    for (index in 0 until lobes) {
      val control = frame.polar(step * (index + 0.5f), outer)
      val end = frame.polar(step * (index + 1), inner)
      quadraticTo(control.x, control.y, end.x, end.y)
    }
    close()
  }
}

private fun earPath(look: CatLook, frame: CatFrame, side: Int, inner: Boolean): Path {
  if (look.earShape == EarShape.Round) {
    val (angle, distance, radius) =
      if (look.pattern == FurPattern.Mane) Triple(42f, 0.68f, 0.2f) else Triple(44f, 0.88f, 0.27f)
    val center = frame.polar(angle * side, if (inner) distance - 0.03f else distance)
    return Path().apply { addOval(Rect(center, frame.len(if (inner) radius * 0.55f else radius))) }
  }

  val (angle, halfBase, tip) =
    when (look.earShape) {
      EarShape.Big -> Triple(40f, 26f, 1.48f)
      EarShape.Small -> Triple(40f, 16f, 1.24f)
      else -> Triple(38f, 21f, if (look.isKitten) 1.4f else 1.35f)
    }
  val baseHalf = if (inner) halfBase * 0.55f else halfBase
  val baseDistance = if (inner) 0.9f else 0.86f
  val tipDistance = if (inner) tip - 0.14f else tip
  val center = angle * side
  val base1 = frame.polar(center - baseHalf, baseDistance)
  val base2 = frame.polar(center + baseHalf, baseDistance)
  val top = frame.polar(center, tipDistance)
  // A slightly rounded tip looks softer than a sharp point.
  val near1 = lerp(base1, top, 0.82f)
  val near2 = lerp(base2, top, 0.82f)
  return Path().apply {
    moveTo(base1.x, base1.y)
    lineTo(near1.x, near1.y)
    quadraticTo(top.x, top.y, near2.x, near2.y)
    lineTo(base2.x, base2.y)
    close()
  }
}

private fun DrawScope.drawMane(look: CatLook, frame: CatFrame) {
  val mane = scallopedPath(frame, lobes = 14, inner = 0.9f, outer = 1.12f)
  drawPath(
    mane,
    Brush.radialGradient(
      0.55f to look.patternColor,
      1f to look.patternColor2,
      center = frame.center,
      radius = frame.len(1.05f),
    ),
  )
  // Short strokes give the mane some texture.
  val tuft = Stroke(width = frame.len(0.035f), cap = StrokeCap.Round)
  for (index in 0 until 14) {
    val angle = index * 360f / 14 + 360f / 28
    val from = frame.polar(angle, 0.8f)
    val to = frame.polar(angle, 0.96f)
    drawLine(look.patternColor2.copy(alpha = 0.55f), from, to, strokeWidth = tuft.width, cap = StrokeCap.Round)
  }
  drawPath(mane, look.outline, style = Stroke(width = lineWidth(frame.r), join = StrokeJoin.Round))
}

private fun DrawScope.drawPattern(look: CatLook, frame: CatFrame) {
  when (look.pattern) {
    FurPattern.Tabby -> drawTabbyStripes(look.patternColor, frame)
    FurPattern.Tiger -> drawTigerStripes(look, frame)
    FurPattern.SiamesePoints ->
      drawCircle(
        brush =
          Brush.radialGradient(
            0f to look.patternColor.copy(alpha = 0.95f),
            0.5f to look.patternColor.copy(alpha = 0.78f),
            1f to Color.Transparent,
            center = frame.p(0f, 0.14f),
            radius = frame.len(0.6f),
          ),
        radius = frame.len(0.62f),
        center = frame.p(0f, 0.14f),
      )
    FurPattern.Tuxedo -> drawPath(tuxedoBlaze(frame), look.patternColor)
    FurPattern.Calico -> drawCalicoPatches(look, frame)
    FurPattern.Wrinkles -> drawWrinkles(look.patternColor, frame)
    FurPattern.Fluffy -> drawFurTufts(look.patternColor, frame)
    FurPattern.None,
    FurPattern.Mane -> Unit
  }
}

private fun DrawScope.drawTabbyStripes(color: Color, frame: CatFrame) {
  // The "M" on the forehead.
  for (x in listOf(-0.22f, 0f, 0.22f)) {
    val top = if (x == 0f) -1f else -0.94f
    drawPath(
      Path().apply {
        moveTo(frame.p(x - 0.065f, top))
        lineTo(frame.p(x + 0.065f, top))
        lineTo(frame.p(x + 0.015f, -0.6f))
        lineTo(frame.p(x - 0.015f, -0.6f))
        close()
      },
      color,
    )
  }
  // Two stripes on each cheek.
  val stroke = Stroke(width = frame.len(0.075f), cap = StrokeCap.Round)
  for (side in listOf(-1f, 1f)) {
    drawPath(curve(frame, side * 1.04f, -0.04f, side * 0.84f, -0.08f, side * 0.68f, 0f), color, style = stroke)
    drawPath(curve(frame, side * 1.04f, 0.2f, side * 0.86f, 0.15f, side * 0.72f, 0.22f), color, style = stroke)
  }
}

private fun DrawScope.drawTigerStripes(look: CatLook, frame: CatFrame) {
  val black = look.patternColor
  // White spots above the eyes.
  for (side in listOf(-1f, 1f)) drawPath(frame.oval(side * 0.3f, -0.3f, 0.14f, 0.085f), look.patternColor2)
  drawPath(wedge(frame, 0f, -1.04f, 0f, -0.6f, 0.22f), black)
  drawPath(wedge(frame, -0.36f, -0.98f, -0.2f, -0.64f, 0.15f), black)
  drawPath(wedge(frame, 0.36f, -0.98f, 0.2f, -0.64f, 0.15f), black)
  for (side in listOf(-1f, 1f)) {
    drawPath(wedge(frame, side * 1.06f, -0.2f, side * 0.62f, -0.1f, 0.17f), black)
    drawPath(wedge(frame, side * 1.06f, 0.08f, side * 0.6f, 0.13f, 0.19f), black)
    drawPath(wedge(frame, side * 1.02f, 0.38f, side * 0.68f, 0.36f, 0.15f), black)
  }
}

private fun tuxedoBlaze(frame: CatFrame) =
  Path().apply {
    moveTo(frame.p(0f, -0.42f))
    cubicTo(frame.p(0.12f, -0.15f), frame.p(0.42f, 0.05f), frame.p(0.5f, 0.4f))
    cubicTo(frame.p(0.55f, 0.72f), frame.p(0.35f, 1.08f), frame.p(0f, 1.08f))
    cubicTo(frame.p(-0.35f, 1.08f), frame.p(-0.55f, 0.72f), frame.p(-0.5f, 0.4f))
    cubicTo(frame.p(-0.42f, 0.05f), frame.p(-0.12f, -0.15f), frame.p(0f, -0.42f))
    close()
  }

private fun DrawScope.drawCalicoPatches(look: CatLook, frame: CatFrame) {
  rotate(-20f, pivot = frame.p(-0.55f, -0.62f)) { drawPath(frame.oval(-0.55f, -0.62f, 0.56f, 0.44f), look.patternColor) }
  rotate(15f, pivot = frame.p(0.62f, -0.5f)) { drawPath(frame.oval(0.62f, -0.5f, 0.42f, 0.48f), look.patternColor2) }
  drawPath(frame.oval(0.86f, 0.42f, 0.26f, 0.23f), look.patternColor)
  drawPath(frame.oval(-0.74f, 0.74f, 0.24f, 0.2f), look.patternColor2)
}

private fun DrawScope.drawWrinkles(color: Color, frame: CatFrame) {
  val stroke = Stroke(width = frame.len(0.035f), cap = StrokeCap.Round)
  listOf(-0.74f, -0.62f, -0.5f).forEachIndexed { index, y ->
    val half = 0.3f - index * 0.05f
    drawPath(curve(frame, -half, y + 0.03f, 0f, y - 0.05f, half, y + 0.03f), color, style = stroke)
  }
}

private fun DrawScope.drawFurTufts(color: Color, frame: CatFrame) {
  val stroke = Stroke(width = frame.len(0.03f), cap = StrokeCap.Round)
  for (side in listOf(-1f, 1f)) {
    drawPath(curve(frame, side * 0.86f, 0.3f, side * 0.74f, 0.38f, side * 0.62f, 0.5f), color, style = stroke)
    drawPath(curve(frame, side * 0.8f, 0.52f, side * 0.66f, 0.6f, side * 0.54f, 0.7f), color, style = stroke)
    drawPath(curve(frame, side * 0.2f, -0.82f, side * 0.26f, -0.7f, side * 0.24f, -0.58f), color, style = stroke)
  }
}

private fun DrawScope.drawMuzzle(color: Color, frame: CatFrame, face: FaceGeometry) {
  val s = face.scale
  for (side in listOf(-1f, 1f)) drawPath(frame.oval(side * 0.1f * s, face.noseY + 0.1f * s, 0.15f * s, 0.12f * s), color)
  drawPath(frame.oval(0f, face.noseY + 0.25f * s, 0.12f * s, 0.08f * s), color)
}

private fun DrawScope.drawBlush(look: CatLook, frame: CatFrame, face: FaceGeometry) {
  val s = face.scale
  val alpha = if (look.fur.luminance() < 0.2f) 0.5f else 0.38f
  for (side in listOf(-1f, 1f)) {
    drawPath(frame.oval(side * 0.47f * s, face.noseY + 0.08f * s, 0.11f * s, 0.065f * s), BlushPink.copy(alpha = alpha))
  }
}

private fun DrawScope.drawWhiskers(color: Color, frame: CatFrame, face: FaceGeometry) {
  val s = face.scale
  val y = face.noseY
  val width = lineWidth(frame.r) * 0.55f
  for (side in listOf(-1f, 1f)) {
    val root = frame.p(side * 0.25f * s, y + 0.07f * s)
    for ((tipX, tipY) in listOf(0.97f to -0.06f, 1f to 0.08f, 0.94f to 0.22f)) {
      drawLine(color, root, frame.p(side * tipX * s, y + tipY * s), strokeWidth = width, cap = StrokeCap.Round)
    }
  }
}

private fun DrawScope.drawNose(look: CatLook, frame: CatFrame, face: FaceGeometry) {
  val s = face.scale
  val y = face.noseY
  val nose =
    Path().apply {
      moveTo(frame.p(-0.09f * s, y))
      quadraticTo(frame.p(0f, y - 0.025f * s), frame.p(0.09f * s, y))
      lineTo(frame.p(0.02f * s, y + 0.075f * s))
      quadraticTo(frame.p(0f, y + 0.09f * s), frame.p(-0.02f * s, y + 0.075f * s))
      close()
    }
  drawPath(nose, look.nose)
  drawCircle(Color.White.copy(alpha = 0.45f), radius = frame.len(0.022f * s), center = frame.p(-0.03f * s, y + 0.015f * s))
}

// ---------------------------------------------------------------------------------------------
// Face: eyes, brows, and mouth change with the expression, so they draw fresh every frame.
// ---------------------------------------------------------------------------------------------

/** Draws the eyes, the brows, and the mouth for [face]. */
internal fun DrawScope.drawCatFace(tier: CatTier, center: Offset, r: Float, face: CatFace, path: Path, gaze: Offset) {
  val look = tier.look
  val frame = CatFrame(center, r)
  val geometry = faces[tier.ordinal]
  val line = Stroke(width = lineWidth(r) * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)

  for (side in listOf(-1f, 1f)) {
    val eye = frame.p(side * geometry.eyeX, geometry.eyeY)
    val e = frame.len(geometry.eyeRadius)
    when (face) {
      CatFace.Idle -> drawOpenEye(look, eye, e, pupilScale = 1f, gaze = gaze, r = r)
      CatFace.Worried -> {
        drawOpenEye(look, eye, e, pupilScale = 0.9f, gaze = Offset(0f, -0.2f), r = r)
        val inner = Offset(eye.x - side * 0.75f * e, eye.y - 1.8f * e)
        val outer = Offset(eye.x + side * 0.85f * e, eye.y - 1.35f * e)
        drawLine(look.featureLine, outer, inner, strokeWidth = line.width, cap = StrokeCap.Round)
      }
      CatFace.Surprised -> drawOpenEye(look, eye, e * 1.18f, pupilScale = 0.6f, gaze = Offset.Zero, r = r)
      CatFace.Expectant -> {
        drawOpenEye(look, eye, e * 1.15f, pupilScale = 1.1f, gaze = Offset(0f, -0.13f), r = r)
        drawCircle(Color.White, e * 0.22f, eye + Offset(0.35f, -0.45f) * e)
      }
      CatFace.Yawn,
      CatFace.Blink,
      CatFace.Sleepy -> drawPath(path.eyeArc(eye, e, bulgeDown = true), look.featureLine, style = line)
      CatFace.Happy -> drawPath(path.eyeArc(eye, e, bulgeDown = false), look.featureLine, style = line)
    }
  }
  drawMouth(look, frame, geometry, face, line, path)
}

private fun DrawScope.drawOpenEye(look: CatLook, center: Offset, e: Float, pupilScale: Float, gaze: Offset, r: Float) {
  drawCircle(look.eye, radius = e, center = center)
  val pupilWidth = e * 0.95f * pupilScale
  val pupilHeight = e * 1.45f * pupilScale
  val pupilCenter = center + gaze * e
  drawOval(
    color = Pupil,
    topLeft = pupilCenter - Offset(pupilWidth / 2, pupilHeight / 2),
    size = Size(pupilWidth, pupilHeight),
  )
  drawCircle(look.outline, radius = e, center = center, style = Stroke(width = lineWidth(r) * 0.6f))
  drawCircle(Color.White, radius = e * 0.32f, center = center + Offset(-0.32f * e, -0.42f * e))
  drawCircle(Color.White.copy(alpha = 0.8f), radius = e * 0.13f, center = center + Offset(0.35f * e, 0.35f * e))
}

/** A closed eye: bulging down for blinking and sleeping, bulging up for a happy smile. */
private fun Path.eyeArc(center: Offset, e: Float, bulgeDown: Boolean): Path =
  apply {
    rewind()
    val edgeY = if (bulgeDown) -0.1f * e else 0.35f * e
    val controlY = if (bulgeDown) 0.9f * e else -0.75f * e
    moveTo(center.x - e, center.y + edgeY)
    quadraticTo(center.x, center.y + controlY, center.x + e, center.y + edgeY)
  }

private fun DrawScope.drawMouth(look: CatLook, frame: CatFrame, geometry: FaceGeometry, face: CatFace, line: Stroke, path: Path) {
  path.rewind()
  val s = geometry.scale
  val y = geometry.mouthY
  when (face) {
    CatFace.Expectant,
    CatFace.Happy -> {
      val mouth =
        path.apply {
          moveTo(frame.p(-0.15f * s, y))
          quadraticTo(frame.p(0f, y + 0.34f * s), frame.p(0.15f * s, y))
          quadraticTo(frame.p(0f, y + 0.06f * s), frame.p(-0.15f * s, y))
          close()
        }
      drawPath(mouth, MouthDark)
      clipPath(mouth) {
        drawPath(frame.oval(0f, y + 0.15f * s, 0.075f * s, 0.055f * s, path), Tongue)
      }
    }
    CatFace.Yawn -> {
      drawPath(frame.oval(0f, y + 0.17f * s, 0.14f * s, 0.18f * s, path), MouthDark)
      drawPath(frame.oval(0f, y + 0.27f * s, 0.09f * s, 0.055f * s, path), Tongue)
    }
    CatFace.Surprised -> drawPath(frame.oval(0f, y + 0.09f * s, 0.065f * s, 0.085f * s, path), MouthDark)
    CatFace.Worried ->
      drawPath(
        path.apply {
          moveTo(frame.p(-0.14f * s, y + 0.08f * s))
          cubicTo(frame.p(-0.07f * s, y + 0.01f * s), frame.p(-0.03f * s, y + 0.01f * s), frame.p(0f, y + 0.06f * s))
          cubicTo(frame.p(0.03f * s, y + 0.11f * s), frame.p(0.07f * s, y + 0.11f * s), frame.p(0.14f * s, y + 0.04f * s))
        },
        look.featureLine,
        style = line,
      )
    CatFace.Idle,
    CatFace.Blink,
    CatFace.Sleepy ->
      drawPath(
        path.apply {
          moveTo(frame.p(-0.14f * s, y + 0.03f * s))
          quadraticTo(frame.p(-0.07f * s, y + 0.1f * s), frame.p(0f, y))
          quadraticTo(frame.p(0.07f * s, y + 0.1f * s), frame.p(0.14f * s, y + 0.03f * s))
        },
        look.featureLine,
        style = line,
      )
  }
}

// ---------------------------------------------------------------------------------------------
// Small path helpers
// ---------------------------------------------------------------------------------------------

private fun Path.moveTo(point: Offset) = moveTo(point.x, point.y)

private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)

private fun Path.quadraticTo(control: Offset, end: Offset) = quadraticTo(control.x, control.y, end.x, end.y)

private fun Path.cubicTo(control1: Offset, control2: Offset, end: Offset) =
  cubicTo(control1.x, control1.y, control2.x, control2.y, end.x, end.y)

/** A quadratic curve from (x1, y1) through the control point (cx, cy) to (x2, y2), in cat units. */
private fun curve(frame: CatFrame, x1: Float, y1: Float, cx: Float, cy: Float, x2: Float, y2: Float) =
  Path().apply {
    moveTo(frame.p(x1, y1))
    quadraticTo(frame.p(cx, cy), frame.p(x2, y2))
  }

/** A stripe that starts [width] wide at (x1, y1) and ends in a point at (x2, y2), in cat units. */
private fun wedge(frame: CatFrame, x1: Float, y1: Float, x2: Float, y2: Float, width: Float): Path {
  val start = frame.p(x1, y1)
  val end = frame.p(x2, y2)
  val direction = end - start
  val length = direction.getDistance()
  val normal = Offset(-direction.y / length, direction.x / length) * (frame.len(width) / 2)
  return Path().apply {
    moveTo(start + normal)
    quadraticTo(lerp(start, end, 0.5f) + normal * 0.7f, end)
    quadraticTo(lerp(start, end, 0.5f) - normal * 0.7f, start - normal)
    close()
  }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

private val BlushPink = Color(0xFFFF8FA3)
private val Pupil = Color(0xFF1F1A1C)
private val MouthDark = Color(0xFF5B2A2E)
private val Tongue = Color(0xFFF08A9A)
