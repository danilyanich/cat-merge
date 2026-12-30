package io.github.danilyanich.catmerge.ui.gallery

import io.github.danilyanich.catmerge.game.CatTier
import org.junit.Assert.*
import org.junit.Test

class PettingTest {
  @Test fun aLongFrameThatCrossesALandingCompressesTheCushionOnce() {
    fun impacts(tier: CatTier) = (0..10).count { lands(tier, it * 0.09f, (it + 1) * 0.09f) }
    assertEquals(2, impacts(CatTier.BLACK_KITTEN))
    assertEquals(1, impacts(CatTier.TIGER))
    assertEquals(1, impacts(CatTier.PERSIAN))
  }

  @Test
  fun strokingLeansAndLeavesHeartsThenSettles() {
    val pet = Petting()
    pet.begin()
    assertTrue(pet.move(0.8f, 0.4f, 0.3f, 0f))
    pet.advance(0.1f)
    assertTrue(pet.lean > 0f && pet.squash && pet.happy)
    assertEquals(1, pet.hearts.size)
    assertFalse(pet.end(120))
    pet.advance(1f)
    assertTrue(pet.hearts.isEmpty())
    assertFalse(pet.happy)
    assertEquals(0f, pet.lean, 0.001f)
  }

  @Test
  fun aTapHopsButACancelledStrokeDoesNot() {
    val pet = Petting()
    pet.begin()
    assertFalse(pet.move(0.5f, 0.5f, 0.01f, 0f))
    assertTrue(pet.end(120))
    pet.advance(0.16f)
    assertTrue(petPose(CatTier.BLACK_KITTEN, pet.reactionAge).lift > 0.07f)
    pet.advance(0.16f)
    assertEquals(0f, petPose(CatTier.BLACK_KITTEN, pet.reactionAge).lift, 0.001f)
    pet.advance(0.16f)
    assertTrue(petPose(CatTier.BLACK_KITTEN, pet.reactionAge).lift > 0.07f)
    pet.begin()
    pet.cancel()
    assertFalse(pet.end(120))
  }

  @Test fun everyBreedHasADistinctResponseThatSettles() {
    val poses = CatTier.entries.map { tier -> (1..6).map { petPose(tier, it * 0.1f) } }
    assertEquals(CatTier.entries.size, poses.distinct().size)
    for (tier in CatTier.entries) assertEquals(PetPose(), petPose(tier, 0.7f))
  }
}
