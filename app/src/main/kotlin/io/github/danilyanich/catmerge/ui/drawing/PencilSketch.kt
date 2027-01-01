package io.github.danilyanich.catmerge.ui.drawing

import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.DiscretePathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers

// Leave the other core of a small phone free for gameplay. All background printing shares this queue.
internal val printDispatcher = Dispatchers.Default.limitedParallelism(1)

/** A transparent, tightly cropped print. [offset] places it relative to the chosen registration point. */
internal class Print(val image: ImageBitmap, val offset: Offset)

/**
 * One layer of a drawing. Paths use SVG coordinates on the sheet. Colors are RGB, and pressure
 * controls the deposit of pigment. The same paths can be printed at any size. Each layer has its
 * own grain so a moving piece carries its texture with it.
 */
internal class PencilSketch(private val grain: Float = 0.6f, draw: PencilSketch.() -> Unit) {
  private val bounds = RectF()
  private val marks = mutableListOf<Mark>()

  init {
    draw()
  }

  fun fill(rgb: Int, path: String, pressure: Float = 1f) =
    mark(rgb, path, pressure, width = 0f, angle = null)

  /** One pencil mark, including the faint, broken edges on both sides of the lead. */
  fun line(rgb: Int, width: Float, path: String, pressure: Float = 1f) =
    mark(rgb, path, pressure, width, angle = null)

  /** A patch of overlapping strokes. [angle] is clockwise from the horizontal. */
  fun shade(rgb: Int, path: String, angle: Int, width: Float, pressure: Float = 1f) =
    mark(rgb, path, pressure, width, angle)

  private fun mark(rgb: Int, data: String, pressure: Float, width: Float, angle: Int?) {
    val path = PathParser.createPathFromPathData(data)
    val box = RectF()
    @Suppress("DEPRECATION") // The one-argument overload needs API 36.
    path.computeBounds(box, true)
    val margin = if (angle == null) width + 2f else 2f
    bounds.union(box.left - margin, box.top - margin, box.right + margin, box.bottom + margin)
    marks += Mark(path, box, rgb, pressure, width, angle)
  }

  /** Long strokes on paper and cardboard get their grain from the paper. Subdividing each
   * sweep into tiny fragments, as on the fur, stalls the first frame of a screen. */
  fun printSurface(scale: Float) = print(Offset.Zero, scale, Finish.Surface)

  /** A small software bitmap avoids large GPU stencil buffers for the temporary outlines. */
  fun printBase(scale: Float) = print(Offset.Zero, scale, Finish.Base)

  fun print(origin: Offset, scale: Float) = print(origin, scale, Finish.Pencil)

  private enum class Finish { Base, Surface, Pencil }

  private fun print(origin: Offset, scale: Float, finish: Finish): Print {
    val left = floor((bounds.left - origin.x) * scale) - 2
    val top = floor((bounds.top - origin.y) * scale) - 2
    val width = ceil((bounds.right - origin.x) * scale - left).toInt() + 2
    val height = ceil((bounds.bottom - origin.y) * scale - top).toInt() + 2
    val image = ImageBitmap(width, height)
    val canvas = Canvas(image.asAndroidBitmap())
    canvas.withTranslation(-left, -top) {
      scale(scale, scale)
      translate(-origin.x, -origin.y)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
      }
      if (finish == Finish.Base) {
        for (mark in marks) mark.drawBase(this, paint)
      } else {
        val random = Random(31 * origin.x.toInt() + origin.y.toInt())
        for (mark in marks) mark.draw(this, paint, random, scale, finish == Finish.Pencil)
      }
    }
    if (finish != Finish.Base) addPaperGrain(canvas, scale, grain)
    return Print(image, Offset(left, top))
  }
}

private val softEdge = DiscretePathEffect(2.1f, 0.86f)
private val lead = DiscretePathEffect(2.7f, 0.44f)

