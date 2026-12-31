package io.github.danilyanich.catmerge.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.ui.art.GRAPHITE
import io.github.danilyanich.catmerge.ui.art.PAPER
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch
import io.github.danilyanich.catmerge.ui.drawing.Print
import io.github.danilyanich.catmerge.ui.drawing.drawPrint
import io.github.danilyanich.catmerge.ui.theme.numberHeight

// Each digit has the same advance. The second mark follows a part of the first with more pressure.
private const val ADVANCE = 68f
private const val HEIGHT = 100f
private val digits = arrayOf(
  "M35 10 C11 8 7 51 15 75 Q22 94 40 89 C62 83 63 13 34 10" to "M11 49 Q13 12 35 10",
  "M12 32 L36 11 L35 88 M14 89 L57 88" to "M36 17 L37 65",
  "M12 29 C16 8 47 2 54 22 Q61 39 39 59 L11 88 L57 87" to "M16 87 L50 89",
  "M12 20 Q29 4 47 14 Q67 32 30 47 C67 45 63 86 37 89 Q21 92 11 80" to "M32 46 Q56 47 55 68",
  "M46 10 L10 63 L59 62 M45 13 L46 90" to "M45 77 L44 15",
  "M54 12 L17 13 L14 45 C60 24 68 78 43 88 Q22 95 11 78" to "M16 45 Q35 35 49 47",
  "M49 11 Q14 26 12 63 C10 100 59 98 55 64 Q50 36 14 56" to "M13 57 Q16 35 30 25",
  "M10 15 L57 12 Q31 54 23 90 M22 52 L49 50" to "M50 24 L28 71",
  "M32 48 C-6 28 24 0 46 14 Q69 32 32 48 C-3 62 12 96 41 89 Q76 76 32 48" to "M31 49 Q55 37 51 24",
  "M54 44 Q29 68 14 44 C0 12 47 -5 54 31 Q60 62 22 89" to "M29 83 Q55 60 54 38",
  "M11 50 L57 48 M33 26 L34 74" to "M35 37 L34 70",
  "M12 50 L56 49" to "M15 49 L29 50",
)

/** Reuse the same glyphs across changes to the score. Popups carry a paper edge over the cats. */
internal class Handwriting(private val height: Float, private val light: Boolean = false, private val halo: Boolean = false) {
  private val glyphs = arrayOfNulls<Print>(digits.size)
  private val scale = height / HEIGHT

  private fun glyph(char: Char): Print {
    val index = when (char) {
      '+' -> 10
      '-' -> 11
      else -> char.digitToInt()
    }
    return glyphs[index] ?: run {
      val (shape, accent) = digits[index]
      PencilSketch(grain = 0.39f) {
        if (halo) line(PAPER, 28f, shape)
        line(GRAPHITE, if (light) 11f else 13.5f, shape)
        line(GRAPHITE, 5f, accent, 0.77f)
      }.print(Offset(ADVANCE / 2, HEIGHT / 2), scale).also { glyphs[index] = it }
    }
  }

  fun draw(scope: DrawScope, value: String, at: Offset, maxWidth: Float, maxHeight: Float, alpha: Float = 1f) {
    val advance = ADVANCE * scale
    val ratio = minOf(maxWidth / (advance * value.length), maxHeight / height)
    if (ratio <= 0f) return
    scope.withTransform({
      translate(at.x, at.y)
      scale(ratio, ratio, Offset.Zero)
    }) {
      for (i in value.indices) {
        drawPrint(glyph(value[i]), Offset((i - (value.length - 1) / 2f) * advance, 0f), alpha)
      }
    }
  }
}

/** Keep the same single-line allowance for a large system font. Constrain both axes together. */
@Composable
internal fun ScoreNumber(score: Int, size: TextUnit, modifier: Modifier = Modifier, best: Boolean = false) {
  val value = score.toString()
  val density = LocalDensity.current
  val height = with(density) { minOf(size.toDp(), size.value.dp * 1.12f) }
  val digits = remember(height, density, best) { Handwriting(with(density) { height.toPx() }, light = best) }
  val width = height * (value.length * ADVANCE / HEIGHT)
  Canvas(modifier.size(width, numberHeight(size)).semantics { text = AnnotatedString(value) }) {
    digits.draw(this, value, center, this.size.width, minOf(this.size.height, height.toPx()))
  }
}
