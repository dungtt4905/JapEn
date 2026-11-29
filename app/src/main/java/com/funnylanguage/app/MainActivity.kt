package com.funnylanguage.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.funnylanguage.app.ui.AppTheme
import com.funnylanguage.app.ui.App
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FunnyLanguageApp).container
        setContent { AppTheme { App(container) } }
        if (savedInstanceState == null) askForNotifications()
    }

    /** Nhắc cuối ngày bật sẵn nên cần xin quyền thông báo ngay; hệ thống tự bỏ qua nếu đã từ chối hẳn. */
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        lifecycleScope.launch {
            if ((application as FunnyLanguageApp).container.settings.settings.first().nightNag) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Đồng hồ có thể đã hết giờ khi app đóng mà báo thức bị hệ thống chặn.
        val app = application as FunnyLanguageApp
        app.scope.launch { app.container.skills.finishIfDue() }
    }
}
