package ua.nzdiary.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.CookieManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ua.nzdiary.data.SchoolRepository
import ua.nzdiary.data.Snapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(onLogout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<Snapshot?>(null) }
    var loading by remember { mutableStateOf(false) }
    var showBell by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    fun reload() {
        if (loading) return
        loading = true
        scope.launch {
            snapshot = SchoolRepository.load()
            loading = false
        }
    }

    fun pickGrades(url: String) {
        if (loading) return
        loading = true
        scope.launch {
            try {
                val rows = SchoolRepository.loadTable(url)
                snapshot = snapshot?.copy(grades = rows, gradesUrl = url, error = null)
            } catch (e: Exception) {
                snapshot = snapshot?.copy(error = e.message ?: "помилка")
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { reload() }

    val news = snapshot?.newItems.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Щоденник") },
                actions = {
                    IconButton(onClick = { reload() }) {
                        Text("↻", fontSize = 22.sp)
                    }
                    Box {
                        IconButton(onClick = { showBell = true }) {
                            Text("🔔", fontSize = 20.sp)
                        }
                        if (news.isNotEmpty()) {
                            Text(
                                text = news.size.toString(),
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp)
                            )
                        }
                        DropdownMenu(expanded = showBell, onDismissRequest = { showBell = false }) {
                            if (news.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Нових подій немає") },
                                    onClick = { showBell = false }
                                )
                            } else {
                                news.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text("Нове: $item", fontSize = 14.sp) },
                                        onClick = { showBell = false }
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = { showMenu = true }) {
                        Text("⋮", fontSize = 22.sp)
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Скопіювати HTML для налагодження") },
                            onClick = {
                                showMenu = false
                                val text = snapshot?.pages
                                    ?.joinToString("\n\n") { "=== ${it.title} ${it.url}\n${it.html}" }
                                    ?: "Даних ще немає"
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("nz-pages", text))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Вийти") },
                            onClick = {
                                showMenu = false
                                CookieManager.getInstance().removeAllCookies(null)
                                SchoolRepository.reset()
                                onLogout()
                            }
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Text("⭐") },
                    label = { Text("Оцінки") }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Text("📖") },
                    label = { Text("Щоденник") }
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Text("📅") },
                    label = { Text("Розклад") }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            val snap = snapshot
            if (snap == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (tab == 0) {
                GradesScreen(snap, onPick = { pickGrades(it) })
            } else if (tab == 1) {
                DiaryScreen(snap)
            } else {
                ScheduleScreen(snap)
            }
            if (loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                )
            }
        }
    }
}
