package io.github.danilyanich.catmerge.ui.gallery

import org.junit.Assert.*
import org.junit.Test

class PettingTest {
  @Test
  fun strokingLeansAndLeavesHeartsThenSettles() {
    val pet = Petting()
    pet.begin()
    assertTrue(pet.move(0.8f, 0.4f, 0.3f, 0f))
    pet.advance(0.1f)
    assertTrue(pet.lean > 0f && pet.squash && pet.happy)
    assertEquals(1, pet.hearts.size)
    assertFalse(pet.end(120))
    pet.advance(1f)
    assertTrue(pet.hearts.isEmpty())
    assertFalse(pet.happy)
    assertEquals(0f, pet.lean, 0.001f)
  }

  @Test
  fun aTapHopsButACancelledStrokeDoesNot() {
    val pet = Petting()
    pet.begin()
    assertFalse(pet.move(0.5f, 0.5f, 0.01f, 0f))
    assertTrue(pet.end(120))
    pet.advance(0.16f)
    assertTrue(pet.hop > 0.9f)
    pet.begin()
    pet.cancel()
    assertFalse(pet.end(120))
  }
}
