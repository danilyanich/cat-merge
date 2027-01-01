package io.github.danilyanich.catmerge.ui.drawing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.ui.art.PAPER
import io.github.danilyanich.catmerge.ui.art.ROSE
import io.github.danilyanich.catmerge.ui.theme.OCHRE
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import io.github.danilyanich.catmerge.ui.theme.UMBER
import kotlin.random.Random
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Place the registration point of a cropped drawing at [at]. */
internal fun DrawScope.drawPrint(print: Print, at: Offset = Offset.Zero, alpha: Float = 1f) {
  drawImage(print.image, print.offset + at, alpha = alpha)
}

/** A control, cushion or sunburst. A tap can bring up a control while its print is in the queue. */
internal class SurfacePrint(val side: Int, val width: Float, val sketch: () -> PencilSketch) {
  private val lock = Mutex()
  var image by mutableStateOf<Print?>(null)
    private set

  suspend fun prepare() = lock.withLock {
    if (image == null && side > 0) {
      image = withContext(printDispatcher) {
        sketch().printSurface(side / width).also { it.image.prepareToDraw() }
      }
    }
  }
}

@Composable
internal fun Modifier.surface(surface: SurfacePrint): Modifier {
  val preview = LocalInspectionMode.current
  if (!preview) LaunchedEffect(surface) { surface.prepare() }
  return drawWithCache {
    if (size.isEmpty()) return@drawWithCache onDrawBehind {}
    if (preview) {
      val print = surface.sketch().printSurface(size.width / surface.width)
      return@drawWithCache onDrawBehind { drawPrint(print) }
    }
    // The parent can constrain a button below its requested size. Limit the temporary print
    // even on tablets, where the cushion can span more than a thousand pixels.
    val ready = surface.image
    val side = if (ready == null) minOf(128f, size.width) else surface.side.toFloat()
    val print = ready ?: surface.sketch().printBase(side / surface.width)
    val fit = size.width / side
    onDrawBehind {
      if (fit == 1f) drawPrint(print) else scale(fit, Offset.Zero) { drawPrint(print) }
    }
  }
}

/** Print once at the measured size. A change to a child or an animated transform reuses the print. */
internal fun Modifier.sketch(width: Float, grain: Float = 0.6f, draw: PencilSketch.(height: Float) -> Unit) =
  drawWithCache {
    if (size.isEmpty()) return@drawWithCache onDrawBehind {}
    val scale = size.width / width
    val print = PencilSketch(grain) { draw(size.height / scale) }.printSurface(scale)
    onDrawBehind { drawPrint(print) }
  }

/** Hand-sized pencil dots. Only three small prints are needed, even on a large tablet. */
internal fun Modifier.wallpaper() = drawWithCache {
  val gap = 58.dp.toPx()
  val dots = listOf(
    "M2 0 Q0 -7 -5 -3 Q-8 2 -3 5 Q3 7 5 1 L4 -3",
    "M-3 -4 Q3 -7 5 -2 Q7 3 2 5 Q-5 5 -5 1 L-3 -5",
    "M4 -2 Q1 -6 -3 -4 Q-7 -1 -4 3 Q0 6 4 3 L4 -3",
  ).mapIndexed { index, path ->
    PencilSketch {
      val color = if (index == 1) ROSE else OCHRE
      shade(color, path, -40 + index * 36, 2.5f, 0.24f)
      line(color, 1.7f, path, 0.25f)
    }.printSurface(gap / 92f)
  }
  val random = Random(31)
  val rows = (size.height / gap).toInt()
  val columns = (size.width / gap).toInt()
  val spots = buildList {
    for (row in 0..rows) {
      for (column in 0..columns) {
        val x = column + (row % 2) * 0.5f + random.nextFloat() * 0.18f - 0.09f
        val y = row + 0.4f + random.nextFloat() * 0.18f
        add(dots.random(random) to Offset(x * gap, y * gap))
      }
    }
  }
  onDrawBehind {
    drawRect(RoomWall)
    drawRect(paperGrain, alpha = 0.46f)
    for ((dot, at) in spots) drawPrint(dot, at)
  }
}

internal const val LOCKED_PAPER = 0xF5E7D7

internal fun printSheet(size: IntSize, index: Int, color: Int, doubleEdge: Boolean = false): Print {
  val draw = sheet(index, color, doubleEdge)
  val scale = size.width / 320f
  return PencilSketch(0.45f) { draw(size.height / scale) }.printSurface(scale)
}

/** Show the sheet's paper immediately. Add the pencil edges at the measured size, even if the
 * last row of the gallery lost a pixel to rounding. Read the result only in the draw phase. */
@Composable
internal fun Modifier.paperSheet(index: Int = 0, doubleEdge: Boolean = false): Modifier {
  if (LocalInspectionMode.current) return sketch(320f, 0.45f, sheet(index, PAPER, doubleEdge))
  var measured by remember { mutableStateOf(IntSize.Zero) }
  var paper by remember(index, doubleEdge, measured) { mutableStateOf<Print?>(null) }
  LaunchedEffect(index, doubleEdge, measured) {
    val size = measured
    if (size.width <= 0 || size.height <= 0) return@LaunchedEffect
    paper = withContext(printDispatcher) {
      printSheet(size, index, PAPER, doubleEdge).also { it.image.prepareToDraw() }
    }
  }
  return onSizeChanged { measured = it }.drawBehind {
    val print = paper
    if (print == null) drawRoundRect(Color(0xFF000000.toInt() or PAPER), cornerRadius = CornerRadius(size.width / 12))
    else drawPrint(print)
  }
}

/** A second trip around a sheet never follows the first one exactly. Vary the four corners
 * independently. The interior stays clear of hatching so the portraits and numbers stand out. */
private fun sheet(index: Int, color: Int, doubleEdge: Boolean): PencilSketch.(Float) -> Unit =
  { h ->
    val random = Random(45 + index)
    fun wobble() = random.nextInt(-5, 6)
    fun edge(inset: Int): String {
      val l = inset
      val r = 320 - inset
      val b = h - inset
      return "M$l ${32 + wobble()} Q${l + 1} ${l + 2} ${31 + wobble()} $l " +
        "Q150 ${l + wobble()} ${292 + wobble()} ${l + 2} Q$r $l $r ${30 + wobble()} " +
        "Q${r + wobble()} ${h * 0.46f} ${r - 1} ${b - 21} Q$r $b ${r - 24} $b " +
        "Q164 ${b + wobble()} ${30 + wobble()} ${b - 1} Q$l $b ${l + 1} ${b - 28} " +
        "Q${l + wobble()} ${h * 0.56f} $l 31 Z"
    }
    val outline = edge(5)
    fill(color, outline)
    val bottom = "M6 ${h - 42} Q11 ${h - 17} 32 ${h - 19} L293 ${h - 15} " +
      "Q310 ${h - 18} 313 ${h - 49} L314 ${h - 19} Q312 ${h - 5} 291 ${h - 5} " +
      "L26 ${h - 5} Q6 ${h - 6} 6 ${h - 24} Z"
    shade(OCHRE, bottom, -14, 5f, if (doubleEdge) 0.32f else 0.19f)
    line(UMBER, if (doubleEdge) 2.7f else 2.2f, outline, if (doubleEdge) 0.84f else 0.49f)
    line(OCHRE, 1.8f, "M3 73 Q2 5 19 7 L88 4 M251 ${h - 3} L299 ${h - 7} Q320 ${h - 11} 315 ${h - 53}", 0.55f)
    if (doubleEdge) line(OCHRE, 1.65f, edge(11), 0.71f)
  }
