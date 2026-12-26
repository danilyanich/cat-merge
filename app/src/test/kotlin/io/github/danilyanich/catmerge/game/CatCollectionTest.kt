package io.github.danilyanich.catmerge.game

import io.github.danilyanich.catmerge.data.decodeCollection
import io.github.danilyanich.catmerge.data.encodeCollection
import org.junit.Assert.assertEquals
import org.junit.Test

class CatCollectionTest {
  @Test
  fun onlyThePairEarnsOneCount() {
    val drop = GameEvent.Dropped(CatTier.BLACK_KITTEN, 4f)
    val kittens = CatCollection().record(drop).record(drop)
    assertEquals(mapOf(CatTier.BLACK_KITTEN to 0), kittens.counts)
    val white = kittens.record(GameEvent.Merged(3, CatTier.WHITE_KITTEN, 4f, 1f, 10))
    assertEquals(mapOf(CatTier.BLACK_KITTEN to 1, CatTier.WHITE_KITTEN to 0), white.counts)
    val chain = white.record(GameEvent.Merged(4, CatTier.GRAY_TABBY, 4f, 1f, 30))
    assertEquals(1, chain.counts[CatTier.WHITE_KITTEN])
    assertEquals(0, chain.counts[CatTier.GRAY_TABBY])
  }

  @Test
  fun aLionPairCountsAndSurvivesStorage() {
    val cats = CatCollection().record(GameEvent.LionsVanished(1f, 2f, 1000))
    assertEquals(mapOf(CatTier.LION to 1), cats.counts)
    assertEquals(cats, decodeCollection(encodeCollection(cats), true))
  }

  @Test
  fun badEntriesDoNotHideValidUnlocks() {
    val cats = decodeCollection("""{"OTHER":5,"LION":0,"TIGER":-1,"CALICO":[]}""", false)
    assertEquals(mapOf(CatTier.LION to 0), cats.counts)
    assertEquals(CatCollection(), decodeCollection("broken", true))
  }
}
