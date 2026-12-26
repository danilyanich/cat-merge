package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight

/** Draws every particle on top of the stage, plus the white flash of the lion celebration. */
internal fun DrawScope.drawEffects(effects: Particles, layout: StageLayout, textMeasurer: TextMeasurer) {
  for (particle in effects.items) {
    val center = Offset(layout.toScreenX(particle.x), layout.toScreenY(particle.y))
    val size = particle.size * layout.scale
    val progress = particle.progress
    val fadeIn = (progress / 0.12f).coerceAtMost(1f)
    val fadeOut = if (progress > 0.6f) 1f - (progress - 0.6f) / 0.4f else 1f
    val alpha = (fadeIn * fadeOut).coerceIn(0f, 1f)
    val pop = if (progress < 0.15f) 0.5f + progress / 0.15f * 0.5f else 1f

    when (particle.kind) {
      Particles.Kind.Heart -> drawUnitShape(UnitHeart, center, size * pop, particle.rotation, particle.color, alpha)
      Particles.Kind.Paw -> drawUnitShape(UnitPaw, center, size * pop, particle.rotation, particle.color, alpha)
      Particles.Kind.Sparkle -> drawUnitShape(UnitSparkle, center, size * pop, particle.rotation, particle.color, alpha)
      Particles.Kind.Confetti ->
        withTransform({
          translate(center.x, center.y)
          rotate(particle.rotation, Offset.Zero)
        }) {
          drawRect(particle.color, topLeft = Offset(-size / 2, -size / 4), size = Size(size, size / 2), alpha = alpha)
        }
      Particles.Kind.Dust ->
        drawCircle(particle.color, radius = size * (0.6f + 0.6f * progress), center = center, alpha = alpha * 0.8f)
      Particles.Kind.Ring ->
        drawCircle(
          color = particle.color,
          radius = size * (1f + 0.7f * progress),
          center = center,
          alpha = (1f - progress) * 0.75f,
          style = Stroke(width = 0.12f * layout.scale * (1f - progress) + 1f),
        )
      Particles.Kind.Snooze ->
        withTransform({
          translate(center.x, center.y)
          rotate(particle.rotation, Offset.Zero)
          scale(size, size, Offset.Zero)
        }) {
          drawPath(UnitZ, particle.color, alpha = alpha, style = Stroke(width = 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
      Particles.Kind.Score -> {
        val text = particle.text ?: continue
        val result =
          textMeasurer.measure(
            text,
            TextStyle(
              fontSize = size.toSp(),
              fontWeight = FontWeight.Black,
              color = particle.color,
              shadow = Shadow(Color.White, Offset.Zero, blurRadius = size * 0.2f),
            ),
          )
        drawText(
          result,
          topLeft = center - Offset(result.size.width / 2f, result.size.height / 2f),
          alpha = alpha,
        )
      }
    }
  }
  if (effects.flash > 0f) drawRect(Color.White, alpha = effects.flash * 0.35f)
}

private fun DrawScope.drawUnitShape(shape: Path, center: Offset, size: Float, rotation: Float, color: Color, alpha: Float) {
  withTransform({
    translate(center.x, center.y)
    rotate(rotation, Offset.Zero)
    scale(size, size, Offset.Zero)
  }) {
    drawPath(shape, color, alpha = alpha)
  }
}

internal fun DrawScope.drawPetHeart(center: Offset, size: Float, alpha: Float) {
  drawUnitShape(UnitHeart, center, size, -10f, Color(0xFFE84269), alpha)
}

// Shapes about one unit wide, centered on the origin.

private val UnitHeart =
  Path().apply {
    moveTo(0f, 0.45f)
    cubicTo(-0.35f, 0.2f, -0.55f, -0.05f, -0.5f, -0.25f)
    cubicTo(-0.45f, -0.5f, -0.1f, -0.55f, 0f, -0.25f)
    cubicTo(0.1f, -0.55f, 0.45f, -0.5f, 0.5f, -0.25f)
    cubicTo(0.55f, -0.05f, 0.35f, 0.2f, 0f, 0.45f)
    close()
  }

private val UnitPaw =
  Path().apply {
    addOval(Rect(Offset(0f, 0.15f), 0.25f))
    addOval(Rect(Offset(-0.33f, -0.14f), 0.12f))
    addOval(Rect(Offset(-0.12f, -0.33f), 0.12f))
    addOval(Rect(Offset(0.12f, -0.33f), 0.12f))
    addOval(Rect(Offset(0.33f, -0.14f), 0.12f))
  }

private val UnitSparkle =
  Path().apply {
    moveTo(0f, -0.5f)
    quadraticTo(0.06f, -0.06f, 0.5f, 0f)
    quadraticTo(0.06f, 0.06f, 0f, 0.5f)
    quadraticTo(-0.06f, 0.06f, -0.5f, 0f)
    quadraticTo(-0.06f, -0.06f, 0f, -0.5f)
    close()
  }

private val UnitZ =
  Path().apply {
    moveTo(-0.3f, -0.35f)
    lineTo(0.3f, -0.35f)
    lineTo(-0.3f, 0.35f)
    lineTo(0.3f, 0.35f)
  }
