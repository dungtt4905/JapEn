package com.funnylanguage.app.domain

import kotlin.random.Random

/**
 * Nội dung trò "Phố của chim": sinh câu khách nói theo mẫu cho từng nơi, từng cấp, tiếng Nhật ([JaTown]) và tiếng Anh ([EnTown]),
 * kèm nghĩa tiếng Việt và đáp án. Cấp cao: câu dài hơn, nhiều chi tiết hơn, có lúc khách đổi ý giữa chừng.
 */
object TownContent {
    /** Một ca: [TownRules.SHIFT] khách, không lặp câu. */
    fun shift(place: TownPlace, area: Area, level: Int, random: Random = Random.Default): List<TownTask> {
        val tasks = mutableListOf<TownTask>()
        var tries = 0
        while (tasks.size < TownRules.SHIFT && tries < 60) {
            val task = task(place, area, level, random)
            if (tasks.none { it.speech == task.speech }) tasks += task
            tries++
        }
        return tasks
    }

    fun task(place: TownPlace, area: Area, level: Int, random: Random): TownTask {
        if (area == Area.BJT) when (place) {
            TownPlace.FOOD -> return BjtTown.reception(level, random)
            TownPlace.SHOP -> return BjtTown.message(level, random)
            TownPlace.STYLE -> return BjtTown.supplies(level, random)
            TownPlace.CARE -> return BjtTown.meetingRoom(level, random)
            else -> Unit
        }
        val ja = area.japanese
        return when (place) {
            TownPlace.FOOD -> if (ja) JaTown.food(level, random) else EnTown.food(level, random)
            TownPlace.SHOP -> if (ja) JaTown.pay(level, random) else EnTown.pay(level, random)
            TownPlace.WAY -> TownWay.task(ja, level, random)
            TownPlace.TRAVEL -> if (ja) JaTown.station(level, random) else EnTown.airport(level, random)
            TownPlace.STYLE -> if (ja) JaTown.clothes(level, random) else EnTown.office(level, random)
            TownPlace.CARE -> if (ja) JaTown.pharmacy(level, random) else EnTown.meeting(level, random)
            TownPlace.HOTEL -> if (ja) JaTown.hotel(level, random) else EnTown.hotel(level, random)
        }
    }
}

/** Số món cho cấp: cấp 1 một món, cấp 2 hai món, cấp 3 hai hoặc ba món. */
internal fun dishCount(level: Int, random: Random) = when (level) {
    1 -> 1
    2 -> 2
    else -> 2 + random.nextInt(2)
}

internal fun <T> List<T>.pick(random: Random): T = this[random.nextInt(size)]

/** Đáp án số lượng theo thứ tự thực đơn. */
internal fun counts(menuSize: Int, picks: List<Int>, amounts: List<Int>) =
    List(menuSize) { idx -> picks.indexOf(idx).let { if (it < 0) 0 else amounts[it] } }

/** Khu BJT: các nơi trong văn phòng. Hỏi đường, vé tàu và khách sạn dùng chung với khu Tiếng Nhật. */
private object BjtTown {
    private val COMPANIES = listOf(
        "山川{やまかわ}商事{しょうじ}" to "Thương mại Yamakawa", "東西{とうざい}印刷{いんさつ}" to "In Touzai",
        "みどり銀行{ぎんこう}" to "Ngân hàng Midori", "さくら建設{けんせつ}" to "Xây dựng Sakura",
        "大空{おおぞら}電機{でんき}" to "Điện máy Oozora", "ABC物産{ぶっさん}" to "ABC Bussan",
    )
    private val VISITORS = listOf("森{もり}", "木村{きむら}", "中村{なかむら}", "小林{こばやし}", "高橋{たかはし}")

