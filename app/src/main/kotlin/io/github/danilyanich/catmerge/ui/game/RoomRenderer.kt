package io.github.danilyanich.catmerge.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameState
import io.github.danilyanich.catmerge.ui.art.GRAPHITE
import io.github.danilyanich.catmerge.ui.art.PAPER
import io.github.danilyanich.catmerge.ui.art.ROSE
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch
import io.github.danilyanich.catmerge.ui.drawing.drawPrint
import io.github.danilyanich.catmerge.ui.drawing.paperGrain
import io.github.danilyanich.catmerge.ui.drawing.sketch
import io.github.danilyanich.catmerge.ui.drawing.wallpaper
import io.github.danilyanich.catmerge.ui.theme.BRICK
import io.github.danilyanich.catmerge.ui.theme.OCHRE
import io.github.danilyanich.catmerge.ui.theme.RASPBERRY
import io.github.danilyanich.catmerge.ui.theme.UMBER
import kotlin.math.sin

// Forty pencil coordinates per world unit. The inner walls are x=0 and x=w; the floor is y=h.
private const val UNIT = 40f
private const val WALL = WorldFrame.WALL_THICKNESS * UNIT

/** Separate strips keep the empty middle of a large box out of the bitmap cache. */
internal class BoxPrints(config: GameConfig, layout: StageLayout) {
  private val scale = layout.scale / UNIT
  private val w = config.boxWidth * UNIT
  private val h = config.boxHeight * UNIT
  private val base = Offset(layout.toScreenX(0f), layout.toScreenY(0f))
  val floor = PencilSketch {
    val screen = layout.dropArea
    floorboards(-base.x / scale, (screen.right - base.x) / scale, (screen.bottom - base.y) / scale, w)
  }.printSurface(scale)
  val left = PencilSketch { side(h, left = true) }.printSurface(scale)
  val right = PencilSketch { side(h, left = false) }.printSurface(scale)
  val bottom = PencilSketch { bottom(w) }.printSurface(scale)

  fun prepareToDraw() {
    floor.image.prepareToDraw()
    left.image.prepareToDraw()
    right.image.prepareToDraw()
    bottom.image.prepareToDraw()
  }
}

internal fun Modifier.roomAndBox(config: GameConfig, layout: StageLayout, prints: () -> BoxPrints?) = wallpaper().drawWithCache {
  if (layout.scale < 1f) return@drawWithCache onDrawBehind {}
  val rim = Offset(layout.toScreenX(0f), layout.toScreenY(config.boxHeight))
  val base = Offset(rim.x, layout.toScreenY(0f))
  val inside = Size(config.boxWidth * layout.scale, config.boxHeight * layout.scale)
  val other = rim + Offset(inside.width, 0f)
  onDrawBehind {
    val box = prints()
    if (box != null) drawPrint(box.floor, base)
    else {
      // An immediate tap or window resize can beat the worker. Keep the collision edges exact.
      val wall = WorldFrame.WALL_THICKNESS * layout.scale
      drawRect(Color(0xFFE2B576), rim - Offset(wall, 0f), Size(inside.width + 2 * wall, inside.height + wall))
    }
    drawRect(Color(0xFFFFEBD0), rim, inside)
    drawRect(paperGrain, rim, inside, alpha = 0.94f)
    if (box != null) {
      drawPrint(box.left, rim)
      scale(-1f, 1f, other) { drawPrint(box.right, other) }
      drawPrint(box.bottom, base)
    }
  }
}

