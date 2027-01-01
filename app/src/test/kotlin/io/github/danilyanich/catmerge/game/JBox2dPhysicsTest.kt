package io.github.danilyanich.catmerge.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JBox2dPhysicsTest {

  /** Merges remove cats from under sleeping cats. JBox2D must wake them. */
  @Test
  fun aSleepingCatFallsWhenTheCatsBelowItDisappear() {
    val small = 0.42f
    val big = 0.64f
    // The box is exactly two small cats wide, so the pile cannot spread out.
    val config = GameConfig(boxWidth = 4 * small)
    val physics = JBox2dPhysics(config)
    physics.add(1, small, small, small, 0f, 0f, 0f, 0f)
    physics.add(2, small, 3 * small, small, 0f, 0f, 0f, 0f)
    physics.add(3, big, 2 * small, 1.4f, 0f, 0f, 0f, 0f)

    repeat(3 * 180) { physics.step(config.stepSeconds) }
    val state = BodyState()
    physics.read(3, state)
    assertTrue("The big cat rests on the two small cats", state.y > big + 0.3f)
    assertFalse("Box2D lets the resting pile sleep", physics.isAwake(3))

    physics.remove(1)
    physics.remove(2)
    repeat(180) { physics.step(config.stepSeconds) }

    physics.read(3, state)
    assertEquals("The big cat lies on the floor", big, state.y, 0.01f)
  }

  @Test
  fun touchingPairsReportsOnlyCatsThatTouch() {
    val config = GameConfig()
    val physics = JBox2dPhysics(config)
    physics.add(1, 0.5f, 2f, 0.5f, 0f, 0f, 0f, 0f)
    physics.add(2, 0.5f, 2.99f, 0.5f, 0f, 0f, 0f, 0f)
    physics.add(3, 0.5f, 7f, 0.5f, 0f, 0f, 0f, 0f)

    physics.step(config.stepSeconds)

    val pairs = mutableListOf<Set<Int>>()
    physics.forEachTouchingPair { a, b -> pairs.add(setOf(a, b)) }
    assertEquals(listOf(setOf(1, 2)), pairs)
  }
}