    /** Người trong công ty: bộ phận, họ, tên phòng và tên đọc bằng chữ Latin. */
    private data class Staff(val dept: String, val name: String, val deptVi: String, val nameVi: String) {
        val option get() = "$name（$dept）"
    }
    private val STAFF = listOf(
        Staff("営業部{えいぎょうぶ}", "佐藤{さとう}", "phòng kinh doanh", "Sato"),
        Staff("経理部{けいりぶ}", "原田{はらだ}", "phòng kế toán", "Harada"),
        Staff("総務部{そうむぶ}", "田中{たなか}", "phòng hành chính", "Tanaka"),
        Staff("人事部{じんじぶ}", "山本{やまもと}", "phòng nhân sự", "Yamamoto"),
        Staff("企画部{きかくぶ}", "鈴木{すずき}", "phòng kế hoạch", "Suzuki"),
    )
    private val TIMES = listOf("10時{じ}", "11時{じ}", "1時{じ}", "2時{じ}", "3時{じ}", "4時{じ}")
    private val TIMES_VI = listOf("10 giờ", "11 giờ", "1 giờ chiều", "2 giờ chiều", "3 giờ chiều", "4 giờ chiều")
    private val PEOPLE = listOf("一名{いちめい}", "二名{にめい}", "三名{さんめい}", "四名{よんめい}")

    /** Khách đến quầy lễ tân: ghi công ty, người hẹn gặp, giờ hẹn, số người. */
    fun reception(level: Int, random: Random): FormTask {
        val company = random.nextInt(COMPANIES.size)
        val visitor = VISITORS.pick(random)
        val staff = random.nextInt(STAFF.size)
        val time = random.nextInt(TIMES.size)
        val people = random.nextInt(PEOPLE.size)
        val (companyJa, companyVi) = COMPANIES[company]
        val s = STAFF[staff]
        var speech = "${companyJa}の${visitor}と申{もう}します。${s.dept}の${s.name}様{さま}"
        var meaning = "Tôi là ${Furigana.plain(visitor)} của $companyVi. "
        if (level >= 2) {
            speech += "と${TIMES[time]}にお約束{やくそく}をいただいております。"
            meaning += "Tôi có hẹn với ${s.nameVi} (${s.deptVi}) lúc ${TIMES_VI[time]}."
        } else {
            speech += "にお目{め}にかかりたいのですが。"
            meaning += "Tôi muốn gặp ${s.nameVi} (${s.deptVi})."
        }
        if (level >= 3) {
            speech += "本日{ほんじつ}は${PEOPLE[people]}で伺{うかが}いました。"
            meaning += " Hôm nay chúng tôi đến ${people + 1} người."
        }
        val fields = buildList {
            add(ChoiceField("Công ty khách", COMPANIES.map { it.first }, company))
            add(ChoiceField("Gặp ai", STAFF.map { it.option }, staff))
            if (level >= 2) add(ChoiceField("Giờ hẹn", TIMES, time))
            if (level >= 3) add(ChoiceField("Số người", PEOPLE, people))
        }
        return FormTask(speech, meaning, fields)
    }

    /** Việc người gọi nhờ: tên trên phiếu, câu nói, nghĩa. */
    private val REQUESTS = listOf(
        Triple("折{お}り返{かえ}し電話{でんわ}", "お戻{もど}りになりましたら、お電話{でんわ}をいただけますか。", "Khi người đó về, nhờ gọi lại cho tôi."),
        Triple("また電話{でんわ}が来{く}る", "では、後{のち}ほどこちらから改{あらた}めてお電話{でんわ}いたします。", "Vậy lát nữa tôi sẽ gọi lại."),
        Triple("メールを確認{かくにん}", "先{さき}ほどお送{おく}りしたメールをご確認{かくにん}いただくよう、お伝{つた}えいただけますか。", "Nhờ nhắn người đó xem email tôi vừa gửi."),
    )

