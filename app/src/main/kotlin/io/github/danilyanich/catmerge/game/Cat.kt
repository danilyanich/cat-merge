package io.github.danilyanich.catmerge.game

/** One cat in the box. The engine copies the physics state into it after every step. */
class Cat internal constructor(
  override val id: Int,
  override val tier: CatTier,
  /** Simulated time when the cat appeared by a drop or by a merge. */
  override val bornAt: Double,
  override val origin: Origin,
) : CatView {
  enum class Origin {
    Dropped,
    Merged,
  }

  override var x: Float = 0f
    internal set

  override var y: Float = 0f
    internal set

  /** Rotation in radians, counterclockwise. */
  var angle: Float = 0f
    internal set

  var vx: Float = 0f
    internal set

  override var vy: Float = 0f
    internal set

  var angularVelocity: Float = 0f
    internal set

  /** Simulated time since the cat rests, or NaN while it moves. */
  override var restingSince: Double = Double.NaN
    internal set

  /** Whether a dropped cat has hit something yet. */
  override var hasLanded = false
    internal set

  // The state one physics step earlier, for smooth drawing between steps.
  internal var previousX = 0f
  internal var previousY = 0f
  internal var previousAngle = 0f

  override val radius: Float
    get() = tier.radius

  /** Height of the highest point of the cat. */
  val top: Float
    get() = y + tier.radius

  /** Position between the last two physics steps; [alpha] comes from [GameEngine.interpolation]. */
  override fun drawX(alpha: Float): Float = previousX + (x - previousX) * alpha

  override fun drawY(alpha: Float): Float = previousY + (y - previousY) * alpha

  override fun drawAngle(alpha: Float): Float = previousAngle + (angle - previousAngle) * alpha
}
