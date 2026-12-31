package io.github.danilyanich.catmerge.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.unit.Density
import io.github.danilyanich.catmerge.ui.art.GRAPHITE
import io.github.danilyanich.catmerge.ui.art.PAPER
import io.github.danilyanich.catmerge.ui.art.ROSE
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch
import io.github.danilyanich.catmerge.ui.drawing.Print
import io.github.danilyanich.catmerge.ui.drawing.drawPrint
import io.github.danilyanich.catmerge.ui.drawing.sketch
import io.github.danilyanich.catmerge.ui.theme.BRICK
import io.github.danilyanich.catmerge.ui.theme.COBALT
import io.github.danilyanich.catmerge.ui.theme.OCHRE
import io.github.danilyanich.catmerge.ui.theme.RASPBERRY
import io.github.danilyanich.catmerge.ui.theme.SUN
import io.github.danilyanich.catmerge.ui.theme.Sizes
import io.github.danilyanich.catmerge.ui.theme.UMBER
import io.github.danilyanich.catmerge.ui.theme.VIOLET
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The two restart arrows have different jobs: one asks for confirmation, one starts a new round. */
internal enum class GameIcon(val pigment: Int, val edge: Int, val angle: Int) {
  Home(OCHRE, UMBER, 31),
  Back(RASPBERRY, 0x7B2444, 68),
  Gallery(COBALT, 0x203865, -34),
  Play(RASPBERRY, 0x85243F, -22),
  Pause(0x675957, GRAPHITE, 44),
  Restart(OCHRE, UMBER, -43),
  PlayAgain(RASPBERRY, 0x85243F, 29),
  Check(BRICK, 0x771819, -57),
  SoundOn(OCHRE, UMBER, 54),
  SoundOff(0x80727B, GRAPHITE, 54),
  MusicOn(VIOLET, 0x432F60, -26),
  MusicOff(0x80727B, GRAPHITE, -26),
}

internal val LocalButtonPrints = staticCompositionLocalOf<ButtonPrints?> { null }

/** Reuse the buttons when a card closes and opens again. The cache lasts for one window size. */
internal class ButtonPrints {
  private val prints = mutableMapOf<Pair<GameIcon, Int>, Print>()

  fun get(icon: GameIcon, side: Int) = prints.getOrPut(icon to side) { icon.print(side) }

  /** Print the controls during play, before the pause animation needs its first frame. */
  suspend fun preparePause(sizes: Sizes, density: Density) {
    val small = with(density) { sizes.secondaryButton.roundToPx() }
    val large = with(density) { sizes.primaryButton.roundToPx() }
    val controls = listOf(
      GameIcon.Play, GameIcon.Home, GameIcon.Restart, GameIcon.MusicOn,
      GameIcon.SoundOn, GameIcon.MusicOff, GameIcon.SoundOff, GameIcon.Check,
    )
    for (icon in controls) {
      val side = if (icon == GameIcon.Play) large else small
      val key = icon to side
      if (key in prints) continue
      val print = withContext(Dispatchers.Default) { icon.print(side) }
      if (key !in prints) prints[key] = print
    }
  }
}

@Composable
internal fun Modifier.buttonDrawing(icon: GameIcon, portrait: Boolean = false): Modifier {
  val prints = LocalButtonPrints.current
  return drawWithCache {
    val side = size.width.toInt().coerceAtLeast(1)
    val print = if (portrait || prints == null) icon.print(side, portrait) else prints.get(icon, side)
    onDrawBehind { drawPrint(print) }
  }
}

/** Each disk fits a 200-unit square. The heavier return stroke sits on the lower rim.
 * The symbols have a dark keyline so the exposed paper reads even across gaps in the crayon. */
private fun GameIcon.print(side: Int, portrait: Boolean = false) = PencilSketch(grain = 0.79f) {
  val icon = this@print
  val circle = when (icon) {
    GameIcon.Play, GameIcon.Back ->
      "M93 9 C151 1 191 48 192 99 Q194 143 154 176 Q123 199 76 189 C33 177 5 140 8 95 Q13 22 93 9 Z"
    GameIcon.MusicOn, GameIcon.MusicOff, GameIcon.Pause ->
      "M45 25 Q82 -4 131 13 C172 23 198 65 191 112 Q180 188 104 192 Q41 196 15 139 C-2 94 13 48 45 25 Z"
    GameIcon.Gallery, GameIcon.Home, GameIcon.PlayAgain ->
      "M135 15 C181 29 199 80 189 124 Q177 178 114 191 Q53 199 22 147 C-4 107 11 47 49 24 Q91 -4 135 15 Z"
    else ->
      "M11 79 C22 22 79 -5 134 14 Q182 35 191 84 C201 144 150 199 86 191 Q30 182 14 130 Q4 100 11 79 Z"
  }
  val dark = icon.edge
  val color = icon.pigment
  fill(if (icon == GameIcon.Play) 0xFFBDCA else PAPER, circle)
  shade(color, circle, icon.angle, 8.7f)
  shade(color, circle, icon.angle + 6, 5f, 0.46f)
  val edge = "M11 116 Q40 192 119 177 Q163 171 189 114 Q177 175 123 188 Q35 205 11 116"
  shade(dark, edge, 17, 5f, 0.55f)
  line(dark, 3.2f, circle, 0.94f)
  line(dark, 2.4f, "M14 137 Q57 218 144 181 M123 191 Q175 178 190 123 M12 67 Q32 9 95 6", 0.68f)
  line(color, 4f, "M7 79 L23 47 L10 86 M182 59 Q198 84 190 123 M67 187 L107 193", 0.54f)
  if (icon == GameIcon.Play) {
    line(ROSE, 5f, "M17 72 L101 21 L29 56 M8 97 L56 68 M126 172 L183 135 M117 31 L144 22", 0.78f)
    line(RASPBERRY, 3.8f, "M11 114 L181 48 M16 137 L163 65 M40 165 L195 108 M64 180 L188 127", 0.72f)
  }
  if (!portrait) symbol(icon)
}.printSurface(side / 200f)

