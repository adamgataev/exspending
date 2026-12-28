package com.example.exspending.ui.theme

import androidx.compose.ui.graphics.Color

/** App background / surface base. */
val AppBackground = Color(0xFF121212)

/** Primary text: headings, body, active labels. */
val TextPrimary = Color(0xFFE6E1E5)

/** Secondary text: subtitles, captions, timestamps. */
val TextSecondary = Color(0xFFCAC4D0)

/** Hint / disabled text and inactive icons. */
val TextHint = Color(0xFF938F99)

/** Buttons and icon highlighting. */
val AccentBlue = Color(0xFF42C3FF)

/** Amount / action colors for contrast on #121212. */
val IncomeGreen = Color(0xFF6DDE8C)
val ExpenseRed = Color(0xFFFF8A80)
val TransferAmber = Color(0xFFFFD54F)

/**
 * Colors a category can have. Chosen by computed color distance (OKLab, also for color-blind
 * vision), and ordered so that neighbors contrast strongly. Each is readable as text on
 * [AppBackground] and behind dark labels.
 * Categories and backups store positions in this list: never reorder or remove entries.
 */
val CategoryPalette = listOf(
    AccentBlue,
    Color(0xFF009900), // green
    Color(0xFFDD99CC), // orchid
    Color(0xFF22FF77), // bright green
    Color(0xFFCCCCFF), // pale lavender
    Color(0xFF558866), // forest
    Color(0xFFFFBBAA), // peach
    Color(0xFFEE2277), // crimson
    Color(0xFFEEEEAA), // cream
    Color(0xFF9999FF), // periwinkle
    Color(0xFFFF4400), // red orange
    Color(0xFF3399CC), // ocean blue
    Color(0xFFFFCC00), // yellow
    Color(0xFFBB6699), // mauve
    Color(0xFF66DDCC), // turquoise
    Color(0xFF5577FF), // royal blue
    Color(0xFF00CC33), // grass green
    Color(0xFFEE55CC), // hot pink
    Color(0xFFBBBB77), // khaki
    Color(0xFFAA55DD), // purple
    Color(0xFF00BB99), // teal
    Color(0xFFCCFF22), // lime
    Color(0xFFCC8866), // clay
    Color(0xFF99FFFF), // pale aqua
    Color(0xFFFF9900), // orange
    Color(0xFF00FFCC), // bright aqua
    Color(0xFFFF7788), // coral pink
    Color(0xFF99DD77), // light green
    Color(0xFFFF99FF), // light magenta
    Color(0xFFBB6655) // brick
)

/** Neutral gray when there is no color, such as for the opening balance. */
fun categoryColor(colorIndex: Int?): Color =
    colorIndex?.let(CategoryPalette::getOrNull) ?: TextHint

val SurfaceElevated = Color(0xFF1E1E1E)
val OutlineMuted = Color(0xFF49454F)
