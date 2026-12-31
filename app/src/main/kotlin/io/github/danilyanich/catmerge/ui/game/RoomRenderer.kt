package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StampedPathEffectStyle
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameState
import io.github.danilyanich.catmerge.ui.theme.BoxInside
import io.github.danilyanich.catmerge.ui.theme.Cardboard
import io.github.danilyanich.catmerge.ui.theme.CardboardShadow
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import io.github.danilyanich.catmerge.ui.theme.WarningRed
import io.github.danilyanich.catmerge.ui.theme.Yarn
import kotlin.math.sin

/** Draws the room and the cardboard box. Nothing here moves, so it lives in its own drawing layer. */
internal fun DrawScope.drawRoomAndBox(config: GameConfig, layout: StageLayout) {
  drawRoom(config, layout)
  drawBox(config, layout)
}

private fun DrawScope.drawRoom(config: GameConfig, layout: StageLayout) {
  val scale = layout.scale

  // Wallpaper with small dots in staggered rows.
  val spacing = 1.4f * scale
  val dot = 0.06f * scale
  var y = spacing / 2
  var row = 0
  while (y < size.height) {
    var x = if (row % 2 == 0) spacing / 2 else spacing
    while (x < size.width) {
      drawCircle(WallpaperDot, radius = dot, center = Offset(x, y))
      x += spacing
    }
    y += spacing * 0.87f
    row++
  }

  // The floor starts behind the box, so the box stands on it.
  val floorTop = layout.toScreenY(FLOOR_LINE)
  val baseboard = 0.28f * scale
  drawRect(Baseboard, topLeft = Offset(0f, floorTop - baseboard), size = Size(size.width, baseboard))
  drawRect(Floor, topLeft = Offset(0f, floorTop), size = Size(size.width, size.height - floorTop))
  var plank = floorTop + 0.55f * scale
  while (plank < size.height) {
    drawLine(FloorLine, Offset(0f, plank), Offset(size.width, plank), strokeWidth = 0.04f * scale)
    plank += 0.55f * scale
  }

  // A soft shadow under the box.
  val shadowCenter = Offset(layout.toScreenX(config.boxWidth / 2), layout.toScreenY(-WorldFrame.WALL_THICKNESS))
  val shadowWidth = (config.boxWidth + 2.4f) * scale
  val shadowHeight = 0.9f * scale
  drawOval(
    brush =
      Brush.radialGradient(
        0f to Color.Black.copy(alpha = 0.2f),
        1f to Color.Transparent,
        center = shadowCenter,
        radius = shadowWidth / 2,
      ),
    topLeft = shadowCenter - Offset(shadowWidth / 2, shadowHeight / 2),
    size = Size(shadowWidth, shadowHeight),
  )
}

private fun DrawScope.drawBox(config: GameConfig, layout: StageLayout) {
  val scale = layout.scale
  val wall = WorldFrame.WALL_THICKNESS
  val width = config.boxWidth
  val height = config.boxHeight
  val corner = CornerRadius(0.15f * scale)

  fun worldRect(brush: Brush, left: Float, bottom: Float, right: Float, top: Float) {
    drawRoundRect(
      brush = brush,
      topLeft = Offset(layout.toScreenX(left), layout.toScreenY(top)),
      size = Size((right - left) * scale, (top - bottom) * scale),
      cornerRadius = corner,
    )
  }

  fun worldRect(color: Color, left: Float, bottom: Float, right: Float, top: Float) =
    worldRect(Brush.linearGradient(listOf(color, color)), left, bottom, right, top)

  // The inside gets darker toward the bottom, which gives the box some depth.
  worldRect(
    Brush.verticalGradient(
      listOf(BoxInside, BoxInsideDeep),
      startY = layout.toScreenY(height),
      endY = layout.toScreenY(0f),
    ),
    0f,
    0f,
    width,
    height,
  )

  // Open flaps lean outward from the rim.
  drawFlap(layout, pivotX = -wall, height = height, degrees = -25f, left = -wall, right = 0f)
  drawFlap(layout, pivotX = width + wall, height = height, degrees = 25f, left = width, right = width + wall)

  worldRect(Cardboard, -wall, 0f, 0f, height)
  worldRect(Cardboard, width, 0f, width + wall, height)
  for (offset in listOf(0.14f, 0.27f, 0.4f)) {
    drawWorldLine(layout, CorrugationLine, -wall + offset, 0.15f, -wall + offset, height - 0.15f, 0.025f)
    drawWorldLine(layout, CorrugationLine, width + offset - 0.04f, 0.15f, width + offset - 0.04f, height - 0.15f, 0.025f)
  }
  // Light catches the inner edges of the walls.
  drawWorldLine(layout, CardboardLight, -0.04f, 0.1f, -0.04f, height - 0.1f, 0.05f)
  drawWorldLine(layout, CardboardLight, width + 0.04f, 0.1f, width + 0.04f, height - 0.1f, 0.05f)

  worldRect(CardboardShadow, -wall, -wall, width + wall, 0f)
  drawWorldLine(layout, CardboardLight.copy(alpha = 0.7f), -wall + 0.1f, -0.06f, width + wall - 0.1f, -0.06f, 0.05f)
}

