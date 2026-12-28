package io.github.danilyanich.catmerge.game

import java.io.File
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Reproducible strategies, not estimates of how a particular child plays. */
class BalanceReportTest {
  /** [cost] estimates the length of a round, so the longest rounds start first. */
  private enum class Bot(val cost: Int) { RandomAim(1), HalfMatch(2), Planner(3) }

  /** One dropper setting. Each bot plays [rounds] rounds with it. A [stress] setting is no real option. */
  private data class Variant(val name: String, val config: GameConfig, val rounds: Int, val stress: Boolean = false)

  /** One simulation; jobs with a higher [cost] start first. */
  private class Job<T>(val cost: Int, val run: () -> T)

  /**
   * [mix] counts the drops of each spawnable cat. [repeats] counts drops equal to the drop before. [bigRuns]
   * counts runs of at least 3 big cats in a row, and [blackGaps] counts gaps of at least 10 drops without a black kitten.
   */
  private class Round(
    val drops: Int, val seconds: Double, val score: Int, val seen: Set<CatTier>,
    val warnings: Int, val excursions: List<Double>, val finished: Boolean,
    val mix: IntArray, val repeats: Int, val bigRuns: Int, val blackGaps: Int,
  )

  private class DropperRun(val report: String, val cappedRealRounds: Int)

