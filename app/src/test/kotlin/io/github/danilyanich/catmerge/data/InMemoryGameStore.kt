package io.github.danilyanich.catmerge.data

import io.github.danilyanich.catmerge.game.SavedGame

/** Forgets everything when the app closes. For tests. */
class InMemoryGameStore : GameStore {
  override var bestScore: Int = 0
  override var soundOn: Boolean = true
  override var savedGame: SavedGame? = null
}
