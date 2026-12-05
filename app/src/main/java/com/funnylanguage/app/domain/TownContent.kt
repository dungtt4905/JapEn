package com.funnylanguage.app.domain

import kotlin.random.Random

/**
 * Nội dung trò "Phố của chim": sinh câu khách nói theo mẫu cho từng nơi, từng cấp (1–3), tiếng Nhật và tiếng Anh,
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

/** Món trong thực đơn: tên (furigana với tiếng Nhật) và tên tiếng Việt. */
private data class Dish(val item: TownItem, val vi: String)

/** Số món cho cấp: cấp 1 một món, cấp 2 hai món, cấp 3 hai hoặc ba món. */
private fun dishCount(level: Int, random: Random) = when (level) {
    1 -> 1
    2 -> 2
    else -> 2 + random.nextInt(2)
}

private fun <T> List<T>.pick(random: Random): T = this[random.nextInt(size)]

/** Đáp án số lượng theo thứ tự thực đơn. */
private fun counts(menuSize: Int, picks: List<Int>, amounts: List<Int>) =
    List(menuSize) { idx -> picks.indexOf(idx).let { if (it < 0) 0 else amounts[it] } }

private object JaTown {
    private val TSU = listOf("", "一{ひと}つ", "二{ふた}つ", "三{みっ}つ", "四{よっ}つ", "五{いつ}つ")
    private val MAI = listOf("", "一枚{いちまい}", "二枚{にまい}", "三枚{さんまい}", "四枚{よんまい}")

    private val MENU = listOf(
        Dish(TownItem("☕", "コーヒー"), "cà phê"),
        Dish(TownItem("🍵", "紅茶{こうちゃ}"), "trà"),
        Dish(TownItem("🧃", "ジュース"), "nước ép"),
        Dish(TownItem("🍰", "ケーキ"), "bánh ngọt"),
        Dish(TownItem("🥪", "サンドイッチ"), "bánh mì kẹp"),
        Dish(TownItem("🍛", "カレー"), "cơm cà ri"),
    )

    fun food(level: Int, random: Random): FormTask {
        val picks = MENU.indices.shuffled(random).take(dishCount(level, random))
        val amounts = picks.map { 1 + random.nextInt(if (level == 1) 3 else 4) }.toMutableList()
        val opening = listOf("", "すみません、", "えっと、").pick(random)
        var speech = opening + picks.indices.joinToString("と、") { "${MENU[picks[it]].item.name}を${TSU[amounts[it]]}" } + "ください。"
        var meaning = "Cho tôi " + picks.indices.joinToString(" và ") { "${amounts[it]} ${MENU[picks[it]].vi}" } + "."
        if (level >= 3) {
            val k = random.nextInt(picks.size)
            val changed = (1..5).filter { it != amounts[k] }.pick(random)
            speech += "あ、やっぱり${MENU[picks[k]].item.name}は${TSU[changed]}にしてください。"
            meaning += " À, ${MENU[picks[k]].vi} đổi thành $changed nhé."
            amounts[k] = changed
        }
        val field = ItemsField("Món", MENU.map { it.item }, counts(MENU.size, picks, amounts), max = 5)
        return FormTask(speech, meaning, listOf(field))
    }

    private val MONEY = listOf(
        TownMoney(1, "1円", false), TownMoney(5, "5円", false), TownMoney(10, "10円", false),
        TownMoney(50, "50円", false), TownMoney(100, "100円", false), TownMoney(500, "500円", false),
        TownMoney(1000, "1000円", true), TownMoney(5000, "5000円", true),
    )

    private val GOODS = listOf(
        Triple("お茶{ちゃ}", 150, "trà"), Triple("おにぎり", 130, "cơm nắm"), Triple("パン", 220, "bánh mì"),
        Triple("お弁当{べんとう}", 480, "cơm hộp"), Triple("牛乳{ぎゅうにゅう}", 198, "sữa"), Triple("アイス", 165, "kem"),
        Triple("雑誌{ざっし}", 580, "tạp chí"), Triple("電池{でんち}", 398, "pin"),
    )

