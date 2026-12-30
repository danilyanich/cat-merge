package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.Offset
import io.github.danilyanich.catmerge.game.Cat
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.game.GameState
import io.github.danilyanich.catmerge.game.firstContact
import io.github.danilyanich.catmerge.ui.art.CatFace
import kotlin.random.Random

/** Physics drives landings. Idle animations continue while the game is paused. */
internal class CatAnimations {
  class Landing(val time: Double, val strength: Float)
  private class Animation {
    val idle = IdleMotion()
    var face = CatFace.Idle
    var nextSnooze = Double.NaN
    var landing: Landing? = null
    var anticipating = false
    var startledUntil = 0.0
  }

  private val cats = mutableMapOf<Int, Animation>()
  private val random = Random(1)
  private var relievedUntil = 0.0
  private var lastAim = Float.NaN
  private var watchUntil = 0.0
  val particles = Particles()
  var clock = 0.0
    private set

  fun landing(id: Int) = cats[id]?.landing
  fun motion(id: Int) = cats[id]?.idle
  fun face(id: Int) = cats[id]?.face ?: CatFace.Idle

  fun onEvent(event: GameEvent, state: GameState, intensity: Int = 0) {
    if (event == GameEvent.WarningEnded) relievedUntil = state.time + 0.65
    if (event == GameEvent.WarningStarted) relievedUntil = 0.0
    if (event is GameEvent.Landed) {
      val animation = cats.getOrPut(event.catId) { Animation() }
      animation.landing = Landing(state.time, (event.speed / 16f).coerceIn(0f, 1f))
      if (event.speed >= 14f) {
        // Landed reports the bottom for the dust puff. Neighbor distances use both centers.
        val radius = event.tier.radius
        surpriseNeighbors(state, event.catId, event.x, event.y + radius, radius)
      }
    }
    if (event is GameEvent.Merged) {
      surpriseNeighbors(state, event.catId, event.x, event.y, event.tier.radius)
    }
    particles.onEvent(event, intensity)
  }

  private fun surpriseNeighbors(state: GameState, source: Int, x: Float, y: Float, radius: Float) {
    for (cat in state.cats) {
      if (cat.id == source) continue
      val dx = cat.x - x
      val dy = cat.y - y
      val reach = cat.radius + radius + 0.75f
      if (dx * dx + dy * dy < reach * reach) {
        cats.getOrPut(cat.id) { Animation() }.startledUntil = state.time + 0.31
      }
    }
  }

  /** Look only below a real falling cat. A held cat never gives away a match. */
  private fun anticipate(state: GameState) {
    for (cat in state.cats) {
      if (cat.origin != Cat.Origin.Dropped || cat.hasLanded || state.time - cat.bornAt > 1.0) continue
      val partner = firstContact(state.cats, cat.x, cat.radius, cat) ?: continue
      if (partner.tier == cat.tier) cats.getOrPut(partner.id) { Animation() }.anticipating = true
    }
  }

  fun update(seconds: Float, state: GameState) {
    clock += seconds
    particles.update(seconds)
    if (state.aimX != lastAim) {
      if (!lastAim.isNaN()) watchUntil = clock + 0.65
      lastAim = state.aimX
    }
    if (!state.isGameOver) anticipate(state)
    for (cat in state.cats) {
      val animation = cats.getOrPut(cat.id) { Animation() }
      val inDanger = state.isWarning && state.aboveYarn(cat)
      val landing = animation.landing
      animation.face = catFace(
        cat, state.time, inDanger, state.isGameOver, clock,
        relieved = state.time < relievedUntil,
        landing = landing != null && state.time - landing.time < 0.12,
        anticipating = animation.anticipating,
        startled = state.time < animation.startledUntil,
      )
      animation.anticipating = false
      if ((landing == null || state.time - landing.time > SQUASH_SECONDS) && state.time - cat.restingSince >= SQUASH_SECONDS &&
        (animation.face == CatFace.Idle || animation.face == CatFace.Blink)
      ) {
        val target = if (state.heldTier != null && clock < watchUntil) {
          Offset(state.aimX - cat.x, cat.y - state.config.dropY)
        } else Offset.Zero
        animation.face = animation.idle.update(cat.id, clock, animation.face, target, cat.drawAngle(state.interpolation))
      } else {
        animation.idle.reset()
      }
      if (animation.face != CatFace.Sleepy) {
        animation.nextSnooze = Double.NaN
      } else if (animation.nextSnooze.isNaN()) {
        animation.nextSnooze = clock + random.nextDouble() * SNOOZE_INTERVAL
      } else if (clock >= animation.nextSnooze) {
        particles.snooze(cat.x, cat.y, cat.radius)
        animation.nextSnooze = clock + SNOOZE_INTERVAL
      }
    }
    if (cats.size > state.cats.size) cats.keys.retainAll(state.cats.mapTo(HashSet()) { it.id })
  }

  fun clear() {
    relievedUntil = 0.0
    lastAim = Float.NaN
    watchUntil = 0.0
    cats.clear()
    particles.clear()
  }

  private companion object {
    const val SNOOZE_INTERVAL = 1.6
  }
}
