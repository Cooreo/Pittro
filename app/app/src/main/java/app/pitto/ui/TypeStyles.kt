package app.pitto.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.pitto.data.EntryType

fun EntryType.label(): String = when (this) {
    EntryType.ZADANIE -> "Zadanie"
    EntryType.KARTKOWKA -> "Kartkówka"
    EntryType.SPRAWDZIAN -> "Sprawdzian"
    EntryType.POPRAWA -> "Poprawa"
    EntryType.ODPYTYWANIE -> "Odpytywanie"
    EntryType.WYDARZENIE -> "Wydarzenie"
    EntryType.ZMIANA -> "Zmiana"
    EntryType.INNE -> "Wpis"
}

/** Kolor rozpoznawczy typu wpisu (taki sam w jasnym i ciemnym motywie). */
fun EntryType.tint(): Color = when (this) {
    EntryType.ZADANIE -> Color(0xFF4A7BF7)
    EntryType.KARTKOWKA -> Color(0xFFF2A93B)
    EntryType.SPRAWDZIAN -> Color(0xFFE5484D)
    EntryType.POPRAWA -> Color(0xFF9B5DE5)
    EntryType.ODPYTYWANIE -> Color(0xFF1FB5B5)
    EntryType.WYDARZENIE -> Color(0xFF3DBE7A)
    EntryType.ZMIANA -> Color(0xFF7C8798)
    EntryType.INNE -> Color(0xFF8A93A2)
}

@Composable
fun EntryType.containerColor(): Color {
    val dark = MaterialTheme.colorScheme.background.luminanceIsDark()
    val base = tint()
    return if (dark) lerp(base, Color.Black, 0.55f) else lerp(base, Color.White, 0.78f)
}

@Composable
fun EntryType.contentColor(): Color {
    val dark = MaterialTheme.colorScheme.background.luminanceIsDark()
    val base = tint()
    return if (dark) lerp(base, Color.White, 0.35f) else lerp(base, Color.Black, 0.35f)
}

private fun Color.luminanceIsDark(): Boolean =
    (0.2126f * red + 0.7152f * green + 0.0722f * blue) < 0.5f
