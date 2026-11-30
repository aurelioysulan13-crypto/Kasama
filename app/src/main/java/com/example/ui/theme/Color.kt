package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class KasamaAccent(val label: String, val color: Color) {
    Blue("Blue", Color(0xFF3478F7)),
    Green("Green", Color(0xFF2FB36D)),
    Purple("Purple", Color(0xFF9B6BFF)),
    Orange("Orange", Color(0xFFFF8A3D)),
    Pink("Pink", Color(0xFFE9507A)),
}

object KasamaColors {
    val BackdropLight = Color(0xFFE3E4E6)
    val BackdropDark = Color(0xFF1F1F1F)

    val PanelTintLight = Color(0xD9E8E9EB)
    val PanelTintDark = Color(0xD91F1F1F)

    val TextPrimaryLight = Color(0xE6000000)
    val TextSecondaryLight = Color(0x99000000)

    val TextPrimaryDark = Color(0xFFFFFFFF)
    val TextSecondaryDark = Color(0xA6FFFFFF)

    val ScrimLight = Color(0x38000000)
    val ScrimDark = Color(0x66000000)

    val OrbBlurRadius = 60.dp
    val BarBackdropBlurRadius = 20.dp
    val SheetUnderlyingBlurRadius = 12.dp
}

data class SubjectColorOption(
    val name: String,
    val color: Color
)

val SubjectTintPalette: List<SubjectColorOption> = listOf(
    SubjectColorOption("Blue", Color(0xFF3478F7)),
    SubjectColorOption("Green", Color(0xFF2FB36D)),
    SubjectColorOption("Purple", Color(0xFF9B6BFF)),
    SubjectColorOption("Orange", Color(0xFFFF8A3D)),
    SubjectColorOption("Pink", Color(0xFFE9507A)),
    SubjectColorOption("Teal", Color(0xFF1CB5B2)),
    SubjectColorOption("Amber", Color(0xFFF4B400)),
    SubjectColorOption("Coral", Color(0xFFE5484D))
)

fun subjectColorAt(index: Int): Color {
    return SubjectTintPalette[index.coerceIn(0, SubjectTintPalette.lastIndex)].color
}