private fun PencilSketch.floorboards(l: Float, r: Float, b: Float, w: Float) {
  val wood = "M$l -40 L$r -40 L$r $b L$l $b Z"
  fill(0xFFEACD, wood)
  shade(OCHRE, wood, 1, 5f, 0.48f)
  line(PAPER, 10f, "M$l -46 L$r -46")
  line(UMBER, 1.6f, "M$l -51 Q0 -53 $r -51 M$l -40 L$r -40", 0.69f)
  var y = -18
  while (y < b) {
    line(UMBER, 1.4f, "M$l $y Q${w * 0.7f} ${y - 2} $r ${y + 1}", 0.51f)
    line(OCHRE, 2f, "M$l ${y - 7} L26 ${y - 10} M${w - 30} ${y - 8} L$r ${y - 4}", 0.62f)
    y += 22
  }
  shade(UMBER, "M-57 18 Q2 6 ${w + 57} 17 Q${w + 39} 31 ${w / 2} 29 Q-38 30 -57 18", 0, 4f, 0.71f)
}

/** Hand-cut flaps, a dark fold, and three differently weighted corrugations. Only the outside
 * edge wanders. The long pencil marks inside the box are much lighter than the cardboard. */
private fun PencilSketch.side(h: Float, left: Boolean) {
  val flap = if (left) "M-20 1 L-38 -34 L-20 -44 Q-12 -27 0 0 Z" else "M-20 1 L-36 -37 L-17 -43 L0 0 Z"
  fill(0xFFDE9F, flap)
  shade(OCHRE, flap, if (left) 61 else 74, 3f, 0.73f)
  line(UMBER, 1.45f, flap)
  line(OCHRE, 1.9f, "M-31 -36 L-14 1 M-24 -41 L-8 -3 M-37 -29 L-23 -1", 0.91f)
  val middle = h * if (left) 0.58f else 0.41f
  val cardboard = "M0 0 L0 $h L-20 $h Q-22 $middle -19 ${h * 0.33f} L-20 0 Z"
  fill(0xFFE2AC, cardboard)
  shade(OCHRE, cardboard, if (left) 88 else 92, 3.8f, 0.9f)
  line(UMBER, 1.8f, "$cardboard M-21 -1 L-1 1", 0.94f)
  line(UMBER, 1.2f, "M-14 4 Q-16 $middle -14 ${h - 3} M-8 9 L-10 $middle L-9 ${h - 14}", 0.65f)
  line(PAPER, 2f, "M-3 3 Q-4 $middle -3 ${h - 2} M-16 13 L-17 $middle", 0.74f)
  line(OCHRE, 2.5f, "M-22 81 L-21 7 M-6 $middle L-6 $h M-18 ${h - 4} L-16 ${h - 145}", 0.68f)
  val edge = "M1 0 L8 89 L6 $middle L19 ${h - 12} L0 $h Z"
  shade(OCHRE, edge, 88, 4f, 0.28f)
  line(OCHRE, 1.8f, "M8 6 L3 162 M6 35 L12 195 M2 $middle L11 ${h - 13}", 0.26f)
}

private fun PencilSketch.bottom(w: Float) {
  val bottom = "M-${WALL} 0 H${w + WALL} L${w + WALL - 1} $WALL Q${w / 2} ${WALL - 2} -$WALL $WALL Z"
  fill(0xE2B576, bottom)
  shade(UMBER, bottom, 1, 4f, 0.58f)
  line(UMBER, 2f, bottom)
  line(OCHRE, 3f, "M-18 17 L${w + 17} 15 M-9 13 L${w * 0.43f} 11 M${w * 0.63f} 9 L${w + 16} 10", 0.91f)
  line(PAPER, 2f, "M-16 3 Q${w / 2} 5 ${w + 14} 3", 0.69f)
  shade(OCHRE, "M1 0 V-19 Q${w / 2} -4 ${w - 1} -23 V0 Z", -2, 4f, 0.31f)
}

internal fun Modifier.nextBubble() = sketch(160f) {
  val loop = "M74 6 Q142 1 153 67 C164 123 119 162 62 152 Q-1 136 7 70 Q16 12 74 6 Z"
  fill(PAPER, loop)
  line(OCHRE, 2.6f, loop, 0.79f)
  line(OCHRE, 1.9f, "M15 49 Q36 1 94 9 M46 145 Q113 176 149 108", 0.6f)
  line(ROSE, 4f, "M112 11 L143 32 M121 22 L140 38", 0.66f)
}

