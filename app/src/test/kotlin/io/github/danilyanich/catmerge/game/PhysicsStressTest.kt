package io.github.danilyanich.catmerge.game

import kotlin.math.hypot
import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Drops many random cats and checks that the pile stays sane: inside the box, settled, and not sinking. */
class PhysicsStressTest {

  @Test
  fun sixtyRandomDropsStayInsideTheBoxAndSettle() {
    val config = GameConfig(dangerLineY = 1000f) // The game never ends in this test.
    val engine = GameEngine(config, seed = 2026)
    val random = Random(7)
    var merges = 0
    val started = System.nanoTime()

    repeat(60) {
      assertTrue(engine.advanceUntil { engine.heldTier != null })
      engine.aim(random.nextFloat() * config.boxWidth)
      engine.drop()
      engine.advance(0.25f)
      merges += engine.drainEvents().count { it is GameEvent.Merged || it is GameEvent.LionsVanished }
      assertInsideTheBox(engine)
    }
    engine.advance(10f)
    merges += engine.drainEvents().count { it is GameEvent.Merged || it is GameEvent.LionsVanished }

    val millis = (System.nanoTime() - started) / 1_000_000
    val fastest = engine.cats.maxOf { hypot(it.vx, it.vy) }
    val overlap = deepestOverlap(engine)
    println(
      "Stress test: ${engine.cats.size} cats left, $merges merges, biggest ${engine.biggestTier}, " +
        "fastest $fastest, deepest overlap $overlap, ${millis} ms"
    )

    assertInsideTheBox(engine)
    assertTrue("Merges happen", merges >= 10)
    assertTrue("The pile settles, but the fastest cat moves at $fastest", fastest < config.restingSpeed)
    assertTrue("Cats sink into each other by $overlap", overlap < 0.03f)
  }

  private fun assertInsideTheBox(engine: GameEngine) {
    val tolerance = 0.02f
    for (cat in engine.cats) {
      if (!cat.x.isFinite() || !cat.y.isFinite()) fail("Cat ${cat.id} has no valid position")
      assertTrue("Cat ${cat.id} pokes into the left wall", cat.x - cat.radius > -tolerance)
      assertTrue("Cat ${cat.id} pokes into the right wall", cat.x + cat.radius < engine.config.boxWidth + tolerance)
      assertTrue("Cat ${cat.id} pokes into the floor", cat.y - cat.radius > -tolerance)
    }
  }

  private fun deepestOverlap(engine: GameEngine): Float {
    val cats = engine.cats.toList()
    var deepest = 0f
    for (i in cats.indices) {
      for (j in i + 1 until cats.size) {
        val a = cats[i]
        val b = cats[j]
        val overlap = a.radius + b.radius - hypot(a.x - b.x, a.y - b.y)
        if (overlap > deepest) deepest = overlap
      }
    }
    return deepest
  }
}
