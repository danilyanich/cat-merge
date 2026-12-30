package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.geometry.Offset
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.game.advance
import io.github.danilyanich.catmerge.ui.art.CatFace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatMoodTest {
  @Test fun aRestingCatWatchesInScreenSpaceOnlyWhenTheDropperMoves() {
    val engine = GameEngine(seed = 7)
    val cat = engine.spawn(kitten, 2f, kitten.radius)
    engine.advance(1.5f)
    val effects = CatAnimations()
    effects.update(2.6f, engine)
    val pose = checkNotNull(effects.motion(cat.id))
    assertEquals(Offset.Zero, pose.gaze)
    engine.aim(9f)
    effects.update(0.01f, engine)
    assertTrue(pose.gaze.x > 0 && pose.gaze.y < 0)
    pose.update(cat.id, 2.61, CatFace.Idle, Offset(7f, -13f), Math.PI.toFloat())
    assertTrue(pose.gaze.x < 0 && pose.gaze.y > 0)
    effects.update(0.8f, engine)
    assertEquals(Offset.Zero, pose.gaze)
  }

  @Test fun gesturesAreRareAndEarsMoveIndependently() {
    val motion = IdleMotion()
    var left = 0
    var right = 0
    var yawns = 0
    var sneezes = 0
    var stretches = 0
    repeat(7800) {
      val face = motion.update(3, it / 100.0, CatFace.Idle, Offset.Zero, 0f)
      if (motion.left > 0 && motion.right == 0f) left++
      if (motion.right > 0 && motion.left == 0f) right++
      if (face == CatFace.Yawn) yawns++
      if (motion.stretch < 0) sneezes++
      if (motion.stretch > 0.06f) stretches++
    }
    assertTrue(left in 1..300 && right in 1..300)
    assertTrue(yawns in 1..90 && sneezes in 1..90 && stretches in 1..90)
  }

  @Test fun blinkDeadlinesAlternateAcrossAllPortraits() {
    for (seed in 1..11) {
      var time = 0.0
      repeat(10) {
        val next = nextBlinkAt(seed, time)
        assertTrue(next > time)
        assertTrue(isBlinking(seed, next - 0.001) != isBlinking(seed, next + 0.001))
        time = next + 0.001
      }
    }
  }


  private val kitten = CatTier.BLACK_KITTEN

  private fun GameEngine.faceOf(index: Int = 0, warning: Boolean = isWarning, gameOver: Boolean = false) =
    catFace(cats.elementAt(index), time, warning, gameOver)

  @Test
  fun aFreshlyMergedCatSmilesForAMoment() {
    val engine = GameEngine(GameConfig(), seed = 1)
    engine.spawn(kitten, 4f, kitten.radius)
    engine.spawn(kitten, 4f + 2 * kitten.radius - 0.01f, kitten.radius)

    engine.advance(0.1f)
    assertEquals(CatFace.Happy, engine.faceOf())

    engine.advance(HAPPY_SECONDS.toFloat())
    assertNotEquals(CatFace.Happy, engine.faceOf())
  }

  @Test
  fun onlyCatsThatCountTowardsTheWarningWorry() {
    val engine = fullBox()
    val effects = CatAnimations()
    val above = engine.cats.filter { it.top > engine.config.dangerLineY }
    assertTrue(above.size >= 2)
    assertTrue(above.size < engine.cats.size)
    engine.drop()
    effects.update(0f, engine)
    assertEquals(above, engine.cats.filter { effects.face(it.id) == CatFace.Worried })
    assertTrue(previewGameOverEngine().isGameOver)
  }

  @Test fun recoveryIsBriefAndDoesNotCarryIntoAnotherRound() {
    val engine = previewEngine()
    val effects = CatAnimations()
    effects.onEvent(GameEvent.WarningEnded, engine)
    effects.update(0f, engine)
    assertTrue(engine.cats.all { effects.face(it.id) == CatFace.Happy })
    engine.advance(0.8f)
    effects.update(0f, engine)
    assertTrue(engine.cats.none { effects.face(it.id) == CatFace.Happy })
    effects.onEvent(GameEvent.WarningEnded, engine)
    effects.clear()
    effects.update(0f, engine)
    assertTrue(engine.cats.none { effects.face(it.id) == CatFace.Happy })
  }

  @Test
  fun aFallingCatLooksSurprised() {
    val engine = GameEngine(GameConfig(), seed = 3)
    engine.drop()
    engine.advance(0.25f)

    assertEquals(CatFace.Surprised, engine.faceOf())
  }

  @Test
  fun aCatFallsAsleepAfterALongRest() {
    val engine = GameEngine(GameConfig(), seed = 4)
    engine.spawn(kitten, 4f, kitten.radius)
    engine.advance(2f)
    assertNotEquals(CatFace.Sleepy, engine.faceOf())

    engine.advance(SLEEP_AFTER_SECONDS.toFloat())
    assertEquals(CatFace.Sleepy, engine.faceOf())
  }

  @Test
  fun everyCatSleepsAfterTheGameOver() {
    val engine = GameEngine(GameConfig(), seed = 5)
    engine.spawn(kitten, 4f, kitten.radius)
    engine.advance(0.5f)

    assertEquals(CatFace.Sleepy, engine.faceOf(gameOver = true))
  }

  @Test
  fun catsBlinkBrieflyAndRarely() {
    val samples = 60_000 // One minute in steps of a millisecond.
    val blinking = (0 until samples).count { isBlinking(seed = 7, time = it / 1000.0) }
    val share = blinking.toDouble() / samples
    assertTrue("Blinking share $share", share in 0.02..0.06)
  }

  @Test
  fun aMergedCatPopsUpOvershootsAndSettles() {
    assertEquals(0.55f, popScale(0f), 0.01f)
    assertEquals(1f, popScale(POP_SECONDS), 0f)
    val peak = (0..100).maxOf { popScale(it / 100f * POP_SECONDS) }
    assertTrue("Peak $peak", peak in 1.05f..1.25f)
  }

  @Test
  fun aLandingSquashesTheCatFlatAndWideThenSettles() {
    assertTrue(squashY(0f, 1f) < 0.9f)
    assertTrue(squashX(0f, 1f) > 1.05f)
    assertEquals(1f, squashX(SQUASH_SECONDS, 1f), 0f)
    assertEquals(1f, squashY(SQUASH_SECONDS, 1f), 0f)
    assertEquals("No impact, no squash", 1f, squashY(0f, 0f), 0f)
  }
}