/** Only the worker and the standalone previews rasterize these strokes. */
internal class StagePrints(config: GameConfig, layout: StageLayout) {
  private val scale = layout.scale / UNIT
  private val w = config.boxWidth * UNIT
  val guide = PencilSketch {
    var y = 0
    while (y < config.dropY * UNIT) {
      line(GRAPHITE, 2.6f, if (y % 3 == 0) "M-0.6 $y L0 ${y + 4}" else "M0 $y L-0.4 ${y + 2}", 0.51f)
      y += 10
    }
  }.print(Offset.Zero, scale)
  val yarn = yarn(RASPBERRY, ROSE, 0x952642)
  val warning = yarn(0xB70D20, 0xFF5941, 0x711425)
  val glow = PencilSketch {
    line(BRICK, 16f, "M0 0 Q${w / 2} 12 $w 0")
  }.print(Offset.Zero, scale)

  private fun yarn(color: Int, light: Int, dark: Int) = PencilSketch(grain = 0.46f) {
    line(color, 4.5f, "M0 0 Q${w / 2} 12 $w 0")
    val turns = buildString {
      for (x in 2 until w.toInt() - 3 step 8) {
        val t = x / w
        val y = 24 * t * (1 - t)
        append("M$x ${y + 1.6f} Q${x + 1} ${y - 1} ${x + 4} ${y - 1.9f} ")
      }
    }
    line(light, 1.9f, turns, 0.87f)
    line(dark, 1f, "M0 2 Q${w / 2} 14 $w 2", 0.69f)
    for (x in listOf(0f, w)) {
      val knot = "M$x -5 q6 1 5 6 q-1 6 -7 4 q-6 -3 -2 -8 Z"
      fill(color, knot)
      line(dark, 1.8f, knot)
      line(light, 1.6f, "M${x - 3} 2 l4 -5")
    }
  }.print(Offset.Zero, scale)
}

/** An immediate tap or a resize must not wait for the detailed guide and yarn. */
internal class StagePaths(config: GameConfig, layout: StageLayout) {
  var prints by mutableStateOf<StagePrints?>(null)
  val left = Offset(layout.toScreenX(0f), layout.toScreenY(config.dangerLineY))
  private val right = layout.toScreenX(config.boxWidth)
  val unit = layout.scale / UNIT
  val thread = Path().apply {
    moveTo(left.x, left.y)
    quadraticTo((left.x + right) / 2, left.y + 12 * unit, right, left.y)
  }

  // The sides and floor cover loose marks. Above the rim a falling cat has room for both ears.
  val openBox = Path().apply {
    val rim = layout.toScreenY(config.boxHeight)
    val floor = layout.toScreenY(0f)
    val stage = layout.stage
    moveTo(stage.left, 0f)
    lineTo(stage.left, rim)
    lineTo(left.x, rim)
    lineTo(left.x, floor)
    lineTo(right, floor)
    lineTo(right, rim)
    lineTo(stage.right, rim)
    lineTo(stage.right, 0f)
    close()
  }
}

internal fun DrawScope.drawYarnLine(engine: GameState, paths: StagePaths) = with(paths) {
  val ink = prints
  if (ink == null) {
    val color = if (engine.isWarning) 0xFFB70D20 else 0xFFCB3958
    drawPath(thread, Color(color), style = Stroke(4.5f * unit))
    return@with
  }
  val progress = engine.warningProgress
  if (engine.isWarning) {
    val pulse = 0.5f + 0.5f * sin(engine.time.toFloat() * 14f)
    drawPrint(ink.glow, left, (0.2f + 0.3f * progress) * pulse)
  }
  drawPrint(ink.yarn, left)
  if (progress > 0f) drawPrint(ink.warning, left, progress)
}
