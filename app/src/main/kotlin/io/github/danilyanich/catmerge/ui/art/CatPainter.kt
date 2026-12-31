package io.github.danilyanich.catmerge.ui.art

import io.github.danilyanich.catmerge.ui.drawing.PencilSketch

internal enum class CatFace {
  Idle,
  Blink,
  Surprised,
  Happy,
  Worried,
  Sleepy,
  Yawn,
  Expectant,
}

/** Keep the offset, size and lashes of each eye. Open expressions start with the actual drawing. */
internal fun CatDrawing.eyeSketch(eye: Eye, side: Int, face: CatFace) = PencilSketch(grain) {
  with(eye) {
    val span = maxOf(14, w)
    val weight = (w * 0.27f).coerceIn(3.6f, 6f)
    when (face) {
      CatFace.Blink, CatFace.Sleepy, CatFace.Yawn, CatFace.Happy -> {
        val lift = when (face) {
          CatFace.Happy -> -span
          CatFace.Blink -> span / 3
          CatFace.Sleepy -> span
          else -> span * 4 / 3
        }
        val edge = y - lift / 4
        val bend = if (angular) "L$x ${y + lift / 2} L" else "Q${x - 2} ${y + lift} "
        line(ink, weight, "M${x - span} $edge $bend${x + span} ${edge - 1}")
        if (lash) {
          line(ink, 3f, "M${x + side * (span - 4)} $edge l${side * 10} ${if (lift > 0) 4 else -5}")
        }
      }
      else -> {
        open()
        if (face == CatFace.Worried) {
          line(ink, weight, "M${x + side * span} ${y - h - 4} q${-side * span} -2 ${-side * span * 2} -13")
        }
        if (face == CatFace.Expectant) {
          line(PAPER, span * 0.47f, "M${x + w / 4} ${y - h / 3} l2 -2")
        }
      }
    }
  }
}

/** The joint at the end of the nose stays fixed. The size of the original mouth sets the new arcs. */
internal fun CatDrawing.mouthSketch(face: CatFace) = PencilSketch(grain) {
  with(mouth) {
    val w = size
    val lead = (w * 0.16f).coerceIn(3.5f, 6f)
    when (face) {
      CatFace.Idle, CatFace.Blink, CatFace.Sleepy -> resting()
      CatFace.Worried ->
        line(ink, lead, "M${x - w} ${y + w / 3} Q${x - w / 2} ${y - w / 3} $x $y T${x + w} $y")
      CatFace.Expectant ->
        line(ink, lead, "M${x - w} $y Q${x - w / 2} ${y + w} $x $y Q${x + w / 2} ${y + w} ${x + w} ${y - 2}")
      CatFace.Happy -> {
        val opening = "M${x - w} ${y - 3} Q$x ${y + 3} ${x + w} ${y - 4} Q$x ${y + w * 2} ${x - w} ${y - 3}Z"
        fill(0x672D32, opening)
        line(ROSE, w * 0.43f, "M${x - w / 3} ${y + w / 2} q${w / 3} -5 ${2 * w / 3} -1")
        line(ink, lead, opening)
      }
      CatFace.Yawn, CatFace.Surprised -> {
        val yawning = face == CatFace.Yawn
        val r = if (yawning) w * 0.75f else w * 0.44f
        val h = r * 2.45f
        val oval = "M$x $y C${x + r * 1.4f} $y ${x + r * 1.25f} ${y + h} $x ${y + h} " +
          "C${x - r * 1.3f} ${y + h} ${x - r * 1.4f} $y $x $y Z"
        fill(0x613036, oval)
        if (yawning) line(ROSE, r * 0.7f, "M${x - r / 2} ${y + h * 0.72f} q${r / 2} -5 $r 0")
        line(ink, lead, oval)
      }
    }
  }
}
