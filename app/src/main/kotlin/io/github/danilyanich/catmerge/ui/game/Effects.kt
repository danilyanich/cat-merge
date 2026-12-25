package io.github.danilyanich.catmerge.ui.game

import androidx.compose.ui.graphics.Color
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.ui.art.CatFace
import io.github.danilyanich.catmerge.ui.theme.Ink
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Short-lived particles in world units: hearts, paws, and sparkles at merges, confetti for two
 * lions, dust at landings, and "z" letters over sleeping cats. It also remembers landings for the
 * squash animation. It runs on real time, so effects finish even after the game over.
 */
internal class Effects(seed: Long = 1L) {

  enum class Kind {
    Heart,
    Paw,
    Sparkle,
    Confetti,
    Dust,
    Snooze,
    Ring,
    Score,
  }

  class Particle(
    val kind: Kind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    /** World units. */
    val size: Float,
    val color: Color,
    /** Seconds. */
    val life: Float,
    /** World units per second squared; positive pulls down, negative lets it float up. */
    val gravity: Float = 0f,
    /** Share of the speed lost per second. */
    val drag: Float = 0f,
    /** Degrees. */
    var rotation: Float = 0f,
    /** Degrees per second. */
    val spin: Float = 0f,
    val text: String? = null,
  ) {
    var age = 0f

    /** 0 at birth, 1 at the end of the life. */
    val progress: Float
      get() = age / life
  }

  /** When and how hard a dropped cat landed, in simulated time. */
  class Landing(val time: Double, val strength: Float)

  private val random = Random(seed)
  private val landings = HashMap<Int, Landing>()
  private val lastSnooze = HashMap<Int, Float>()
  private var cleanupCountdown = CLEANUP_FRAMES

  val particles = ArrayList<Particle>()

  /** Real seconds since the start. */
  var clock = 0f
    private set

  /** A white flash over the stage, from 1 down to 0. */
  var flash = 0f
    private set

  fun landing(catId: Int): Landing? = landings[catId]

  fun onEvent(event: GameEvent, engine: GameEngine) {
    when (event) {
      is GameEvent.Merged -> mergeBurst(event)
      is GameEvent.LionsVanished -> lionCelebration(event)
      is GameEvent.Landed -> {
        landings[event.catId] = Landing(engine.time, (event.speed / FULL_SQUASH_SPEED).coerceIn(0f, 1f))
        if (event.speed > DUST_MIN_SPEED) dustPuff(event)
      }
      else -> Unit
    }
  }

  fun update(seconds: Float, engine: GameEngine) {
    clock += seconds
    flash = max(0f, flash - seconds * FLASH_FADE_PER_SECOND)

    val iterator = particles.iterator()
    while (iterator.hasNext()) {
      val particle = iterator.next()
      particle.age += seconds
      if (particle.age >= particle.life) {
        iterator.remove()
        continue
      }
      val keep = (1f - particle.drag * seconds).coerceAtLeast(0f)
      particle.vx *= keep
      particle.vy = particle.vy * keep - particle.gravity * seconds
      particle.x += particle.vx * seconds
      particle.y += particle.vy * seconds
      particle.rotation += particle.spin * seconds
    }

    val gameOver = engine.phase == GameEngine.Phase.GameOver
    for (cat in engine.cats) {
      if (catFace(cat, engine.time, engine.isWarning, gameOver) != CatFace.Sleepy) continue
      val last = lastSnooze[cat.id]
      if (last == null || clock - last > SNOOZE_INTERVAL) {
        // Spread the first letters out, so a sleeping box does not puff all at once.
        lastSnooze[cat.id] = if (last == null) clock - random.nextFloat() * SNOOZE_INTERVAL else clock
        if (last != null) snooze(cat.x, cat.y, cat.radius)
      }
    }

    if (--cleanupCountdown <= 0) {
      cleanupCountdown = CLEANUP_FRAMES
      val ids = engine.cats.mapTo(HashSet()) { it.id }
      landings.keys.retainAll(ids)
      lastSnooze.keys.retainAll(ids)
    }
    while (particles.size > MAX_PARTICLES) particles.removeAt(0)
  }

  /** Confetti that rains down from ([x], [y]), for a new best score. */
  fun celebrate(x: Float, y: Float) {
    repeat(70) {
      particles +=
        Particle(
          kind = Kind.Confetti,
          x = x + (random.nextFloat() - 0.5f) * 9f,
          y = y + random.nextFloat() * 2f,
          vx = (random.nextFloat() - 0.5f) * 3f,
          vy = random.nextFloat() * 3f,
          size = 0.3f + random.nextFloat() * 0.15f,
          color = ConfettiColors[it % ConfettiColors.size],
          life = 2.2f + random.nextFloat() * 0.8f,
          gravity = 5f,
          drag = 0.8f,
          rotation = random.nextFloat() * 360f,
          spin = random.nextFloat() * 720f - 360f,
        )
    }
  }

  fun clear() {
    particles.clear()
    landings.clear()
    lastSnooze.clear()
    flash = 0f
  }

