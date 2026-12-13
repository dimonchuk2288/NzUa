package ua.nzdiary.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.nzdiary.web.SiteFetcher

@Composable
fun MainScreen(onLogout: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf(SiteFetcher.SITE) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row {
                TextButton(onClick = { tab = 0 }) { Text(if (tab == 0) "● Сайт" else "Сайт") }
                TextButton(onClick = { tab = 1 }) { Text(if (tab == 1) "● Дані" else "Дані") }
            }
            TextButton(onClick = onLogout) { Text("Вийти") }
        }
        Text(
            "Адреса: $currentUrl",
            modifier = Modifier.padding(horizontal = 12.dp),
            fontSize = 11.sp
        )

        if (tab == 0) {
            SiteDiaryView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onUrlChanged = { currentUrl = it }
            )
        } else {
            DataDebugView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                url = currentUrl
            )
        }
    }
}
