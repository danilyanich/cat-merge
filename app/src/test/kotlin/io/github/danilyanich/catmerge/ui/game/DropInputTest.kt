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

  @Test fun releasingInTheBarCancelsButReturningToTheBoxRearms() {
    input.down(1, 50f, 80f)
    input.move(1, 19f)
    assertTrue(input.cancelling)
    assertFalse(input.release(1, false))
    assertFalse(input.cancelling)
    input.down(2, 50f, 80f)
    input.move(2, 10f)
    input.move(2, 20f)
    assertTrue(input.release(2, false))
  }

  @Test fun anOlderFingerCannotCancelOrRearmTheNewFinger() {
    input.down(1, 50f, 80f)
    input.move(1, 10f)
    input.down(2, 40f, 30f)
    input.move(1, 5f)
    assertFalse(input.cancelling)
    input.move(2, 10f)
    input.move(1, 50f)
    assertFalse(input.release(1, false))
    assertFalse(input.release(2, false))
  }
}
