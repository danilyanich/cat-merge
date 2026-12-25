package io.github.danilyanich.catmerge.ui.game

import io.github.danilyanich.catmerge.game.GameConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageLayoutTest {

  private val frame = WorldFrame.of(GameConfig())

  // 16 dp, 200 dp, and 150 dp in pixels at the density of the Lenovo Idea Tab Plus (1.7).
  private val padding = 27f
  private val minSidePanel = 340f
  private val minTopPanel = 255f

  private fun layout(width: Float, height: Float) =
    StageLayout.compute(width, height, frame, padding, minSidePanel, minTopPanel)

  @Test
  fun landscapePutsTheHudBesideTheStage() {
    val layout = layout(2560f, 1600f)

    assertEquals(HudPlacement.Sides, layout.hud)
    assertEquals(2, layout.hudAreas.size)
    layout.hudAreas.forEach { assertTrue("Side panel width ${it.width}", it.width >= minSidePanel) }
    assertEquals("The stage is centered", 1280f, layout.stage.centerX, 0.5f)
    assertInside(layout.stage, 2560f, 1600f)
  }

  @Test
  fun portraitPutsTheHudAboveTheStage() {
    val layout = layout(1600f, 2560f)

    assertEquals(HudPlacement.Top, layout.hud)
    val top = layout.hudAreas.single()
    assertTrue("Top panel height ${top.height}", top.height >= minTopPanel)
    assertEquals("The stage sits at the bottom", 2560f - padding, layout.stage.bottom, 0.5f)
    assertInside(layout.stage, 1600f, 2560f)
  }

  @Test
  fun theStageKeepsTheShapeOfTheWorld() {
    listOf(layout(2560f, 1600f), layout(1600f, 2560f), layout(1080f, 2400f)).forEach { layout ->
      assertEquals(frame.width / frame.height, layout.stage.width / layout.stage.height, 1e-4f)
    }
  }

  @Test
  fun worldAndScreenPositionsConvertBothWays() {
    val layout = layout(2560f, 1600f)

    assertEquals(layout.stage.left, layout.toScreenX(frame.left), 0.01f)
    assertEquals(layout.stage.bottom, layout.toScreenY(frame.bottom), 0.01f)
    assertEquals(3.7f, layout.toWorldX(layout.toScreenX(3.7f)), 1e-4f)
    assertEquals(8.2f, layout.toWorldY(layout.toScreenY(8.2f)), 1e-4f)
  }

  private fun assertInside(stage: PixelRect, width: Float, height: Float) {
    assertTrue("Stage $stage leaves the screen", stage.left >= 0f && stage.top >= 0f)
    assertTrue("Stage $stage leaves the screen", stage.right <= width && stage.bottom <= height)
  }
}
