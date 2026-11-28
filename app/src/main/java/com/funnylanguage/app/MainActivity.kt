package com.funnylanguage.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.funnylanguage.app.ui.AppTheme
import com.funnylanguage.app.ui.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FunnyLanguageApp).container
        setContent { AppTheme { App(container) } }
    }
}
