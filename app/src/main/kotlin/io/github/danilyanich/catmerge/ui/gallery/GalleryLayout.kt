package io.github.danilyanich.catmerge.ui.gallery

import io.github.danilyanich.catmerge.game.CatTier

/**
 * The grid of the gallery: [columns] tiles in a row, each [side] wide and [aspect] times as tall. All
 * sizes are in dp.
 */
internal data class GalleryLayout(val columns: Int, val side: Float, val aspect: Float = ASPECT) {
  val rows: Int
    get() = (CatTier.entries.size + columns - 1) / columns

  companion object {
    /** The shape of a tile: the cat, and the count below it. */
    const val ASPECT = 1.18f

    /** Spare height makes the tiles taller, up to this shape. */
    const val MAX_ASPECT = 1.5f

    /** The number of columns that gives the biggest tiles in [width] by [height]. */
    fun fit(width: Float, height: Float): GalleryLayout {
      val grid =
        (1..CatTier.entries.size)
          .map { columns -> GalleryLayout(columns, 0f) }
          .map { it.copy(side = minOf(width / it.columns, height / (ASPECT * it.rows))) }
          .maxBy { it.side }
      return grid.copy(aspect = (height / (grid.side * grid.rows)).coerceIn(ASPECT, MAX_ASPECT))
    }
  }
}
