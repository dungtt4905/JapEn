package com.funnylanguage.app.domain

import kotlinx.serialization.Serializable

/**
 * Trò "Phố của chim": mỗi nơi trên phố là một tình huống giao tiếp. Khách nói một câu (app đọc to), người chơi làm
 * theo: điền phiếu, đếm tiền hoặc chạm đúng điểm trên bản đồ. Mỗi ca 5 khách; đúng được xu, dùng xu mở nơi mới.
 */
enum class TownPlace(private val ja: Pair<String, String>, private val en: Pair<String, String>, private val bjt: Pair<String, String>, val cost: Int) {
    FOOD("☕" to "Quán ăn", "☕" to "Quán cà phê", "🛎️" to "Quầy lễ tân", 0),
    SHOP("🏪" to "Cửa hàng tiện lợi", "🏪" to "Cửa hàng", "☎️" to "Ghi lời nhắn", 0),
    WAY("🗺️" to "Hỏi đường", "🗺️" to "Hỏi đường", "🗺️" to "Chỉ đường", 0),
    TRAVEL("🚉" to "Nhà ga", "✈️" to "Sân bay", "🚄" to "Vé công tác", 80),
    STYLE("👕" to "Tiệm quần áo", "📎" to "Văn phòng phẩm", "📎" to "Đặt văn phòng phẩm", 120),
    CARE("💊" to "Hiệu thuốc", "📅" to "Lịch họp", "📅" to "Đặt phòng họp", 160),
    HOTEL("🏨" to "Khách sạn", "🏨" to "Khách sạn", "🏨" to "Khách sạn công tác", 220);

    private fun of(area: Area) = when (area) {
        Area.JA -> ja
        Area.EN, Area.CUSTOM, Area.LOGI, Area.ZH -> en
        Area.BJT -> bjt
    }

    fun icon(area: Area) = of(area).first
    fun title(area: Area) = of(area).second
}

/** Một món có thể đặt (cú pháp furigana cho tên tiếng Nhật). */
data class TownItem(val icon: String, val name: String)

/**
 * Một ô trên phiếu. Giá trị người chơi nhập là List<Int>: CHOICE là [ô đã chọn hoặc -1], COUNT là [số],
 * ITEMS là số lượng của từng món.
 */
sealed interface TownField {
    val label: String
    fun blank(): List<Int>
    fun isCorrect(value: List<Int>): Boolean
    /** Đáp án dạng chữ (không furigana) để hiện khi sai. */
    fun answerText(): String
}

data class ChoiceField(override val label: String, val options: List<String>, val answer: Int) : TownField {
    override fun blank() = listOf(-1)
    override fun isCorrect(value: List<Int>) = value.firstOrNull() == answer
    override fun answerText() = Furigana.plain(options[answer])
}

data class CountField(override val label: String, val answer: Int, val max: Int) : TownField {
    override fun blank() = listOf(0)
    override fun isCorrect(value: List<Int>) = value.firstOrNull() == answer
    override fun answerText() = "$answer"
}

data class ItemsField(override val label: String, val items: List<TownItem>, val answer: List<Int>, val max: Int) : TownField {
    override fun blank() = List(items.size) { 0 }
    override fun isCorrect(value: List<Int>) = value == answer
    override fun answerText() = items.indices.filter { answer[it] > 0 }
        .joinToString(", ") { "${Furigana.plain(items[it].name)} ×${answer[it]}" }
}

/** Tiền mệnh giá [value] (đơn vị nhỏ nhất: yên hoặc xu Mỹ). */
data class TownMoney(val value: Int, val label: String, val bill: Boolean)

/** Một ngã tư trên bản đồ hỏi đường (x sang phải, y lên trên). */
data class GridPoint(val x: Int, val y: Int) {
    operator fun plus(o: GridPoint) = GridPoint(x + o.x, y + o.y)
}

/** Điểm có thể là đích, toạ độ theo ô phố (số lẻ được). */
data class WaySpot(val x: Float, val y: Float)

sealed interface TownTask {
    /** Câu khách nói (cú pháp furigana với tiếng Nhật). */
    val speech: String
    /** Nghĩa tiếng Việt. */
    val meaning: String
    fun answerText(): String
}

data class FormTask(override val speech: String, override val meaning: String, val fields: List<TownField>) : TownTask {
    fun isCorrect(values: List<List<Int>>) = fields.zip(values).all { (f, v) -> f.isCorrect(v) } && values.size == fields.size
    override fun answerText() = fields.joinToString("\n") { "${it.label}: ${it.answerText()}" }
}

