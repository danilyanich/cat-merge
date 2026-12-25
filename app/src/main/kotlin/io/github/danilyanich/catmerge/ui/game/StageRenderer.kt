package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.ui.theme.BoxInside
import io.github.danilyanich.catmerge.ui.theme.Cardboard
import io.github.danilyanich.catmerge.ui.theme.CardboardShadow
import io.github.danilyanich.catmerge.ui.theme.Ink
import io.github.danilyanich.catmerge.ui.theme.Yarn
import kotlin.math.cos
import kotlin.math.sin

/** Draws the box, the yarn line, the dropper, and every cat. */
internal fun DrawScope.drawStage(engine: GameEngine, layout: StageLayout) {
  drawBox(engine, layout)
  drawYarnLine(engine, layout)
  engine.heldTier?.let { drawDropper(it, engine, layout) }
  val alpha = engine.interpolation
  for (cat in engine.cats) {
    drawPrototypeCat(
      tier = cat.tier,
      center = Offset(layout.toScreenX(cat.drawX(alpha)), layout.toScreenY(cat.drawY(alpha))),
      angle = cat.drawAngle(alpha),
      scale = layout.scale,
    )
  }
}

private fun DrawScope.drawBox(engine: GameEngine, layout: StageLayout) {
  val config = engine.config
  val wall = WorldFrame.WALL_THICKNESS
  val corner = CornerRadius(0.15f * layout.scale)

  fun worldRect(color: Color, left: Float, bottom: Float, right: Float, top: Float) {
    drawRoundRect(
      color = color,
      topLeft = Offset(layout.toScreenX(left), layout.toScreenY(top)),
      size = Size((right - left) * layout.scale, (top - bottom) * layout.scale),
      cornerRadius = corner,
    )
  }

  worldRect(BoxInside, 0f, 0f, config.boxWidth, config.boxHeight)
  worldRect(Cardboard, -wall, 0f, 0f, config.boxHeight) // left wall
  worldRect(Cardboard, config.boxWidth, 0f, config.boxWidth + wall, config.boxHeight) // right wall
  worldRect(CardboardShadow, -wall, -wall, config.boxWidth + wall, 0f) // floor
}

private fun DrawScope.drawYarnLine(engine: GameEngine, layout: StageLayout) {
  val y = layout.toScreenY(engine.config.dangerLineY)
  // During a warning the line pulses and turns red as the game over comes closer.
  val pulse = if (engine.isWarning) (0.5f + 0.5f * sin(engine.time.toFloat() * 14f)) else 0f
  val color = lerp(Yarn.copy(alpha = 0.55f), WarningRed, engine.warningProgress).copy(alpha = 0.55f + 0.45f * pulse)
  val dash = 0.35f * layout.scale
  drawLine(
    color = color,
    start = Offset(layout.toScreenX(0f), y),
    end = Offset(layout.toScreenX(engine.config.boxWidth), y),
    strokeWidth = 0.09f * layout.scale,
    cap = StrokeCap.Round,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 0.6f)),
  )
}

/** The held cat above the box, plus a dotted guide line down to where it lands. */
private fun DrawScope.drawDropper(tier: CatTier, engine: GameEngine, layout: StageLayout) {
  val x = layout.toScreenX(engine.aimX)
  val dot = 0.12f * layout.scale
  drawLine(
    color = Ink.copy(alpha = 0.22f),
    start = Offset(x, layout.toScreenY(engine.config.dropY - tier.radius)),
    end = Offset(x, layout.toScreenY(engine.landingBottom(engine.aimX, tier.radius))),
    strokeWidth = 0.07f * layout.scale,
    cap = StrokeCap.Round,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, dot * 2)),
  )
  drawPrototypeCat(tier, Offset(x, layout.toScreenY(engine.config.dropY)), angle = 0f, scale = layout.scale)
}

/** A plain colored circle with a mark that shows the rotation. The cat drawings replace it later. */
internal fun DrawScope.drawPrototypeCat(tier: CatTier, center: Offset, angle: Float, scale: Float) {
  val radius = tier.radius * scale
  drawCircle(color = tier.prototypeColor, radius = radius, center = center)
  drawCircle(color = Ink, radius = radius, center = center, style = Stroke(width = 0.06f * scale))
  // World angles turn counterclockwise with y up; the screen y points down.
  val mark = Offset(cos(angle), -sin(angle)) * (radius * 0.7f)
  drawLine(color = Ink, start = center, end = center + mark, strokeWidth = 0.06f * scale, cap = StrokeCap.Round)
}

private val WarningRed = Color(0xFFD7263D)

/** Placeholder colors until the cat drawings replace the circles. */
internal val CatTier.prototypeColor: Color
  get() =
    Color(
      when (this) {
        CatTier.BLACK_KITTEN -> 0xFF3A3A3A
        CatTier.WHITE_KITTEN -> 0xFFF7F7F2
        CatTier.GRAY_TABBY -> 0xFF9E9E9E
        CatTier.GINGER_TABBY -> 0xFFF08A24
        CatTier.SIAMESE -> 0xFFE8D8C0
        CatTier.TUXEDO -> 0xFF26262E
        CatTier.CALICO -> 0xFFE9B07A
        CatTier.SPHYNX -> 0xFFF3C1B5
        CatTier.PERSIAN -> 0xFFF2E6CF
        CatTier.TIGER -> 0xFFF28C28
        CatTier.LION -> 0xFFE3B04B
      }
    )
