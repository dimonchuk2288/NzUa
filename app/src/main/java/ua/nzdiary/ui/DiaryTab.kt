package ua.nzdiary.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ua.nzdiary.api.NzApi
import ua.nzdiary.model.DayCall
import ua.nzdiary.model.Subject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DiaryTab() {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var lessons by remember { mutableStateOf<List<Pair<DayCall, Subject>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(date) {
        lessons = null
        error = null
        try {
            val calls = withContext(Dispatchers.IO) { NzApi.diary(date.toString()) }
            lessons = calls.flatMap { call -> call.subjects.map { call to it } }
        } catch (e: Exception) {
            error = e.message ?: "невідома помилка"
        }
    }

    val label = date
        .format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("uk")))
        .replaceFirstChar { it.uppercase() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = { date = date.minusDays(1) }) { Text("‹") }
            Text(label, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { date = date.plusDays(1) }) { Text("›") }
        }
        Spacer(Modifier.height(12.dp))

        val err = error
        val list = lessons
        when {
            err != null -> Text("Помилка: $err")
            list == null -> Box(
                Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            list.isEmpty() -> Text(
                "На цей день уроків немає 🎉",
                modifier = Modifier.padding(24.dp)
            )
            else -> LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(list) { (call, sub) -> LessonCard(call, sub) }
            }
        }
    }
}

@Composable
fun LessonCard(call: DayCall, sub: Subject) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp)) {
            Column(Modifier.width(56.dp)) {
                Text(call.start, fontSize = 13.sp)
                Text(
                    call.end,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(sub.name, fontWeight = FontWeight.SemiBold)
                val meta = listOf(sub.teacher, sub.room).filter { it.isNotBlank() }.joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (sub.marks.isNotEmpty()) {
                    Row(Modifier.padding(top = 6.dp)) {
                        sub.marks.forEach { MarkChip(it) }
                    }
                }
                if (sub.homework.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                "Домашнє завдання",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(sub.homework.joinToString("\n"), fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
