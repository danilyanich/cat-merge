package io.github.danilyanich.catmerge.game

import kotlinx.serialization.Serializable

/** A running game, saved when the app goes to the background and restored at the next start. */
@Serializable
data class SavedGame(
  /** The format of this save. Every save writes it; a save without it counts as version 1. */
  val version: Int = CURRENT_VERSION,
  val score: Int,
  val time: Double,
  val heldTier: CatTier?,
  val nextTier: CatTier,
  val aimX: Float,
  val biggestTier: CatTier?,
  val cats: List<SavedCat>,
  val warningElapsed: Float = 0f,
  val cooldown: Float? = null,
  /** The drops since each spawnable cat last came, for the dropper. An older save starts fresh counters. */
  val spawnCounters: List<Int> = emptyList(),
) {
  companion object {
    /**
     * Raise this when old saves no longer fit the code: a field changes its meaning, or the box or
     * the cats change their sizes. A save of another version then starts a fresh game instead.
     */
    const val CURRENT_VERSION = 1
  }
}

@Serializable
data class SavedCat(
  val tier: CatTier,
  val x: Float,
  val y: Float,
  val angle: Float,
  val vx: Float,
  val vy: Float,
  val angularVelocity: Float,
  val origin: Cat.Origin,
  /** Seconds since the cat appeared. */
  val age: Double,
  val hasLanded: Boolean = true,
)
