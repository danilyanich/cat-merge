package io.github.danilyanich.catmerge.ui.menu

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.ui.theme.Sizes

/**
 * The sizes of the menu: the cat on its cushion at the top, then the best score, the play button, and
 * a row of three small buttons. The controls scale with the screen but never get smaller than on a
 * compact phone, and the cat takes the height that they leave.
 */
internal data class MenuLayout(
  /** The side of the square with the cat and its cushion. */
  val hero: Dp,
  val crown: Dp,
  val play: Dp,
  val small: Dp,
  /** Between the small buttons. */
  val smallGap: Dp,
  /** Between the best score, the play button, and the row of small buttons. */
  val gap: Dp,
  /** The dot on the gallery button that tells of a new cat. */
  val dot: Dp,
) {
  /** The height of the whole menu. */
  val height: Dp
    get() = hero + crown + play + small + gap * 2

  /** The width of the row of small buttons. */
  val rowWidth: Dp
    get() = small * 3 + smallGap * 2

  companion object {
    /** The menu keeps at least this much room above and below. */
    val MARGIN = 24.dp

    fun fit(width: Dp, height: Dp): MenuLayout {
      // The design size: the width, but less on a short screen, and at most the size of the tablet.
      val side = minOf(width, height / 1.25f, 940.dp)
      val crown = maxOf(32.dp, side * 0.072f)
      val play = maxOf(Sizes.Compact.primaryButton, side * 0.25f)
      val small = maxOf(Sizes.Compact.secondaryButton, side * 0.12f)
      val gap = maxOf(16.dp, side * 0.04f)
      val controls = crown + play + small + gap * 2
      val hero = minOf(width * 0.7f, height - MARGIN * 2 - controls).coerceAtLeast(0.dp)
      return MenuLayout(
        hero = hero,
        crown = crown,
        play = play,
        small = small,
        smallGap = maxOf(16.dp, side * 0.045f),
        gap = gap,
        dot = maxOf(14.dp, side * 0.033f),
      )
    }
  }
}