    /** Điện thoại gọi đến, người cần gặp vắng: ghi phiếu lời nhắn. */
    fun message(level: Int, random: Random): FormTask {
        val company = random.nextInt(COMPANIES.size)
        val caller = VISITORS.pick(random)
        val staff = random.nextInt(STAFF.size)
        val request = random.nextInt(REQUESTS.size)
        val urgent = level >= 3 && random.nextBoolean()
        val (companyJa, companyVi) = COMPANIES[company]
        val s = STAFF[staff]
        var speech = "いつもお世話{せわ}になっております。${companyJa}の${caller}と申{もう}します。${s.dept}の${s.name}様{さま}はいらっしゃいますか。"
        var meaning = "Cảm ơn quý công ty. Tôi là ${Furigana.plain(caller)} của $companyVi. ${s.nameVi} (${s.deptVi}) có ở đó không ạ?"
        if (level >= 2) {
            speech += "そうですか。" + (if (urgent) "急{いそ}ぎの件{けん}ですので、" else "") + REQUESTS[request].second
            meaning += " Vậy à." + (if (urgent) " Việc gấp nên…" else "") + " " + REQUESTS[request].third
        }
        val fields = buildList {
            add(ChoiceField("Ai gọi", COMPANIES.map { it.first }, company))
            add(ChoiceField("Gọi cho ai", STAFF.map { it.option }, staff))
            if (level >= 2) add(ChoiceField("Lời nhắn", REQUESTS.map { it.first }, request))
            if (level >= 3) add(ChoiceField("Mức độ", listOf("至急{しきゅう}", "急{いそ}ぎではない"), if (urgent) 0 else 1))
        }
        return FormTask(speech, meaning, fields)
    }

    /** Văn phòng phẩm: tên, cách đếm từ 1 đến 5, tên tiếng Việt. */
    private data class Supply(val item: TownItem, val counts: List<String>, val vi: String)
    private val HON = listOf("一本{いっぽん}", "二本{にほん}", "三本{さんぼん}", "四本{よんほん}", "五本{ごほん}")
    private val SATSU = listOf("一冊{いっさつ}", "二冊{にさつ}", "三冊{さんさつ}", "四冊{よんさつ}", "五冊{ごさつ}")
    private val SUPPLIES = listOf(
        Supply(TownItem("🖊️", "ボールペン"), HON, "bút bi"),
        Supply(TownItem("✏️", "鉛筆{えんぴつ}"), HON, "bút chì"),
        Supply(TownItem("📓", "ノート"), SATSU, "quyển sổ"),
        Supply(TownItem("📁", "ファイル"), SATSU, "bìa hồ sơ"),
        Supply(TownItem("✉️", "封筒{ふうとう}"), listOf("一枚{いちまい}", "二枚{にまい}", "三枚{さんまい}", "四枚{よんまい}", "五枚{ごまい}"), "phong bì"),
        Supply(TownItem("🗒️", "付箋{ふせん}"), listOf("一{ひと}つ", "二{ふた}つ", "三{みっ}つ", "四{よっ}つ", "五{いつ}つ"), "xấp giấy nhớ"),
    )

    fun supplies(level: Int, random: Random): FormTask {
        val picks = SUPPLIES.indices.shuffled(random).take(dishCount(level, random))
        val amounts = picks.map { 1 + random.nextInt(if (level == 1) 3 else 4) }.toMutableList()
        val parts = picks.indices.map { "${SUPPLIES[picks[it]].item.name}を${SUPPLIES[picks[it]].counts[amounts[it] - 1]}" }
        var speech = "すみません、" + parts.joinToString("と、") + "注文{ちゅうもん}していただけますか。"
        var meaning = "Nhờ đặt giúp " + picks.indices.joinToString(" và ") { "${amounts[it]} ${SUPPLIES[picks[it]].vi}" } + "."
        if (level >= 3) {
            val k = random.nextInt(picks.size)
            val changed = (1..5).filter { it != amounts[k] }.pick(random)
            speech += "あ、すみません、${SUPPLIES[picks[k]].item.name}は${SUPPLIES[picks[k]].counts[changed - 1]}にしてください。"
            meaning += " À, ${SUPPLIES[picks[k]].vi} đổi thành $changed nhé."
            amounts[k] = changed
        }
        val field = ItemsField("Đồ cần đặt", SUPPLIES.map { it.item }, counts(SUPPLIES.size, picks, amounts), max = 5)
        return FormTask(speech, meaning, listOf(field))
    }

