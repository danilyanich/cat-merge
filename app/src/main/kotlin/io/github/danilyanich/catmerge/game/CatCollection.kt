package io.github.danilyanich.catmerge.game

/** An absent tier is locked. Zero means the player has seen it but never merged a pair. */
data class CatCollection(
  val counts: Map<CatTier, Int> = emptyMap(),
  val unseen: Boolean = false,
  val latest: CatTier? = null,
) {
  fun discover(tier: CatTier): CatCollection =
    if (tier in counts) this else CatCollection(counts + (tier to 0), unseen = true, latest = tier)

  fun record(event: GameEvent): CatCollection =
    when (event) {
      is GameEvent.Dropped -> discover(event.tier)
      is GameEvent.Merged -> {
        val source = CatTier.entries[event.tier.ordinal - 1]
        mergePair(source).discover(event.tier)
      }
      is GameEvent.LionsVanished -> mergePair(CatTier.LION)
      else -> this
    }

  private fun mergePair(tier: CatTier): CatCollection {
    val count = counts[tier] ?: 0
    return discover(tier).copy(counts = counts + (tier to count + 1))
  }
}
