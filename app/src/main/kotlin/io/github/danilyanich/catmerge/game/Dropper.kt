package io.github.danilyanich.catmerge.game

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/*
 * The dropper chooses every cat in two separate layers. They share only the target mix: the shares of
 * the five spawnable cats for the next pick.
 *
 * - SpawnAid reads the pile and sets the target mix. It keeps no state.
 * - RisingChance knows only the target mix. It picks a cat fairly and remembers the drops since each
 *   cat last came.
 */

/** The aid layer: a cat that can land on an equal cat comes more often, and big cats come less often while the pile is high. */
internal object SpawnAid {
  /** A cat with a direct match gets its weight multiplied by 1 + MATCH_BOOST × aid. */
  private const val MATCH_BOOST = 3.0

  /** At the yarn, the Siamese loses BIG_CUT × aid of its weight. Smaller cats lose less, and the black kitten nothing. */
  private const val BIG_CUT = 0.8

  /** The aid checks the surface at this many steps across the box. */
  private const val SAMPLES = 100

  /** The shares of the spawnable cats for the next pick. They sum to 1. [settled] holds no falling cat. */
  fun target(config: GameConfig, settled: Collection<Cat>): DoubleArray {
    val base = DoubleArray(CatTier.SPAWNABLE.size) { config.spawnWeights[it].toDouble() }
    val aid = config.aid.toDouble()
    val weights = if (aid == 0.0) base else aided(config, settled, base, aid)
    // A very strong aid can remove every chance. Then the base weights apply.
    val chosen = if (weights.sum() > 0) weights else base
    val sum = chosen.sum()
    return DoubleArray(chosen.size) { chosen[it] / sum }
  }

  private fun aided(config: GameConfig, settled: Collection<Cat>, base: DoubleArray, aid: Double): DoubleArray {
    val half = config.dangerLineY / 2
    val crowd = (((settled.maxOfOrNull { it.top } ?: 0f) - half) / half).coerceIn(0f, 1f)
    val last = CatTier.SPAWNABLE.lastIndex
    return DoubleArray(base.size) { index ->
      val tier = CatTier.SPAWNABLE[index]
      val match = if (canLandOnEqual(config, settled, tier)) 1 + MATCH_BOOST * aid else 1.0
      base[index] * match * (1 - aid * crowd * BIG_CUT * index / last).coerceAtLeast(0.0)
    }
  }

  /** Whether a cat of [tier], dropped somewhere along the box, would first touch an equal cat. */
  private fun canLandOnEqual(config: GameConfig, settled: Collection<Cat>, tier: CatTier): Boolean {
    val r = tier.radius
    return (0..SAMPLES).any { step ->
      val x = (config.boxWidth * step / SAMPLES).coerceIn(r, config.boxWidth - r)
      firstContact(settled, x, r)?.tier == tier
    }
  }
}

/**
 * The randomness layer: weight = target^(1 + fairness) × (drops since that cat came)^fairness. With
 * fairness 0, every pick is independent. With fairness 1, the chance of a cat grows with every drop
 * since it last came, so streaks and long waits become rare, while the mix still follows the target.
 */
internal class RisingChance(private val fairness: Double) {
  private val since = IntArray(CatTier.SPAWNABLE.size) { 1 }

  /** The drops since each spawnable cat last came, for saving. A fresh round starts with 1 for every cat. */
  var counters: List<Int>
    get() = since.toList()
    set(value) {
      if (value.size == since.size && value.all { it >= 1 }) value.forEachIndexed { index, count -> since[index] = count } else reset()
    }

  fun reset() = since.fill(1)

  /** Picks the next cat for the [target] mix with one random number [u], at least 0 and below 1. */
  fun pick(target: DoubleArray, u: Double): CatTier {
    val weights = DoubleArray(since.size) { target[it].pow(1 + fairness) * since[it].toDouble().pow(fairness) }
    var roll = u * weights.sum()
    var chosen = weights.indexOfLast { it > 0 }
    for (index in weights.indices) {
      if (roll < weights[index]) {
        chosen = index
        break
      }
      roll -= weights[index]
    }
    for (index in since.indices) since[index]++
    since[chosen] = 1
    return CatTier.SPAWNABLE[chosen]
  }
}

/** The cat that a cat of [radius], falling straight down at [x], touches first, or null if it reaches the floor. */
internal fun <T : CatView> firstContact(cats: Collection<T>, x: Float, radius: Float, falling: T? = null): T? {
  var hit: T? = null
  var highest = radius
  for (cat in cats) {
    if (falling != null && cat.y >= falling.y) continue
    val reach = radius + cat.radius
    val dx = abs(cat.x - x)
    if (dx >= reach) continue
    val center = cat.y + sqrt(reach * reach - dx * dx)
    if (center > highest) {
      highest = center
      hit = cat
    }
  }
  return hit
}
