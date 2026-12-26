package com.zaknis.courthub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.zaknis.courthub.navigation.AppNavHost
import com.zaknis.courthub.ui.theme.CourtHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CourtHubTheme {
                AppNavHost((application as CourtHubApp).container)
            }
        }
    }
}
