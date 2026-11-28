package com.funnylanguage.app.data.backup

import com.funnylanguage.app.data.study.ReportedItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Danh sách mục báo nghi sai dạng CSV, mở được bằng Excel hoặc Google Sheets. */
object ReportExport {
    private val time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun csv(items: List<ReportedItem>, zone: ZoneId): String = buildString {
        // BOM để Excel đọc đúng tiếng Việt và tiếng Nhật.
        append('\uFEFF')
        append("id,muc,ghi_chu,ngay_bao\r\n")
        items.sortedBy { it.itemId }.forEach {
            val date = Instant.ofEpochMilli(it.reportedAt).atZone(zone).format(time)
            append(listOf(it.itemId, it.title, it.note, date).joinToString(",", transform = ::cell)).append("\r\n")
        }
    }

    private fun cell(value: String) = "\"" + value.replace("\"", "\"\"") + "\""
}
