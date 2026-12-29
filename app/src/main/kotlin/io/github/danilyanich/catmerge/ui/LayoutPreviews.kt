package io.github.danilyanich.catmerge.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.ui.gallery.GalleryPreview
import io.github.danilyanich.catmerge.ui.game.GameOverPreview
import io.github.danilyanich.catmerge.ui.game.GameScreenPreview
import io.github.danilyanich.catmerge.ui.game.GameScreenWarningPreview
import io.github.danilyanich.catmerge.ui.game.GameViewModel.Screen
import io.github.danilyanich.catmerge.ui.game.PausedPreview
import io.github.danilyanich.catmerge.ui.game.PreviewScreen
import io.github.danilyanich.catmerge.ui.game.previewEngine
import io.github.danilyanich.catmerge.ui.game.previewState
import io.github.danilyanich.catmerge.ui.menu.MenuPreview

// Every screen at every size, for the layout renders (scripts/render-layouts.py).
// Each function whose name starts with "Layout" is one screen. The renders keep the order of this
// file, and they name each screen after the rest of the function name: LayoutGameOverBest is game-over-best.

/**
 * The sizes of the layout renders: two real devices and common sizes, each in both orientations.
 * Every name ends with the size in dp, so the render script and the viewer need no list of their own.
 * The phone keeps its real pixels. The renderer knows only standard densities and would round the
 * 272 dpi of the tablet to 280 dpi, so the tablet keeps its real size in dp at 280 dpi instead.
 * Every other size has 2 pixels per dp.
 */
@Preview(name = "Small phone 320x568", device = "spec:width=320dp,height=568dp,dpi=320")
@Preview(name = "Small phone 568x320", device = "spec:width=568dp,height=320dp,dpi=320")
@Preview(name = "Compact phone 360x640", device = "spec:width=360dp,height=640dp,dpi=320")
@Preview(name = "Compact phone 640x360", device = "spec:width=640dp,height=360dp,dpi=320")
@Preview(name = "Galaxy S25 360x780", device = "spec:width=1080px,height=2340px,dpi=480")
@Preview(name = "Galaxy S25 780x360", device = "spec:width=2340px,height=1080px,dpi=480")
@Preview(name = "Large phone 412x915", device = "spec:width=412dp,height=915dp,dpi=320")
@Preview(name = "Large phone 915x412", device = "spec:width=915dp,height=412dp,dpi=320")
@Preview(name = "Small tablet 600x960", device = "spec:width=600dp,height=960dp,dpi=320")
@Preview(name = "Small tablet 960x600", device = "spec:width=960dp,height=600dp,dpi=320")
@Preview(name = "Foldable 750x832", device = "spec:width=750dp,height=832dp,dpi=320")
@Preview(name = "Foldable 832x750", device = "spec:width=832dp,height=750dp,dpi=320")
@Preview(name = "Idea Tab Plus 941x1506", device = "spec:width=941dp,height=1506dp,dpi=280")
@Preview(name = "Idea Tab Plus 1506x941", device = "spec:width=1506dp,height=941dp,dpi=280")
internal annotation class LayoutSizes

@LayoutSizes
@Composable
internal fun LayoutMenu() = MenuPreview()

@LayoutSizes
@Composable
internal fun LayoutGallery() = GalleryPreview()

@LayoutSizes
@Composable
internal fun LayoutGame() = GameScreenPreview()

@LayoutSizes
@Composable
internal fun LayoutWarning() = GameScreenWarningPreview()

@LayoutSizes
@Composable
internal fun LayoutPaused() = PausedPreview()

/** A fresh round: the box is empty, so the pause card has no restart button. */
@LayoutSizes
@Composable
internal fun LayoutPausedEmpty() {
  val engine = remember { GameEngine(seed = 4) }
  PreviewScreen(engine, state = previewState(engine, Screen.Paused, score = 0, hasProgress = false))
}

/** A game over below the best score. */
@LayoutSizes
@Composable
internal fun LayoutGameOver() {
  val engine = remember { previewEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.GameOver))
}

@LayoutSizes
@Composable
internal fun LayoutGameOverBest() = GameOverPreview()
