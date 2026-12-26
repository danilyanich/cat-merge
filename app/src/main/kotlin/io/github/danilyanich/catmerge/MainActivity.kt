package io.github.danilyanich.catmerge

import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.danilyanich.catmerge.audio.SoundDirector
import io.github.danilyanich.catmerge.audio.SoundPlayer
import io.github.danilyanich.catmerge.data.PreferencesGameStore
import io.github.danilyanich.catmerge.ui.game.GameViewModel
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.danilyanich.catmerge.ui.game.GameScreen
import io.github.danilyanich.catmerge.ui.theme.CatMergeTheme

class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // The volume buttons change the media volume, which the game sounds use.
    volumeControlStream = AudioManager.STREAM_MUSIC
    enableEdgeToEdge()
    hideSystemBars()
    setContent {
      val game = viewModel {
        GameViewModel(
          sounds = SoundDirector(SoundPlayer(applicationContext), SystemClock::uptimeMillis),
          store = PreferencesGameStore(applicationContext),
        )
      }
      CatMergeTheme { GameScreen(game) }
    }
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    // Dialogs, the notification shade, and app switches can bring the bars back.
    if (hasFocus) hideSystemBars()
  }

  /** Immersive mode: a swipe from the edge shows the system bars for a moment. */
  private fun hideSystemBars() {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }
}
