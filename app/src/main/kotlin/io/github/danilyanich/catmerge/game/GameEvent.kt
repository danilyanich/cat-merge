package io.github.danilyanich.catmerge.game

/** Things that happened during a game update. Sounds and effects react to them. */
sealed interface GameEvent {
  data class Dropped(val tier: CatTier, val x: Float) : GameEvent

  /** A dropped cat hit the pile or the floor for the first time, at [speed] units per second. */
  data class Landed(val catId: Int, val tier: CatTier, val x: Float, val y: Float, val speed: Float) : GameEvent

  /** Two cats merged into the cat [catId] of level [tier]. */
  data class Merged(val catId: Int, val tier: CatTier, val x: Float, val y: Float, val points: Int) : GameEvent

  /** Two lions touched and left the box together. */
  data class LionsVanished(val x: Float, val y: Float, val points: Int) : GameEvent

  /** A cat stays above the yarn line, and the warning time runs. */
  data object WarningStarted : GameEvent

  /** No cat is above the yarn line anymore. */
  data object WarningEnded : GameEvent

  data class GameOver(val score: Int) : GameEvent
}
