package io.github.danilyanich.catmerge.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatTierTest {

  @Test
  fun thereAreElevenLevelsFromKittenToLion() {
    assertEquals(11, CatTier.entries.size)
    assertEquals(CatTier.BLACK_KITTEN, CatTier.entries.first())
    assertEquals(CatTier.LION, CatTier.entries.last())
    assertEquals((1..11).toList(), CatTier.entries.map { it.level })
  }

  @Test
  fun everyLevelIsBiggerAndWorthMoreThanTheLevelBelow() {
    CatTier.entries.zipWithNext().forEach { (smaller, bigger) ->
      assertTrue("$bigger must be bigger than $smaller", bigger.radius > smaller.radius)
      assertTrue("$bigger must be worth more than $smaller", bigger.points > smaller.points)
    }
  }

  @Test
  fun everyLevelMergesIntoTheNextAndTheLionIntoNothing() {
    CatTier.entries.zipWithNext().forEach { (smaller, bigger) -> assertEquals(bigger, smaller.next) }
    assertNull(CatTier.LION.next)
  }

  @Test
  fun twoLionsFitSideBySideInTheBox() {
    assertTrue(4 * CatTier.LION.radius < GameConfig().boxWidth)
  }

  @Test
  fun theDropperHandsOutTheFiveSmallestCats() {
    assertEquals(CatTier.entries.take(5), CatTier.SPAWNABLE)
  }
}
