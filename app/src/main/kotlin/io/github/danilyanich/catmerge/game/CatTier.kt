package io.github.danilyanich.catmerge.game

/**
 * The 11 cat levels, from the smallest kitten to the lion.
 *
 * Two equal cats merge into the next level. Two lions leave the box together.
 * Every level is about 16 to 24 percent bigger than the level below it. The lion is about half as
 * wide as the box, so two lions still fit side by side.
 *
 * @property radius radius in world units; the box is [GameConfig.boxWidth] units wide.
 */
enum class CatTier(val radius: Float) {
  BLACK_KITTEN(0.42f),
  WHITE_KITTEN(0.52f),
  GRAY_TABBY(0.64f),
  GINGER_TABBY(0.78f),
  SIAMESE(0.94f),
  TUXEDO(1.12f),
  CALICO(1.33f),
  SPHYNX(1.57f),
  PERSIAN(1.84f),
  TIGER(2.14f),
  LION(2.48f);

  /** Level as the player sees it, from 1 to 11. */
  val level: Int
    get() = ordinal + 1

  /** Points for creating this cat by a merge: 10, 30, 60, 100, ... for the levels 2, 3, 4, 5, ... */
  val points: Int
    get() = 5 * level * (level - 1)

  /** The cat that two cats of this level merge into, or null for the lion. */
  val next: CatTier?
    get() = entries.getOrNull(ordinal + 1)

  companion object {
    /** The dropper hands out only the five smallest cats. */
    val SPAWNABLE: List<CatTier> = entries.take(5)
  }
}
