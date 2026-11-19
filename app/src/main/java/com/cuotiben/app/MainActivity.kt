package com.cuotiben.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cuotiben.app.ui.CuotiBenApp
import com.cuotiben.app.ui.theme.CuotiBenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CuotiBenTheme {
                CuotiBenApp()
            }
        }
    }
}