  /**
   * Runs every job and returns the results in job order. In parallel, one pool with a thread per
   * core takes the jobs longest first, so no core idles while a late long round finishes.
   */
  private fun <T> runAll(jobs: List<Job<T>>, parallel: Boolean): List<T> {
    if (!parallel) return jobs.map { it.run() }
    val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
    try {
      val futures = jobs.indices.sortedByDescending { jobs[it].cost }
        .map { index -> index to pool.submit(Callable { jobs[index].run() }) }
      val results = arrayOfNulls<Any?>(jobs.size)
      for ((index, future) in futures) results[index] = future.get()
      @Suppress("UNCHECKED_CAST")
      return results.toList() as List<T>
    } finally {
      pool.shutdownNow()
    }
  }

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
      val hit = firstContact(game.cats, x, r)
      val candidate = when {
        hit != null && hit.tier == held -> abs(hit.x - x) - 100f
        bot == Bot.Planner -> game.landingBottom(x, r)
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
    val mix = IntArray(CatTier.SPAWNABLE.size)
    var last: CatTier? = null
    var repeats = 0
    var bigRun = 0
    var bigRuns = 0
    var blackGap = 0
    var blackGaps = 0
    while (!game.isGameOver && step < MAX_DROPS * 180) {
      if (step % 180 == 0) {
        game.aim(aim(game, bot, random))
        check(game.drop())
        drops++
      }
      game.step()
      step++
      for (event in game.drainEvents()) {
        when (event) {
          is GameEvent.Dropped -> {
            val tier = event.tier
            seen += tier
            mix[tier.ordinal]++
            if (tier == last) repeats++
            last = tier
            bigRun = if (tier >= CatTier.GINGER_TABBY) bigRun + 1 else 0
            if (bigRun == 3) bigRuns++
            blackGap = if (tier == CatTier.BLACK_KITTEN) 0 else blackGap + 1
            if (blackGap == 10) blackGaps++
          }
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
    return Round(
      drops, game.time, game.score, seen, warnings, excursions, game.isGameOver,
      mix, repeats, bigRuns, blackGaps,
    )
  }

  private fun report(n: Int, parallel: Boolean, config: GameConfig = GameConfig()) = buildString {
    fun Double.fmt() = String.format(Locale.ROOT, "%.2f", this)
    appendLine("# $n rounds per strategy, seeds 0 to ${n - 1}, one drop per second")
    appendLine("Yarn ${config.dangerLineY}, delay ${config.warningDelaySeconds}s, warning ${config.warningSeconds}s. Means include capped rounds.")
    appendLine("Dropper fairness ${config.fairness}, aid ${config.aid}.")
    val all = runAll(Bot.entries.flatMap { bot -> List(n) { seed -> Job(bot.cost) { play(bot, seed, config) } } }, parallel)
    Bot.entries.forEachIndexed { index, bot ->
      val rounds = all.subList(index * n, (index + 1) * n)
      appendLine("\n## $bot (${rounds.count { !it.finished }} capped at $MAX_DROPS drops)")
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

  private fun Double.fmt(digits: Int = 1) = String.format(Locale.ROOT, "%.${digits}f", this)

  private fun Double.signed() = (if (this >= 0) "+" else "") + fmt()

  private fun sd(values: List<Double>): Double {
    val mean = values.average()
    return sqrt(values.sumOf { (it - mean) * (it - mean) } / (values.size - 1).coerceAtLeast(1))
  }

  /**
   * The settings that the dropper report compares. The first one is the dropper before the two
   * layers; the default is the setting of the game.
   */
  private fun variants(n: Int, base: GameConfig): List<Variant> {
    val defaults = GameConfig()
    return listOf(
      Variant("Before: independent, no aid", base.copy(fairness = 0f, aid = 0f), n),
      Variant("Rising chance, no aid", base.copy(fairness = defaults.fairness, aid = 0f), n),
      Variant("Independent, aid ${(defaults.aid * 100).roundToInt()} %", base.copy(fairness = 0f, aid = defaults.aid), n),
      Variant("Game default: rising chance, aid ${(defaults.aid * 100).roundToInt()} %", base.copy(fairness = defaults.fairness, aid = defaults.aid), n),
      Variant("Rising chance, aid 100 %", base.copy(fairness = defaults.fairness, aid = 1f), n),
      Variant("Stress test: rising chance, aid 300 %", base.copy(fairness = defaults.fairness, aid = 3f), (n / 4).coerceAtLeast(1), stress = true),
    )
  }

  /** [before] holds the rounds of the first variant, so the same seeds give a paired difference. */
  private fun outcomeRow(variant: Variant, rounds: List<Round>, before: List<Round>): String {
    val n = rounds.size
    val drops = rounds.map { it.drops }
    val sorted = drops.sorted()
    val root = sqrt(n.toDouble())
    val delta =
      if (rounds === before) "–"
      else drops.indices.map { (drops[it] - before[it].drops).toDouble() }.let { "${it.average().signed()} ± ${(1.96 * sd(it) / root).fmt()}" }
    fun percentile(q: Double) = sorted[((n - 1) * q).roundToInt()]
    fun share(tier: CatTier) = "${(100.0 * rounds.count { tier in it.seen } / n).fmt()} %"
    return "| ${variant.name} | $n | ${drops.average().fmt()} ± ${(1.96 * sd(drops.map(Int::toDouble)) / root).fmt()} | $delta | " +
      "${percentile(0.5)} | ${percentile(0.9)} | ${sorted.last()} | ${rounds.count { !it.finished }} | ${drops.count { it > 600 }} | " +
      "${share(CatTier.PERSIAN)} | ${share(CatTier.TIGER)} | ${share(CatTier.LION)} | ${rounds.map { it.warnings }.average().fmt(2)} |"
  }

  private fun fairnessRow(variant: Variant, rounds: List<Round>): String {
    val drops = rounds.sumOf { it.drops }.toDouble()
    val repeats = rounds.sumOf { it.repeats } / rounds.sumOf { it.drops - 1 }.toDouble()
    val mix = IntArray(CatTier.SPAWNABLE.size) { tier -> rounds.sumOf { it.mix[tier] } }
    return "| ${variant.name} | ${(100 * repeats).fmt()} % | ${(100 * rounds.sumOf { it.bigRuns } / drops).fmt(2)} | " +
      "${(100 * rounds.sumOf { it.blackGaps } / drops).fmt(2)} | ${mix.joinToString(" / ") { (100 * it / drops).fmt() }} |"
  }

  private fun dropperRun(n: Int, parallel: Boolean, base: GameConfig = GameConfig()): DropperRun {
    val variants = variants(n, base)
    val jobs = Bot.entries.flatMap { bot ->
      variants.flatMap { variant ->
        List(variant.rounds) { seed -> Job(bot.cost * if (variant.stress) 2 else 1) { play(bot, seed, variant.config) } }
      }
    }
    val results = runAll(jobs, parallel).iterator()
    var capped = 0
    val report = buildString {
      appendLine("# The dropper of the game against other settings, one drop per second")
      appendLine()
      appendLine("Every round uses the real engine. GameConfig sets the dropper: fairness (0 = independent picks) and aid (0 = off).")
      appendLine("A round stops at $MAX_DROPS drops and counts as capped. Δ compares every round with the round of the first")
      appendLine("setting for the same bot and seed, with a paired 95 % margin. Persian, Tiger, and Lion give the share of rounds")
      appendLine("that create that cat. Big cats are the ginger tabby and the Siamese.")
      for (bot in Bot.entries) {
        val rounds = variants.associateWith { variant -> List(variant.rounds) { results.next() } }
        val before = rounds.getValue(variants.first())
        capped += variants.filterNot { it.stress }.sumOf { variant -> rounds.getValue(variant).count { !it.finished } }
        appendLine("\n## $bot\n")
        appendLine(
          "| Setting | Rounds | Mean drops (±95 %) | Δ drops against before (±95 %) | Median | 90th pct | Longest | Capped | " +
            "Over 600 | Persian | Tiger | Lion | Warnings |"
        )
        appendLine("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
        for (variant in variants) appendLine(outcomeRow(variant, rounds.getValue(variant), before))
        appendLine()
        appendLine(
          "| Setting | Repeats | Runs of 3+ big cats per 100 drops | Gaps of 10+ drops without a black kitten per 100 drops | " +
            "Mix black / white / gray / ginger / Siamese (%) |"
        )
        appendLine("|---|---:|---:|---:|---|")
        for (variant in variants) appendLine(fairnessRow(variant, rounds.getValue(variant)))
      }
    }
    return DropperRun(report, capped)
  }

  @Test fun schedulingDoesNotChangeTheReport() {
    val config = GameConfig(dangerLineY = 2f)
    assertEquals(report(4, false, config), report(4, true, config))
  }

  @Test fun schedulingDoesNotChangeTheDropperReport() {
    val config = GameConfig(dangerLineY = 2f)
    assertEquals(dropperRun(4, false, config).report, dropperRun(4, true, config).report)
  }

  @Test fun generate() {
    val count = System.getProperty("balance")?.toInt()
    assumeTrue(count != null)
    require(count!! > 0)
    val target = File(System.getProperty("balance.report"))
    target.parentFile.mkdirs()
    target.writeText(report(count, true))
  }

  /** Writes the dropper report and fails if a real setting produced an endless round. */
  @Test fun generateDropper() {
    val count = System.getProperty("dropper")?.toInt()
    assumeTrue(count != null)
    require(count!! > 0)
    val target = File(System.getProperty("dropper.report"))
    target.parentFile.mkdirs()
    val started = System.nanoTime()
    val run = dropperRun(count, true)
    val minutes = (System.nanoTime() - started) / 6e10
    target.writeText(run.report + "\nRun time: ${minutes.fmt()} minutes on ${Runtime.getRuntime().availableProcessors()} threads.\n")
    assertEquals("Capped rounds of real settings", 0, run.cappedRealRounds)
  }

  private companion object {
    const val MAX_DROPS = 1000
  }
}
