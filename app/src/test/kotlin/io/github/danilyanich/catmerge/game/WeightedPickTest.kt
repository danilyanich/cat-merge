package io.github.danilyanich.catmerge.game

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightedPickTest {

  @Test
  fun everyIndexComesUpInProportionToItsWeight() {
    val weights = listOf(30, 25, 20, 15, 10)
    val random = Random(1234)
    val samples = 200_000
    val counts = IntArray(weights.size)
    repeat(samples) { counts[random.pickWeighted(weights)]++ }

    weights.forEachIndexed { index, weight ->
      val expected = weight.toDouble() / weights.sum()
      val actual = counts[index].toDouble() / samples
      assertEquals("Share of index $index", expected, actual, 0.005)
    }
  }

  @Test
  fun aZeroWeightNeverComesUp() {
    val random = Random(99)
    repeat(10_000) { assertEquals(1, random.pickWeighted(listOf(0, 5, 0))) }
  }
}
