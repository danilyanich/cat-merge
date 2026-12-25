package io.github.danilyanich.catmerge.game

import kotlin.math.roundToInt

/** Runs fixed physics steps for about [seconds] of simulated time. */
internal fun GameEngine.advance(seconds: Float) {
  repeat((seconds / config.stepSeconds).roundToInt()) { step() }
}

/** Runs fixed physics steps until [condition] holds, for at most [maxSeconds]. Returns whether it held. */
internal fun GameEngine.advanceUntil(maxSeconds: Float = 10f, condition: () -> Boolean): Boolean {
  repeat((maxSeconds / config.stepSeconds).roundToInt()) {
    if (condition()) return true
    step()
  }
  return condition()
}
