package ua.nzdiary.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.nzdiary.data.DataRow
import ua.nzdiary.data.Snapshot

@Composable
fun DataRowCard(row: DataRow) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(row.cells.first(), fontWeight = FontWeight.SemiBold)
            if (row.cells.size > 1) {
                Text(
                    row.cells.drop(1).joinToString(" · "),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ListScreen(
    title: String,
    rows: List<DataRow>,
    emptyText: String,
    error: String?,
    header: @Composable () -> Unit = {}
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        header()
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(12.dp))
        if (rows.isEmpty()) {
            Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows) { DataRowCard(it) }
            }
        }
    }
}

@Composable
fun GradesScreen(snapshot: Snapshot, onPick: (String) -> Unit) {
    ListScreen(
        title = "Оцінки",
        rows = snapshot.grades,
        emptyText = "Оцінок поки не знайдено. Вибери семестр або відкрий ⋮ → «Скопіювати HTML» і скинь мені.",
        error = snapshot.error,
        header = {
            if (snapshot.gradesUrl != null || snapshot.semesters.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.gradesUrl?.let { url ->
                        AssistChip(onClick = { onPick(url) }, label = { Text("Поточний") })
                    }
                    snapshot.semesters.forEach { (name, url) ->
                        AssistChip(onClick = { onPick(url) }, label = { Text(name) })
                    }
                }
            }
        }
    )
}

@Composable
fun DiaryScreen(snapshot: Snapshot) {
    ListScreen(
        title = "Щоденник",
        rows = snapshot.diary,
        emptyText = "Записів щоденника поки не знайдено. Відкрий ⋮ → «Скопіювати HTML» і скинь мені.",
        error = snapshot.error
    )
}

@Composable
fun ScheduleScreen(snapshot: Snapshot) {
    ListScreen(
        title = "Розклад",
        rows = snapshot.schedule,
        emptyText = "Розклад поки не знайдено. Відкрий ⋮ → «Скопіювати HTML» і скинь мені.",
        error = snapshot.error
    )
}
