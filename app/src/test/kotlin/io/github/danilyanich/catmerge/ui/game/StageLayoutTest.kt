package io.github.danilyanich.catmerge.ui.game

import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.ui.theme.Sizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageLayoutTest {

  private val config = GameConfig()
  private val frame = WorldFrame.of(config)

  /** The Galaxy S25: 1080 x 2340 pixels, 3 pixels per dp, compact sizes. */
  private fun phone(height: Float = 2340f, safe: PixelRect = PixelRect(0f, 0f, 1080f, height)) =
    layout(1080f, height, safe, Sizes.Compact, density = 3f)

  /** The Lenovo Idea Tab Plus: 1600 x 2560 pixels, 1.7 pixels per dp, regular sizes. */
  private fun tablet() = layout(1600f, 2560f, PixelRect(0f, 0f, 1600f, 2560f), Sizes.Regular, density = 1.7f)

  private fun layout(width: Float, height: Float, safe: PixelRect, sizes: Sizes, density: Float) =
    StageLayout.compute(
      width = width,
      height = height,
      safe = safe,
      frame = frame,
      margin = sizes.margin.value * density,
      gap = sizes.gap.value * density,
      hudHeight = sizes.hudHeight.value * density,
    )

  @Test
  fun theTopBarSitsAtTheTopAndTheStageAtTheBottom() {
    val layout = phone()
    val margin = 36f

    assertEquals(PixelRect(margin, margin, 1080f - margin, margin + Sizes.Compact.hudHeight.value * 3f), layout.hud)
    assertEquals("The stage sits at the bottom", 2340f - margin, layout.stage.bottom, 0.5f)
    assertEquals("The stage is centered", 540f, layout.stage.centerX, 0.5f)
  }

  @Test
  fun theStageGrowsUntilItMeetsTheMarginsOrTheTopBar() {
    // A tall phone: the stage fills the width between the margins, and a band stays free above it.
    val tall = phone()
    assertEquals(1080f - 2 * 36f, tall.stage.width, 0.5f)
    assertTrue("A band above the stage", tall.stage.top > tall.hud.bottom + 24f)
    // A short window: the stage reaches up to the gap below the top bar.
    val short = phone(height = 1500f)
    assertEquals(short.hud.bottom + 24f, short.stage.top, 0.5f)
    assertTrue("A narrower stage", short.stage.width < 1080f - 2 * 36f)
  }

  @Test
  fun theTabletBoxKeepsItsSize() {
    val box = config.boxWidth * tablet().scale / 1.7f
    assertEquals(757.6f, box, 0.5f)
  }

  @Test
  fun aWideWindowGetsASquareColumnInTheMiddle() {
    val layout = layout(2560f, 1600f, PixelRect(0f, 0f, 2560f, 1600f), Sizes.Compact, density = 2f)

    assertEquals(1600f - 2 * 24f, layout.hud.width, 0.5f)
    assertEquals(1280f, layout.hud.centerX, 0.5f)
    assertEquals(1280f, layout.stage.centerX, 0.5f)
    assertTrue("Stage ${layout.stage} leaves the screen", layout.stage.top >= layout.hud.bottom && layout.stage.bottom <= 1600f)
  }

  @Test
  fun theCameraCutoutPushesTheTopBarDown() {
    val layout = phone(safe = PixelRect(0f, 98f, 1080f, 2340f))

    assertEquals(98f + 36f, layout.hud.top, 0.01f)
    assertEquals(2340f - 36f, layout.stage.bottom, 0.5f)
  }

  @Test
  fun everyTouchBelowTheTopBarCountsAndCardsStayBelowIt() {
    val layout = phone()

    assertEquals(PixelRect(0f, layout.hud.bottom, 1080f, 2340f), layout.dropArea)
    assertTrue("The band above the stage takes touches too", layout.dropArea.top < layout.stage.top)
    assertEquals(PixelRect(36f, layout.hud.bottom + 24f, 1080f - 36f, 2340f - 36f), layout.cardArea)
  }

  @Test
  fun theStageKeepsTheShapeOfTheWorld() {
    listOf(phone(), phone(height = 1500f), tablet()).forEach { layout ->
      assertEquals(frame.width / frame.height, layout.stage.width / layout.stage.height, 1e-4f)
    }
  }

  @Test
  fun worldAndScreenPositionsConvertBothWays() {
    val layout = tablet()

    assertEquals(layout.stage.left, layout.toScreenX(frame.left), 0.01f)
    assertEquals(layout.stage.bottom, layout.toScreenY(frame.bottom), 0.01f)
    assertEquals(3.7f, layout.toWorldX(layout.toScreenX(3.7f)), 1e-4f)
    assertEquals(8.2f, layout.toWorldY(layout.toScreenY(8.2f)), 1e-4f)
  }
}
