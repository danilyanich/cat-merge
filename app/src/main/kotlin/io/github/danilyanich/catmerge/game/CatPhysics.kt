package io.github.danilyanich.catmerge.game

/**
 * Thin adapter around the physics engine. The game rules talk only to this interface,
 * so a different engine can replace JBox2D without changes in [GameEngine].
 */
internal interface CatPhysics {
  fun add(id: Int, radius: Float, x: Float, y: Float, vx: Float, vy: Float, angle: Float, angularVelocity: Float)

  fun remove(id: Int)

  fun clear()

  fun step(seconds: Float)

  fun read(id: Int, out: BodyState)

  /** Pairs of cat ids whose shapes touch after the last step. */
  fun touchingPairs(): List<Pair<Int, Int>>
}

internal class BodyState {
  var x = 0f
  var y = 0f
  var angle = 0f
  var vx = 0f
  var vy = 0f
  var angularVelocity = 0f
}
