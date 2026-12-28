package io.github.danilyanich.catmerge.game

import io.github.danilyanich.catmerge.data.decodeSavedGame
import io.github.danilyanich.catmerge.data.encodeSavedGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedGameTest {

  private fun playedEngine(): GameEngine {
    val engine = GameEngine(GameConfig(dangerLineY = 1000f), seed = 21)
    repeat(12) { index ->
      engine.aim(1.5f + index * 0.6f)
      engine.drop()
      engine.advanceUntil { engine.heldTier != null }
    }
    engine.advance(0.3f)
    return engine
  }

  @Test
  fun aRestoredGameHasTheSamePileScoreAndDropper() {
    val original = playedEngine()
    val saved = original.snapshot()

    val restored = GameEngine(GameConfig(dangerLineY = 1000f), seed = 99)
    restored.restore(saved)

    assertEquals(original.score, restored.score)
    assertEquals(original.heldTier, restored.heldTier)
    assertEquals(original.nextTier, restored.nextTier)
    assertEquals(original.aimX, restored.aimX, 1e-6f)
    assertEquals(original.biggestTier, restored.biggestTier)
    assertEquals(original.time, restored.time, 1e-9)
    assertTrue("The dropper has counted", original.spawnCounters.any { it > 1 })
    assertEquals(original.spawnCounters, restored.spawnCounters)
    assertEquals(original.cats.map { it.tier }, restored.cats.map { it.tier })
    original.cats.zip(restored.cats).forEach { (a, b) ->
      assertEquals(a.x, b.x, 1e-6f)
      assertEquals(a.y, b.y, 1e-6f)
      assertEquals(a.angle, b.angle, 1e-6f)
      assertEquals(a.bornAt, b.bornAt, 1e-9)
    }
  }

  @Test
  fun aRestoredGamePlaysOn() {
    val restored = GameEngine(GameConfig(dangerLineY = 1000f), seed = 5)
    restored.restore(playedEngine().snapshot())

    restored.advance(3f)
    restored.drop()
    restored.advance(2f)

    assertTrue(restored.cats.all { it.x.isFinite() && it.y.isFinite() && it.y > 0f })
    assertEquals(GameEngine.Phase.Playing, restored.phase)
  }

  @Test
  fun theSaveSurvivesTheTripThroughJson() {
    val saved = playedEngine().snapshot()
    assertEquals(saved, decodeSavedGame(encodeSavedGame(saved)))
  }

  @Test
  fun everySaveRecordsItsVersion() {
    val text = encodeSavedGame(playedEngine().snapshot())
    assertTrue("The save starts with ${text.take(30)}", text.contains("\"version\":${SavedGame.CURRENT_VERSION}"))
  }

  /** The format of the first builds, which wrote no version field and no dropper counters. */
  private val firstFormat =
    """
    {"score":0,"time":3.5,"heldTier":"WHITE_KITTEN","nextTier":"GRAY_TABBY","aimX":7.0,"biggestTier":null,
    "cats":[{"tier":"BLACK_KITTEN","x":3.0352173,"y":0.4277439,"angle":0.0,"vx":0.0,"vy":0.0,
    "angularVelocity":0.0,"origin":"Dropped","age":3.5}]}
    """
      .trimIndent()

  @Test
  fun aSaveWithoutAVersionCountsAsVersionOne() {
    assertEquals(listOf(CatTier.BLACK_KITTEN), decodeSavedGame(firstFormat, currentVersion = 1)?.cats?.map { it.tier })
    assertNull("A later version starts fresh", decodeSavedGame(firstFormat, currentVersion = 2))
  }

  @Test
  fun aSaveWithoutCountersRestoresWithFreshCounters() {
    val saved = decodeSavedGame(firstFormat, currentVersion = 1)!!
    assertTrue(saved.spawnCounters.isEmpty())
    val restored = GameEngine(GameConfig(dangerLineY = 1000f), seed = 6)
    restored.restore(saved)
    assertEquals(List(5) { 1 }, restored.spawnCounters)
    assertEquals(CatTier.WHITE_KITTEN, restored.heldTier)
    assertEquals(CatTier.GRAY_TABBY, restored.nextTier)
  }

  @Test
  fun eachVersionLoadsOnlyItsOwnSaves() {
    val saved = playedEngine().snapshot()
    val versionOne = encodeSavedGame(saved.copy(version = 1))
    val versionTwo = encodeSavedGame(saved.copy(version = 2))

    assertNotNull(decodeSavedGame(versionOne, currentVersion = 1))
    assertNull("Version 2 starts fresh with a save of version 1", decodeSavedGame(versionOne, currentVersion = 2))
    assertNotNull(decodeSavedGame(versionTwo, currentVersion = 2))
    assertNull("Version 1 starts fresh with a save of version 2", decodeSavedGame(versionTwo, currentVersion = 1))
  }

  @Test
  fun aDamagedOrOutdatedSaveStartsAFreshGame() {
    assertNull(decodeSavedGame("this is not a saved game"))
    val outdated = encodeSavedGame(playedEngine().snapshot().copy(version = SavedGame.CURRENT_VERSION + 1))
    assertNull(decodeSavedGame(outdated))
  }
}
