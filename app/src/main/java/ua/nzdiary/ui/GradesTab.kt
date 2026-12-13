package ua.nzdiary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ua.nzdiary.api.NzApi
import ua.nzdiary.model.Performance
import ua.nzdiary.model.SubjectGrades
import java.time.LocalDate

@Composable
fun GradesTab() {
    var data by remember { mutableStateOf<Performance?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val end = LocalDate.now()
            val start = end.minusMonths(6).withDayOfMonth(1)
            data = withContext(Dispatchers.IO) { NzApi.grades(start.toString(), end.toString()) }
        } catch (e: Exception) {
            error = e.message ?: "невідома помилка"
        }
    }

    val d = data
    val err = error
    when {
        err != null -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text("Помилка: $err")
        }
        d == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> {
            val subjects = d.subjects.filter { it.marks.isNotEmpty() }
            val nums = subjects.flatMap { s -> s.marks.mapNotNull { it.first.toDoubleOrNull() } }
            val avg: Double? = if (nums.isEmpty()) null else nums.average()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBox("Середній", avg?.let { "%.1f".format(it) } ?: "—", Modifier.weight(1f))
                        StatBox("Предметів", subjects.size.toString(), Modifier.weight(1f))
                        StatBox("Пропусків", d.missedLessons.toString(), Modifier.weight(1f))
                    }
                }
                if (subjects.isEmpty()) {
                    item { Text("Оцінок поки немає") }
                } else {
                    items(subjects) { GradeCard(it) }
                }
            }
        }
    }
}

@Composable
fun GradeCard(s: SubjectGrades) {
    val nums = s.marks.mapNotNull { it.first.toDoubleOrNull() }
    val avg: Double? = if (nums.isEmpty()) null else nums.average()

    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    s.name,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    s.marks.forEach { MarkChip(it.first) }
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(markColor(avg?.toString() ?: "")),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    avg?.let { "%.1f".format(it) } ?: "—",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            }
        }
    }
}
