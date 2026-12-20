package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.DebloatViewModel
import com.example.ui.PurgeOSApp
import com.example.ui.theme.PurgeOSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: DebloatViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            PurgeOSTheme(themeMode = prefs.themeMode) {
                PurgeOSApp(viewModel = viewModel)
            }
        }
    }
}