    fun pay(level: Int, random: Random): PayTask {
        if (level == 1) {
            val amount = (10 + random.nextInt(90)) * 10
            return PayTask(
                "全部{ぜんぶ}で${amount}円{えん}です。", "Tổng cộng $amount yên.", amount, MONEY, TownCurrency.YEN,
                "Trả đúng số tiền nhân viên nói.",
            )
        }
        val goods = GOODS.shuffled(random).take(level)
        val total = goods.sumOf { it.second }
        val speech = goods.joinToString("、") { "${it.first}が${it.second}円{えん}" } + "です。"
        val meaning = goods.joinToString(", ") { "${it.third} ${it.second} yên" } + ". (Tổng $total yên)"
        return PayTask(speech, meaning, total, MONEY, TownCurrency.YEN, "Cộng giá các món rồi trả đúng tổng.")
    }

    private val STATIONS = listOf(
        "東京{とうきょう}" to "Tokyo", "京都{きょうと}" to "Kyoto", "大阪{おおさか}" to "Osaka",
        "名古屋{なごや}" to "Nagoya", "横浜{よこはま}" to "Yokohama", "神戸{こうべ}" to "Kobe",
    )

    fun station(level: Int, random: Random): FormTask {
        val dest = random.nextInt(STATIONS.size)
        val adults = 1 + random.nextInt(3)
        val children = when (level) {
            1 -> 0
            2 -> 1 + random.nextInt(2)
            else -> random.nextInt(3)
        }
        val roundTrip = random.nextBoolean()
        val (station, stationVi) = STATIONS[dest]
        val trip = if (level >= 3) (if (roundTrip) "往復{おうふく}で、" else "片道{かたみち}で、") else ""
        val kids = if (children > 0) "と子供{こども}${MAI[children]}" else ""
        val speech = "${station}まで、${trip}大人{おとな}${MAI[adults]}${kids}お願{ねが}いします。"
        val meaning = buildString {
            append("Cho tôi vé đi $stationVi")
            if (level >= 3) append(if (roundTrip) ", khứ hồi" else ", một chiều")
            append(": $adults người lớn")
            if (children > 0) append(" và $children trẻ em")
            append(".")
        }
        val fields = buildList {
            add(ChoiceField("Ga đến", STATIONS.map { it.first }, dest))
            add(CountField("Người lớn", adults, max = 4))
            if (level >= 2) add(CountField("Trẻ em", children, max = 4))
            if (level >= 3) add(ChoiceField("Loại vé", listOf("片道{かたみち}", "往復{おうふく}"), if (roundTrip) 1 else 0))
        }
        return FormTask(speech, meaning, fields)
    }

    private val CLOTHES = listOf(
        "シャツ" to "áo sơ mi", "Tシャツ" to "áo phông", "セーター" to "áo len",
        "ジャケット" to "áo khoác", "スカート" to "váy", "ズボン" to "quần dài",
    )

    /** Màu: tên trên phiếu, dạng đứng trước danh từ, tên tiếng Việt. */
    private val COLORS = listOf(
        Triple("赤{あか}", "赤{あか}い", "đỏ"), Triple("青{あお}", "青{あお}い", "xanh dương"),
        Triple("白{しろ}", "白{しろ}い", "trắng"), Triple("黒{くろ}", "黒{くろ}い", "đen"),
        Triple("緑{みどり}", "緑{みどり}の", "xanh lá"), Triple("黄色{きいろ}", "黄色{きいろ}い", "vàng"),
    )
    private val SIZES = listOf("S", "M", "L", "XL")

