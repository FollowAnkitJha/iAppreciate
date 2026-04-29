package com.iappreciate.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import com.iappreciate.app.ui.IAppreciateApp
import com.iappreciate.app.ui.theme.IAppreciateTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IAppreciateTheme {
                IAppreciateApp(contentResolver = contentResolver)
            }
        }
    }
}
