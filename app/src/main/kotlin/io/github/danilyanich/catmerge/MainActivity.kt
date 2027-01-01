package io.github.danilyanich.catmerge

import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.danilyanich.catmerge.audio.SoundDirector
import io.github.danilyanich.catmerge.audio.SoundPlayer
import io.github.danilyanich.catmerge.data.PreferencesGameStore
import io.github.danilyanich.catmerge.ui.art.FirstCats
import io.github.danilyanich.catmerge.ui.art.LocalFirstCats
import io.github.danilyanich.catmerge.ui.drawing.preparePaper
import io.github.danilyanich.catmerge.ui.game.GameScreen
import io.github.danilyanich.catmerge.ui.game.GameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Decode once, in parallel with window setup, Compose and saved-round restoration.
    var firstCats by mutableStateOf<FirstCats?>(null)
    lifecycleScope.launch {
      firstCats = withContext(Dispatchers.Default) {
        preparePaper()
        assets.open("cats.bin").use { FirstCats.read(it) }
      }
    }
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
      val cats = firstCats
      if (cats == null) {
        // Keep the system launch screen until the menu can draw. Do not present an empty frame.
        DisposableEffect(Unit) {
          val root = window.decorView
          val waitForArt = ViewTreeObserver.OnPreDrawListener { false }
          root.viewTreeObserver.addOnPreDrawListener(waitForArt)
          onDispose { root.viewTreeObserver.removeOnPreDrawListener(waitForArt) }
        }
      } else {
        CompositionLocalProvider(LocalFirstCats provides cats) { GameScreen(game) }
      }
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
