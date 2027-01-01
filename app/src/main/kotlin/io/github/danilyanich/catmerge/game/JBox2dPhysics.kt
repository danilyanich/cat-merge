package io.github.danilyanich.catmerge.game

import kotlin.math.pow
import org.jbox2d.collision.shapes.CircleShape
import org.jbox2d.collision.shapes.PolygonShape
import org.jbox2d.common.Vec2
import org.jbox2d.dynamics.Body
import org.jbox2d.dynamics.BodyDef
import org.jbox2d.dynamics.BodyType
import org.jbox2d.dynamics.FixtureDef
import org.jbox2d.dynamics.World

/** The JBox2D adapter. Cats are circles; the box is a floor and two walls. */
internal class JBox2dPhysics(private val config: GameConfig) {

  private val world = World(Vec2(0f, -config.gravity))
  private val bodies = HashMap<Int, Body>()

  init {
    world.setAllowSleep(true)
    createBox()
  }

  /**
   * Thick polygons instead of thin edges, so a fast cat never slips through. The walls reach far
   * above the rim, so no cat can leave the box sideways even when the pile grows too high.
   */
  private fun createBox() {
    val box = world.createBody(BodyDef())
    val width = config.boxWidth
    val wallTop = config.boxHeight * WALL_HEIGHT_FACTOR

    fun addRect(left: Float, bottom: Float, right: Float, top: Float) {
      val shape = PolygonShape()
      shape.setAsBox((right - left) / 2, (top - bottom) / 2, Vec2((left + right) / 2, (bottom + top) / 2), 0f)
      box.createFixture(
        FixtureDef().apply {
          this.shape = shape
          friction = config.friction
        }
      )
    }

    addRect(-WALL_THICKNESS, -WALL_THICKNESS, width + WALL_THICKNESS, 0f) // floor
    addRect(-WALL_THICKNESS, 0f, 0f, wallTop) // left wall
    addRect(width, 0f, width + WALL_THICKNESS, wallTop) // right wall
  }

  fun add(id: Int, radius: Float, x: Float, y: Float, vx: Float, vy: Float, angle: Float, angularVelocity: Float) {
    val body =
      world.createBody(
        BodyDef().apply {
          type = BodyType.DYNAMIC
          position.set(x, y)
          this.angle = angle
          linearVelocity.set(vx, vy)
          this.angularVelocity = angularVelocity
          linearDamping = config.linearDamping
          angularDamping = config.angularDamping
          userData = id
        }
      )
    body.createFixture(
      FixtureDef().apply {
        shape = CircleShape().apply { this.radius = radius }
        density = radius.pow(config.densityExponent)
        friction = config.friction
        restitution = config.restitution
      }
    )
    bodies[id] = body
  }

  fun remove(id: Int) {
    val body = bodies.remove(id) ?: return
    // Box2D 2.2 wakes every body that touched the destroyed body, so a sleeping cat on top of two
    // merging cats falls down. JBox2dPhysicsTest guards this behavior.
    world.destroyBody(body)
  }

  fun clear() {
    bodies.values.forEach(world::destroyBody)
    bodies.clear()
  }

  fun step(seconds: Float) {
    world.step(seconds, config.velocityIterations, config.positionIterations)
  }

  fun read(id: Int, out: BodyState) {
    val body = bodies.getValue(id)
    out.x = body.position.x
    out.y = body.position.y
    out.angle = body.angle
    out.vx = body.linearVelocity.x
    out.vy = body.linearVelocity.y
    out.angularVelocity = body.angularVelocity
  }

  /** For tests: whether Box2D still simulates the body or lets it sleep. */
  internal fun isAwake(id: Int): Boolean = bodies.getValue(id).isAwake

  /** Visit contacts in Box2D order without allocating pairs. The visitor must not change the world. */
  inline fun forEachTouchingPair(visit: (Int, Int) -> Unit) {
    var contact = world.contactList
    while (contact != null) {
      if (contact.isTouching) {
        val a = contact.fixtureA.body.userData as? Int
        val b = contact.fixtureB.body.userData as? Int
        if (a != null && b != null) visit(a, b)
      }
      contact = contact.next
    }
  }

  private companion object {
    const val WALL_THICKNESS = 1f
    const val WALL_HEIGHT_FACTOR = 3f
  }
}

internal class BodyState {
  var x = 0f
  var y = 0f
  var angle = 0f
  var vx = 0f
  var vy = 0f
  var angularVelocity = 0f
}
