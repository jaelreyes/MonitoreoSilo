package com.example.monitoreosilo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.monitoreosilo.ui.navigation.AppNavigation
import com.example.monitoreosilo.ui.theme.MonitoreoSiloTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MonitoreoSiloTheme {
                AppNavigation()
            }
        }
    }
}