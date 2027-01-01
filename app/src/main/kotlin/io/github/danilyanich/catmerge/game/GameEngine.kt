package io.github.danilyanich.catmerge.game

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The rules of the game: aiming, dropping, merging, scoring, the next cat, the yarn-line warning,
 * and the game over. The engine has no Android dependencies, so JVM tests cover it fully.
 *
 * The engine is not thread-safe. The UI calls it from the main thread only.
 */
class GameEngine(
  override val config: GameConfig = GameConfig(),
  seed: Long = System.nanoTime(),
) : GameState {
  private val physics = JBox2dPhysics(config)

  enum class Phase {
    Playing,
    GameOver,
  }

  private val random = Random(seed)
  private val chance = RisingChance(config.fairness.toDouble())
  private val catsById = LinkedHashMap<Int, Cat>()
  private val mergePairs = ArrayList<Cat>()
  private val events = ArrayList<GameEvent>()
  private val bodyState = BodyState()
  private var nextCatId = 1
  private var accumulator = 0f
  private var cooldown = 0f
  private var warningElapsed = 0.0

  /** Every cat in the box, in the order of appearance. */
  override val cats: Collection<Cat>
    get() = catsById.values

  var phase: Phase = Phase.Playing
    private set

  var score: Int = 0
    private set

  /** Simulated seconds since the start of the game. */
  override var time: Double = 0.0
    private set

  /** The cat in the dropper, or null during the cooldown after a drop. */
  override var heldTier: CatTier? = null
    private set

  override val refillProgress: Float
    get() = if (cooldown <= 0f) 1f else (1f - cooldown / config.dropCooldownSeconds).coerceIn(0f, 1f)

  /** The cat that comes after [heldTier]. */
  lateinit var nextTier: CatTier
    private set

  /** Horizontal position of the dropper. */
  override var aimX: Float = config.boxWidth / 2
    private set

  /** The biggest cat of this game so far. */
  var biggestTier: CatTier? = null
    private set

  override val isGameOver: Boolean
    get() = phase == Phase.GameOver

  val hasProgress: Boolean
    get() = catsById.isNotEmpty() || score > 0

  override val isWarning: Boolean
    get() = warningElapsed > 0 && warningElapsed >= config.warningDelaySeconds

  /** 0 without a warning, 1 at the moment of the game over. */
  override val warningProgress: Float
    get() = ((warningElapsed - config.warningDelaySeconds) / config.warningSeconds).toFloat().coerceIn(0f, 1f)

  /** How far the real time is past the last physics step, from 0 to 1. Drawing uses it to interpolate. */
  override val interpolation: Float
    get() = (accumulator / config.stepSeconds).coerceIn(0f, 1f)

  init {
    resetDropper()
  }

  /** Moves the dropper. The held cat always stays between the walls. */
  fun aim(x: Float) {
    if (phase != Phase.Playing) return
    val radius = (heldTier ?: nextTier).radius
    aimX = x.coerceIn(radius, config.boxWidth - radius)
  }

  /** Drops the held cat at [aimX]. Returns false during the cooldown or after the game over. */
  fun drop(): Boolean {
    if (phase != Phase.Playing) return false
    val tier = heldTier ?: return false
    // A tiny random offset breaks the perfect symmetry of the simulation: cats dropped on the same
    // spot topple like a real pile instead of balancing in a tower.
    val jitter = (random.nextFloat() * 2 - 1) * config.dropJitter
    val x = (aimX + jitter).coerceIn(tier.radius, config.boxWidth - tier.radius)
    spawn(tier, x, config.dropY, Cat.Origin.Dropped)
    heldTier = null
    cooldown = config.dropCooldownSeconds
    events += GameEvent.Dropped(tier, x)
    return true
  }

  /** Advances the game by the real time of one frame, in fixed physics steps. */
  fun update(frameSeconds: Float) {
    if (phase != Phase.Playing) return
    accumulator += frameSeconds.coerceIn(0f, MAX_FRAME_SECONDS)
    var steps = 0
    // The tolerance absorbs float rounding, so an exact 90 Hz frame always runs exactly 2 steps.
    while (accumulator >= config.stepSeconds - STEP_TOLERANCE && steps < config.maxStepsPerUpdate) {
      step()
      accumulator -= config.stepSeconds
      steps++
    }
    // After a very slow frame, the game slows down for a moment instead of catching up.
    accumulator = if (steps == config.maxStepsPerUpdate) 0f else accumulator.coerceAtLeast(0f)
  }

  /**
   * Height of the bottom of a cat of [radius] that falls straight down at [x], at the moment it first
   * touches a cat or the floor. The guide line ends there. It ignores any rolling after the touch.
   */
  override fun landingBottom(x: Float, radius: Float): Float {
    val cat = firstContact(catsById.values, x, radius) ?: return 0f
    val reach = radius + cat.radius
    val dx = abs(cat.x - x)
    return cat.y + sqrt(reach * reach - dx * dx) - radius
  }

  /** The drops since each spawnable cat last came. The dropper's rising chance uses them. */
  internal val spawnCounters: List<Int>
    get() = chance.counters

  /** Returns the events since the last call and forgets them. */
  fun drainEvents(): List<GameEvent> {
    if (events.isEmpty()) return emptyList()
    val drained = events.toList()
    events.clear()
    return drained
  }

  /** Empties the box and starts a new game. */
  fun restart() {
    physics.clear()
    catsById.clear()
    events.clear()
    phase = Phase.Playing
    score = 0
    time = 0.0
    accumulator = 0f
    warningElapsed = 0.0
    biggestTier = null
    aimX = config.boxWidth / 2
    chance.reset()
    resetDropper()
  }

  /** Captures the running game, so it can continue after the app restarts. */
  fun snapshot(): SavedGame =
    SavedGame(
      score = score,
      time = time,
      heldTier = heldTier,
      nextTier = nextTier,
      aimX = aimX,
      biggestTier = biggestTier,
      warningElapsed = warningElapsed.toFloat(),
      cooldown = cooldown.coerceAtLeast(0f),
      spawnCounters = chance.counters,
      cats =
        catsById.values.map {
          SavedCat(it.tier, it.x, it.y, it.angle, it.vx, it.vy, it.angularVelocity, it.origin, time - it.bornAt, it.hasLanded)
        },
    )

  /** Replaces the current game with [saved]. The cats get new ids. */
  fun restore(saved: SavedGame) {
    restart()
    score = saved.score
    time = saved.time
    heldTier = saved.heldTier
    nextTier = saved.nextTier
    // An older save holds no counters; then the restored round starts them fresh.
    chance.counters = saved.spawnCounters
    biggestTier = saved.biggestTier
    warningElapsed = saved.warningElapsed.coerceIn(0f, config.warningDelaySeconds + config.warningSeconds).toDouble()
    cooldown = saved.cooldown ?: if (saved.heldTier == null) config.dropCooldownSeconds else 0f
    for (savedCat in saved.cats) {
      val cat = Cat(nextCatId++, savedCat.tier, time - savedCat.age, savedCat.origin)
      cat.x = savedCat.x
      cat.y = savedCat.y
      cat.angle = savedCat.angle
      cat.vx = savedCat.vx
      cat.vy = savedCat.vy
      cat.angularVelocity = savedCat.angularVelocity
      cat.previousX = cat.x
      cat.previousY = cat.y
      cat.previousAngle = cat.angle
      cat.hasLanded = savedCat.hasLanded
      physics.add(cat.id, cat.radius, cat.x, cat.y, cat.vx, cat.vy, cat.angle, cat.angularVelocity)
      catsById[cat.id] = cat
    }
    aim(saved.aimX)
  }

  /** One fixed physics step plus the rules that follow it. */
  internal fun step() {
    if (phase != Phase.Playing) return
    physics.step(config.stepSeconds)
    time += config.stepSeconds
    syncCats()
    processMerges()
    updateCooldown()
    updateWarning()
  }

  /** Puts a cat into the box. The rules use it for drops and merges; tests use it to build scenes. */
  internal fun spawn(
    tier: CatTier,
    x: Float,
    y: Float,
    origin: Cat.Origin = Cat.Origin.Merged,
    vx: Float = 0f,
    vy: Float = 0f,
  ): Cat {
    val cat = Cat(nextCatId++, tier, time, origin)
    cat.x = x
    cat.y = y
    cat.vx = vx
    cat.vy = vy
    cat.previousX = x
    cat.previousY = y
    physics.add(cat.id, tier.radius, x, y, vx, vy, angle = 0f, angularVelocity = 0f)
    catsById[cat.id] = cat
    return cat
  }

  private fun resetDropper() {
    cooldown = 0f
    heldTier = nextSpawnTier()
    nextTier = nextSpawnTier()
  }

  /** The aid turns the settled pile into a target mix, and the rising chance picks a cat from it. */
  private fun nextSpawnTier(): CatTier =
    chance.pick(SpawnAid.target(config, catsById.values.filterNot(::isInDropGrace)), random.nextDouble())

  private fun syncCats() {
    for (cat in catsById.values) {
      cat.previousX = cat.x
      cat.previousY = cat.y
      cat.previousAngle = cat.angle
      val fallSpeed = -cat.vy
      physics.read(cat.id, bodyState)
      cat.x = bodyState.x
      cat.y = bodyState.y
      cat.angle = bodyState.angle
      cat.vx = bodyState.vx
      cat.vy = bodyState.vy
      cat.angularVelocity = bodyState.angularVelocity
      // In free fall the speed changes only a little per step; a sudden stop means the cat hit something.
      if (cat.origin == Cat.Origin.Dropped && !cat.hasLanded && fallSpeed > LANDING_MIN_SPEED &&
        bodyState.vy + fallSpeed > LANDING_SPEED_CHANGE
      ) {
        cat.hasLanded = true
        events += GameEvent.Landed(cat.id, cat.tier, cat.x, cat.y - cat.radius, fallSpeed)
      }
      val resting = hypot(cat.vx, cat.vy) < config.restingSpeed
      if (!resting) {
        cat.restingSince = Double.NaN
      } else if (cat.restingSince.isNaN()) {
        cat.restingSince = time
      }
    }
  }

  private fun processMerges() {
    // Removing a body invalidates the contact list. Save only matching contacts, in their
    // original order. A cat removed by an earlier pair can no longer match another neighbor.
    physics.forEachTouchingPair { idA, idB ->
      val a = catsById.getValue(idA)
      val b = catsById.getValue(idB)
      if (a.tier == b.tier) {
        mergePairs.add(a)
        mergePairs.add(b)
      }
    }
    for (i in mergePairs.indices step 2) {
      val a = mergePairs[i]
      val b = mergePairs[i + 1]
      if (a.id in catsById && b.id in catsById) merge(a, b)
    }
    mergePairs.clear()
  }

  private fun merge(a: Cat, b: Cat) {
    val x = (a.x + b.x) / 2
    val y = (a.y + b.y) / 2
    remove(a)
    remove(b)

    val merged = a.tier.next
    if (merged == null) {
      score += config.lionPairBonus
      events += GameEvent.LionsVanished(x, y, config.lionPairBonus)
      return
    }

    // The bigger cat appears between the two cats, pushed out of the walls and the floor at once.
    val radius = merged.radius
    val cat =
      spawn(
        tier = merged,
        x = x.coerceIn(radius, config.boxWidth - radius),
        y = max(y, radius),
        vx = (a.vx + b.vx) / 2,
        vy = (a.vy + b.vy) / 2,
      )
    score += merged.points
    val biggest = biggestTier
    if (biggest == null || merged > biggest) biggestTier = merged
    events += GameEvent.Merged(cat.id, merged, cat.x, cat.y, merged.points)
  }

  private fun remove(cat: Cat) {
    physics.remove(cat.id)
    catsById.remove(cat.id)
  }

  private fun updateCooldown() {
    if (heldTier != null) return
    cooldown -= config.stepSeconds
    if (cooldown <= 0f) {
      heldTier = nextTier
      nextTier = nextSpawnTier()
      aim(aimX) // A bigger cat may need more room at the wall.
    }
  }

  private fun updateWarning() {
    val overLine = catsById.values.any { aboveYarn(it) }
    if (overLine) {
      val wasVisible = isWarning
      warningElapsed += config.stepSeconds
      if (!wasVisible && isWarning) events += GameEvent.WarningStarted
      if (warningElapsed >= config.warningDelaySeconds.toDouble() + config.warningSeconds) {
        phase = Phase.GameOver
        events += GameEvent.GameOver(score)
      }
    } else {
      if (isWarning) events += GameEvent.WarningEnded
      warningElapsed = 0.0
    }
  }

  override fun aboveYarn(cat: CatView): Boolean = cat.y + cat.radius > config.dangerLineY && !isInDropGrace(cat)

  private fun isInDropGrace(cat: CatView): Boolean =
    cat.origin == Cat.Origin.Dropped && time - cat.bornAt < config.freshDropGraceSeconds

  private companion object {
    /** Longer frames (for example after a pause) count as this long. */
    const val MAX_FRAME_SECONDS = 0.1f

    /** One microsecond. */
    const val STEP_TOLERANCE = 1e-6f

    /** A landing needs a fall of at least this speed (units per second). */
    const val LANDING_MIN_SPEED = 3f

    /** A landing slows the fall by at least this much within one step (units per second). */
    const val LANDING_SPEED_CHANGE = 2f
  }
}
