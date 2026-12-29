package io.github.danilyanich.catmerge.ui.theme

import androidx.compose.ui.graphics.Color

/** Warm wall of the cozy room behind the box. Keep in sync with `room_wall` in colors.xml. */
val RoomWall = Color(0xFFFCEBD5)

/** Cardboard of the box that holds the cats. */
val Cardboard = Color(0xFFD9A066)

/** Darker cardboard for edges. */
val CardboardShadow = Color(0xFFB57F45)

/**
 * Cardboard buttons with a white icon. White on [Cardboard] has a contrast of only 2.3:1; on this
 * color it has 3.45:1, above the 3:1 that icons need.
 */
val ButtonCardboard = CardboardShadow

/** The inside of the box, a little darker than the room. */
val BoxInside = Color(0xFFF3D9B5)

/** Yarn, used for the danger line and for highlights. */
val Yarn = Color(0xFFE5677B)

/** Dark brown for outlines, icons, and numbers. */
val Ink = Color(0xFF4A3A2E)

/** Danger line and restart confirmation. */
val WarningRed = Color(0xFFD7263D)
