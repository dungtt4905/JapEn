package com.funnylanguage.app.data.study

import com.funnylanguage.app.data.db.ItemMarkEntity
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.data.db.ProgressDao
import com.funnylanguage.app.domain.ContentType
import java.time.LocalDate

/**
 * Một mục đánh dấu sao để hiện trong danh sách. [dueDate] là ngày ôn tiếp theo, null khi mục chưa học
 * hoặc đã bấm "Biết rồi" ([known]).
 */
data class StarredItem(
    val itemId: String,
    val type: ContentType,
    val title: String,
    val dueDate: LocalDate?,
    val known: Boolean,
    val askUnstar: Boolean,
)

/** Ghép [marks] với tên mục và lịch ôn; mục không có trong [titles] (đã bỏ khỏi nội dung) thì ẩn. */
internal suspend fun starredItems(
    marks: List<ItemMarkEntity>,
    titles: Map<String, String>,
    dao: ProgressDao,
): List<StarredItem> = marks.mapNotNull { mark ->
    val title = titles[mark.itemId] ?: return@mapNotNull null
    val progress = dao.progress(mark.itemId)
    StarredItem(
        itemId = mark.itemId,
        type = mark.type,
        title = title,
        dueDate = progress?.takeIf { it.status == ItemStatus.LEARNING }?.let { LocalDate.ofEpochDay(it.dueDay) },
        known = progress?.status == ItemStatus.KNOWN,
        askUnstar = mark.askUnstar,
    )
}
