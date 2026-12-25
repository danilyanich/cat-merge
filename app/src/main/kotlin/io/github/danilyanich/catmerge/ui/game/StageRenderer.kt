package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.ui.art.CatFace
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.theme.Ink

/** Draws everything that moves: the dropper, the cats, and the yarn line. The room and box draw separately. */
internal fun DrawScope.drawStage(engine: GameEngine, layout: StageLayout, sprites: CatSprites) {
  engine.heldTier?.let { drawDropper(it, engine, layout, sprites) }
  val alpha = engine.interpolation
  for (cat in engine.cats) {
    drawCat(
      sprites = sprites,
      tier = cat.tier,
      center = Offset(layout.toScreenX(cat.drawX(alpha)), layout.toScreenY(cat.drawY(alpha))),
      radius = cat.radius * layout.scale,
      angle = cat.drawAngle(alpha),
      face = CatFace.Idle,
    )
  }
  drawYarnLine(engine, layout)
}

/** The held cat above the box, plus a dotted guide line down to where it lands. */
private fun DrawScope.drawDropper(tier: CatTier, engine: GameEngine, layout: StageLayout, sprites: CatSprites) {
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
  drawCat(sprites, tier, Offset(x, layout.toScreenY(engine.config.dropY)), tier.radius * layout.scale)
}
