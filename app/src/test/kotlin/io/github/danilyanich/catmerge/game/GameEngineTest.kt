package io.github.danilyanich.catmerge.game

import io.github.danilyanich.catmerge.game.GameEngine.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

  private val kitten = CatTier.BLACK_KITTEN

  @Test
  fun aDropPutsTheHeldCatAtTheAimAndStartsTheCooldown() {
    val engine = GameEngine(GameConfig(), seed = 1)
    val held = engine.heldTier!!
    val next = engine.nextTier

    engine.aim(3f)
    assertTrue(engine.drop())

    val cat = engine.cats.single()
    assertEquals(held, cat.tier)
    assertEquals("The drop lands within a few pixels of the aim", 3f, cat.x, 0.05f)
    assertEquals(engine.config.dropY, cat.y, 1e-4f)
    assertNull(engine.heldTier)
    assertFalse("No second drop during the cooldown", engine.drop())
    assertEquals(listOf(GameEvent.Dropped(held, cat.x)), engine.drainEvents())

    engine.advance(engine.config.dropCooldownSeconds + 0.02f)
    assertEquals(next, engine.heldTier)
    assertTrue(engine.drop())
  }

  @Test
  fun aDroppedCatReportsItsFirstLandingOnce() {
    val engine = GameEngine(GameConfig(), seed = 15)
    val held = engine.heldTier!!
    engine.aim(5f)
    engine.drop()

    engine.advance(2f)

    val landing = engine.drainEvents().filterIsInstance<GameEvent.Landed>().single()
    assertEquals(held, landing.tier)
    assertTrue("Landing speed ${landing.speed}", landing.speed > 10f)
    assertEquals(0f, landing.y, 0.1f)
  }

  @Test
  fun catsDroppedOnTheSameSpotToppleInsteadOfBalancingInATower() {
    val engine = GameEngine(GameConfig(dangerLineY = 1000f), seed = 16)
    repeat(12) {
      engine.aim(5f)
      engine.drop()
      engine.advanceUntil { engine.heldTier != null }
    }
    engine.advance(3f)

    val highest = engine.cats.maxOf { it.top }
    assertTrue("The pile reaches $highest units, like a tower", highest < 7f)
  }

  @Test
  fun theAimKeepsTheHeldCatBetweenTheWalls() {
    val engine = GameEngine(GameConfig(), seed = 2)
    val radius = engine.heldTier!!.radius

    engine.aim(-5f)
    assertEquals(radius, engine.aimX, 1e-6f)

    engine.aim(50f)
    assertEquals(engine.config.boxWidth - radius, engine.aimX, 1e-6f)
  }

  @Test
  fun twoEqualCatsMergeIntoTheNextLevelBetweenThem() {
    val engine = GameEngine(GameConfig(), seed = 3)
    val r = kitten.radius
    engine.spawn(kitten, 4f, r)
    engine.spawn(kitten, 4f + 2 * r - 0.01f, r)

    engine.advance(0.1f)

    val cat = engine.cats.single()
    assertEquals(CatTier.WHITE_KITTEN, cat.tier)
    assertEquals(4f + r, cat.x, 0.1f)
    assertEquals(CatTier.WHITE_KITTEN.points, engine.score)
    assertEquals(CatTier.WHITE_KITTEN, engine.biggestTier)
    val merged = engine.drainEvents().filterIsInstance<GameEvent.Merged>().single()
    assertEquals(cat.id, merged.catId)
    assertEquals(CatTier.WHITE_KITTEN, merged.tier)
    assertEquals(CatTier.WHITE_KITTEN.points, merged.points)
  }

  @Test
  fun differentCatsDoNotMerge() {
    val engine = GameEngine(GameConfig(), seed = 4)
    val white = CatTier.WHITE_KITTEN
    engine.spawn(kitten, 4f, kitten.radius)
    engine.spawn(white, 4f + kitten.radius + white.radius - 0.01f, white.radius)

    engine.advance(1f)

    assertEquals(listOf(kitten, white), engine.cats.map { it.tier })
    assertEquals(0, engine.score)
  }

  @Test
  fun aCatInTwoContactsCanOnlyMergeOnceInTheSameStep() {
    val engine = GameEngine(seed = 4)
    val r = kitten.radius
    // The middle kitten touches both neighbors. A separate pair touches at the other wall.
    for (x in listOf(1f, 1.83f, 2.66f, 8f, 8.83f)) engine.spawn(kitten, x, r)
    engine.step()
    assertEquals(1, engine.cats.count { it.tier == kitten })
    assertEquals(2, engine.cats.count { it.tier == CatTier.WHITE_KITTEN })
    assertEquals(2 * CatTier.WHITE_KITTEN.points, engine.score)
    assertEquals(2, engine.drainEvents().filterIsInstance<GameEvent.Merged>().size)
  }

  @Test
  fun aMergedCatMergesAgainWithAnEqualNeighbor() {
    val engine = GameEngine(GameConfig(), seed = 5)
    val r = kitten.radius
    val left = 3f
    val right = left + 2 * r - 0.01f
    engine.spawn(kitten, left, r)
    engine.spawn(kitten, right, r)
    // This white kitten sits just above the pair and meets the white kitten that the pair becomes.
    engine.spawn(CatTier.WHITE_KITTEN, (left + right) / 2, 1.3f)

    engine.advance(1f)

    assertEquals(CatTier.GRAY_TABBY, engine.cats.single().tier)
    assertEquals(CatTier.WHITE_KITTEN.points + CatTier.GRAY_TABBY.points, engine.score)
    assertEquals(CatTier.GRAY_TABBY, engine.biggestTier)
  }

  @Test
  fun twoLionsLeaveTheBoxWithABonus() {
    val engine = GameEngine(GameConfig(), seed = 6)
    val r = CatTier.LION.radius
    engine.spawn(CatTier.LION, r, r)
    engine.spawn(CatTier.LION, 3 * r - 0.01f, r)

    engine.advance(0.1f)

    assertTrue(engine.cats.isEmpty())
    assertEquals(engine.config.lionPairBonus, engine.score)
    assertEquals(1, engine.drainEvents().filterIsInstance<GameEvent.LionsVanished>().size)
  }

  @Test
  fun aCatAboveTheYarnLineEndsTheGameAfterTheWarningTime() {
    val config = GameConfig(dangerLineY = 0.5f)
    val engine = GameEngine(config, seed = 7)
    engine.spawn(kitten, 5f, kitten.radius) // Its top (0.84) is above the line.

    engine.advance(config.warningDelaySeconds)
    assertTrue(engine.isWarning)
    assertEquals(0f, engine.warningProgress, 0.001f)
    engine.advance(config.warningSeconds - 0.1f)
    assertEquals(Phase.Playing, engine.phase)
    assertTrue(engine.isWarning)
    assertTrue(engine.warningProgress in 0.9f..1f)

    engine.advance(0.2f)
    assertEquals(Phase.GameOver, engine.phase)
    val events = engine.drainEvents()
    assertEquals(1, events.count { it == GameEvent.WarningStarted })
    assertEquals(GameEvent.GameOver(0), events.last())
    assertFalse(engine.drop())
  }

  @Test
  fun aFreshlyDroppedCatGetsAGracePeriod() {
    val config = GameConfig(dangerLineY = 0.5f)
    val engine = GameEngine(config, seed = 8)
    engine.aim(5f)
    engine.drop()

    engine.advance(config.freshDropGraceSeconds - 0.1f)
    assertFalse(engine.isWarning)

    engine.advance(config.warningDelaySeconds + 0.2f)
    assertTrue(engine.isWarning)

    engine.advance(config.warningSeconds)
    assertEquals(Phase.GameOver, engine.phase)
  }

  @Test
  fun aBriefCrossingStaysSilent() {
    val engine = GameEngine(GameConfig(dangerLineY = 0.9f), seed = 9)
    engine.spawn(kitten, 5f, 2f)
    engine.advance(1f)
    assertFalse(engine.isWarning)
    assertTrue(engine.drainEvents().isEmpty())
  }

  @Test
  fun theWarningEndsWhenNoCatStaysAboveTheLine() {
    val engine = GameEngine(GameConfig(dangerLineY = 0.9f), seed = 9)
    engine.spawn(kitten, 5f, 6f) // In the air above the line; it lands below the line.

    assertTrue(engine.advanceUntil(0.5f) { engine.isWarning })
    assertTrue(engine.advanceUntil(1.5f) { !engine.isWarning })

    assertEquals(Phase.Playing, engine.phase)
    assertEquals(listOf(GameEvent.WarningStarted, GameEvent.WarningEnded), engine.drainEvents())
  }

  @Test
  fun theDropperHandsOutSmallCatsInTheSameOrderForTheSameSeed() {
    fun handedOut(seed: Long): List<CatTier> {
      val engine = GameEngine(GameConfig(dangerLineY = 1000f), seed)
      return List(20) { index ->
        val tier = engine.heldTier!!
        engine.aim(if (index % 2 == 0) 2f else 8f)
        engine.drop()
        engine.advanceUntil { engine.heldTier != null }
        tier
      }
    }

    val first = handedOut(10)
    assertTrue(first.all { it in CatTier.SPAWNABLE })
    assertEquals(first, handedOut(10))
  }

  @Test
  fun theSameSeedAndInputsGiveTheSamePile() {
    fun play(): List<Triple<CatTier, Float, Float>> {
      val engine = GameEngine(GameConfig(dangerLineY = 1000f), seed = 11)
      repeat(15) { index ->
        engine.aim(1f + index * 7 % 9)
        engine.drop()
        engine.advanceUntil { engine.heldTier != null }
      }
      engine.advance(3f)
      return engine.cats.map { Triple(it.tier, it.x, it.y) }
    }

    assertEquals(play(), play())
  }

  @Test
  fun updateRunsFixedStepsForTheFrameTime() {
    val engine = GameEngine(GameConfig(), seed = 12)
    val step = engine.config.stepSeconds.toDouble()

    engine.update(1f / 90f)
    assertEquals(2 * step, engine.time, 1e-6)

    engine.update(1f / 60f)
    assertEquals(5 * step, engine.time, 1e-6)

    engine.update(step.toFloat() / 2)
    assertEquals(5 * step, engine.time, 1e-6)
    assertEquals(0.5f, engine.interpolation, 0.01f)
  }

  @Test
  fun theLandingPointIsTheFloorOrTheFirstCatBelow() {
    val engine = GameEngine(GameConfig(), seed = 14)
    val held = CatTier.WHITE_KITTEN.radius
    assertEquals(0f, engine.landingBottom(5f, held), 1e-6f)

    engine.spawn(kitten, 5f, kitten.radius)
    // Straight above the kitten, the falling cat lands on the kitten's top.
    assertEquals(2 * kitten.radius, engine.landingBottom(5f, held), 1e-4f)
    // Far enough to the side, it misses the kitten and lands on the floor.
    assertEquals(0f, engine.landingBottom(5f + kitten.radius + held + 0.01f, held), 1e-6f)
  }

  @Test
  fun restartEmptiesTheBoxAndResetsTheScore() {
    val engine = GameEngine(GameConfig(), seed = 13)
    val r = kitten.radius
    engine.spawn(kitten, 4f, r)
    engine.spawn(kitten, 4f + 2 * r - 0.01f, r)
    engine.advance(0.2f)
    assertTrue(engine.score > 0)

    engine.restart()

    assertTrue(engine.cats.isEmpty())
    assertEquals(0, engine.score)
    assertEquals(0.0, engine.time, 0.0)
    assertEquals(Phase.Playing, engine.phase)
    assertNull(engine.biggestTier)
    assertNotNull(engine.heldTier)
    assertTrue(engine.drainEvents().isEmpty())
  }
}
