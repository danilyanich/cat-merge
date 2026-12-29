package io.github.danilyanich.catmerge.ui.game

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import kotlin.math.max
import kotlin.math.min

/** A rectangle in screen pixels. */
internal data class PixelRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
  val width: Float
    get() = right - left

  val height: Float
    get() = bottom - top

  val centerX: Float
    get() = (left + right) / 2

  val centerY: Float
    get() = (top + bottom) / 2
}

/** The part of the world that the stage shows: the box with its walls, plus the dropper above it. */
internal data class WorldFrame(val left: Float, val right: Float, val bottom: Float, val top: Float) {
  val width: Float
    get() = right - left

  val height: Float
    get() = top - bottom

  companion object {
    /** Thickness of the cardboard walls and floor in world units. */
    const val WALL_THICKNESS = 0.5f

    /** How far the open box flaps reach out beside the walls. */
    private const val FLAP_REACH = 0.5f

    fun of(config: GameConfig): WorldFrame {
      val headroom = CatTier.SPAWNABLE.last().radius + 0.4f
      return WorldFrame(
        left = -WALL_THICKNESS - FLAP_REACH,
        right = config.boxWidth + WALL_THICKNESS + FLAP_REACH,
        bottom = -WALL_THICKNESS,
        top = config.dropY + headroom,
      )
    }
  }
}

/**
 * Maps world units to screen pixels and places the parts of the game screen in one portrait column:
 * the top bar at the top, and the stage at the bottom. The stage keeps its shape on every screen.
 */
internal class StageLayout
private constructor(
  val frame: WorldFrame,
  /** Pixels per world unit. */
  val scale: Float,
  /** Screen position of the top-left corner of [frame]. */
  val stageLeft: Float,
  val stageTop: Float,
  /** The top bar with the score, the next cat, and the pause button. */
  val hud: PixelRect,
  /** A touch here aims and drops the cat: everything below the top bar. */
  val dropArea: PixelRect,
  /** The space for the pause card and the game-over card: below the top bar, inside the margins. */
  val cardArea: PixelRect,
) {

  val stage: PixelRect
    get() = PixelRect(stageLeft, stageTop, stageLeft + frame.width * scale, stageTop + frame.height * scale)

  fun toScreenX(worldX: Float): Float = stageLeft + (worldX - frame.left) * scale

  fun toScreenY(worldY: Float): Float = stageTop + (frame.top - worldY) * scale

  fun toWorldX(screenX: Float): Float = frame.left + (screenX - stageLeft) / scale

  fun toWorldY(screenY: Float): Float = frame.top - (screenY - stageTop) / scale

  companion object {
    /**
     * Lays out a window of [width] by [height]. The column is as wide as the [safe] part of the window,
     * the part that no camera cutout covers. A window wider than tall gets a square column in the
     * middle. The top bar is [hudHeight] tall and sits [margin] below the top of the column. The stage
     * sits [margin] above the bottom, and it grows until it meets the margins at the sides or comes
     * [gap] close to the top bar. All sizes are in pixels.
     */
    fun compute(
      width: Float,
      height: Float,
      safe: PixelRect,
      frame: WorldFrame,
      margin: Float,
      gap: Float,
      hudHeight: Float,
    ): StageLayout {
      val column = min(safe.width, safe.height)
      val columnLeft = safe.left + (safe.width - column) / 2
      val hud = PixelRect(columnLeft + margin, safe.top + margin, columnLeft + column - margin, safe.top + margin + hudHeight)
      val bottom = safe.bottom - margin
      val scale = max(min(hud.width / frame.width, (bottom - hud.bottom - gap) / frame.height), MIN_SCALE)
      val stageWidth = frame.width * scale
      return StageLayout(
        frame = frame,
        scale = scale,
        stageLeft = columnLeft + (column - stageWidth) / 2,
        stageTop = bottom - frame.height * scale,
        hud = hud,
        dropArea = PixelRect(0f, hud.bottom, width, height),
        cardArea = PixelRect(hud.left, hud.bottom + gap, hud.right, bottom),
      )
    }

    /** Guards against zero or negative sizes, for example during the first layout pass. */
    private const val MIN_SCALE = 0.001f
  }
}