  private fun mergeBurst(event: GameEvent.Merged) {
    val radius = event.tier.radius
    particles += Particle(Kind.Ring, event.x, event.y, 0f, 0f, size = radius, color = Color.White, life = 0.35f)
    val count = 6 + event.tier.level / 2
    repeat(count) { index ->
      val angle = (index + random.nextFloat() * 0.6f) / count * 2 * PI.toFloat()
      val speed = (2.5f + random.nextFloat() * 2.5f) * (0.7f + radius * 0.3f)
      val kind = BurstKinds[index % BurstKinds.size]
      particles +=
        Particle(
          kind = kind,
          x = event.x + cos(angle) * radius * 0.6f,
          y = event.y + sin(angle) * radius * 0.6f,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed + 1.5f,
          size = 0.34f * (0.8f + radius * 0.25f) * (0.8f + random.nextFloat() * 0.4f),
          color = burstColor(kind),
          life = 0.9f + random.nextFloat() * 0.3f,
          gravity = if (kind == Kind.Sparkle) 3f else -1.5f,
          drag = 1.6f,
          rotation = random.nextFloat() * 50f - 25f,
          spin = random.nextFloat() * 120f - 60f,
        )
    }
    particles += scorePopup(event.x, event.y + radius, event.points, size = 0.55f + radius * 0.08f)
  }

  private fun lionCelebration(event: GameEvent.LionsVanished) {
    flash = 1f
    particles += Particle(Kind.Ring, event.x, event.y, 0f, 0f, size = 2.5f, color = Color.White, life = 0.5f)
    repeat(60) {
      val angle = random.nextFloat() * 2 * PI.toFloat()
      val speed = 4f + random.nextFloat() * 7f
      particles +=
        Particle(
          kind = Kind.Confetti,
          x = event.x,
          y = event.y,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed + 5f,
          size = 0.3f + random.nextFloat() * 0.15f,
          color = ConfettiColors[it % ConfettiColors.size],
          life = 1.6f + random.nextFloat() * 0.6f,
          gravity = 9f,
          drag = 0.9f,
          rotation = random.nextFloat() * 360f,
          spin = random.nextFloat() * 720f - 360f,
        )
    }
    repeat(12) {
      val angle = random.nextFloat() * 2 * PI.toFloat()
      particles +=
        Particle(
          kind = Kind.Heart,
          x = event.x + cos(angle) * 1.5f,
          y = event.y + sin(angle) * 1.5f,
          vx = cos(angle) * 2f,
          vy = 2f + random.nextFloat() * 2f,
          size = 0.6f,
          color = HeartPink,
          life = 1.6f,
          gravity = -0.8f,
          drag = 1f,
          spin = random.nextFloat() * 60f - 30f,
        )
    }
    particles += scorePopup(event.x, event.y + 1f, event.points, size = 1.1f)
  }

  private fun dustPuff(event: GameEvent.Landed) {
    val radius = event.tier.radius
    repeat(5) { index ->
      val side = if (index % 2 == 0) -1f else 1f
      particles +=
        Particle(
          kind = Kind.Dust,
          x = event.x + side * radius * (0.3f + random.nextFloat() * 0.4f),
          y = event.y + 0.05f,
          vx = side * (1f + random.nextFloat() * 1.5f),
          vy = 0.3f + random.nextFloat() * 0.6f,
          size = (0.12f + random.nextFloat() * 0.08f) * (0.8f + radius * 0.3f),
          color = DustColor,
          life = 0.45f,
          drag = 4f,
        )
    }
  }

  private fun snooze(x: Float, y: Float, radius: Float) {
    particles +=
      Particle(
        kind = Kind.Snooze,
        x = x + radius * 0.55f,
        y = y + radius * 0.7f,
        vx = 0.35f,
        vy = 0.7f,
        size = 0.28f + radius * 0.06f,
        color = Ink.copy(alpha = 0.6f),
        life = 1.8f,
        rotation = -12f,
      )
  }

  private fun scorePopup(x: Float, y: Float, points: Int, size: Float) =
    Particle(Kind.Score, x, y, 0f, 1.6f, size = size, color = Ink, life = 1.1f, drag = 0.8f, text = "+$points")

  private fun burstColor(kind: Kind): Color =
    when (kind) {
      Kind.Heart -> if (random.nextBoolean()) HeartPink else HeartLight
      Kind.Paw -> PawPink
      else -> if (random.nextBoolean()) SparkleYellow else Color.White
    }

  private companion object {
    const val MAX_PARTICLES = 400
    const val CLEANUP_FRAMES = 90
    const val SNOOZE_INTERVAL = 1.6f
    const val FLASH_FADE_PER_SECOND = 2.5f

    /** A landing at this speed (units per second) or faster squashes a cat fully. */
    const val FULL_SQUASH_SPEED = 16f
    const val DUST_MIN_SPEED = 6f

    val BurstKinds = listOf(Kind.Heart, Kind.Sparkle, Kind.Paw, Kind.Heart, Kind.Sparkle)
    val HeartPink = Color(0xFFFF6F91)
    val HeartLight = Color(0xFFFFA5BE)
    val PawPink = Color(0xFFF59AAE)
    val SparkleYellow = Color(0xFFFFE066)
    val DustColor = Color(0xFFE9D3AE)
    val ConfettiColors =
      listOf(
        Color(0xFFFF6F91),
        Color(0xFFFFC75F),
        Color(0xFF7BD389),
        Color(0xFF5DADEC),
        Color(0xFFB088F9),
        Color(0xFFFF9671),
      )
  }
}
