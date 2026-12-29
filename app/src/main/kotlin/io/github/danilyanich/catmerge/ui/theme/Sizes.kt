package io.github.danilyanich.catmerge.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.lerp as blend

/**
 * The sizes of the screens: [Compact] fits the smallest phone, and [Regular] suits the tablet. A card
 * with room for more than the compact sizes blends the two with [lerp]. Sizes are in dp, and font
 * sizes are in sp.
 */
internal data class Sizes(
  /** From the screen edge to the content. */
  val margin: Dp,
  /** Between the top bar and the stage or a card. */
  val gap: Dp,
  /** Between the parts of the top bar. */
  val hudGap: Dp,
  val pauseButton: Dp,
  val nextBubble: Dp,
  /** The score in the top bar. */
  val score: TextUnit,
  /** The crown of the best score in the top bar. */
  val crown: Dp,
  /** From the edge of a card to its content, left and right. */
  val cardPaddingX: Dp,
  /** From the edge of a card to its content, at the top and at the bottom. */
  val cardPaddingY: Dp,
  /** Between the rows of a card. */
  val cardGap: Dp,
  val cardCorner: Dp,
  val cardBorder: Dp,
  /** The crown of the best score on the pause card. */
  val cardCrown: Dp,
  /** Play and play again. */
  val primaryButton: Dp,
  /** Home, restart, music, and sound. */
  val secondaryButton: Dp,
  /** Between the buttons in a row. */
  val buttonGap: Dp,
  /** The cat on the game-over card. */
  val portrait: Dp,
  /** The score on the game-over card. */
  val finalScore: TextUnit,
  /** The crown of the best score on the game-over card. */
  val finalCrown: Dp,
) {
  /** The top bar is as tall as its tallest part: the next cat, or the score with the best score below it. */
  val hudHeight: Dp
    get() = maxOf(nextBubble, pauseButton, numberHeight(score) + crown)

  companion object {
    /** Everything fits on a phone that is 320 dp wide. */
    val Compact =
      Sizes(
        margin = 12.dp,
        gap = 8.dp,
        hudGap = 12.dp,
        pauseButton = 56.dp,
        nextBubble = 72.dp,
        score = 48.sp,
        crown = 28.dp,
        cardPaddingX = 16.dp,
        cardPaddingY = 16.dp,
        cardGap = 16.dp,
        cardCorner = 24.dp,
        cardBorder = 4.dp,
        cardCrown = 32.dp,
        primaryButton = 112.dp,
        secondaryButton = 56.dp,
        buttonGap = 12.dp,
        portrait = 96.dp,
        finalScore = 64.sp,
        finalCrown = 36.dp,
      )

    /** The sizes of the tablet. */
    val Regular =
      Sizes(
        margin = 16.dp,
        gap = 16.dp,
        hudGap = 24.dp,
        pauseButton = 72.dp,
        nextBubble = 120.dp,
        score = 72.sp,
        crown = 40.dp,
        cardPaddingX = 56.dp,
        cardPaddingY = 40.dp,
        cardGap = 28.dp,
        cardCorner = 40.dp,
        cardBorder = 6.dp,
        cardCrown = 44.dp,
        primaryButton = 168.dp,
        secondaryButton = 88.dp,
        buttonGap = 36.dp,
        portrait = 150.dp,
        finalScore = 96.sp,
        finalCrown = 52.dp,
      )

    /**
     * [Regular] for a screen that is at least 480 dp wide and 900 dp tall, [Compact] otherwise. A
     * shorter screen needs the compact top bar, so the stage keeps its height.
     */
    fun of(width: Dp, height: Dp): Sizes = if (width >= 480.dp && height >= 900.dp) Regular else Compact

    /** [Compact] at 0, [Regular] at 1, and every size in between. */
    fun lerp(fraction: Float): Sizes {
      val t = fraction.coerceIn(0f, 1f)
      fun size(compact: Dp, regular: Dp) = blend(compact, regular, t)
      fun font(compact: TextUnit, regular: TextUnit) = blend(compact, regular, t)
      val c = Compact
      val r = Regular
      return Sizes(
        margin = size(c.margin, r.margin),
        gap = size(c.gap, r.gap),
        hudGap = size(c.hudGap, r.hudGap),
        pauseButton = size(c.pauseButton, r.pauseButton),
        nextBubble = size(c.nextBubble, r.nextBubble),
        score = font(c.score, r.score),
        crown = size(c.crown, r.crown),
        cardPaddingX = size(c.cardPaddingX, r.cardPaddingX),
        cardPaddingY = size(c.cardPaddingY, r.cardPaddingY),
        cardGap = size(c.cardGap, r.cardGap),
        cardCorner = size(c.cardCorner, r.cardCorner),
        cardBorder = size(c.cardBorder, r.cardBorder),
        cardCrown = size(c.cardCrown, r.cardCrown),
        primaryButton = size(c.primaryButton, r.primaryButton),
        secondaryButton = size(c.secondaryButton, r.secondaryButton),
        buttonGap = size(c.buttonGap, r.buttonGap),
        portrait = size(c.portrait, r.portrait),
        finalScore = font(c.finalScore, r.finalScore),
        finalCrown = size(c.finalCrown, r.finalCrown),
      )
    }
  }
}

/**
 * The height that a layout reserves for one line of digits of [size]. One line is about 1.17 times as
 * tall as the font size at the normal system font size; the rest is room to spare.
 */
internal fun numberHeight(size: TextUnit): Dp = (size.value * 1.2f).dp
