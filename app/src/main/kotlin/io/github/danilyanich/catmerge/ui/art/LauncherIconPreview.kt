package io.github.danilyanich.catmerge.ui.art

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.R

/** The adaptive launcher icon under the masks that launchers use, at a big and a small size. */
@Preview(name = "Launcher icon", widthDp = 480, heightDp = 640)
@Composable
internal fun LauncherIconPreview() {
  BoxWithConstraints(
    Modifier.fillMaxSize().background(Color(0xFF393439)).padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    val big = minOf((maxWidth - 24.dp) / 2, (maxHeight - 96.dp) / 2, 256.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
      for (themed in listOf(false, true)) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
          MaskedIcon(CircleShape, big, themed)
          MaskedIcon(RoundedCornerShape(30), big, themed)
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        for (themed in listOf(false, true)) {
          MaskedIcon(CircleShape, 48.dp, themed)
          MaskedIcon(RoundedCornerShape(30), 48.dp, themed)
        }
      }
    }
  }
}

@Composable
private fun MaskedIcon(shape: Shape, size: Dp, themed: Boolean) {
  // The adaptive layers are 108 dp; launchers show the middle 72 dp.
  Box(Modifier.size(size).clip(shape).background(Color(0xFFDDD2FA)), contentAlignment = Alignment.Center) {
    val layer = Modifier.requiredSize(size * 1.5f)
    if (themed) {
      Image(painterResource(R.drawable.ic_launcher_monochrome), contentDescription = null, modifier = layer,
        colorFilter = ColorFilter.tint(Color(0xFF432F60)))
    } else {
      Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, modifier = layer)
      Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = layer)
    }
  }
}
