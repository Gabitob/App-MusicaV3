package com.example.appmusicav3.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object MottaShapes {
    val card = RoundedCornerShape(20.dp)
    val dialog = RoundedCornerShape(24.dp)
    val thumbnail = RoundedCornerShape(12.dp)
    val searchCapsule = RoundedCornerShape(24.dp)
    val miniPlayer = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val indexLetter = RoundedCornerShape(8.dp)
}

@Composable
fun MottaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFBB86FC),
            secondary = Color(0xFF03DAC6),
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            onPrimary = Color.Black,
            onSecondary = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White
        ),
        content = content
    )
}