    private val DAYS = listOf(
        "月曜日{げつようび}" to "thứ Hai", "火曜日{かようび}" to "thứ Ba", "水曜日{すいようび}" to "thứ Tư",
        "木曜日{もくようび}" to "thứ Năm", "金曜日{きんようび}" to "thứ Sáu",
    )
    private val ROOMS = listOf("会議室{かいぎしつ}A", "会議室{かいぎしつ}B", "応接室{おうせつしつ}")
    private val ROOMS_VI = listOf("phòng họp A", "phòng họp B", "phòng tiếp khách")

    /** Cấp trên nhờ đặt phòng họp: ngày, giờ, phòng; cấp 3 đổi ngày giữa chừng. */
    fun meetingRoom(level: Int, random: Random): FormTask {
        var day = random.nextInt(DAYS.size)
        val time = random.nextInt(TIMES.size)
        val room = random.nextInt(ROOMS.size)
        val place = if (level >= 2) ROOMS[room] else "会議室{かいぎしつ}"
        val placeVi = if (level >= 2) ROOMS_VI[room] else "phòng họp"
        var speech = "来週{らいしゅう}の${DAYS[day].first}、${TIMES[time]}から${place}を予約{よやく}しておいてくれる？"
        var meaning = "Đặt giúp $placeVi vào ${DAYS[day].second} tuần sau, từ ${TIMES_VI[time]} nhé."
        if (level >= 3) {
            val changed = DAYS.indices.filter { it != day }.pick(random)
            speech += "あ、ごめん、やっぱり${DAYS[changed].first}にしてもらえるかな。"
            meaning += " À xin lỗi, đổi sang ${DAYS[changed].second} được không."
            day = changed
        }
        val fields = buildList {
            add(ChoiceField("Ngày", DAYS.map { it.first }, day))
            add(ChoiceField("Giờ", TIMES, time))
            if (level >= 2) add(ChoiceField("Phòng", ROOMS, room))
        }
        return FormTask(speech, meaning, fields)
    }
}

/**
 * Hỏi đường trên lưới phố [COLUMNS]×[ROWS] ngã tư. Chim đứng dưới ngã tư (2, 0), mặt hướng lên. Cấp 1 đi thẳng,
 * cấp 2 rẽ một lần, cấp 3 rẽ hai lần. Đích nằm một bên đoạn phố cuối; ba điểm nhiễu là các đoạn phố gần đó.
 */
object TownWay {
    const val COLUMNS = 5
    const val ROWS = 5
    private val NORTH = GridPoint(0, 1)
    val START = GridPoint(2, -1)
    private const val SIDE = 0.25f
    private const val MIN_GAP = 0.45f

    private fun left(h: GridPoint) = GridPoint(-h.y, h.x)
    private fun right(h: GridPoint) = GridPoint(h.y, -h.x)

    private fun spot(p: GridPoint, q: GridPoint, onRight: Boolean): WaySpot {
        val h = GridPoint(q.x - p.x, q.y - p.y)
        val n = if (onRight) right(h) else left(h)
        return WaySpot((p.x + q.x) / 2f + n.x * SIDE, (p.y + q.y) / 2f + n.y * SIDE)
    }

    /** Mọi điểm có thể làm đích: hai bên của mỗi đoạn phố trong lưới. */
    private fun allSpots(): List<WaySpot> = buildList {
        for (x in 0 until COLUMNS) for (y in 0 until ROWS) {
            val p = GridPoint(x, y)
            if (x + 1 < COLUMNS) {
                add(spot(p, GridPoint(x + 1, y), true)); add(spot(p, GridPoint(x + 1, y), false))
            }
            if (y + 1 < ROWS) {
                add(spot(p, GridPoint(x, y + 1), true)); add(spot(p, GridPoint(x, y + 1), false))
            }
        }
    }.filter { it.y >= 0f }

    private fun distance(a: WaySpot, b: WaySpot) = kotlin.math.hypot(a.x - b.x, a.y - b.y)

