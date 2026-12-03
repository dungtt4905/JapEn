package com.funnylanguage.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.ui.App
import com.funnylanguage.app.ui.AppTheme
import com.funnylanguage.app.ui.LocalChirp
import com.funnylanguage.app.ui.QuickButton
import com.funnylanguage.app.ui.onAnyTap
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FunnyLanguageApp).container
        setContent {
            // Chờ đọc xong cài đặt để không chớp từ chế độ sáng sang tối.
            val loaded by container.settings.settings.collectAsState(null)
            val settings: Settings = loaded ?: return@setContent
            // Giáng sinh là cảnh tuyết ban ngày nên dùng chữ tối như chế độ sáng.
            val dark = !settings.christmas && (settings.darkMode ?: isSystemInDarkTheme())
            // Màu chữ trên thanh trạng thái theo chế độ đang dùng trong app, không theo máy.
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            CompositionLocalProvider(
                LocalChirp provides { cue, voice -> if (settings.birdSounds) container.sounds.play(cue, voice) },
            ) {
                AppTheme(dark, settings.christmas) {
                    Box(Modifier.onAnyTap { if (settings.touchSounds) container.sounds.rustle() }) {
                        App(container)
                        // Đặt sau để nổi trên mọi màn hình.
                        QuickButton(container)
                    }
                }
            }
        }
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

    override fun onStart() {
        super.onStart()
        (application as FunnyLanguageApp).musicPlayback.setVisible(true)
    }

    override fun onStop() {
        super.onStop()
        // Xoay màn hình hay đổi chế độ sáng tối chỉ dựng lại màn hình, nhạc không cần dừng.
        if (!isChangingConfigurations) (application as FunnyLanguageApp).musicPlayback.setVisible(false)
    }

    override fun onResume() {
        super.onResume()
        // Đồng hồ có thể đã hết giờ khi app đóng mà báo thức bị hệ thống chặn.
        val app = application as FunnyLanguageApp
        app.scope.launch { app.container.skills.finishIfDue() }
    }
}
