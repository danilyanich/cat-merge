package io.github.danilyanich.catmerge

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Proves that local JVM tests compile and run. The game logic tests of the next phase replace this test.
 */
class ToolchainSmokeTest {
  @Test
  fun kotlinAndJunitRun() {
    assertEquals(4, listOf(1, 3).sum())
  }
}