    fun clothes(level: Int, random: Random): FormTask {
        val item = random.nextInt(CLOTHES.size)
        var color = random.nextInt(COLORS.size)
        val size = random.nextInt(SIZES.size)
        val sizePart = if (level >= 2) "の${SIZES[size]}サイズ" else ""
        var speech = "${COLORS[color].second}${CLOTHES[item].first}${sizePart}はありますか。"
        var meaning = "Có ${CLOTHES[item].second} màu ${COLORS[color].third}" + (if (level >= 2) " cỡ ${SIZES[size]}" else "") + " không?"
        if (level >= 3) {
            val changed = COLORS.indices.filter { it != color }.pick(random)
            speech += "あ、やっぱり${COLORS[changed].first}にします。"
            meaning += " À, thôi lấy màu ${COLORS[changed].third}."
            color = changed
        }
        val fields = buildList {
            add(ChoiceField("Món", CLOTHES.map { it.first }, item))
            add(ChoiceField("Màu", COLORS.map { it.first }, color))
            if (level >= 2) add(ChoiceField("Cỡ", SIZES, size))
        }
        return FormTask(speech, meaning, fields)
    }

    private val MEDICINES = listOf(
        "頭痛薬{ずつうやく}", "風邪薬{かぜぐすり}", "胃腸薬{いちょうやく}", "目薬{めぐすり}", "湿布{しっぷ}", "かゆみ止{ど}め",
    )

    /** Triệu chứng (hai cách nói mỗi loại) và nghĩa tiếng Việt, theo thứ tự [MEDICINES]. */
    private val SYMPTOMS = listOf(
        listOf("頭{あたま}が痛{いた}いんです。" to "Tôi bị đau đầu.", "朝{あさ}から頭{あたま}がずきずきします。" to "Từ sáng đầu tôi cứ đau nhói."),
        listOf(
            "熱{ねつ}があって、のどが痛{いた}いです。" to "Tôi bị sốt và đau họng.",
            "風邪{かぜ}をひいたみたいで、鼻水{はなみず}が止{と}まりません。" to "Hình như tôi bị cảm, sổ mũi không ngừng.",
        ),
        listOf(
            "お腹{なか}が痛{いた}いんです。" to "Tôi bị đau bụng.",
            "食{た}べ過{す}ぎて、胃{い}の調子{ちょうし}が悪{わる}いです。" to "Tôi ăn quá nhiều, dạ dày khó chịu.",
        ),
        listOf(
            "目{め}がかゆくて、赤{あか}くなっています。" to "Mắt tôi ngứa và bị đỏ.",
            "パソコンの見{み}過{す}ぎで、目{め}が疲{つか}れました。" to "Nhìn máy tính nhiều quá nên mắt tôi mỏi.",
        ),
        listOf(
            "肩{かた}がこって、痛{いた}いです。" to "Vai tôi mỏi cứng và đau.",
            "重{おも}い荷物{にもつ}を持{も}って、腰{こし}が痛{いた}くなりました。" to "Tôi mang đồ nặng nên bị đau lưng.",
        ),
        listOf(
            "虫{むし}に刺{さ}されて、かゆいです。" to "Tôi bị côn trùng đốt, ngứa lắm.",
            "腕{うで}がかゆくて、たまりません。" to "Cánh tay tôi ngứa không chịu nổi.",
        ),
    )

    fun pharmacy(level: Int, random: Random): FormTask {
        val medicine = random.nextInt(MEDICINES.size)
        val (symptom, symptomVi) = SYMPTOMS[medicine].pick(random)
        val boxes = 1 + random.nextInt(3)
        val speech = symptom + if (level >= 2) "薬{くすり}を${TSU[boxes]}ください。" else ""
        val meaning = symptomVi + if (level >= 2) " Cho tôi $boxes hộp thuốc." else ""
        val fields = buildList {
            add(ChoiceField("Thuốc", MEDICINES, medicine))
            if (level >= 2) add(CountField("Số hộp", boxes, max = 3))
        }
        return FormTask(speech, meaning, fields)
    }

    private val ROOMS = listOf("シングル" to "phòng đơn", "ダブル" to "phòng đôi (một giường lớn)", "ツイン" to "phòng hai giường")
    private val NIGHTS = listOf("一泊{いっぱく}", "二泊{にはく}", "三泊{さんぱく}", "四泊{よんはく}", "五泊{ごはく}")

