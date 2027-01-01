package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import io.github.danilyanich.catmerge.ui.art.GRAPHITE
import io.github.danilyanich.catmerge.ui.art.PAPER
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch
import io.github.danilyanich.catmerge.ui.drawing.Print
import io.github.danilyanich.catmerge.ui.drawing.drawPrint
import io.github.danilyanich.catmerge.ui.drawing.printDispatcher
import io.github.danilyanich.catmerge.ui.theme.OCHRE
import io.github.danilyanich.catmerge.ui.theme.RASPBERRY
import kotlinx.coroutines.withContext

/** Draws every particle on top of the stage, plus the white flash of the lion celebration. */
internal fun DrawScope.drawEffects(effects: Particles, layout: StageLayout, points: Handwriting) {
  for (particle in effects.items) {
    val center = Offset(layout.toScreenX(particle.x), layout.toScreenY(particle.y))
    val size = particle.size * layout.scale
    val progress = particle.progress
    val fadeIn = (progress / 0.12f).coerceAtMost(1f)
    val fadeOut = if (progress > 0.6f) 1f - (progress - 0.6f) / 0.4f else 1f
    val alpha = (fadeIn * fadeOut).coerceIn(0f, 1f)
    val pop = if (progress < 0.15f) 0.5f + progress / 0.15f * 0.5f else 1f
    when (particle.kind) {
      Particles.Kind.Score ->
        points.draw(this, particle.text ?: continue, center, size * 6f, size, alpha)
      Particles.Kind.Ring ->
        drawLoop(center, size * (1f + 0.7f * progress), 0.12f * layout.scale * (1f - progress) + 1f,
          particle.color, (1f - progress) * 0.75f)
      Particles.Kind.Dust ->
        dust.draw(this, center, size * 1.2f * (1f + progress), 0f, particle.color, alpha * 0.8f)
      Particles.Kind.Snooze -> snooze.draw(this, center, size, particle.rotation, particle.color, alpha)
      Particles.Kind.Confetti -> confetti.draw(this, center, size, particle.rotation, particle.color, alpha)
      Particles.Kind.Sparkle -> star.draw(this, center, size * pop, particle.rotation, particle.color, alpha)
      Particles.Kind.Heart -> heart.draw(this, center, size * pop, particle.rotation, particle.color, alpha)
      Particles.Kind.Paw -> paw.draw(this, center, size * pop, particle.rotation, particle.color, alpha)
    }
  }
  if (effects.flash > 0f) drawRect(Color.White, alpha = effects.flash * 0.35f)
}

private val petPink = Color(0xFFE84269)
private val victoryGold = Color(0xFFF5CA30)

internal fun DrawScope.drawPetHeart(center: Offset, size: Float, alpha: Float) =
  heart.draw(this, center, size, -10f, petPink, alpha)

internal fun DrawScope.drawStar(center: Offset, size: Float, alpha: Float) =
  star.draw(this, center, size, -8f, victoryGold, alpha)

/** Order the prints by first use: a stroke, discovery, landing, merge and celebration. */
private inline fun forEachCrayon(prepare: (Stamp, Color) -> Unit) {
  prepare(heart, petPink)
  prepare(star, Particles.SparkleYellow)
  prepare(star, Color.White)
  prepare(dust, Particles.DustColor)
  prepare(heart, Particles.HeartPink)
  prepare(heart, Particles.HeartLight)
  prepare(paw, Particles.PawPink)
  prepare(snooze, Particles.SnoozeInk)
  prepare(star, victoryGold)
  for (color in Particles.ConfettiColors) prepare(confetti, color)
}

internal suspend fun prepareEffects() = forEachCrayon { stamp, color -> stamp.prepare(color) }
internal fun printPreviewEffects() = forEachCrayon { stamp, color -> stamp.preview(color) }

/** One small print per crayon in the fixed particle palette. The motion only transforms the print. */
private class Stamp(private val sketch: PencilSketch.(Int) -> Unit) {
  private val prints = mutableMapOf<Color, Print>()
  private val outlines = mutableMapOf<Color, Print>()

  private fun outline(color: Color) = PencilSketch(grain = 0.7f) { sketch(color.toArgb() and 0xFFFFFF) }
  private fun print(color: Color) = outline(color).print(Offset.Zero, 1f)

