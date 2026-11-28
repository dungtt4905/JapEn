package com.funnylanguage.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.funnylanguage.app.ui.AppTheme
import com.funnylanguage.app.ui.App
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FunnyLanguageApp).container
        setContent { AppTheme { App(container) } }
    }

    override fun onResume() {
        super.onResume()
        // Đồng hồ có thể đã hết giờ khi app đóng mà báo thức bị hệ thống chặn.
        val app = application as FunnyLanguageApp
        app.scope.launch { app.container.skills.finishIfDue() }
    }
}