    fun hotel(level: Int, random: Random): FormTask {
        val room = random.nextInt(ROOMS.size)
        val nights = random.nextInt(NIGHTS.size)
        val smoking = random.nextInt(4) == 0
        val breakfast = random.nextBoolean()
        val smokePart = if (level >= 2) (if (smoking) "喫煙{きつえん}の" else "禁煙{きんえん}の") else ""
        var speech = "${smokePart}${ROOMS[room].first}の部屋{へや}を${NIGHTS[nights]}お願{ねが}いします。"
        var meaning = "Cho tôi ${ROOMS[room].second}" + (if (level >= 2) (if (smoking) " được hút thuốc" else " không hút thuốc") else "") +
            ", ${nights + 1} đêm."
        if (level >= 3) {
            speech += if (breakfast) "朝食{ちょうしょく}も付{つ}けてください。" else "朝食{ちょうしょく}はいりません。"
            meaning += if (breakfast) " Kèm bữa sáng nhé." else " Không cần bữa sáng."
        }
        val fields = buildList {
            add(ChoiceField("Loại phòng", ROOMS.map { it.first }, room))
            add(ChoiceField("Số đêm", NIGHTS, nights))
            if (level >= 2) add(ChoiceField("Hút thuốc", listOf("禁煙{きんえん}", "喫煙{きつえん}"), if (smoking) 1 else 0))
            if (level >= 3) add(ChoiceField("Bữa sáng", listOf("朝食{ちょうしょく}付{つ}き", "朝食{ちょうしょく}なし"), if (breakfast) 0 else 1))
        }
        return FormTask(speech, meaning, fields)
    }
}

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

private object EnTown {
    private val NUM = listOf("zero", "one", "two", "three", "four", "five")

    /** Món tiếng Anh: số ít (kèm mạo từ) và số nhiều. */
    private data class Thing(val icon: String, val one: String, val many: String, val vi: String)

    private fun Thing.phrase(count: Int) = if (count == 1) one else "${NUM[count]} $many"

    private fun joinEnglish(parts: List<String>) = when (parts.size) {
        1 -> parts[0]
        2 -> "${parts[0]} and ${parts[1]}"
        else -> parts.dropLast(1).joinToString(", ") + ", and " + parts.last()
    }

    private fun order(menu: List<Thing>, openings: List<String>, level: Int, random: Random, label: String): FormTask {
        val picks = menu.indices.shuffled(random).take(dishCount(level, random))
        val amounts = picks.map { 1 + random.nextInt(if (level == 1) 3 else 4) }.toMutableList()
        var speech = openings.pick(random) + joinEnglish(picks.indices.map { menu[picks[it]].phrase(amounts[it]) }) + ", please."
        var meaning = "Cho tôi " + picks.indices.joinToString(" và ") { "${amounts[it]} ${menu[picks[it]].vi}" } + "."
        if (level >= 3) {
            val k = random.nextInt(picks.size)
            val changed = (1..5).filter { it != amounts[k] }.pick(random)
            speech += " Actually, make that ${menu[picks[k]].phrase(changed)}."
            meaning += " À, ${menu[picks[k]].vi} đổi thành $changed nhé."
            amounts[k] = changed
        }
        val field = ItemsField(label, menu.map { TownItem(it.icon, it.one.removePrefix("a ").removePrefix("an ").replaceFirstChar(Char::uppercase)) }, counts(menu.size, picks, amounts), max = 5)
        return FormTask(speech, meaning, listOf(field))
    }

    private val CAFE = listOf(
        Thing("☕", "a coffee", "coffees", "cà phê"),
        Thing("🍵", "a tea", "teas", "trà"),
        Thing("🧃", "an orange juice", "orange juices", "nước cam"),
        Thing("🧁", "a muffin", "muffins", "bánh muffin"),
        Thing("🥪", "a sandwich", "sandwiches", "bánh mì kẹp"),
        Thing("🥗", "a salad", "salads", "sa lát"),
    )

    fun food(level: Int, random: Random) =
        order(CAFE, listOf("Can I get ", "I'd like ", "Could I have "), level, random, "Món")

