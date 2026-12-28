package io.github.danilyanich.catmerge.game

import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DropperTest {
  private val shares = doubleArrayOf(0.30, 0.25, 0.20, 0.15, 0.10)

  private fun DoubleArray.normalized() = DoubleArray(size) { this[it] / sum() }

  private fun repeats(picks: List<CatTier>) = picks.zipWithNext().count { (a, b) -> a == b }.toDouble() / (picks.size - 1)

  @Test
  fun withoutFairnessEveryCatComesUpInProportionToItsShare() {
    val chance = RisingChance(0.0)
    val random = Random(1234)
    val counts = IntArray(shares.size)
    repeat(200_000) { counts[chance.pick(shares, random.nextDouble()).ordinal]++ }
    shares.forEachIndexed { index, share -> assertEquals("Share of $index", share, counts[index] / 200_000.0, 0.005) }
  }

  @Test
  fun aZeroShareNeverComesUp() {
    for (fairness in listOf(0.0, 1.0)) {
      val chance = RisingChance(fairness)
      val random = Random(99)
      repeat(10_000) { assertEquals(CatTier.WHITE_KITTEN, chance.pick(doubleArrayOf(0.0, 1.0, 0.0, 0.0, 0.0), random.nextDouble())) }
    }
  }

  @Test
  fun theRisingChanceKeepsTheMixAndAvoidsRepeats() {
    val repeatRates = listOf(0.0, 0.5, 1.0, 1.5, 2.0).map { fairness ->
      val chance = RisingChance(fairness)
      val random = Random(8)
      val picks = List(400_000) { chance.pick(shares, random.nextDouble()) }
      for (tier in CatTier.SPAWNABLE) {
        assertEquals("Fairness $fairness, $tier", shares[tier.ordinal], picks.count { it == tier } / 400_000.0, 0.005)
      }
      repeats(picks)
    }
    // Independent picks repeat the cat before in 22.5 % of the drops; the rising chance far less often.
    assertEquals(0.225, repeatRates[0], 0.005)
    assertTrue("Repeats $repeatRates", repeatRates.zipWithNext().all { (softer, stronger) -> stronger < softer })
    assertTrue("Repeats with fairness 1: ${repeatRates[2]}", repeatRates[2] < 0.1)
  }

  @Test
  fun theCountersSurviveASaveAndResetWhenDamaged() {
    val chance = RisingChance(1.0)
    chance.pick(shares, 0.0)
    assertEquals(listOf(1, 2, 2, 2, 2), chance.counters)
    val copy = RisingChance(1.0).apply { counters = chance.counters }
    assertEquals(chance.counters, copy.counters)
    copy.counters = listOf(1, 2)
    assertEquals(List(5) { 1 }, copy.counters)
    copy.counters = listOf(0, 1, 1, 1, 1)
    assertEquals(List(5) { 1 }, copy.counters)
  }

  @Test
  fun theAidFavorsDirectMatchesAndSmallCatsNearTheYarn() {
    val full = GameConfig(aid = 1f)
    val engine = GameEngine(full, seed = 1)
    assertArrayEquals("An empty box", shares, SpawnAid.target(full, engine.cats), 1e-12)

    // A gray tabby on the floor is the only possible direct match.
    engine.spawn(CatTier.GRAY_TABBY, 7f, CatTier.GRAY_TABBY.radius)
    assertArrayEquals(doubleArrayOf(30.0, 25.0, 80.0, 15.0, 10.0).normalized(), SpawnAid.target(full, engine.cats), 1e-12)
    assertArrayEquals(doubleArrayOf(30.0, 25.0, 50.0, 15.0, 10.0).normalized(), SpawnAid.target(GameConfig(), engine.cats), 1e-12)

    // A tuxedo that reaches the yarn makes the pile full, so the bigger cats lose weight.
    engine.spawn(CatTier.TUXEDO, 2f, full.dangerLineY - CatTier.TUXEDO.radius + 0.1f)
    assertArrayEquals(doubleArrayOf(30.0, 20.0, 48.0, 6.0, 2.0).normalized(), SpawnAid.target(full, engine.cats), 1e-12)
    assertArrayEquals("Aid off", shares, SpawnAid.target(GameConfig(aid = 0f), engine.cats), 1e-12)
  }

  @Test
  fun aStrongAidNeverRemovesEveryChance() {
    val config = GameConfig(spawnWeights = listOf(0, 0, 0, 0, 1), aid = 3f)
    val engine = GameEngine(config, seed = 1)
    engine.spawn(CatTier.TUXEDO, 2f, config.dangerLineY)
    assertArrayEquals(doubleArrayOf(0.0, 0.0, 0.0, 0.0, 1.0), SpawnAid.target(config, engine.cats), 0.0)
  }

  @Test
  fun aRestartStartsFreshCounters() {
    val engine = GameEngine(GameConfig(dangerLineY = 1000f), seed = 3)
    repeat(10) {
      engine.aim(1f + it * 0.8f)
      engine.drop()
      engine.advanceUntil { engine.heldTier != null }
    }
    engine.restart()
    // A fresh round counts 1 for every cat, then picks the held cat and the next cat.
    val held = engine.heldTier!!
    val next = engine.nextTier
    val expected = CatTier.SPAWNABLE.map { tier ->
      when (tier) {
        next -> 1
        held -> 2
        else -> 3
      }
    }
    assertEquals(expected, engine.spawnCounters)
  }

  @Test
  fun theLandingPointUsesTheFirstContact() {
    val engine = GameEngine(GameConfig(), seed = 4)
    val kitten = engine.spawn(CatTier.BLACK_KITTEN, 5f, CatTier.BLACK_KITTEN.radius)
    assertEquals(kitten, firstContact(engine.cats, 5f, 0.5f))
    assertEquals(null, firstContact(engine.cats, 7f, 0.5f))
  }
}
