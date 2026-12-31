package io.github.danilyanich.catmerge.ui.drawing

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.ui.art.PAPER
import io.github.danilyanich.catmerge.ui.art.ROSE
import io.github.danilyanich.catmerge.ui.theme.OCHRE
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import io.github.danilyanich.catmerge.ui.theme.UMBER
import kotlin.random.Random

/** Place the registration point of a cropped drawing at [at]. */
internal fun DrawScope.drawPrint(print: Print, at: Offset = Offset.Zero, alpha: Float = 1f) {
  drawImage(print.image, print.offset + at, alpha = alpha)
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

/** A second trip around a sheet never follows the first one exactly. Vary the four corners
 * independently. The interior stays clear of hatching so the portraits and numbers stand out. */
internal fun Modifier.paperSheet(index: Int = 0, locked: Boolean = false, doubleEdge: Boolean = false) =
  sketch(width = 320f, grain = 0.45f) { h ->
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
    fill(if (locked) 0xF5E7D7 else PAPER, outline)
    val bottom = "M6 ${h - 42} Q11 ${h - 17} 32 ${h - 19} L293 ${h - 15} " +
      "Q310 ${h - 18} 313 ${h - 49} L314 ${h - 19} Q312 ${h - 5} 291 ${h - 5} " +
      "L26 ${h - 5} Q6 ${h - 6} 6 ${h - 24} Z"
    shade(OCHRE, bottom, -14, 5f, if (doubleEdge) 0.32f else 0.19f)
    line(UMBER, if (doubleEdge) 2.7f else 2.2f, outline, if (doubleEdge) 0.84f else 0.49f)
    line(OCHRE, 1.8f, "M3 73 Q2 5 19 7 L88 4 M251 ${h - 3} L299 ${h - 7} Q320 ${h - 11} 315 ${h - 53}", 0.55f)
    if (doubleEdge) line(OCHRE, 1.65f, edge(11), 0.71f)
  }
