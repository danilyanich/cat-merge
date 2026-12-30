package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.Offset
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.game.GameState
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
    }
    particles.onEvent(event, intensity)
  }

  fun update(seconds: Float, state: GameState) {
    clock += seconds
    particles.update(seconds)
    if (state.aimX != lastAim) {
      if (!lastAim.isNaN()) watchUntil = clock + 0.65
      lastAim = state.aimX
    }
    for (cat in state.cats) {
      val animation = cats.getOrPut(cat.id) { Animation() }
      val inDanger = state.isWarning && state.aboveYarn(cat)
      animation.face = catFace(cat, state.time, inDanger, state.isGameOver, clock, state.time < relievedUntil)
      if (state.time - cat.restingSince >= SQUASH_SECONDS &&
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
