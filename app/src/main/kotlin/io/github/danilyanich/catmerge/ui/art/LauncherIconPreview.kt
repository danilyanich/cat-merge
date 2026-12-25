package io.github.danilyanich.catmerge.ui.art

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.R

/** The adaptive launcher icon under the masks that launchers use, at a big and a small size. */
@Preview(name = "Launcher icon", widthDp = 640, heightDp = 260)
@Composable
internal fun LauncherIconPreview() {
  Row(
    Modifier.fillMaxSize().background(Color(0xFF3A3A44)).padding(24.dp),
    horizontalArrangement = Arrangement.spacedBy(24.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MaskedIcon(CircleShape, 192.dp)
    MaskedIcon(RoundedCornerShape(30), 192.dp)
    MaskedIcon(CircleShape, 48.dp)
    MaskedIcon(RoundedCornerShape(30), 48.dp)
  }
}

@Composable
private fun MaskedIcon(shape: Shape, size: Dp) {
  // The adaptive layers are 108 dp; launchers show the middle 72 dp.
  Box(Modifier.size(size).clip(shape), contentAlignment = Alignment.Center) {
    val layer = Modifier.size(size * 1.5f)
    Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, modifier = layer)
    Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = layer)
  }
}
