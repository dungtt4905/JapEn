package com.funnylanguage.app.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.funnylanguage.app.AppContainer

/** Khi màn hình học đang ở trước mặt ([active]) thì tạm ngưng nhắc cuối ngày. */
@Composable
fun StudyingEffect(container: AppContainer, active: Boolean) {
    LifecycleResumeEffect(active) {
        if (active) {
            container.presence.enter()
            container.nightNag.dismiss()
        }
        onPauseOrDispose { if (active) container.presence.leave() }
    }
}
