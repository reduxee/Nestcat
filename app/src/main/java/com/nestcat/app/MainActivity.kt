package com.nestcat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nestcat.app.ui.NestcatRoot
import com.nestcat.app.ui.theme.NestcatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NestcatTheme {
                NestcatRoot()
            }
        }
    }
}
