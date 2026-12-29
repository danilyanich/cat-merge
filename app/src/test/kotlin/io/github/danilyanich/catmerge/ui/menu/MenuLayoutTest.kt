package io.github.danilyanich.catmerge.ui.menu

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuLayoutTest {

  /** The sizes of the layout renders; the Galaxy S25 without its camera cutout of about 33 dp. */
  private val screens: List<Pair<Dp, Dp>> =
    listOf(320 to 568, 360 to 640, 360 to 747, 412 to 915, 600 to 960, 750 to 832, 941 to 1506).map { (w, h) -> w.dp to h.dp }

  @Test
  fun theMenuFitsEveryScreenWithItsMargins() {
    for ((width, height) in screens) {
      val menu = MenuLayout.fit(width, height)
      assertTrue("$width x $height: the menu is ${menu.height} tall", menu.height <= height - MenuLayout.MARGIN * 2)
      assertTrue("$width x $height: the buttons are ${menu.rowWidth} wide", menu.rowWidth <= width - MenuLayout.MARGIN * 2)
      assertTrue("$width x $height: the cat is ${menu.hero} wide", menu.hero <= width)
    }
  }

  @Test
  fun everyControlKeepsItsSmallestSize() {
    for ((width, height) in screens) {
      val menu = MenuLayout.fit(width, height)
      assertTrue("$width x $height: small buttons of ${menu.small}", menu.small >= 56.dp)
      assertTrue("$width x $height: a play button of ${menu.play}", menu.play >= 112.dp)
      // The best score uses 0.8 sp per dp of crown: at least 25 sp.
      assertTrue("$width x $height: a crown of ${menu.crown}", menu.crown >= 32.dp)
      assertTrue("$width x $height: a dot of ${menu.dot}", menu.dot >= 14.dp)
    }
  }

  @Test
  fun theTabletKeepsItsControls() {
    val menu = MenuLayout.fit(941.dp, 1506.dp)

    assertEquals(235f, menu.play.value, 0.1f)
    assertEquals(112.8f, menu.small.value, 0.1f)
    assertEquals(67.7f, menu.crown.value, 0.1f)
  }
}
