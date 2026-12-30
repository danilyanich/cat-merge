package io.github.danilyanich.catmerge.ui.game

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.game.advance
import io.github.danilyanich.catmerge.game.advanceUntil
import io.github.danilyanich.catmerge.ui.art.CatFace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectsTest {

  private val engine = GameEngine(GameConfig(), seed = 1)

  @Test fun onlyAReleasedCatExcitesItsFirstMatchingPartner() {
    val tier = checkNotNull(engine.heldTier)
    val partner = engine.spawn(tier, 5f, tier.radius)
    engine.advance(1.5f)
    val effects = CatAnimations()
    effects.update(0f, engine)
    assertTrue(effects.face(partner.id) != CatFace.Expectant)
    engine.drop()
    engine.advance(0.3f)
    effects.update(0.3f, engine)
    assertEquals(CatFace.Expectant, effects.face(partner.id))
    engine.spawn(CatTier.TUXEDO, 5f, 4f)
    effects.update(0f, engine)
    assertTrue(effects.face(partner.id) != CatFace.Expectant)
  }

  @Test fun onlyNearbyCatsReactToMergesAndHardImpacts() {
    val tier = CatTier.WHITE_KITTEN
    val near = engine.spawn(tier, 2f, tier.radius)
    val far = engine.spawn(tier, 8f, tier.radius)
    val effects = CatAnimations()
    engine.advance(2f)
    val landing = GameEvent.Landed(-1, tier, 3f, 0f, 5f)
    effects.onEvent(landing, engine)
    effects.update(0f, engine)
    assertTrue(effects.face(near.id) != CatFace.Surprised)
    for (event in listOf(landing.copy(speed = 19f), GameEvent.Merged(-1, tier, 3f, 0.6f, 10))) {
      effects.onEvent(event, engine)
      effects.update(0f, engine)
      assertEquals(CatFace.Surprised, effects.face(near.id))
      assertTrue(effects.face(far.id) != CatFace.Surprised)
      engine.advance(0.4f)
      effects.update(0.4f, engine)
      assertTrue(effects.face(near.id) != CatFace.Surprised)
    }
  }

  @Test
  fun aHeavyLandingStartlesTheTopKittenButNotTheOneUnderIt() {
    val config = GameConfig(dropJitter = 0f, spawnWeights = listOf(0, 0, 0, 0, 1))
    val pile = GameEngine(config, seed = 1)
    val bottom = pile.spawn(CatTier.BLACK_KITTEN, 5f, CatTier.BLACK_KITTEN.radius)
    val top = pile.spawn(CatTier.WHITE_KITTEN, 5f, bottom.top + CatTier.WHITE_KITTEN.radius)
    pile.advance(1.5f)
    pile.drop()
    assertTrue(pile.advanceUntil { pile.cats.last().hasLanded })

    val effects = CatAnimations()
    for (event in pile.drainEvents()) effects.onEvent(event, pile)
    effects.update(0f, pile)
    assertEquals(CatFace.Surprised, effects.face(top.id))
    assertNotEquals(CatFace.Surprised, effects.face(bottom.id))
  }

  @Test
  fun aMergeBurstsIntoParticlesWithAScorePopupAndThenFades() {
    val effects = CatAnimations()
    effects.onEvent(GameEvent.Merged(catId = 1, tier = CatTier.GRAY_TABBY, x = 5f, y = 3f, points = 30), engine)

    assertTrue(effects.particles.items.size > 5)
    assertEquals("+30", effects.particles.items.single { it.kind == Particles.Kind.Score }.text)
    assertEquals(1, effects.particles.items.count { it.kind == Particles.Kind.Ring })

    repeat(30) { effects.update(0.1f, engine) }
    assertTrue("Every particle is gone after 3 seconds", effects.particles.items.isEmpty())
  }

  @Test
  fun twoLionsSetOffConfettiAndAFlash() {
    val effects = CatAnimations()
    effects.onEvent(GameEvent.LionsVanished(x = 5f, y = 2.5f, points = 1000), engine)

    assertTrue(effects.particles.items.count { it.kind == Particles.Kind.Confetti } >= 50)
    assertEquals(1f, effects.particles.flash, 0f)
    assertEquals("+1000", effects.particles.items.single { it.kind == Particles.Kind.Score }.text)

    effects.update(0.5f, engine)
    assertEquals(0f, effects.particles.flash, 0f)
  }

  @Test
  fun aHardLandingIsRememberedForTheSquashAndRaisesDust() {
    val effects = CatAnimations()
    effects.onEvent(GameEvent.Landed(catId = 7, tier = CatTier.SIAMESE, x = 5f, y = 0f, speed = 12f), engine)

    val landing = effects.landing(7)
    assertNotNull(landing)
    assertTrue(landing!!.strength in 0.5f..1f)
    assertTrue(effects.particles.items.any { it.kind == Particles.Kind.Dust })
  }

  @Test
  fun aPausedCatBlinksWithoutAdvancingPhysics() {
    val cat = engine.spawn(CatTier.WHITE_KITTEN, 5f, CatTier.WHITE_KITTEN.radius)
    engine.advance(2f)
    val animations = CatAnimations()
    val faces = List(60) {
      animations.update(0.1f, engine)
      animations.face(cat.id)
    }
    assertTrue(CatFace.Blink in faces && CatFace.Idle in faces)
  }

  @Test
  fun aSleepingCatSnoozes() {
    val sleepy = GameEngine(GameConfig(), seed = 2)
    sleepy.spawn(CatTier.WHITE_KITTEN, 5f, CatTier.WHITE_KITTEN.radius)
    sleepy.advance(SLEEP_AFTER_SECONDS.toFloat() + 2f)
    val effects = CatAnimations()

    repeat(40) { effects.update(0.1f, sleepy) }

    assertTrue(effects.particles.items.any { it.kind == Particles.Kind.Snooze })
  }
}
