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
 * Where the score and the next cat go: above the stage in portrait, or beside it in a window that is
 * wider than tall, for example in split screen.
 */
internal enum class HudPlacement {
  Sides,
  Top,
}

/**
 * Maps world units to screen pixels and places the HUD. The stage keeps its shape on every screen;
 * the HUD takes the space that is left.
 */
internal class StageLayout
private constructor(
  val frame: WorldFrame,
  /** Pixels per world unit. */
  val scale: Float,
  /** Screen position of the top-left corner of [frame]. */
  val stageLeft: Float,
  val stageTop: Float,
  val hud: HudPlacement,
  /** Free areas for the HUD: the left and the right panel for [HudPlacement.Sides], one top panel otherwise. */
  val hudAreas: List<PixelRect>,
) {

  val stage: PixelRect
    get() = PixelRect(stageLeft, stageTop, stageLeft + frame.width * scale, stageTop + frame.height * scale)

  fun toScreenX(worldX: Float): Float = stageLeft + (worldX - frame.left) * scale

  fun toScreenY(worldY: Float): Float = stageTop + (frame.top - worldY) * scale

  fun toWorldX(screenX: Float): Float = frame.left + (screenX - stageLeft) / scale

  fun toWorldY(screenY: Float): Float = frame.top - (screenY - stageTop) / scale

  companion object {
    /**
     * Picks the arrangement that shows the stage biggest while the HUD keeps at least [minSidePanel]
     * of width beside the stage or [minTopPanel] of height above it. All sizes are in pixels.
     */
    fun compute(
      width: Float,
      height: Float,
      frame: WorldFrame,
      padding: Float,
      minSidePanel: Float,
      minTopPanel: Float,
    ): StageLayout {
      val sidesScale =
        min((width - 2 * minSidePanel - 2 * padding) / frame.width, (height - 2 * padding) / frame.height)
      val topScale = min((width - 2 * padding) / frame.width, (height - minTopPanel - 2 * padding) / frame.height)

      return if (sidesScale >= topScale) {
        val scale = max(sidesScale, MIN_SCALE)
        val stageWidth = frame.width * scale
        val stageHeight = frame.height * scale
        val left = (width - stageWidth) / 2
        val top = (height - stageHeight) / 2
        StageLayout(
          frame = frame,
          scale = scale,
          stageLeft = left,
          stageTop = top,
          hud = HudPlacement.Sides,
          hudAreas =
            listOf(
              PixelRect(padding, padding, left - padding, height - padding),
              PixelRect(left + stageWidth + padding, padding, width - padding, height - padding),
            ),
        )
      } else {
        val scale = max(topScale, MIN_SCALE)
        val stageWidth = frame.width * scale
        val stageHeight = frame.height * scale
        val left = (width - stageWidth) / 2
        val top = height - padding - stageHeight
        StageLayout(
          frame = frame,
          scale = scale,
          stageLeft = left,
          stageTop = top,
          hud = HudPlacement.Top,
          hudAreas = listOf(PixelRect(padding, padding, width - padding, top - padding)),
        )
      }
    }

    /** Guards against zero or negative sizes, for example during the first layout pass. */
    private const val MIN_SCALE = 0.001f
  }
}
