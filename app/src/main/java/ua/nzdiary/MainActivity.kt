package ua.nzdiary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ua.nzdiary.ui.AppScreen
import ua.nzdiary.ui.LoginScreen
import ua.nzdiary.web.SiteFetcher

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SiteFetcher.init(applicationContext)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    var loggedIn by remember { mutableStateOf(false) }
                    if (!loggedIn) {
                        LoginScreen(onSuccess = { loggedIn = true })
                    } else {
                        AppScreen(onLogout = { loggedIn = false })
                    }
                }
            }
        }
    }
}
