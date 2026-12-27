package io.github.danilyanich.catmerge.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

/** The icons of the game. The screens use no text, so every button needs a clear picture. */
internal enum class GameIcon {
  Home,
  Back,
  Gallery,
  Play,
  Pause,
  Restart,
  Check,
  SoundOn,
  SoundOff,
  MusicOn,
  MusicOff,
  Crown,
}

/** Draws [icon] in [tint], scaled to fill the square of [modifier]. */
@Composable
internal fun GameIconView(icon: GameIcon, tint: Color, modifier: Modifier = Modifier) {
  Canvas(modifier) {
    val side = size.minDimension
    withTransform({
      translate((size.width - side) / 2, (size.height - side) / 2)
      scale(side, side, pivot = Offset.Zero)
    }) {
      drawIcon(icon, tint)
    }
  }
}

/** Draws in a unit square from (0, 0) to (1, 1). */
private fun DrawScope.drawIcon(icon: GameIcon, tint: Color) {
  val line = Stroke(width = 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
  when (icon) {
    GameIcon.MusicOn, GameIcon.MusicOff -> {
      drawCircle(tint, 0.145f, Offset(0.25f, 0.76f))
      drawCircle(tint, 0.145f, Offset(0.72f, 0.65f))
      drawPath(Path().apply {
        moveTo(0.34f, 0.76f)
        lineTo(0.34f, 0.23f)
        lineTo(0.81f, 0.12f)
        lineTo(0.81f, 0.65f)
      }, tint, style = line)
      if (icon == GameIcon.MusicOff) {
        drawLine(tint, Offset(0.1f, 0.12f), Offset(0.9f, 0.9f), line.width, StrokeCap.Round)
      }
    }
    GameIcon.Back -> {
      drawLine(tint, Offset(0.14f, 0.5f), Offset(0.9f, 0.5f), line.width, StrokeCap.Round)
      for (y in listOf(0.16f, 0.84f)) {
        drawLine(tint, Offset(0.14f, 0.5f), Offset(0.48f, y), line.width, StrokeCap.Round)
      }
    }
    GameIcon.Gallery -> {
      drawRoundRect(tint, Offset(0.06f, 0.06f), Size(0.88f, 0.88f), corner(0.14f), style = line)
      drawOval(tint, Offset(0.2f, 0.35f), Size(0.6f, 0.46f))
      drawPath(
        Path().apply {
          moveTo(0.2f, 0.57f)
          lineTo(0.22f, 0.21f)
          lineTo(0.5f, 0.42f)
          lineTo(0.78f, 0.21f)
          lineTo(0.8f, 0.57f)
          close()
        },
        tint,
      )
    }
    GameIcon.Home -> drawPath(
      Path().apply {
        moveTo(0.08f, 0.46f)
        lineTo(0.5f, 0.1f)
        lineTo(0.92f, 0.46f)
        lineTo(0.8f, 0.46f)
        lineTo(0.8f, 0.88f)
        lineTo(0.6f, 0.88f)
        lineTo(0.6f, 0.6f)
        lineTo(0.4f, 0.6f)
        lineTo(0.4f, 0.88f)
        lineTo(0.2f, 0.88f)
        lineTo(0.2f, 0.46f)
        close()
      },
      tint,
    )
    GameIcon.Play -> {
      val triangle = Path().apply {
        moveTo(0.34f, 0.22f)
        lineTo(0.34f, 0.78f)
        lineTo(0.8f, 0.5f)
        close()
      }
      drawPath(triangle, tint)
      drawPath(triangle, tint, style = Stroke(width = 0.08f, join = StrokeJoin.Round))
    }
    GameIcon.Pause -> {
      drawRoundRect(tint, topLeft = Offset(0.28f, 0.24f), size = Size(0.15f, 0.52f), cornerRadius = corner(0.06f))
      drawRoundRect(tint, topLeft = Offset(0.57f, 0.24f), size = Size(0.15f, 0.52f), cornerRadius = corner(0.06f))
    }
    GameIcon.Restart -> {
      drawArc(
        tint,
        startAngle = -60f,
        sweepAngle = 290f,
        useCenter = false,
        topLeft = Offset(0.22f, 0.22f),
        size = Size(0.56f, 0.56f),
        style = line,
      )
      // The arrowhead at the start of the arc points clockwise.
      drawPath(
        Path().apply {
          moveTo(0.56f, 0.1f)
          lineTo(0.78f, 0.27f)
          lineTo(0.53f, 0.36f)
          close()
        },
        tint,
      )
    }
    GameIcon.Check ->
      drawPath(
        Path().apply {
          moveTo(0.26f, 0.52f)
          lineTo(0.43f, 0.69f)
          lineTo(0.76f, 0.34f)
        },
        tint,
        style = line,
      )
    GameIcon.SoundOn -> {
      drawSpeaker(tint)
      drawArc(tint, -45f, 90f, false, Offset(0.42f, 0.33f), Size(0.24f, 0.34f), style = line)
      drawArc(tint, -45f, 90f, false, Offset(0.4f, 0.2f), Size(0.42f, 0.6f), style = line)
    }
    GameIcon.SoundOff -> {
      drawSpeaker(tint)
      drawLine(tint, Offset(0.62f, 0.38f), Offset(0.84f, 0.62f), strokeWidth = 0.1f, cap = StrokeCap.Round)
      drawLine(tint, Offset(0.84f, 0.38f), Offset(0.62f, 0.62f), strokeWidth = 0.1f, cap = StrokeCap.Round)
    }
    GameIcon.Crown -> {
      val crown = Path().apply {
        moveTo(0.16f, 0.72f)
        lineTo(0.12f, 0.32f)
        lineTo(0.34f, 0.5f)
        lineTo(0.5f, 0.24f)
        lineTo(0.66f, 0.5f)
        lineTo(0.88f, 0.32f)
        lineTo(0.84f, 0.72f)
        close()
      }
      drawPath(crown, tint)
      drawPath(crown, CrownOutline, style = Stroke(width = 0.05f, join = StrokeJoin.Round))
      for (tip in listOf(Offset(0.12f, 0.3f), Offset(0.5f, 0.22f), Offset(0.88f, 0.3f))) {
        drawCircle(tint, radius = 0.06f, center = tip)
        drawCircle(CrownOutline, radius = 0.06f, center = tip, style = Stroke(width = 0.04f))
      }
      drawRoundRect(CrownOutline, topLeft = Offset(0.16f, 0.74f), size = Size(0.68f, 0.08f), cornerRadius = corner(0.03f))
    }
  }
}

private fun DrawScope.drawSpeaker(tint: Color) {
  drawPath(
    Path().apply {
      addRect(Rect(0.14f, 0.4f, 0.28f, 0.6f))
      moveTo(0.26f, 0.4f)
      lineTo(0.46f, 0.24f)
      lineTo(0.46f, 0.76f)
      lineTo(0.26f, 0.6f)
      close()
    },
    tint,
  )
}

private fun corner(radius: Float) = CornerRadius(radius)

/** Gold for the best score. */
internal val CrownGold = Color(0xFFF7C548)
private val CrownOutline = Color(0xFFB8862B)
