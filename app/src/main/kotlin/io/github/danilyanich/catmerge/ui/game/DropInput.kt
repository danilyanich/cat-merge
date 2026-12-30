package io.github.danilyanich.catmerge.ui.game

/**
 * A new touch in [area] takes ownership. Older fingers never regain it on release. The game screen
 * passes [StageLayout.dropArea]. The owning finger can move above its top edge to cancel.
 */
internal class DropInput(private val area: PixelRect) {
  private var owner: Long? = null
  var cancelling = false
    private set

  fun down(id: Long, x: Float, y: Float) {
    if (x in area.left..area.right && y in area.top..area.bottom) {
      owner = id
      cancelling = false
    }
  }

  fun owns(id: Long) = owner == id

  /** Also check the last position on the up event. */
  fun move(id: Long, y: Float) {
    if (owns(id)) cancelling = y < area.top
  }

  fun release(id: Long, cancelled: Boolean): Boolean {
    if (!owns(id)) return false
    val drop = !cancelled && !cancelling
    owner = null
    cancelling = false
    return drop
  }
}
