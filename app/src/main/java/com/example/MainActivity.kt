package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.SnapComelApp
import com.example.ui.theme.SnapComelTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // WAJIB: Konfigurasi Firebase App Check dengan Intent sebelum UI, ViewModel, atau operasi Firebase
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        val appContainer = AppContainer(applicationContext)

        setContent {
            SnapComelTheme {
                SnapComelApp(appContainer = appContainer)
            }
        }
    }
}
