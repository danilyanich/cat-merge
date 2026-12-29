package io.github.danilyanich.catmerge.ui.gallery

import io.github.danilyanich.catmerge.game.CatTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryLayoutTest {

  /**
   * The room for the grid at the sizes of the layout renders: the screen without the margins, the
   * back button, and the gap below it. The Galaxy S25 also loses its camera cutout of about 33 dp.
   */
  private val rooms =
    mapOf(
      "Small phone" to (296f to 476f),
      "Compact phone" to (336f to 548f),
      "Galaxy S25" to (336f to 655f),
      "Large phone" to (388f to 823f),
      "Small tablet" to (568f to 844f),
      "Foldable" to (726f to 740f),
      "Idea Tab Plus" to (909f to 1390f),
      "Window wider than tall" to (1256f to 708f),
    )

  @Test
  fun everyCatFitsEveryScreen() {
    for ((name, room) in rooms) {
      val (width, height) = room
      val layout = GalleryLayout.fit(width, height)
      assertTrue("$name: the grid is too wide", layout.side * layout.columns <= width + 0.01f)
      assertTrue("$name: the grid is too tall", layout.side * layout.aspect * layout.rows <= height + 0.01f)
      assertTrue("$name: room for every cat", layout.columns * layout.rows >= CatTier.entries.size)
    }
  }

  @Test
  fun spareHeightMakesTheTilesTaller() {
    val phone = GalleryLayout.fit(336f, 655f)
    assertEquals(3, phone.columns)
    assertTrue("Taller tiles", phone.aspect > GalleryLayout.ASPECT)
    assertEquals("The grid fills the height", 655f, phone.side * phone.aspect * phone.rows, 0.01f)
    assertEquals("No tile gets taller than the limit", GalleryLayout.MAX_ASPECT, GalleryLayout.fit(336f, 700f).aspect, 1e-4f)

    val tablet = GalleryLayout.fit(909f, 1390f)
    assertEquals("The tablet has no spare height", GalleryLayout.ASPECT, tablet.aspect, 1e-4f)
    assertTrue("The tablet keeps big tiles of ${tablet.side} dp", tablet.side >= 290f)
  }
}
