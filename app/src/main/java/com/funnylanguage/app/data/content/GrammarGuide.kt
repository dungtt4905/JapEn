package com.funnylanguage.app.data.content

import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.Area
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Sổ tay ngữ pháp tiếng Anh: assets/content/en/grammar-guide.json.
// Đọc thẳng từ assets, không lưu vào cơ sở dữ liệu.

@Serializable
data class GuideFile(
    val groups: List<GuideGroup>,
    val lessons: List<GuideLesson>,
    /** Mã câu hỏi TOEIC → mã bài giải thích đúng với câu đó. */
    val questions: Map<String, String> = emptyMap(),
)

/** Một chủ điểm TOEIC, tách thành các bài nhỏ theo thứ tự học. */
@Serializable
data class GuideGroup(val topicId: String, val title: String, val lessons: List<String>)

@Serializable
data class GuideLesson(
    val id: String,
    val topicId: String,
    val title: String,
    val english: String,
    val summary: String,
    val blocks: List<GuideBlock>,
    /** Khu BJT: ID các từ của bài; đọc bài rồi từ mới của bài mới vào flashcard. */
    val words: List<String> = emptyList(),
)

@Serializable
data class GuideExample(val text: String, val translation: String, val target: String = "")

@Serializable
data class FormulaRow(val label: String, val value: String, val example: String = "")

@Serializable
data class TimeMark(val at: Float, val label: String)

@Serializable
enum class TimeKind {
    /** Việc xảy ra tại một thời điểm. */
    @SerialName("point") POINT,

    /** Việc kéo dài, đã hoặc sẽ hoàn tất. */
    @SerialName("span") SPAN,

    /** Việc đang diễn ra liên tục. */
    @SerialName("wave") WAVE,

    /** Việc lặp đi lặp lại. */
    @SerialName("repeat") REPEAT,
}

/** Vị trí trên trục thời gian: -1 là xa trong quá khứ, 0 là bây giờ, 1 là xa trong tương lai. */
@Serializable
data class TimeEvent(
    val kind: TimeKind,
    val from: Float,
    val to: Float = from,
    val label: String = "",
    /** Hàng vẽ, 0 là sát trục; hàng khác dùng màu khác. */
    val lane: Int = 0,
    /** Mũi tên ở cuối: việc còn tiếp tục. */
    val open: Boolean = false,
)

@Serializable
data class GuideBar(val label: String, val value: Float, val note: String = "", val highlight: Boolean = false)

/** Một phần của câu; [tag] rỗng là phần phụ, không tô màu. */
@Serializable
data class PartItem(val text: String, val tag: String = "")

@Serializable
enum class PlaceKind {
    @SerialName("in") IN, @SerialName("on") ON, @SerialName("under") UNDER, @SerialName("above") ABOVE,
    @SerialName("next_to") NEXT_TO, @SerialName("between") BETWEEN, @SerialName("at") AT,
    @SerialName("through") THROUGH, @SerialName("across") ACROSS, @SerialName("along") ALONG,
    @SerialName("into") INTO, @SerialName("out_of") OUT_OF, @SerialName("toward") TOWARD,
}

@Serializable
data class PlaceItem(val kind: PlaceKind, val label: String)

@Serializable
sealed interface GuideBlock {
    @Serializable @SerialName("text")
    data class Text(val title: String, val body: String) : GuideBlock

    @Serializable @SerialName("list")
    data class Bullets(val title: String, val items: List<String>) : GuideBlock

    @Serializable @SerialName("formula")
    data class Formula(val title: String, val rows: List<FormulaRow>) : GuideBlock

    @Serializable @SerialName("examples")
    data class Examples(val title: String = "Ví dụ", val items: List<GuideExample>) : GuideBlock

    /** Khung nổi bật cho bẫy đề thi và lỗi hay gặp. */
    @Serializable @SerialName("tip")
    data class Tip(val title: String, val items: List<String>) : GuideBlock

    @Serializable @SerialName("timeline")
    data class Timeline(
        val caption: String,
        val events: List<TimeEvent>,
        val marks: List<TimeMark> = emptyList(),
    ) : GuideBlock

    @Serializable @SerialName("bars")
    data class Bars(val caption: String, val items: List<GuideBar>) : GuideBlock

    /** Một câu chia thành từng phần, mỗi loại phần một màu, nhãn ghi dưới. */
    @Serializable @SerialName("parts")
    data class Parts(val caption: String, val items: List<PartItem>) : GuideBlock

    /** Các ô hình vẽ vị trí và chuyển động cho giới từ nơi chốn. */
    @Serializable @SerialName("places")
    data class Places(val caption: String, val items: List<PlaceItem>) : GuideBlock

    /** Hai câu, các phần cùng số là cùng một thành phần đã đổi chỗ. */
    @Serializable @SerialName("transform")
    data class Transform(
        val caption: String,
        val fromLabel: String,
        val toLabel: String,
        val from: List<String>,
        val to: List<String>,
        /** Cặp [vị trí ở câu đầu, vị trí ở câu sau]. */
        val links: List<List<Int>>,
    ) : GuideBlock
}

