package io.github.danilyanich.catmerge.ui.game

import org.junit.Assert.*
import org.junit.Test

class DropInputTest {
  private val input = DropInput(PixelRect(10f, 20f, 90f, 100f))

  @Test fun onlyTapsInTheAreaDrop() {
    input.down(1, 40f, 10f)
    assertFalse(input.release(1, false))
    input.down(2, 40f, 30f)
    input.down(3, 5f, 40f)
    assertFalse(input.release(3, false))
    assertTrue(input.release(2, false))
  }

  @Test fun restingFingerDoesNotBlockLaterTapsOrDropOnRelease() {
    input.down(1, 20f, 30f)
    for (id in 2L..4L) {
      input.down(id, 50f, 50f)
      assertTrue(input.release(id, false))
    }
    assertFalse(input.release(1, false))
  }

  @Test fun cancellationDiscardsOwnership() {
    input.down(1, 40f, 30f)
    assertFalse(input.release(1, true))
    assertFalse(input.owns(1))
  }
}