    private val SUPPLIES = listOf(
        Thing("🖊️", "a pen", "pens", "bút"),
        Thing("📓", "a notebook", "notebooks", "sổ"),
        Thing("📁", "a folder", "folders", "bìa hồ sơ"),
        Thing("✉️", "an envelope", "envelopes", "phong bì"),
        Thing("📦", "a box of printer paper", "boxes of printer paper", "hộp giấy in"),
        Thing("🗒️", "a pack of sticky notes", "packs of sticky notes", "xấp giấy nhớ"),
    )

    fun office(level: Int, random: Random) =
        order(SUPPLIES, listOf("We need ", "Could you order ", "Please order "), level, random, "Đồ cần đặt")

    private val MONEY = listOf(
        TownMoney(1, "1¢", false), TownMoney(5, "5¢", false), TownMoney(10, "10¢", false), TownMoney(25, "25¢", false),
        TownMoney(100, "$1", true), TownMoney(500, "$5", true), TownMoney(1000, "$10", true), TownMoney(2000, "$20", true),
    )

    private val GOODS = listOf(
        Triple("coffee", 350, "cà phê"), Triple("muffin", 225, "bánh muffin"), Triple("notebook", 480, "quyển sổ"),
        Triple("sandwich", 625, "bánh mì kẹp"), Triple("bottle of water", 150, "chai nước"), Triple("pack of gum", 99, "gói kẹo cao su"),
        Triple("magazine", 595, "tạp chí"), Triple("pack of batteries", 799, "vỉ pin"),
    )

    private fun dollars(cents: Int) = TownCurrency.USD.format(cents)
    private fun viDollars(cents: Int) = "${cents / 100},${(cents % 100).toString().padStart(2, '0')} đô"

    fun pay(level: Int, random: Random): PayTask {
        if (level == 1) {
            val amount = (1 + random.nextInt(19)) * 100 + random.nextInt(20) * 5
            return PayTask(
                "That'll be ${dollars(amount)}, please.", "Tổng cộng ${viDollars(amount)}.", amount, MONEY, TownCurrency.USD,
                "Trả đúng số tiền nhân viên nói.",
            )
        }
        val goods = GOODS.shuffled(random).take(level)
        val total = goods.sumOf { it.second }
        val parts = goods.map { "the ${it.first} is ${dollars(it.second)}" }
        val speech = joinEnglish(parts).replaceFirstChar(Char::uppercase) + "."
        val meaning = goods.joinToString(", ") { "${it.third} ${viDollars(it.second)}" } + ". (Tổng ${viDollars(total)})"
        return PayTask(speech, meaning, total, MONEY, TownCurrency.USD, "Cộng giá các món rồi trả đúng tổng.")
    }

    private val CITIES = listOf("Chicago", "Boston", "Seattle", "Denver", "Toronto", "Vancouver")

    fun airport(level: Int, random: Random): FormTask {
        val city = random.nextInt(CITIES.size)
        var aisle = random.nextBoolean()
        val bags = random.nextInt(4)
        var speech = "I'm flying to ${CITIES[city]}. Could I have ${if (aisle) "an aisle" else "a window"} seat?"
        var meaning = "Tôi bay đi ${CITIES[city]}. Cho tôi ghế ${if (aisle) "cạnh lối đi" else "cạnh cửa sổ"} nhé?"
        if (level >= 2) {
            speech += if (bags == 0) " I don't have any bags to check." else " I have ${NUM[bags]} ${if (bags == 1) "bag" else "bags"} to check."
            meaning += if (bags == 0) " Tôi không ký gửi hành lý." else " Tôi ký gửi $bags kiện hành lý."
        }
        if (level >= 3) {
            aisle = !aisle
            speech += " Actually, ${if (aisle) "an aisle" else "a window"} seat would be better."
            meaning += " À, ghế ${if (aisle) "cạnh lối đi" else "cạnh cửa sổ"} thì hơn."
        }
        val fields = buildList {
            add(ChoiceField("Thành phố", CITIES, city))
            add(ChoiceField("Ghế", listOf("Window", "Aisle"), if (aisle) 1 else 0))
            if (level >= 2) add(CountField("Hành lý ký gửi", bags, max = 3))
        }
        return FormTask(speech, meaning, fields)
    }