    fun task(ja: Boolean, level: Int, random: Random): WayTask {
        val corner = if (level >= 3) 2 + random.nextInt(2) else 1 + random.nextInt(3)
        var heading = NORTH
        var pos = START
        val route = mutableListOf(pos)
        repeat(corner) {
            pos += heading
            route += pos
        }
        val turns = mutableListOf<Boolean>()
        if (level >= 2) {
            val toRight = random.nextBoolean()
            heading = if (toRight) right(heading) else left(heading)
            turns += toRight
        }
        if (level >= 3) {
            pos += heading
            route += pos
            val toRight = random.nextBoolean()
            heading = if (toRight) right(heading) else left(heading)
            turns += toRight
        }
        val onRight = random.nextBoolean()
        val target = spot(pos, pos + heading, onRight)
        // Điểm nhiễu gần đích, có xáo nhẹ (tính khoá một lần để sắp xếp ổn định); các điểm cách nhau đủ xa để
        // nút trên bản đồ không chồng lên nhau.
        val candidates = allSpots().map { it to distance(it, target) + random.nextFloat() * 0.9f }.sortedBy { it.second }
        val others = mutableListOf<WaySpot>()
        for ((candidate, _) in candidates) {
            if (others.size == 3) break
            if ((others + target).all { distance(it, candidate) >= MIN_GAP }) others += candidate
        }
        val answer = random.nextInt(4)
        val spots = others.toMutableList().apply { add(answer, target) }
        val (speech, meaning) = if (ja) japaneseSpeech(level, corner, turns, onRight, random) else englishSpeech(level, corner, turns, onRight, random)
        return WayTask(speech, meaning, COLUMNS, ROWS, START, route, spots, answer)
    }

    private val JA_ORD = listOf("", "一{ひと}つ目{め}", "二{ふた}つ目{め}", "三{みっ}つ目{め}")
    private val EN_ORD = listOf("", "first", "second", "third")
    private val VI_ORD = listOf("", "đầu tiên", "thứ hai", "thứ ba")
    private fun jaSide(right: Boolean) = if (right) "右{みぎ}" else "左{ひだり}"
    private fun viSide(right: Boolean) = if (right) "phải" else "trái"

    private fun japanese(level: Int, corner: Int, turns: List<Boolean>, onRight: Boolean): Pair<String, String> = when (level) {
        1 -> "この道{みち}をまっすぐ行{い}ってください。${JA_ORD[corner]}の角{かど}を過{す}ぎると、${jaSide(onRight)}側{がわ}にあります。" to
            "Cứ đi thẳng đường này. Qua ngã tư ${VI_ORD[corner]} là thấy, ở bên ${viSide(onRight)}."
        2 -> "まっすぐ行{い}って、${JA_ORD[corner]}の角{かど}を${jaSide(turns[0])}に曲{ま}がってください。すぐ${jaSide(onRight)}側{がわ}にあります。" to
            "Đi thẳng, đến ngã tư ${VI_ORD[corner]} thì rẽ ${viSide(turns[0])}. Ngay bên ${viSide(onRight)}."
        else -> "まっすぐ行{い}って、${JA_ORD[corner]}の角{かど}を${jaSide(turns[0])}に曲{ま}がって、次{つぎ}の角{かど}を${jaSide(turns[1])}に曲{ま}がると、${jaSide(onRight)}側{がわ}にあります。" to
            "Đi thẳng, đến ngã tư ${VI_ORD[corner]} rẽ ${viSide(turns[0])}, tới ngã tư kế tiếp rẽ ${viSide(turns[1])}, ở bên ${viSide(onRight)}."
    }