enum class TownCurrency {
    YEN,
    USD;

    fun format(value: Int): String =
        if (this == YEN) "${value}円" else "\$${value / 100}.${(value % 100).toString().padStart(2, '0')}"
}

data class PayTask(
    override val speech: String,
    override val meaning: String,
    val amount: Int,
    val money: List<TownMoney>,
    val currency: TownCurrency,
    /** Gợi ý việc cần làm (trả đúng tổng, hay phải tự cộng giá). */
    val hint: String,
) : TownTask {
    fun isCorrect(paid: List<Int>) = paid.sum() == amount
    override fun answerText() = "Số tiền: ${currency.format(amount)}"
}

data class WayTask(
    override val speech: String,
    override val meaning: String,
    val columns: Int,
    val rows: Int,
    val start: GridPoint,
    /** Các ngã tư đi qua theo thứ tự, từ điểm xuất phát; điểm cuối là đầu đoạn phố có đích. */
    val route: List<GridPoint>,
    val spots: List<WaySpot>,
    val answer: Int,
) : TownTask {
    fun isCorrect(chosen: Int) = chosen == answer
    override fun answerText() = "Đích là điểm ${'A' + answer}"
}

object TownRules {
    const val SHIFT = 5
    const val REWARD = 10
    const val LISTEN_MULTIPLIER = 2
    const val PERFECT_BONUS = 20
    const val MAX_LEVEL = 4
    const val SHIFTS_PER_LEVEL = 2

    /** Cấp 4 (câu dài, phải suy ra đáp án) có ở phố tiếng Nhật và tiếng Anh; BJT dừng ở cấp 3. */
    fun maxLevel(area: Area): Int = if (area == Area.BJT) MAX_LEVEL - 1 else MAX_LEVEL

    fun level(shifts: Int, area: Area): Int = (1 + shifts / SHIFTS_PER_LEVEL).coerceAtMost(maxLevel(area))

    fun earned(correct: Int, total: Int, listenOnly: Boolean): Int =
        correct * REWARD * (if (listenOnly) LISTEN_MULTIPLIER else 1) + if (correct == total) PERFECT_BONUS else 0
}

@Serializable
data class TownState(
    val coins: Int = 0,
    val unlocked: Set<TownPlace> = emptySet(),
    val shifts: Map<TownPlace, Int> = emptyMap(),
    val listenOnly: Boolean = false,
    /** Số câu đúng nhiều nhất của từng bài nghe Part 3–4. */
    val heard: Map<String, Int> = emptyMap(),
) {
    fun isOpen(place: TownPlace) = place.cost == 0 || place in unlocked
    fun shiftsAt(place: TownPlace) = shifts[place] ?: 0
    fun level(place: TownPlace, area: Area) = TownRules.level(shiftsAt(place), area)

    /** Mở [place] bằng xu; null nếu đã mở hoặc không đủ xu. */
    fun unlock(place: TownPlace): TownState? {
        if (isOpen(place) || coins < place.cost) return null
        return copy(coins = coins - place.cost, unlocked = unlocked + place)
    }

    /** Xu chỉ tính cho số câu đúng vượt thành tích cũ, để không làm lại bài đã thuộc mà kiếm xu. */
    fun listeningReward(id: String, correct: Int, total: Int): Int {
        val best = heard[id] ?: 0
        if (correct <= best) return 0
        val bonus = if (correct == total) TownRules.PERFECT_BONUS else 0
        return (correct - best) * TownRules.REWARD * TownRules.LISTEN_MULTIPLIER + bonus
    }

    fun finishListening(id: String, correct: Int, total: Int): TownState = copy(
        coins = coins + listeningReward(id, correct, total),
        heard = heard + (id to maxOf(correct, heard[id] ?: 0)),
    )

    fun finishShift(place: TownPlace, correct: Int, total: Int): TownState = copy(
        coins = coins + TownRules.earned(correct, total, listenOnly),
        shifts = shifts + (place to shiftsAt(place) + 1),
    )
}

/** Một ca làm: lần lượt từng khách, mỗi khách trả lời một lần. */
class TownShift(val tasks: List<TownTask>) {
    var index = 0
        private set
    val results = mutableListOf<Boolean>()
    val answered: Boolean get() = results.size > index
    val finished: Boolean get() = index >= tasks.size
    val task: TownTask get() = tasks[index.coerceAtMost(tasks.size - 1)]
    val correct: Int get() = results.count { it }

    fun submit(ok: Boolean) {
        if (!answered && !finished) results += ok
    }

    fun next() {
        if (answered) index++
    }
}
