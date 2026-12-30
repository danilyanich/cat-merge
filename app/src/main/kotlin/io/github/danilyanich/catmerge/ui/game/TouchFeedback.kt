package io.github.danilyanich.catmerge.ui.game

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/** Keep at most one pulse per frame. A discovery takes precedence over a merge. */
internal class TouchFeedback {
  enum class Pulse { Merge, Discovery }

  private var pending: Pulse? = null
  private var last: Long? = null

  fun request(pulse: Pulse) {
    if (pending != Pulse.Discovery) pending = pulse
  }

  fun clear() {
    pending = null
  }

  fun take(frameNanos: Long): Pulse? {
    val pulse = pending ?: return null
    pending = null
    last?.let { if (frameNanos - it < 180_000_000L) return null }
    last = frameNanos
    return pulse
  }
}

/** Use the view's standard touch effects. Android applies its haptic settings. */
internal fun View.playPulse(pulse: TouchFeedback.Pulse) {
  if (!isHapticFeedbackEnabled || !hasWindowFocus()) return
  val effect = when {
    pulse == TouchFeedback.Pulse.Merge -> HapticFeedbackConstants.CLOCK_TICK
    Build.VERSION.SDK_INT >= 30 -> HapticFeedbackConstants.CONFIRM
    else -> HapticFeedbackConstants.CONTEXT_CLICK
  }
  performHapticFeedback(effect)
}