private fun PencilSketch.symbol(icon: GameIcon) {
  val dark = icon.edge
  fun cutout(path: String) {
    fill(PAPER, path)
    line(dark, 4.5f, path)
    line(PAPER, 1.8f, path, 0.34f)
  }
  fun stroke(path: String, width: Float = 14f) {
    line(dark, width + 7f, path)
    line(PAPER, width, path)
    line(PAPER, width * 0.6f, path)
  }
  when (icon) {
    GameIcon.Play -> {
      cutout("M72 48 Q74 42 82 48 L151 92 Q161 99 150 106 L81 153 Q73 158 73 148 Q75 89 72 48 Z")
      line(dark, 2.2f, "M69 51 L71 144 M93 145 L151 103", 0.59f)
    }
    GameIcon.Pause -> {
      cutout("M65 61 Q75 55 86 59 L87 140 Q79 145 65 141 Z")
      cutout("M113 56 L136 56 L134 139 Q123 145 112 139 Z")
    }
    GameIcon.Home -> {
      cutout("M37 94 L98 39 L163 94 L146 95 L145 148 L112 151 L111 115 L88 116 L89 151 L54 150 L55 94 Z")
      line(dark, 3f, "M56 93 L98 55 L145 95", 0.86f)
    }
    GameIcon.Back -> stroke("M97 51 L44 103 L100 151 M49 103 Q94 100 156 102", 18f)
    GameIcon.Gallery -> {
      stroke("M53 51 Q93 47 149 50 L151 151 L51 153 L50 50", 10f)
      cutout("M68 113 L67 73 L86 86 Q99 81 110 86 L132 69 L133 110 Q133 136 101 136 Q73 135 68 113 Z")
      line(dark, 7f, "M88 107 L89 111 M114 106 L113 110")
      line(dark, 3f, "M93 120 Q99 126 102 119 Q105 126 110 119")
    }
    GameIcon.Restart, GameIcon.PlayAgain -> {
      stroke("M149 99 Q150 144 107 151 C41 154 34 71 81 53 Q109 41 140 68", 17f)
      cutout("M144 32 L152 90 L98 82 Z")
    }
    GameIcon.Check -> stroke("M44 102 Q58 113 85 143 L155 55", 21f)
    GameIcon.SoundOn, GameIcon.SoundOff -> {
      cutout("M43 83 L67 82 L103 52 L104 151 L68 121 L42 120 Z")
      if (icon == GameIcon.SoundOn) {
        stroke("M123 79 Q141 101 123 122 M142 61 Q176 99 143 139", 11f)
      }
    }
    GameIcon.MusicOn, GameIcon.MusicOff -> {
      stroke("M83 125 L81 68 L137 53 L139 117", 13f)
      cutout("M89 127 Q92 148 65 151 Q42 152 46 132 Q51 113 83 117 Z")
      cutout("M146 113 Q148 133 124 136 Q98 140 102 119 Q106 102 142 102 Z")
    }
  }
  if (icon == GameIcon.SoundOff || icon == GameIcon.MusicOff) {
    stroke("M53 48 L151 151", 14f)
  }
}

internal fun Modifier.crown() = sketch(120f, grain = 0.64f) {
  val band = "M11 36 L39 61 L60 22 L78 60 L109 35 L98 94 L24 97 Z"
  fill(0xFFEC94, band)
  shade(SUN, band, 69, 6f)
  line(OCHRE, 6f, "M23 87 L97 85 M22 93 L94 91", 0.83f)
  line(UMBER, 4.2f, "$band M20 81 L100 78", 0.9f)
  val tips = "M4 35 Q2 24 11 25 Q21 25 18 35 Q13 44 4 35 Z M52 19 Q52 8 61 10 Q74 12 66 23 Q56 29 52 19 Z " +
    "M102 32 Q101 21 112 25 Q120 33 111 39 Q101 40 102 32 Z"
  fill(SUN, tips)
  line(UMBER, 3f, tips)
  line(RASPBERRY, 6f, "M59 55 L54 65 L61 71 L65 64 Z")
}

internal fun Modifier.discoveryDot() = sketch(50f) {
  val dot = "M24 7 Q42 6 43 23 Q45 43 26 44 Q7 45 7 28 Q6 10 24 7 Z"
  line(PAPER, 11f, dot)
  fill(ROSE, dot)
  shade(BRICK, dot, -36, 5f)
  line(RASPBERRY, 3f, dot)
}
