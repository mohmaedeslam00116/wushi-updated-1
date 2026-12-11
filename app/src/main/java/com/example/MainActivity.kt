package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.GameViewModel
import com.example.ui.navigation.WuxiaApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D0D0D")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#1A1A1A"))
        )
        setContent {
            val gameViewModel: GameViewModel = viewModel()
            WuxiaApp(viewModel = gameViewModel)
        }
    }
}
