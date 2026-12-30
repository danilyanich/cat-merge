package io.github.danilyanich.catmerge.game

/** Live view of the simulation for drawing on the main thread. */
interface GameState {
  val config: GameConfig
  val cats: Collection<CatView>
  val time: Double
  val interpolation: Float
  val heldTier: CatTier?
  /** Progress of the next cat's trip from the bubble to the dropper. */
  val refillProgress: Float
  val aimX: Float
  val isWarning: Boolean
  /** True when this cat counts towards the yarn timer, even during the silent lead-in. */
  fun aboveYarn(cat: CatView): Boolean
  val warningProgress: Float
  val isGameOver: Boolean
  fun landingBottom(x: Float, radius: Float): Float
}

interface CatView {
  val id: Int
  val tier: CatTier
  val origin: Cat.Origin
  val bornAt: Double
  val restingSince: Double
  val hasLanded: Boolean
  val x: Float
  val y: Float
  val vy: Float
  val radius: Float
  fun drawX(alpha: Float): Float
  fun drawY(alpha: Float): Float
  fun drawAngle(alpha: Float): Float
}