class GrammarGuide(files: List<GuideFile>) {
    private val file = GuideFile(
        groups = files.flatMap { it.groups },
        lessons = files.flatMap { it.lessons },
        questions = files.flatMap { it.questions.entries }.associate { it.key to it.value },
    )
    val groups: List<GuideGroup> = file.groups

    /** Mọi bài theo thứ tự đọc: nhóm trước đến nhóm sau, trong nhóm theo thứ tự bài. */
    val order: List<String> = file.groups.flatMap { it.lessons }
    private val lessons = file.lessons.associateBy { it.id }
    private val byTopic = file.groups.associateBy { it.topicId }
    private val questions = file.questions

    init {
        require(lessons.size == file.lessons.size) { "Trùng mã bài trong sổ tay ngữ pháp" }
        require(byTopic.size == file.groups.size) { "Trùng chủ điểm trong sổ tay ngữ pháp" }
        require(questions.size == files.sumOf { it.questions.size }) { "Một câu được gắn hai lần" }
        file.groups.forEach { group ->
            require(group.lessons.isNotEmpty()) { "Nhóm ${group.topicId} chưa có bài" }
            group.lessons.forEach { id ->
                val lesson = requireNotNull(lessons[id]) { "Không có bài $id" }
                require(lesson.topicId == group.topicId) { "Bài $id không thuộc ${group.topicId}" }
            }
        }
        questions.forEach { (question, lesson) ->
            require(lesson in lessons) { "Câu $question trỏ tới bài không có: $lesson" }
        }
    }

    fun lesson(id: String): GuideLesson? = lessons[id]

    /** Câu quiz cuối bài (khu BJT, Logistics, tiếng Trung), theo thứ tự. */
    fun quizFor(lessonId: String): List<String> = questions.filter { (question, lesson) ->
        lesson == lessonId && ContentType.fromIdOrNull(question).let { it != null && it == ContentType.review(it.area) }
    }.keys.sorted()

    fun group(topicId: String): GuideGroup? = byTopic[topicId]

    /** Nhóm chứa bài [lessonId]. */
    fun groupOf(lessonId: String): GuideGroup? = lessons[lessonId]?.let { byTopic[it.topicId] }

    /** Bài mở khi bấm vào chủ điểm của một câu: bài đúng với câu đó, không có thì bài đầu của chủ điểm. */
    fun lessonFor(topicId: String, questionId: String? = null): GuideLesson? {
        questionId?.let { q -> questions[q]?.let { lessons[it] } }?.let { return it }
        return byTopic[topicId]?.lessons?.firstOrNull()?.let { lessons[it] }
    }

    fun mappedQuestions(): Map<String, String> = questions

    companion object {
        /** Sổ tay chia thành nhiều file theo đợt viết; thứ tự file là thứ tự chủ điểm. */
        val PATHS = listOf(
            "en/grammar-guide.json",
            "en/grammar-guide-2.json",
            "en/grammar-guide-3.json",
            "en/grammar-guide-4.json",
            "en/grammar-guide-5.json",
        )
        private val json = Json { ignoreUnknownKeys = false }

        fun parse(texts: List<String>): GrammarGuide =
            GrammarGuide(texts.map { json.decodeFromString<GuideFile>(it) })

        /** Sổ tay kính ngữ của khu BJT. */
        val BJT_PATHS = listOf("bjt/guide.json")

        /** Sổ tay Logistics. */
        val LOGI_PATHS = listOf("logi/guide.json")

        /** Sổ tay Lộ trình HSK1 của khu tiếng Trung. */
        val ZH_PATHS = listOf("zh/guide.json")

        fun read(source: ContentSource, paths: List<String> = PATHS): GrammarGuide = parse(paths.map(source::read))
    }
}

/** Đọc sổ tay một lần rồi giữ trong bộ nhớ. */
class GrammarGuideRepository(private val source: ContentSource) {
    private val lock = Mutex()
    private val cached = HashMap<Area, GrammarGuide>()

    /** Sổ tay ngữ pháp TOEIC (khu Anh), sổ tay kính ngữ (khu BJT) hoặc sổ tay Logistics. */
    suspend fun guide(area: Area = Area.EN): GrammarGuide = lock.withLock {
        val key = if (area == Area.BJT || area == Area.LOGI || area == Area.ZH) area else Area.EN
        cached[key] ?: withContext(Dispatchers.IO) {
            val paths = when (key) {
                Area.BJT -> GrammarGuide.BJT_PATHS
                Area.LOGI -> GrammarGuide.LOGI_PATHS
                Area.ZH -> GrammarGuide.ZH_PATHS
                else -> GrammarGuide.PATHS
            }
            GrammarGuide.read(source, paths)
        }.also { cached[key] = it }
    }
}
