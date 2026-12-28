package io.github.danilyanich.catmerge.game

/**
 * Tunable rules and physics values.
 *
 * World units: the floor of the box is at y = 0, the left wall at x = 0, and y points up.
 */
data class GameConfig(
  /** Inner width of the box. */
  val boxWidth: Float = 10f,
  /** Height of the box rim above the floor. */
  val boxHeight: Float = 12.5f,
  /** Height of the yarn line. */
  val dangerLineY: Float = 11.5f,
  /** Height of the center of the cat in the dropper, above the rim. */
  val dropY: Float = 13.8f,
  /** Stronger than real gravity, because a 10-unit box should feel like a small cardboard box. */
  val gravity: Float = 40f,
  /** Maximum sideways offset of a drop, in world units. */
  val dropJitter: Float = 0.04f,
  /** Time between a drop and the next cat in the dropper. */
  val dropCooldownSeconds: Float = 0.5f,
  /** A freshly dropped cat does not count for the yarn line during this time. */
  val freshDropGraceSeconds: Float = 1f,
  /** A brief crossing does not trigger a visible or audible warning. */
  val warningDelaySeconds: Float = 0.4f,
  val warningSeconds: Float = 3f,
  /** Relative chances of the five spawnable cats, from the smallest up. Without aid, the dropper keeps this mix. */
  val spawnWeights: List<Int> = listOf(30, 25, 20, 15, 10),
  /**
   * How evenly the dropper spreads the cats. 0 picks every cat independently. Above 0, the chance of a
   * cat grows with every drop since it last came, so streaks and long waits become rare.
   */
  val fairness: Float = 1f,
  /**
   * How much the dropper helps; 0 is off. A cat that can land directly on an equal cat comes more often,
   * and the bigger cats come less often while the pile is high.
   */
  val aid: Float = 0.5f,
  /** 1/180 s divides both a 90 Hz frame (2 steps) and a 60 Hz frame (3 steps) evenly. */
  val stepSeconds: Float = 1f / 180f,
  /** Upper limit of physics steps per frame, so a slow frame never snowballs. */
  val maxStepsPerUpdate: Int = 12,
  val velocityIterations: Int = 8,
  val positionIterations: Int = 3,
  val friction: Float = 0.4f,
  val restitution: Float = 0.15f,
  val linearDamping: Float = 0.05f,
  val angularDamping: Float = 0.2f,
  /**
   * Density = radius ^ densityExponent. With -1, the mass grows only linearly with the radius, so a
   * lion weighs about 6 kittens instead of about 35. Box2D 2.x stacks stay stable with such ratios.
   */
  val densityExponent: Float = -1f,
  /** Points when two lions leave the box together. */
  val lionPairBonus: Int = 1000,
  /** A cat slower than this (units per second) counts as resting. */
  val restingSpeed: Float = 0.05f,
) {
  init {
    require(warningDelaySeconds >= 0f && warningSeconds > 0f)
    require(dropJitter >= 0f && dropJitter.isFinite())
    require(spawnWeights.size == CatTier.SPAWNABLE.size) { "One spawn weight per spawnable cat" }
    require(spawnWeights.all { it >= 0 } && spawnWeights.sum() > 0) { "Spawn weights must be positive" }
    require(fairness >= 0f && fairness.isFinite()) { "Fairness must be 0 or more" }
    require(aid >= 0f && aid.isFinite()) { "Aid must be 0 or more" }
    require(dropY - CatTier.SPAWNABLE.last().radius > boxHeight) { "The dropper must hang above the rim" }
  }
}