    /** Các cách chỉ đường khác của cùng một tuyến, mỗi cấp thêm hai cách; cấp 4 dùng kính ngữ. */
    private fun japaneseVariants(level: Int, corner: Int, turns: List<Boolean>, onRight: Boolean): List<Pair<String, String>> {
        val nth = JA_ORD[corner]
        val nthVi = VI_ORD[corner]
        val side = jaSide(onRight)
        val sideVi = viSide(onRight)
        val first = turns.getOrNull(0)?.let(::jaSide).orEmpty()
        val firstVi = turns.getOrNull(0)?.let(::viSide).orEmpty()
        val second = turns.getOrNull(1)?.let(::jaSide).orEmpty()
        val secondVi = turns.getOrNull(1)?.let(::viSide).orEmpty()
        return when (level) {
            1 -> listOf(
                "まっすぐ進{すす}むと、${nth}の角{かど}の先{さき}、${side}手{て}にあります。" to
                    "Đi thẳng, qua ngã tư $nthVi một đoạn, ở phía tay $sideVi.",
                "このまま歩{ある}いて、${nth}の角{かど}を過{す}ぎたら、${side}側{がわ}を見{み}てください。" to
                    "Cứ đi tiếp, qua ngã tư $nthVi thì nhìn sang bên $sideVi.",
            )
            2 -> listOf(
                "${nth}の角{かど}を${first}に曲{ま}がると、すぐ${side}手{て}に見{み}えますよ。" to
                    "Rẽ $firstVi ở ngã tư $nthVi là thấy ngay bên tay $sideVi.",
                "この道{みち}をしばらく行{い}くと${nth}の角{かど}がありますから、そこを${first}へ。曲{ま}がってすぐの${side}側{がわ}です。" to
                    "Đi một đoạn tới ngã tư $nthVi thì rẽ $firstVi. Rẽ xong là ngay bên $sideVi.",
            )
            3 -> listOf(
                "${nth}の角{かど}を${first}に曲{ま}がったら、一{ひと}つ先{さき}の角{かど}でまた${second}に曲{ま}がってください。すぐ${side}側{がわ}です。" to
                    "Rẽ $firstVi ở ngã tư $nthVi, đến ngã tư tiếp theo lại rẽ $secondVi. Ngay bên $sideVi.",
                "${nth}の角{かど}まで行{い}って、そこを${first}へ。それから最初{さいしょ}の角{かど}を${second}に曲{ま}がれば、${side}手{て}にあります。" to
                    "Đi đến ngã tư $nthVi rồi rẽ $firstVi. Sau đó rẽ $secondVi ở ngã tư đầu tiên, nó ở bên tay $sideVi.",
            )
            else -> listOf(
                "そちらでしたら、この通{とお}りをお進{すす}みいただいて、${nth}の角{かど}を${first}にお曲{ま}がりください。次{つぎ}の角{かど}をさらに${second}へ曲{ま}がりますと、${side}手{て}にございます。" to
                    "Chỗ đó thì mời quý khách đi theo phố này, rẽ $firstVi ở ngã tư $nthVi. Đến ngã tư kế rẽ tiếp $secondVi, nó ở bên tay $sideVi.",
                "少{すこ}し分{わ}かりにくいのですが、${first}に曲{ま}がるのは${nth}の角{かど}でございます。曲{ま}がりましたら、次{つぎ}の角{かど}を${second}へお入{はい}りください。${side}側{がわ}に見{み}えてまいります。" to
                    "Hơi khó tìm một chút: chỗ rẽ $firstVi là ngã tư $nthVi. Rẽ xong, đến ngã tư kế thì rẽ $secondVi. Sẽ thấy ở bên $sideVi.",
            )
        }
    }

