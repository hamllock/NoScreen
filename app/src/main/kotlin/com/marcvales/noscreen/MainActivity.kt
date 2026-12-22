package com.marcvales.noscreen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.marcvales.noscreen.ui.HomeScreen
import com.marcvales.noscreen.ui.NoscreenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoscreenTheme {
                HomeScreen()
            }
        }
    }
}
