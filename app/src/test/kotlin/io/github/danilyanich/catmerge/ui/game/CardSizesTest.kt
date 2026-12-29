package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.ui.theme.Sizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardSizesTest {

  private val cards: Map<String, (Sizes) -> DpSize> =
    mapOf(
      "pause card" to { sizes -> pauseCardSize(sizes, buttons = 4) },
      "pause card without restart" to { sizes -> pauseCardSize(sizes, buttons = 3) },
      "game-over card" to { sizes -> gameOverCardSize(sizes, portrait = true) },
      "game-over card without a cat" to { sizes -> gameOverCardSize(sizes, portrait = false) },
    )

  @Test
  fun theTabletGetsTheCardsItHadBefore() {
    // The card area of the Lenovo Idea Tab Plus: below the top bar, inside the margins.
    val room = DpSize(909.dp, 1331.dp)

    for ((name, card) in cards) assertEquals(name, Sizes.Regular, fitCard(room, card))
    assertEquals(DpSize(572.dp, 436.dp), pauseCardSize(Sizes.Regular, buttons = 4))
  }

  @Test
  fun everyCardFitsTheSmallestPhoneAndFillsOneSide() {
    // The card area of a phone of 320 x 568 dp.
    val room = DpSize(296.dp, 450.dp)

    for ((name, card) in cards) {
      val size = card(fitCard(room, card))
      assertTrue("The $name is $size, too big for $room", size.width <= room.width + 0.01.dp && size.height <= room.height + 0.01.dp)
      assertTrue("The $name of $size could be bigger", room.width - size.width < 0.5.dp || room.height - size.height < 0.5.dp)
    }
  }

  @Test
  fun aRoomSmallerThanTheCompactCardGetsTheCompactCard() {
    assertEquals(Sizes.Compact, fitCard(DpSize(200.dp, 200.dp)) { pauseCardSize(it, buttons = 4) })
  }
}