  suspend fun prepare(color: Color) {
    if (color in prints) return
    prints[color] = withContext(printDispatcher) { print(color) }
    outlines.remove(color)
  }

  fun preview(color: Color) {
    prints.getOrPut(color) { print(color) }
  }

  fun draw(scope: DrawScope, center: Offset, size: Float, angle: Float, color: Color, alpha: Float) {
    val print = prints[color] ?: outlines.getOrPut(color) { outline(color).printBase(1f) }
    val opacity = alpha * color.alpha
    scope.withTransform({
      translate(center.x, center.y)
      rotate(angle, Offset.Zero)
      scale(size / 80, size / 80, Offset.Zero)
    }) {
      drawPrint(print, alpha = opacity)
    }
  }
}

private val heart = Stamp { pink ->
  val shape = "M0 34 Q-41 4 -37 -17 C-34 -39 -9 -41 -1 -18 C14 -47 40 -35 37 -14 Q34 4 0 34 Z"
  fill(pink, shape)
  shade(RASPBERRY, shape, -36, 6f, 0.66f)
  line(0x972446, 4f, "$shape M-38 -18 Q-43 0 -7 32")
  line(PAPER, 4f, "M-29 -12 Q-29 -25 -19 -25", 0.82f)
}

private val paw = Stamp { pink ->
  val pads = "M-26 24 Q-24 13 -10 3 Q7 -11 23 19 Q31 38 6 32 L-4 30 Q-28 37 -26 24 Z " +
    "M-38 -4 q0 -20 12 -11 q13 15 -1 21 q-10 2 -11 -10 Z M-22 -23 q0 -19 13 -13 q13 18 0 25 q-10 4 -13 -12 Z " +
    "M3 -22 q5 -21 16 -13 q8 8 -3 23 q-14 7 -13 -10 Z M23 -8 q6 -17 15 -7 q2 15 -10 21 q-10 0 -5 -14 Z"
  fill(pink, pads)
  shade(RASPBERRY, pads, 46, 5f, 0.55f)
  line(0x992B52, 4f, pads)
}

private val star = Stamp { gold ->
  val shape = "M-3 -38 L9 -13 L38 -10 L16 8 L22 37 L0 21 L-27 35 L-19 6 L-39 -14 L-11 -14 Z"
  fill(gold, shape)
  shade(OCHRE, shape, 38, 6f, 0.27f)
  line(0xB9711B, 4.5f, shape)
}

private val confetti = Stamp { pigment ->
  line(pigment, 13f, "M-35 -9 L33 -13 L-32 4 L36 3 L-26 15 L31 10")
  line(GRAPHITE, 3f, "M-33 16 L32 11", 0.65f)
}

private val dust = Stamp { pigment ->
  val puff = "M-30 14 Q-48 -6 -20 -10 C-28 -29 12 -39 17 -16 Q49 -12 32 14 Q17 32 -30 14 Z"
  shade(pigment, puff, -8, 8f)
  shade(GRAPHITE, puff, -25, 4f, 0.39f)
  line(GRAPHITE, 4f, "M-34 7 Q-44 -9 -18 -12 Q-16 -33 10 -24", 0.54f)
}

private val snooze = Stamp { pigment ->
  line(PAPER, 17f, "M-28 -29 L25 -31 L-25 29 L28 26")
  line(pigment, 12f, "M-28 -29 L25 -31 L-25 29 L28 26 M20 -28 L-15 10")
}

// Two loose passes. A path lets the line get thinner even while the ring grows.
private val loop = PathParser().parsePathString(
  "M-26 -97 C45 -112 101 -65 100 0 Q98 88 8 100 C-56 103 -102 63 -100 -4 Q-94 -93 -14 -99 " +
    "M-81 -57 Q-59 -98 -7 -97 M93 31 Q70 105 -23 97",
).toPath()

internal fun DrawScope.drawLoop(center: Offset, radius: Float, width: Float, color: Color, alpha: Float) {
  val scale = radius / 100
  withTransform({
    translate(center.x, center.y)
    scale(scale, scale, Offset.Zero)
  }) {
    drawPath(loop, color, alpha = alpha, style = Stroke(width / scale))
  }
}
