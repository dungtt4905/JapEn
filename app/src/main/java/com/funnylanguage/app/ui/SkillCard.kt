package com.funnylanguage.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.data.study.RunningTimer
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.N2Skill
import com.funnylanguage.app.domain.SkillDay
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.domain.TimerMinutes

val N2Skill.label: String
    get() = when (this) {
        N2Skill.GRAMMAR -> "Ngữ pháp"
        N2Skill.READING -> "Đọc hiểu"
        N2Skill.LISTENING -> "Nghe hiểu"
    }

/** Thẻ kỹ năng N2 của hôm nay và 3 lượt tiếp theo. */
@Composable
fun SkillCard(
    /** Kỹ năng đang bật. */
    enabled: Set<N2Skill>,
    day: SkillDay,
    running: RunningTimer?,
    minutes: TimerMinutes,
    level: StudyLevel,
    onGrammar: () -> Unit,
    onStartTimer: (N2Skill, Int) -> Unit,
    onOpenTimer: () -> Unit,
    onChange: (N2Skill) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    // Chọn sẵn theo mức học; đổi cho hôm nay không đổi lượng từ vựng.
    var chosen by rememberSaveable(level, minutes.toString()) { mutableStateOf(minutes.preselected(level)) }
    var pending by remember { mutableStateOf<Pair<N2Skill, Int>?>(null) }
    // Hết giờ cần thông báo; từ chối thì đồng hồ vẫn chạy và máy vẫn rung.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.let { (skill, time) -> onStartTimer(skill, time) }
        pending = null
    }
    val accent = Area.JA.accent

    SectionCard(
        "Kỹ năng hôm nay",
        art = { Bird(BirdKind.MEJIRO, Modifier.size(44.dp), if (day.done) Pose.HAPPY else Pose.PERCH, phase = 2) },
        tree = 1,
    ) {
        val skill = running?.skill ?: day.skill
        Text(skill.label, style = MaterialTheme.typography.headlineSmall, color = accent.strong)
        when {
            running != null -> BigButton("Đang đếm giờ — mở đồng hồ", onOpenTimer, accent = accent)

            day.done -> DoneBanner("Đã học xong hôm nay")

            skill == N2Skill.GRAMMAR ->
                BigButton("Bắt đầu buổi ngữ pháp", onGrammar, icon = AppIcons.Play, accent = accent)

            else -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Bận" to minutes.busy, "Thường" to minutes.normal, "Rảnh" to minutes.free)
                        .forEach { (name, time) ->
                            FilterChip(chosen == time, { chosen = time }, { Text("$name · $time phút") })
                        }
                }
                Text(
                    "Học bằng giáo trình hoặc app nghe của bạn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BigButton(
                    "Bắt đầu học",
                    {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pending = skill to chosen
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onStartTimer(skill, chosen)
                        }
                    },
                    icon = AppIcons.Play,
                    accent = accent,
                )
            }
        }
        // Chỉ học một kỹ năng thì không có lượt để xem hay đổi.
        if (enabled.size > 1) {
            Text(
                "Tiếp theo: " + day.upcoming.joinToString(" → ") { it.label },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!day.done && running == null && enabled.any { it != day.skill }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    // Nút phụ có viền, thẳng hàng với nút chính phía trên.
                    OutlinedButton(
                        { menu = true },
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) { Text("Đổi kỹ năng hôm nay") }
                    DropdownMenu(menu, { menu = false }) {
                        N2Skill.entries.filter { it in enabled && it != day.skill }.forEach { other ->
                            DropdownMenuItem(
                                text = { Text(other.label) },
                                onClick = {
                                    menu = false
                                    onChange(other)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