private fun DrawScope.drawFlap(layout: StageLayout, pivotX: Float, height: Float, degrees: Float, left: Float, right: Float) {
  val pivot = Offset(layout.toScreenX(pivotX), layout.toScreenY(height))
  rotate(degrees, pivot) {
    drawRoundRect(
      color = CardboardLight,
      topLeft = Offset(layout.toScreenX(left), layout.toScreenY(height + FLAP_LENGTH)),
      size = Size((right - left) * layout.scale, (FLAP_LENGTH + 0.1f) * layout.scale),
      cornerRadius = CornerRadius(0.12f * layout.scale),
    )
  }
}

private fun DrawScope.drawWorldLine(
  layout: StageLayout,
  color: Color,
  x1: Float,
  y1: Float,
  x2: Float,
  y2: Float,
  width: Float,
) {
  drawLine(
    color = color,
    start = Offset(layout.toScreenX(x1), layout.toScreenY(y1)),
    end = Offset(layout.toScreenX(x2), layout.toScreenY(y2)),
    strokeWidth = width * layout.scale,
    cap = StrokeCap.Round,
  )
}

/**
 * The yarn string across the box marks the danger line. During a warning it glows and pulses, and it
 * turns red as the game over comes closer. It draws in front of the cats, so it always stays visible.
 */
internal class StagePaths(config: GameConfig, layout: StageLayout) {
  val scale = layout.scale
  val guide = PathEffect.dashPathEffect(floatArrayOf(0.01f, 0.12f * scale * 2))
  private val lineY = config.dangerLineY
  val left = Offset(layout.toScreenX(0f), layout.toScreenY(lineY))
  val right = Offset(layout.toScreenX(config.boxWidth), layout.toScreenY(lineY))
  // The sides and floor cover loose marks. Above the rim a falling cat has room for both ears.
  val openBox = Path().apply {
    val rim = layout.toScreenY(config.boxHeight)
    val floor = layout.toScreenY(0f)
    val stage = layout.stage
    moveTo(stage.left, 0f)
    lineTo(stage.left, rim)
    lineTo(left.x, rim)
    lineTo(left.x, floor)
    lineTo(right.x, floor)
    lineTo(right.x, rim)
    lineTo(stage.right, rim)
    lineTo(stage.right, 0f)
    close()
  }
  val sag = Offset((left.x + right.x) / 2, left.y + 0.3f * scale)
  val yarn = Path().apply {
    moveTo(left.x, left.y)
    quadraticTo(sag.x, sag.y, right.x, right.y)
  }
  private val twist = Path().apply {
    moveTo(-0.02f * scale, 0.045f * scale)
    lineTo(0.01f * scale, -0.045f * scale)
    lineTo(0.03f * scale, -0.045f * scale)
    lineTo(0f, 0.045f * scale)
    close()
  }
  val marks = Stroke(width = 0.09f * scale,
    pathEffect = PathEffect.stampedPathEffect(twist, 0.11f * scale, 0f, StampedPathEffectStyle.Rotate))
}

internal fun DrawScope.drawYarnLine(engine: GameState, paths: StagePaths) = with(paths) {
  val progress = engine.warningProgress
  if (engine.isWarning) {
    val pulse = 0.5f + 0.5f * sin(engine.time.toFloat() * 14f)
    drawPath(
      yarn,
      WarningRed.copy(alpha = (0.2f + 0.3f * progress) * pulse),
      style = Stroke(width = 0.4f * scale, cap = StrokeCap.Round),
    )
  }

  val color = lerp(Yarn, WarningRed, progress)
  drawPath(yarn, color, style = Stroke(width = 0.09f * scale, cap = StrokeCap.Round))
  // Slanted marks along the string make it look twisted, like real yarn.
  drawPath(
    yarn,
    lerp(YarnDark, Color(0xFF7A1020), progress).copy(alpha = 0.55f),
    style = marks,
  )
  for (pin in listOf(left, right)) drawCircle(YarnDark, radius = 0.1f * scale, center = pin)
}

/** Height of the line where the wall meets the floor, behind the box. */
private const val FLOOR_LINE = 1f

/** Length of an open box flap. */
private const val FLAP_LENGTH = 1f

private val WallpaperDot = lerp(RoomWall, Color(0xFFE0B98A), 0.25f)
private val Baseboard = Color(0xFFFFF7EC)
private val Floor = Color(0xFFD9A56C)
private val FloorLine = Color(0xFFC08A52)
private val BoxInsideDeep = Color(0xFFE6C496)
private val CardboardLight = Color(0xFFE8B77E)
private val CorrugationLine = CardboardShadow.copy(alpha = 0.35f)
private val YarnDark = Color(0xFFB84358)