private class Mark(
  val path: Path,
  val box: RectF,
  val rgb: Int,
  val pressure: Float,
  val width: Float,
  val angle: Int?,
) {
  fun drawBase(canvas: Canvas, paint: Paint) {
    paint.color = rgb
    paint.alpha = (pressure * if (angle == null) 255 else 208).roundToInt()
    paint.style = if (angle == null && width > 0) Paint.Style.STROKE else Paint.Style.FILL
    paint.strokeWidth = width
    canvas.drawPath(path, paint)
  }

  fun draw(canvas: Canvas, paint: Paint, random: Random, scale: Float, roughHatching: Boolean) {
    paint.color = rgb
    paint.pathEffect = null
    if (angle != null || width == 0f) {
      paint.style = Paint.Style.FILL
      paint.alpha = (pressure * if (angle == null) 255 else 86).roundToInt()
      canvas.drawPath(path, paint)
      if (angle != null) canvas.withClip(path) {
        if (roughHatching) paint.pathEffect = softEdge
        hatch(this, paint, random, angle)
      }
    } else {
      // Hairlines need a little more lead on the smallest pictures.
      val weight = maxOf(width, minOf(1.24f / scale, 6f))
      paint.style = Paint.Style.STROKE
      paint.strokeWidth = weight * 1.45f
      paint.pathEffect = softEdge
      paint.alpha = (pressure * 90).roundToInt()
      canvas.drawPath(path, paint)
      paint.strokeWidth = weight * 0.88f
      paint.pathEffect = lead
      paint.alpha = (pressure * 237).roundToInt()
      canvas.drawPath(path, paint)
    }
  }

  private fun hatch(canvas: Canvas, paint: Paint, random: Random, degrees: Int) {
    canvas.translate(box.centerX(), box.centerY())
    canvas.rotate(degrees.toFloat())
    val span = hypot(box.width(), box.height()) * 0.5f
    val sweep = Path()
    paint.style = Paint.Style.STROKE
    var y = -span
    while (y < span) {
      // A wrist moves in short, slightly curved runs. A return pass only covers part of a run.
      val bend = (random.nextFloat() - 0.5f) * width * 2.4f
      val drift = (random.nextFloat() - 0.5f) * span * 0.22f
      val start = -span * (0.32f + random.nextFloat() * 0.86f)
      val end = span * (0.32f + random.nextFloat() * 0.86f)
      sweep.rewind()
      sweep.moveTo(start, y - drift)
      sweep.quadTo(0f, y + bend, end, y + drift)
      paint.strokeWidth = width * (0.38f + 0.7f * random.nextFloat())
      paint.alpha = (pressure * (50 + random.nextInt(113))).roundToInt()
      canvas.drawPath(sweep, paint)
      paint.strokeWidth *= 0.28f
      paint.alpha = (pressure * 54).roundToInt()
      canvas.drawPath(sweep, paint)
      y += width * (0.19f + 0.32f * random.nextFloat())
    }
  }
}

/** A repeatable paper surface. Shallow dents collect pigment. High fibers leave little white gaps. */
private val paper by lazy {
  val side = 256
  val rng = Random(187)
  val fibers = FloatArray(side * side) { rng.nextFloat() }
  val pixels = IntArray(fibers.size) { i ->
    val height = fibers[i] * 0.62f + fibers[(i + 1) % fibers.size] * 0.21f +
      fibers[(i + side) % fibers.size] * 0.17f
    val peak = ((height - 0.39f) * 1.72f).coerceIn(0f, 1f)
    if (peak > 0) ((255 * peak * peak).toInt() shl 24) or 0xFFFCF5
    else (((0.39f - height) * 76).toInt() shl 24) or 0x493227
  }
  createBitmap(side, side).apply { setPixels(pixels, 0, side, 0, 0, side, side) }
}

/** Build the fibers on the startup worker before the wallpaper needs its first dot. */
internal fun preparePaper() = paper.prepareToDraw()

/** A faint repeat of the same fibers on the uncolored parts of the sheet. */
internal val paperGrain by lazy {
  ShaderBrush(ImageShader(paper.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

private fun addPaperGrain(canvas: Canvas, scale: Float, strength: Float) {
  val pitch = maxOf(0.95f, scale * (0.65f + 0.65f * strength))
  val texture = BitmapShader(paper, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
  texture.setLocalMatrix(Matrix().apply { setScale(pitch, pitch) })
  val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
    shader = texture
    alpha = (255 * strength * (scale * 1.55f).coerceIn(0.2f, 1f)).roundToInt()
    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
  }
  canvas.drawPaint(paint)
}
