package io.github.danilyanich.catmerge.game

import java.io.File
import java.util.Locale
import java.util.stream.IntStream
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Reproducible strategies, not estimates of how a particular child plays. */
class BalanceReportTest {
  private enum class Bot { RandomAim, HalfMatch, Planner }

  private data class Round(
    val drops: Int, val seconds: Double, val score: Int, val seen: Set<CatTier>,
    val warnings: Int, val excursions: List<Double>, val finished: Boolean,
  )

  // Sample the surface every 0.1 units. A buried match cannot win the first contact.
  private fun aim(game: GameEngine, bot: Bot, random: Random): Float {
    val width = game.config.boxWidth
    val fallback = random.nextFloat() * width
    if (bot == Bot.RandomAim || (bot == Bot.HalfMatch && random.nextBoolean())) return fallback
    val held = game.heldTier!!
    val r = held.radius
    var best = fallback
    var cost = Float.POSITIVE_INFINITY
    for (i in 0..100) {
      val x = (width * i / 100).coerceIn(r, width - r)
      var height = r
      var hit: Cat? = null
      for (cat in game.cats) {
        val dx = x - cat.x
        val reach = r + cat.radius
        if (abs(dx) >= reach) continue
        val y = cat.y + sqrt(reach * reach - dx * dx)
        if (y > height) {
          height = y
          hit = cat
        }
      }
      val candidate = when {
        hit != null && hit.tier == held -> abs(hit.x - x) - 100f
        bot == Bot.Planner -> height
        else -> continue
      }
      if (candidate < cost) {
        best = x
        cost = candidate
      }
    }
    return best
  }

  private fun play(bot: Bot, seed: Int, config: GameConfig): Round {
    val game = GameEngine(config, seed.toLong())
    val random = Random(seed + 50000)
    val seen = mutableSetOf<CatTier>()
    val excursions = mutableListOf<Double>()
    var start: Double? = null
    var warnings = 0
    var drops = 0
    var step = 0
    while (!game.isGameOver && step < 1000 * 180) {
      if (step % 180 == 0) {
        game.aim(aim(game, bot, random))
        check(game.drop())
        drops++
      }
      game.step()
      step++
      for (event in game.drainEvents()) {
        when (event) {
          is GameEvent.Dropped -> seen += event.tier
          is GameEvent.Merged -> seen += event.tier
          GameEvent.WarningStarted -> warnings++
          else -> Unit
        }
      }
      val above = game.cats.any {
        it.top > config.dangerLineY &&
          (it.origin != Cat.Origin.Dropped || game.time - it.bornAt >= config.freshDropGraceSeconds)
      }
      if (above && start == null) start = game.time - config.stepSeconds
      if (!above && start != null) {
        excursions += game.time - config.stepSeconds - start
        start = null
      }
    }
    start?.let { excursions += game.time - it }
    return Round(drops, game.time, game.score, seen, warnings, excursions, game.isGameOver)
  }

  private fun report(n: Int, parallel: Boolean, config: GameConfig = GameConfig()) = buildString {
    fun Double.fmt() = String.format(Locale.ROOT, "%.2f", this)
    appendLine("# $n rounds per strategy, seeds 0 to ${n - 1}, one drop per second")
    appendLine("Yarn ${config.dangerLineY}, delay ${config.warningDelaySeconds}s, warning ${config.warningSeconds}s. Means include capped rounds.")
    for (bot in Bot.entries) {
      val seeds = IntStream.range(0, n)
      val rounds = (if (parallel) seeds.parallel() else seeds).mapToObj { play(bot, it, config) }.toList()
      appendLine("\n## $bot (${rounds.count { !it.finished }} capped at 1000 drops)")
      appendLine("Mean drops ${rounds.map { it.drops }.average().fmt()}, minutes ${(rounds.map { it.seconds }.average()/60).fmt()}, " +
        "score ${rounds.map { it.score }.average().fmt()}, warnings ${rounds.map { it.warnings }.average().fmt()}")
      appendLine("\nShare of rounds that see each cat (drop or merge):\n")
      for (tier in CatTier.entries) appendLine("- $tier: ${(100.0 * rounds.count { tier in it.seen } / n).fmt()}%")
      val times = rounds.flatMap { it.excursions }
      appendLine("\nContinuous seconds above yarn after grace, including terminal warnings:\n")
      var low = 0.0
      for (high in listOf(0.1, 0.2, 0.4, 0.6, 1.0, 2.0, 3.0, Double.POSITIVE_INFINITY)) {
        val count = times.count { it >= low && it < high }
        appendLine("- [$low, $high): $count ${"▇".repeat(40 * count / times.size.coerceAtLeast(1))}")
        low = high
      }
    }
  }

  @Test fun schedulingDoesNotChangeTheReport() {
    val config = GameConfig(dangerLineY = 2f)
    assertEquals(report(4, false, config), report(4, true, config))
  }

  @Test fun generate() {
    val count = System.getProperty("balance")?.toInt()
    assumeTrue(count != null)
    require(count!! > 0)
    val target = File(System.getProperty("balance.report"))
    target.parentFile.mkdirs()
    target.writeText(report(count, true))
  }
}
