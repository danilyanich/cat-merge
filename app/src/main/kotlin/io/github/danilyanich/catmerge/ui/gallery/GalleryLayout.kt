package io.github.danilyanich.catmerge.ui.gallery

import io.github.danilyanich.catmerge.game.CatTier

internal data class GalleryLayout(val columns: Int, val side: Float) {
  companion object {
    const val ASPECT = 1.18f

    fun fit(width: Float, height: Float): GalleryLayout {
      val count = CatTier.entries.size
      return (1..count).map { columns ->
        val rows = (count + columns - 1) / columns
        GalleryLayout(columns, minOf(width / columns, height / (ASPECT * rows)))
      }.maxBy { it.side }
    }
  }
}
