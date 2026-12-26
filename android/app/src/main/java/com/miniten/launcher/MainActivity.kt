package com.miniten.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.miniten.launcher.theme.MinitenTheme
import com.miniten.launcher.ui.MinitenRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MinitenTheme {
                MinitenRoot()
            }
        }
    }
}
