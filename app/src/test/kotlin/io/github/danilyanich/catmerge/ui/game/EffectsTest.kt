package io.github.danilyanich.catmerge.ui.game

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.game.advance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectsTest {

  private val engine = GameEngine(GameConfig(), seed = 1)

  @Test
  fun aMergeBurstsIntoParticlesWithAScorePopupAndThenFades() {
    val effects = Effects()
    effects.onEvent(GameEvent.Merged(catId = 1, tier = CatTier.GRAY_TABBY, x = 5f, y = 3f, points = 30), engine)

    assertTrue(effects.particles.size > 5)
    assertEquals("+30", effects.particles.single { it.kind == Effects.Kind.Score }.text)
    assertEquals(1, effects.particles.count { it.kind == Effects.Kind.Ring })

    repeat(30) { effects.update(0.1f, engine) }
    assertTrue("Every particle is gone after 3 seconds", effects.particles.isEmpty())
  }

  @Test
  fun twoLionsSetOffConfettiAndAFlash() {
    val effects = Effects()
    effects.onEvent(GameEvent.LionsVanished(x = 5f, y = 2.5f, points = 1000), engine)

    assertTrue(effects.particles.count { it.kind == Effects.Kind.Confetti } >= 50)
    assertEquals(1f, effects.flash, 0f)
    assertEquals("+1000", effects.particles.single { it.kind == Effects.Kind.Score }.text)

    effects.update(0.5f, engine)
    assertEquals(0f, effects.flash, 0f)
  }

  @Test
  fun aHardLandingIsRememberedForTheSquashAndRaisesDust() {
    val effects = Effects()
    effects.onEvent(GameEvent.Landed(catId = 7, tier = CatTier.SIAMESE, x = 5f, y = 0f, speed = 12f), engine)

    val landing = effects.landing(7)
    assertNotNull(landing)
    assertTrue(landing!!.strength in 0.5f..1f)
    assertTrue(effects.particles.any { it.kind == Effects.Kind.Dust })
  }

  @Test
  fun aSleepingCatSnoozes() {
    val sleepy = GameEngine(GameConfig(), seed = 2)
    sleepy.spawn(CatTier.WHITE_KITTEN, 5f, CatTier.WHITE_KITTEN.radius)
    sleepy.advance(SLEEP_AFTER_SECONDS.toFloat() + 2f)
    val effects = Effects()

    repeat(40) { effects.update(0.1f, sleepy) }

    assertTrue(effects.particles.any { it.kind == Effects.Kind.Snooze })
  }
}
