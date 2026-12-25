package io.github.danilyanich.catmerge.game

import kotlin.random.Random

/** Returns an index into [weights], where each index comes up in proportion to its weight. */
internal fun Random.pickWeighted(weights: List<Int>): Int {
  var roll = nextInt(weights.sum())
  weights.forEachIndexed { index, weight ->
    if (roll < weight) return index
    roll -= weight
  }
  error("The roll is always below the sum of the weights")
}
