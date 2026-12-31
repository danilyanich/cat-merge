package io.github.danilyanich.catmerge.ui.art

import androidx.compose.ui.geometry.Offset
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch

internal const val PAPER = 0xFFFCF5
internal const val GRAPHITE = 0x393435
internal const val ROSE = 0xF892A4

internal class Ear(x: Int, y: Int, val draw: PencilSketch.() -> Unit) {
  val pivot = Offset(x.toFloat(), y.toFloat())
}

internal class Eye(
  val x: Int,
  val y: Int,
  val w: Int,
  val h: Int = w,
  val lash: Boolean = false,
  val open: PencilSketch.() -> Unit,
) {
  val center = Offset(x.toFloat(), y.toFloat())
}

internal class Mouth(
  val x: Int,
  val y: Int,
  val size: Int,
  val resting: PencilSketch.() -> Unit,
)

/** Registration in sheet coordinates. Only the center and radius relate the picture to the game. */
internal class CatDrawing(
  x: Int,
  y: Int,
  val radius: Int,
  val ink: Int = GRAPHITE,
  val grain: Float = 0.62f,
  val behind: (PencilSketch.(unfolded: Boolean) -> Unit)? = null,
  val leftEar: Ear,
  val rightEar: Ear,
  val body: PencilSketch.() -> Unit,
  val leftEye: Eye,
  val rightEye: Eye,
  val mouth: Mouth,
  val angular: Boolean = false,
) {
  val center = Offset(x.toFloat(), y.toFloat())
}

// These identifiers are also keys in saved rounds and collections. The pictures follow the slots.
internal val CatTier.drawing: CatDrawing
  get() = when (this) {
    CatTier.BLACK_KITTEN -> yellowKitten
    CatTier.WHITE_KITTEN -> pinkKitten
    CatTier.GRAY_TABBY -> lavenderKitten
    CatTier.GINGER_TABBY -> ginger
    CatTier.SIAMESE -> golden
    CatTier.TUXEDO -> blue
    CatTier.CALICO -> calico
    CatTier.SPHYNX -> red
    CatTier.PERSIAN -> swirl
    CatTier.TIGER -> tiger
    CatTier.LION -> lion
  }
