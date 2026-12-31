package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import io.github.danilyanich.catmerge.game.Cat
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameState
import io.github.danilyanich.catmerge.ui.art.CatFace
import io.github.danilyanich.catmerge.ui.art.CatLayer
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.theme.Ink
import io.github.danilyanich.catmerge.ui.theme.WarningRed
import kotlin.math.sin

/**
 * Draws everything that moves: the dropper, the cats with their faces and squash, the yarn line, and
 * the particles. The room and the box draw in their own layer. At the end of a round, the dropper
 * stays empty, because no cat waits for a drop anymore.
 */
internal fun DrawScope.drawStage(
  engine: GameState,
  layout: StageLayout,
  sprites: CatSprites,
  animations: CatAnimations,
  textMeasurer: TextMeasurer,
  paths: StagePaths,
  showGuide: Boolean,
) {
  if (!engine.isGameOver) {
    engine.heldTier?.let { drawDropper(it, engine, layout, sprites, animations.clock.toFloat(), paths.guide, showGuide) }
  }
  // Ears and loose strokes can reach beyond a collision circle. Keep every face visible.
  clipPath(paths.openBox) {
    drawPile(engine, layout, sprites, animations, CatLayer.Back)
    drawPile(engine, layout, sprites, animations, CatLayer.Front)
  }
  drawYarnLine(engine, paths)
  drawEffects(animations.particles, layout, textMeasurer)
}

private fun DrawScope.drawPile(
  engine: GameState,
  layout: StageLayout,
  sprites: CatSprites,
  animations: CatAnimations,
  layer: CatLayer,
) {
  val alpha = engine.interpolation
  for (cat in engine.cats) {
    val face = animations.face(cat.id)
    val center = Offset(layout.toScreenX(cat.drawX(alpha)), layout.toScreenY(cat.drawY(alpha)))
    if (layer == CatLayer.Front && face == CatFace.Worried) {
      val pulse = 0.5f + 0.5f * sin(engine.time.toFloat() * 14f)
      drawCircle(
        WarningRed.copy(alpha = 0.55f + 0.35f * pulse),
        (cat.radius + 0.07f + 0.07f * pulse) * layout.scale,
        center,
        style = Stroke(width = 0.1f * layout.scale),
      )
    }
    var scaleX = 1f
    var scaleY = 1f
    var pivotY = 0f
    if (cat.origin == Cat.Origin.Merged) {
      val pop = popScale((engine.time - cat.bornAt).toFloat())
      scaleX = pop
      scaleY = pop
    }
    animations.landing(cat.id)?.let { landing ->
      val age = (engine.time - landing.time).toFloat()
      if (age < SQUASH_SECONDS) {
        scaleX *= squashX(age, landing.strength)
        scaleY *= squashY(age, landing.strength)
        pivotY = 1f
      }
    }
    val motion = animations.motion(cat.id)
    val stretch = motion?.stretch ?: 0f
    drawCat(
      sprites = sprites,
      tier = cat.tier,
      center = center,
      radius = cat.radius * layout.scale,
      angle = cat.drawAngle(alpha),
      face = face,
      scaleX = scaleX - 0.65f * stretch,
      scaleY = scaleY + stretch,
      pivotY = pivotY,
      gaze = motion?.gaze ?: Offset.Zero,
      leftEar = motion?.left ?: 0f,
      rightEar = motion?.right ?: 0f,
      layer = layer,
    )
  }
}

/** The held cat above the box, plus a dotted guide line down to where it lands. */
private fun DrawScope.drawDropper(
  tier: CatTier,
  engine: GameState,
  layout: StageLayout,
  sprites: CatSprites,
  clock: Float,
  guide: PathEffect,
  showGuide: Boolean,
) {
  val x = layout.toScreenX(engine.aimX)
  if (showGuide) drawLine(
    color = Ink.copy(alpha = 0.22f),
    start = Offset(x, layout.toScreenY(engine.config.dropY - tier.radius)),
    end = Offset(x, layout.toScreenY(engine.landingBottom(engine.aimX, tier.radius))),
    strokeWidth = 0.07f * layout.scale,
    cap = StrokeCap.Round,
    pathEffect = guide,
  )
  // The waiting cat bobs gently and blinks now and then.
  val bob = sin(clock * 2.4f) * 0.06f
  val face = if (isBlinking(seed = 0, time = clock.toDouble())) CatFace.Blink else CatFace.Idle
  drawCat(sprites, tier, Offset(x, layout.toScreenY(engine.config.dropY + bob)), tier.radius * layout.scale, face = face)
}
