package ua.nzdiary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Колір оцінки: 10–12 зелений, 7–9 синій, 4–6 жовтий, 1–3 червоний, решта сірий. */
fun markColor(value: String): Color {
    val n = value.toDoubleOrNull() ?: return Color(0xFF9AA3B5)
    return when {
        n >= 10 -> Color(0xFF3FB27F)
        n >= 7 -> Color(0xFF2FA6D9)
        n >= 4 -> Color(0xFFF5A524)
        else -> Color(0xFFE5484D)
    }
}

@Composable
fun MarkChip(value: String) {
    Box(
        Modifier
            .padding(end = 4.dp)
            .defaultMinSize(minWidth = 28.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(markColor(value))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
