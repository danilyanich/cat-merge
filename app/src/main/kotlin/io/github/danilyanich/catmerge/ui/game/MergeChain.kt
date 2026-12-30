package io.github.danilyanich.catmerge.ui.game

/** Audio and particles use the same zero-based step, including when sound is off. */
internal class MergeChain {
  private var last: Long? = null
  private var step = 0

  fun merge(frameNanos: Long): Int {
    val previous = last
    step = if (previous != null && frameNanos - previous in 0L until 600_000_000L) minOf(step + 1, 5) else 0
    last = frameNanos
    return step
  }

  fun reset() {
    last = null
  }
}
