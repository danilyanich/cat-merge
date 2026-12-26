package io.github.danilyanich.catmerge.ui.gallery

import io.github.danilyanich.catmerge.game.CatTier
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryLayoutTest {
  @Test
  fun everyCatFitsWithRoomForAStroke() {
    for ((width, height) in listOf(1280 to 800, 800 to 1280, 1506 to 941, 941 to 1506)) {
      val layout = GalleryLayout.fit(width - 40f, height - 112f)
      val rows = CatTier.entries.chunked(layout.columns).size
      assertTrue(layout.side * layout.columns <= width - 39.9f)
      assertTrue(layout.side * GalleryLayout.ASPECT * rows <= height - 111.9f)
      assertTrue(layout.side >= 190f)
    }
  }
}
