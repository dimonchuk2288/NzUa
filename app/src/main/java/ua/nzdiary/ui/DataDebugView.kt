package ua.nzdiary.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ua.nzdiary.web.PageDump
import ua.nzdiary.web.SiteFetcher

/** Тимчасовий екран: показує посилання і HTML поточної сторінки, щоб знайти щоденник. */
@Composable
fun DataDebugView(modifier: Modifier, url: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dump by remember { mutableStateOf<PageDump?>(null) }
    var status by remember { mutableStateOf("Натисни «Завантажити», буде прочитано: $url") }
    var loading by remember { mutableStateOf(false) }

    Column(modifier.padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Button(
                enabled = !loading,
                onClick = {
                    loading = true
                    status = "Завантаження..."
                    scope.launch {
                        try {
                            val page = SiteFetcher.fetchPage(url)
                            dump = page
                            status = "Адреса: ${page.href}, HTML ${page.html.length} символів, посилань ${page.links.size}"
                        } catch (e: Exception) {
                            dump = null
                            status = "Помилка: ${e.message}"
                        } finally {
                            loading = false
                        }
                    }
                }
            ) { Text("Завантажити") }
            TextButton(
                enabled = dump != null,
                onClick = {
                    val d = dump
                    val text = if (d == null) "" else
                        "LINKS:\n" + d.links.joinToString("\n") + "\n\nHTML:\n" + d.html
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("nz-page", text))
                    status = "Скопійовано в буфер (посилання + HTML)"
                }
            ) { Text("Копіювати") }
        }

        Spacer(Modifier.height(8.dp))
        Text(status, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))

        val d = dump
        Text(
            if (d == null) "" else "ПОСИЛАННЯ:\n" + d.links.take(200).joinToString("\n"),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}
