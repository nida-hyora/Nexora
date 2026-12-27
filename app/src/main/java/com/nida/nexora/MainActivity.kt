package com.nida.nexora

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nida.nexora.ui.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val auth = Auth(this)
        setContent {
            var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
            var splash by remember { mutableStateOf(savedInstanceState == null) }
            var intro by remember { mutableStateOf(!prefs.getBoolean("seen", false)) }
            var user by remember { mutableStateOf(auth.email) }
            LaunchedEffect(Unit) { delay(1200); splash = false }
            LaunchedEffect(dark) {
                val clear = android.graphics.Color.TRANSPARENT
                val bars = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
                enableEdgeToEdge(bars, bars)
            }
            NexoraTheme(dark) {
                Surface(Modifier.fillMaxSize()) {
                    if (dark) NightSky() else Image(painterResource(R.drawable.bg), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                    val email = user
                    when {
                        splash -> Splash()
                        intro -> Onboarding { prefs.edit().putBoolean("seen", true).apply(); intro = false }
                        email == null -> AuthScreen(auth) { user = auth.email }
                        else -> NexoraApp(viewModel(key = email), dark, {
                            dark = it; prefs.edit().putBoolean("dark", it).apply()
                        }, auth.name, email) { auth.logout(); user = null }
                    }
                }
            }
        }
    }
}
