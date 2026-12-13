package ua.nzdiary.ui

import android.webkit.WebView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ua.nzdiary.web.SiteLogin

@Composable
fun LoginScreen(onSuccess: () -> Unit) {
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val engineRef = remember { arrayOfNulls<SiteLogin>(1) }

    if (!running) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Щоденник NZ.UA", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = login,
                onValueChange = { login = it },
                label = { Text("Логін") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    running = true
                    failed = false
                    status = ""
                },
                enabled = login.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Увійти")
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(status, modifier = Modifier.weight(1f), fontSize = 13.sp)
                TextButton(onClick = {
                    engineRef[0]?.cancel()
                    running = false
                }) { Text("Скасувати") }
            }
            if (failed) {
                Button(
                    onClick = {
                        engineRef[0]?.cancel()
                        onSuccess()
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) { Text("Я увійшов вручну") }
                Spacer(Modifier.height(8.dp))
            }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        val engine = SiteLogin(
                            login = login.trim(),
                            password = password,
                            onStatus = { status = it },
                            onDone = { ok, message ->
                                if (ok) {
                                    onSuccess()
                                } else {
                                    failed = true
                                    status = message
                                }
                            }
                        )
                        engineRef[0] = engine
                        webViewClient = engine
                        engine.start(this)
                    }
                }
            )
        }
    }
}
