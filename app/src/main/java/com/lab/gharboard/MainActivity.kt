package com.lab.gharboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lab.gharboard.ui.AppRoot
import com.lab.gharboard.ui.GharTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as GharBoardApp
        setContent {
            GharTheme {
                com.lab.gharboard.ui.InterfaceLanguage { AppRoot(app) }
            }
        }
    }
}