    private val DAYS = listOf(
        "Monday" to "thứ Hai", "Tuesday" to "thứ Ba", "Wednesday" to "thứ Tư", "Thursday" to "thứ Năm", "Friday" to "thứ Sáu",
    )
    private val TIMES = listOf("9 AM", "10 AM", "11 AM", "1 PM", "2 PM", "3 PM", "4 PM")
    private val TIMES_VI = listOf("9 giờ sáng", "10 giờ sáng", "11 giờ sáng", "1 giờ chiều", "2 giờ chiều", "3 giờ chiều", "4 giờ chiều")
    private val ROOMS = listOf("Room A", "Room B", "Room C")

    fun meeting(level: Int, random: Random): FormTask {
        var day = random.nextInt(DAYS.size)
        val time = random.nextInt(TIMES.size)
        val room = random.nextInt(ROOMS.size)
        var speech = "Could we schedule the meeting for ${DAYS[day].first} at ${TIMES[time]}"
        var meaning = "Mình xếp cuộc họp vào ${DAYS[day].second} lúc ${TIMES_VI[time]}"
        speech += if (level >= 2) " in ${ROOMS[room]}?" else "?"
        meaning += if (level >= 2) " ở ${ROOMS[room]} nhé?" else " nhé?"
        if (level >= 3) {
            val changed = DAYS.indices.filter { it != day }.pick(random)
            speech += " Actually, ${DAYS[changed].first} works better for me."
            meaning += " À, ${DAYS[changed].second} thì tiện cho tôi hơn."
            day = changed
        }
        val fields = buildList {
            add(ChoiceField("Ngày", DAYS.map { it.first }, day))
            add(ChoiceField("Giờ", TIMES, time))
            if (level >= 2) add(ChoiceField("Phòng", ROOMS, room))
        }
        return FormTask(speech, meaning, fields)
    }

    private val HOTEL_ROOMS = listOf(
        Triple("Single", "a single room", "phòng đơn"),
        Triple("Double", "a double room", "phòng đôi (một giường lớn)"),
        Triple("Twin", "a twin room", "phòng hai giường"),
    )
    private val NIGHTS = listOf("1 night", "2 nights", "3 nights", "4 nights", "5 nights")

    fun hotel(level: Int, random: Random): FormTask {
        val room = random.nextInt(HOTEL_ROOMS.size)
        val nights = random.nextInt(NIGHTS.size)
        val smoking = random.nextInt(4) == 0
        val breakfast = random.nextBoolean()
        val nightWord = if (nights == 0) "one night" else "${NUM[nights + 1]} nights"
        var speech = "I'd like ${HOTEL_ROOMS[room].second} for $nightWord"
        var meaning = "Cho tôi ${HOTEL_ROOMS[room].third}, ${nights + 1} đêm"
        if (level >= 2) {
            speech += if (smoking) ", smoking, please." else ", non-smoking, please."
            meaning += if (smoking) ", được hút thuốc." else ", không hút thuốc."
        } else {
            speech += ", please."
            meaning += "."
        }
        if (level >= 3) {
            speech += if (breakfast) " And I'd like breakfast included." else " I won't need breakfast."
            meaning += if (breakfast) " Kèm bữa sáng nhé." else " Không cần bữa sáng."
        }
        val fields = buildList {
            add(ChoiceField("Loại phòng", HOTEL_ROOMS.map { it.first }, room))
            add(ChoiceField("Số đêm", NIGHTS, nights))
            if (level >= 2) add(ChoiceField("Hút thuốc", listOf("Non-smoking", "Smoking"), if (smoking) 1 else 0))
            if (level >= 3) add(ChoiceField("Bữa sáng", listOf("Breakfast", "No breakfast"), if (breakfast) 0 else 1))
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
        val (speech, meaning) = if (ja) japanese(level, corner, turns, onRight) else english(level, corner, turns, onRight)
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