    /** Các cách chỉ đường khác bằng tiếng Anh; cấp 4 dài, có chi tiết gây nhiễu. */
    private fun englishVariants(level: Int, corner: Int, turns: List<Boolean>, onRight: Boolean): List<Pair<String, String>> {
        val nth = EN_ORD[corner]
        val nthVi = VI_ORD[corner]
        fun side(r: Boolean) = if (r) "right" else "left"
        val end = side(onRight)
        val endVi = viSide(onRight)
        val first = turns.getOrNull(0)?.let(::side).orEmpty()
        val firstVi = turns.getOrNull(0)?.let(::viSide).orEmpty()
        val second = turns.getOrNull(1)?.let(::side).orEmpty()
        val secondVi = turns.getOrNull(1)?.let(::viSide).orEmpty()
        return when (level) {
            1 -> listOf(
                "Just keep walking. Once you've passed the $nth corner, you'll see it on your $end." to
                    "Cứ đi tiếp. Qua ngã tư $nthVi là thấy nó ở bên $endVi.",
                "It's straight ahead, just beyond the $nth corner, on the $end-hand side." to
                    "Nó ở thẳng phía trước, qua ngã tư $nthVi một chút, bên $endVi.",
            )
            2 -> listOf(
                "Walk up to the $nth corner and make a $first. It's right there, on your $end-hand side." to
                    "Đi đến ngã tư $nthVi rồi rẽ $firstVi. Nó ở ngay bên $endVi.",
                "Follow this road until the $nth corner, take a $first there, and you'll find it on your $end." to
                    "Theo đường này đến ngã tư $nthVi, rẽ $firstVi ở đó, sẽ thấy nó bên $endVi.",
            )
            3 -> listOf(
                "Turn $first at the $nth corner, then take the very next $second. You'll see it on your $end." to
                    "Rẽ $firstVi ở ngã tư $nthVi, rồi rẽ $secondVi ngay ngã tư kế. Nó ở bên $endVi.",
                "Head to the $nth corner and make a $first. Then, at the following corner, go $second. It'll be on your $end-hand side." to
                    "Đi đến ngã tư $nthVi rồi rẽ $firstVi. Đến ngã tư tiếp theo rẽ $secondVi. Nó ở bên $endVi.",
            )
            else -> listOf(
                "Sure, though it's a bit tricky to find. Don't turn until you reach the $nth corner. Once you're there, make a $first, and at the very next corner, you'll want to go $second. The place you're looking for will be on your $end." to
                    "Hơi khó tìm. Đừng rẽ cho tới ngã tư $nthVi. Tới đó rẽ $firstVi, ngã tư kế ngay sau thì rẽ $secondVi. Chỗ bạn tìm ở bên $endVi.",
                "No problem. Walk straight ahead and ignore any small entrances along the way. At the $nth corner, hang a $first. Carry on to the next corner, turn $second, and you can't miss it, because it'll be right there on the $end." to
                    "Được. Đi thẳng, đừng để ý các lối nhỏ dọc đường. Ở ngã tư $nthVi rẽ $firstVi, đi tiếp tới ngã tư kế rẽ $secondVi là thấy ngay bên $endVi.",
            )
        }
    }

    private fun englishSpeech(level: Int, corner: Int, turns: List<Boolean>, onRight: Boolean, random: Random): Pair<String, String> {
        val variants = englishVariants(level, corner, turns, onRight)
        val all = if (level <= 3) variants + english(level, corner, turns, onRight) else variants
        return all.pick(random)
    }

    private fun japaneseSpeech(level: Int, corner: Int, turns: List<Boolean>, onRight: Boolean, random: Random): Pair<String, String> {
        val variants = japaneseVariants(level, corner, turns, onRight)
        // Cấp 1–3 giữ thêm câu gốc.
        val all = if (level <= 3) variants + japanese(level, corner, turns, onRight) else variants
        return all.pick(random)
    }

    private fun english(level: Int, corner: Int, turns: List<Boolean>, onRight: Boolean): Pair<String, String> {
        fun side(r: Boolean) = if (r) "right" else "left"
        return when (level) {
            1 -> "Go straight down this street. Go past the ${EN_ORD[corner]} corner, and it's on your ${side(onRight)}." to
                "Cứ đi thẳng đường này. Qua ngã tư ${VI_ORD[corner]}, nó ở bên ${viSide(onRight)}."
            2 -> "Go straight and turn ${side(turns[0])} at the ${EN_ORD[corner]} corner. It's right there on your ${side(onRight)}." to
                "Đi thẳng, đến ngã tư ${VI_ORD[corner]} thì rẽ ${viSide(turns[0])}. Ngay bên ${viSide(onRight)}."
            else -> "Go straight, turn ${side(turns[0])} at the ${EN_ORD[corner]} corner, then turn ${side(turns[1])} at the next corner. It's on your ${side(onRight)}." to
                "Đi thẳng, đến ngã tư ${VI_ORD[corner]} rẽ ${viSide(turns[0])}, tới ngã tư kế tiếp rẽ ${viSide(turns[1])}, ở bên ${viSide(onRight)}."
        }
    }
}
