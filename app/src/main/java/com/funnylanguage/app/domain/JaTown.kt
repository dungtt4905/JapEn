package com.funnylanguage.app.domain

import kotlin.random.Random

/**
 * Câu khách nói ở phố tiếng Nhật. Mỗi nơi có nhiều tình huống cho từng cấp:
 * 1 câu ngắn thể lịch sự (N5–N4), 2 thêm chi tiết (N4), 3 đổi ý, sửa lại (N3),
 * 4 kính ngữ, nói vòng, phải suy ra đáp án (N3–N2).
 */
internal object JaTown {
    private val TSU = listOf("", "一{ひと}つ", "二{ふた}つ", "三{みっ}つ", "四{よっ}つ", "五{いつ}つ")
    private val MAI = listOf("", "一枚{いちまい}", "二枚{にまい}", "三枚{さんまい}", "四枚{よんまい}")

    // ---------- Quán ăn ----------

    /** Món trong thực đơn: tên (furigana) và tên tiếng Việt. */
    private data class Dish(val item: TownItem, val vi: String)

    private val MENU = listOf(
        Dish(TownItem("☕", "コーヒー"), "cà phê"),
        Dish(TownItem("🍵", "紅茶{こうちゃ}"), "trà"),
        Dish(TownItem("🧃", "ジュース"), "nước ép"),
        Dish(TownItem("🍰", "ケーキ"), "bánh ngọt"),
        Dish(TownItem("🥪", "サンドイッチ"), "bánh mì kẹp"),
        Dish(TownItem("🍛", "カレー"), "cơm cà ri"),
    )

    private fun order(speech: String, meaning: String, amounts: Map<Int, Int>): FormTask {
        val field = ItemsField("Món", MENU.map { it.item }, List(MENU.size) { amounts[it] ?: 0 }, max = 5)
        return FormTask(speech, meaning, listOf(field))
    }

    fun food(level: Int, random: Random): FormTask {
        if (level >= 4) return politeFood(random)
        val picks = MENU.indices.shuffled(random).take(dishCount(level, random))
        val amounts = picks.associateWith { 1 + random.nextInt(if (level == 1) 3 else 4) }.toMutableMap()
        fun name(i: Int) = MENU[i].item.name
        fun count(i: Int) = TSU[amounts.getValue(i)]
        val opening = listOf("", "すみません、", "えっと、", "あのう、").pick(random)
        val listed = picks.joinToString("と、") { "${name(it)}を${count(it)}" }
        val body = if (picks.size == 1) {
            val i = picks[0]
            listOf(
                "${listed}ください。",
                "${listed}お願{ねが}いします。",
                "${name(i)}、${count(i)}もらえますか。",
                "${name(i)}を${count(i)}いただけますか。",
            ).pick(random)
        } else {
            listOf(
                "${listed}ください。",
                "${listed}お願{ねが}いします。",
                "${listed}もらえますか。",
                picks.joinToString("、") { "${name(it)}が${count(it)}" } + "でお願{ねが}いします。",
                "まず${name(picks[0])}を${count(picks[0])}。それから、" +
                    picks.drop(1).joinToString("と、") { "${name(it)}も${count(it)}" } + "ください。",
            ).pick(random)
        }
        var speech = opening + body
        var meaning = "Cho tôi " + picks.joinToString(" và ") { "${amounts.getValue(it)} ${MENU[it].vi}" } + "."
        if (level == 3) {
            val k = picks.pick(random)
            val vi = MENU[k].vi
            val current = amounts.getValue(k)
            val kind = buildList {
                add(0)
                if (current <= 3) add(1)
                if (current >= 2) add(2)
                if (picks.size >= 2) add(3)
            }.pick(random)
            when (kind) {
                0 -> {
                    val changed = (1..5).filter { it != current }.pick(random)
                    speech += "あ、やっぱり${name(k)}は${TSU[changed]}にしてください。"
                    meaning += " À, $vi đổi thành $changed nhé."
                    amounts[k] = changed
                }
                1 -> {
                    val more = 1 + random.nextInt(2)
                    speech += "あ、すみません、${name(k)}をもう${TSU[more]}追加{ついか}してください。"
                    meaning += " À xin lỗi, thêm $more $vi nữa."
                    amounts[k] = current + more
                }
                2 -> {
                    speech += "あ、${name(k)}は一{ひと}つ減{へ}らしてもらえますか。"
                    meaning += " À, bớt cho tôi 1 $vi."
                    amounts[k] = current - 1
                }
                else -> {
                    speech += "あ、ごめんなさい、${name(k)}はキャンセルでお願{ねが}いします。"
                    meaning += " À xin lỗi, bỏ $vi đi."
                    amounts[k] = 0
                }
            }
        }
        return order(speech, meaning, amounts)
    }

    private fun politeFood(random: Random): FormTask {
        val (a, b, c) = MENU.indices.shuffled(random).take(3)
        fun name(i: Int) = MENU[i].item.name
        fun vi(i: Int) = MENU[i].vi
        val opening = listOf("お忙{いそが}しいところすみません。", "恐{おそ}れ入{い}ります。", "注文{ちゅうもん}、よろしいでしょうか。").pick(random)
        val n = 2 + random.nextInt(3)
        val m = 1 + random.nextInt(3)
        return when (random.nextInt(4)) {
            0 -> order(
                "$opening${name(a)}を${TSU[n]}と、${name(b)}を${TSU[m]}お願{ねが}いできますでしょうか。" +
                    "あ、連{つ}れが一人{ひとり}来{こ}られなくなったので、${name(a)}は一{ひと}つ減{へ}らしてください。",
                "Cho tôi $n ${vi(a)} và $m ${vi(b)}. À, một người đi cùng không đến được nên bớt 1 ${vi(a)}.",
                mapOf(a to n - 1, b to m),
            )
            1 -> order(
                "$opening${name(b)}を${TSU[m]}お願{ねが}いいたします。それから、${name(a)}は、" +
                    "${name(b)}より一{ひと}つ多{おお}くしていただけると助{たす}かります。",
                "Cho tôi $m ${vi(b)}. Còn ${vi(a)} thì lấy nhiều hơn ${vi(b)} một cái.",
                mapOf(a to m + 1, b to m),
            )
            2 -> order(
                "${opening}先{さき}ほど${name(a)}を${TSU[n]}と${name(b)}を${TSU[m]}とお願{ねが}いしたんですが、" +
                    "${name(b)}はやめて、同{おな}じ数{かず}だけ${name(c)}に変{か}えていただけますか。",
                "Lúc nãy tôi gọi $n ${vi(a)} và $m ${vi(b)}, nhờ bỏ ${vi(b)}, đổi sang ${vi(c)} với số lượng y hệt.",
                mapOf(a to n, c to m),
            )
            else -> order(
                "$opening${name(a)}と${name(b)}を、それぞれ${TSU[n]}ずつお願{ねが}いします。" +
                    "${name(c)}は一{ひと}つだけで結構{けっこう}です。",
                "Cho tôi ${vi(a)} và ${vi(b)}, mỗi loại $n. Riêng ${vi(c)} chỉ 1 thôi.",
                mapOf(a to n, b to n, c to 1),
            )
        }
    }

    // ---------- Cửa hàng tiện lợi ----------

    private val MONEY = listOf(
        TownMoney(1, "1円", false), TownMoney(5, "5円", false), TownMoney(10, "10円", false),
        TownMoney(50, "50円", false), TownMoney(100, "100円", false), TownMoney(500, "500円", false),
        TownMoney(1000, "1000円", true), TownMoney(5000, "5000円", true),
    )

    private data class Goods(val name: String, val price: Int, val vi: String)

    private val GOODS = listOf(
        Goods("お茶{ちゃ}", 150, "trà"), Goods("おにぎり", 130, "cơm nắm"), Goods("パン", 220, "bánh mì"),
        Goods("お弁当{べんとう}", 480, "cơm hộp"), Goods("牛乳{ぎゅうにゅう}", 198, "sữa"), Goods("アイス", 165, "kem"),
        Goods("雑誌{ざっし}", 580, "tạp chí"), Goods("電池{でんち}", 398, "pin"),
    )

    /** Giá tròn trăm để giảm theo phần mười vẫn ra số nguyên. */
    private val SALE_GOODS = listOf(
        Goods("お弁当{べんとう}", 600, "cơm hộp"), Goods("雑誌{ざっし}", 800, "tạp chí"), Goods("傘{かさ}", 700, "ô"),
        Goods("お菓子{かし}", 300, "bánh kẹo"), Goods("ワイン", 1500, "rượu vang"), Goods("電池{でんち}", 400, "pin"),
    )

    private fun cashier(speech: String, meaning: String, amount: Int, level: Int) = PayTask(
        speech, meaning, amount, MONEY, TownCurrency.YEN,
        when {
            level == 1 -> "Trả đúng số tiền nhân viên nói."
            level >= 3 -> "Tính cả số lượng, giảm giá, phụ phí rồi trả đúng tổng."
            else -> "Cộng giá các món rồi trả đúng tổng."
        },
    )

    fun pay(level: Int, random: Random): PayTask {
        if (level == 1) {
            val amount = (10 + random.nextInt(90)) * 10
            val speech = listOf(
                "全部{ぜんぶ}で${amount}円{えん}です。",
                "お会計{かいけい}は${amount}円{えん}になります。",
                "合計{ごうけい}で${amount}円{えん}でございます。",
                "${amount}円{えん}、お願{ねが}いします。",
            ).pick(random)
            return cashier(speech, "Tổng cộng $amount yên.", amount, level)
        }
        if (level >= 4) return politePay(random)
        val (a, b) = GOODS.shuffled(random).take(2)
        val sum = a.price + b.price
        val pair = "${a.name}が${a.price}円{えん}、${b.name}が${b.price}円{えん}"
        val pairVi = "${a.vi} ${a.price} yên, ${b.vi} ${b.price} yên"
        if (level == 2) {
            val speech = listOf(
                "${pair}です。",
                "${a.name}は${a.price}円{えん}で、${b.name}は${b.price}円{えん}になります。",
                "こちら、${pair}ですね。",
                "${pair}、合{あ}わせてお会計{かいけい}いたします。",
            ).pick(random)
            return cashier(speech, "$pairVi. (Tổng $sum yên)", sum, level)
        }
        return when (random.nextInt(3)) {
            0 -> {
                val total = a.price * 2 + b.price
                cashier(
                    "${a.name}は一{ひと}つ${a.price}円{えん}で、二{ふた}つですね。それと、${b.name}が${b.price}円{えん}です。",
                    "${a.vi} mỗi cái ${a.price} yên, lấy 2 cái; thêm ${b.vi} ${b.price} yên. (Tổng $total yên)",
                    total, level,
                )
            }
            1 -> cashier(
                "${pair}ですが、今{いま}、合計{ごうけい}から50円{えん}引{び}きになります。",
                "$pairVi, hiện được giảm 50 yên trên tổng. (Còn ${sum - 50} yên)",
                sum - 50, level,
            )
            else -> cashier(
                "${pair}です。レジ袋{ぶくろ}をお付{つ}けしますので、5円{えん}いただきます。",
                "$pairVi. Kèm túi nilon nên thu thêm 5 yên. (Tổng ${sum + 5} yên)",
                sum + 5, level,
            )
        }
    }

    private fun politePay(random: Random): PayTask {
        val (a, b) = SALE_GOODS.shuffled(random).take(2)
        val sum = a.price + b.price
        return when (random.nextInt(4)) {
            0 -> {
                val tenths = 1 + random.nextInt(3)
                val rate = listOf("", "一割{いちわり}", "二割{にわり}", "三割{さんわり}")[tenths]
                val total = a.price * (10 - tenths) / 10 + b.price
                cashier(
                    "${a.name}は定価{ていか}${a.price}円{えん}のところ、本日{ほんじつ}は${rate}引{び}きとなっております。" +
                        "${b.name}は${b.price}円{えん}でございます。",
                    "${a.vi} giá gốc ${a.price} yên, hôm nay giảm ${tenths * 10}%. ${b.vi} ${b.price} yên. (Tổng $total yên)",
                    total, 4,
                )
            }
            1 -> cashier(
                "${a.name}が${a.price}円{えん}、${b.name}が${b.price}円{えん}でございます。" +
                    "二点{にてん}お買{か}い上{あ}げですので、合計{ごうけい}から百円{ひゃくえん}お値引{ねび}きいたします。",
                "${a.vi} ${a.price} yên, ${b.vi} ${b.price} yên. Mua 2 món nên được bớt 100 yên trên tổng. (Còn ${sum - 100} yên)",
                sum - 100, 4,
            )
            2 -> cashier(
                "${a.name}は${a.price}円{えん}ですが、閉店{へいてん}前{まえ}ですので半額{はんがく}にさせていただきます。" +
                    "${b.name}は${b.price}円{えん}で、割引{わりびき}の対象外{たいしょうがい}でございます。",
                "${a.vi} ${a.price} yên nhưng sắp đóng cửa nên còn nửa giá. ${b.vi} ${b.price} yên, không được giảm. " +
                    "(Tổng ${a.price / 2 + b.price} yên)",
                a.price / 2 + b.price, 4,
            )
            else -> cashier(
                "お会計{かいけい}は${sum}円{えん}でございますが、こちらのクーポンで五十円{ごじゅうえん}引{び}きとなります。" +
                    "それから、レジ袋{ぶくろ}代{だい}を五円{ごえん}頂戴{ちょうだい}いたします。",
                "Tổng $sum yên, phiếu giảm giá bớt 50 yên, thu thêm 5 yên tiền túi. (Còn ${sum - 45} yên)",
                sum - 45, 4,
            )
        }
    }

    // ---------- Nhà ga ----------

    private val STATIONS = listOf(
        "東京{とうきょう}" to "Tokyo", "京都{きょうと}" to "Kyoto", "大阪{おおさか}" to "Osaka",
        "名古屋{なごや}" to "Nagoya", "横浜{よこはま}" to "Yokohama", "神戸{こうべ}" to "Kobe",
    )

    fun station(level: Int, random: Random): FormTask {
        val dest = random.nextInt(STATIONS.size)
        var adults = 1 + random.nextInt(3)
        val children = when (level) {
            1 -> 0
            2 -> 1 + random.nextInt(2)
            else -> random.nextInt(3)
        }
        var roundTrip = random.nextBoolean()
        var reserved = random.nextBoolean()
        val (station, stationVi) = STATIONS[dest]
        val kids = if (children > 0) "と子供{こども}${MAI[children]}" else ""
        val kidsVi = if (children > 0) " và $children trẻ em" else ""
        val speech: String
        val meaning: String
        when {
            level == 1 -> {
                speech = listOf(
                    "${station}まで、大人{おとな}${MAI[adults]}お願{ねが}いします。",
                    "${station}行{ゆ}きの切符{きっぷ}を${MAI[adults]}ください。",
                    "すみません、${station}まで${MAI[adults]}、大人{おとな}です。",
                    "${station}に行{い}きたいんですが、切符{きっぷ}を${MAI[adults]}お願{ねが}いします。",
                ).pick(random)
                meaning = "Cho tôi $adults vé người lớn đi $stationVi."
            }
            level == 2 -> {
                speech = listOf(
                    "${station}まで、大人{おとな}${MAI[adults]}${kids}お願{ねが}いします。",
                    "${station}行{ゆ}きを、大人{おとな}${MAI[adults]}${kids}ください。",
                    "大人{おとな}${MAI[adults]}${kids}で、行{い}き先{さき}は${station}です。",
                ).pick(random)
                meaning = "Cho tôi vé đi $stationVi: $adults người lớn$kidsVi."
            }
            level == 3 -> {
                val wrong = STATIONS.indices.filter { it != dest }.pick(random)
                val people = "大人{おとな}${MAI[adults]}${kids}"
                val peopleVi = "$adults người lớn$kidsVi"
                when (random.nextInt(4)) {
                    0 -> {
                        speech = "${station}まで、" + (if (roundTrip) "往復{おうふく}で、" else "片道{かたみち}で、") + "${people}お願{ねが}いします。"
                        meaning = "Cho tôi vé đi $stationVi, ${if (roundTrip) "khứ hồi" else "một chiều"}: $peopleVi."
                    }
                    1 -> {
                        roundTrip = false
                        speech = "${station}まで${people}お願{ねが}いします。帰{かえ}りの分{ぶん}は要{い}りません。"
                        meaning = "Cho tôi vé đi $stationVi: $peopleVi. Không cần vé về."
                    }
                    2 -> {
                        roundTrip = true
                        speech = "${station}まで${people}お願{ねが}いします。また戻{もど}ってくるので、帰{かえ}りの切符{きっぷ}も一緒{いっしょ}にください。"
                        meaning = "Cho tôi vé đi $stationVi: $peopleVi. Tôi còn quay lại nên lấy luôn vé về."
                    }
                    else -> {
                        speech = "${STATIONS[wrong].first}まで${people}、あ、すみません、${station}の間違{まちが}いでした。" +
                            (if (roundTrip) "往復{おうふく}でお願{ねが}いします。" else "片道{かたみち}でお願{ねが}いします。")
                        meaning = "$peopleVi đi ${STATIONS[wrong].second}... xin lỗi, tôi nhầm, đi $stationVi. " +
                            if (roundTrip) "Vé khứ hồi." else "Vé một chiều."
                    }
                }
            }
            else -> {
                val trip = if (roundTrip) "往復{おうふく}" else "片道{かたみち}"
                val tripVi = if (roundTrip) "khứ hồi" else "một chiều"
                val seat = if (reserved) "席{せき}は指定{してい}していただけるとありがたいです。" else "指定席{していせき}でなくて構{かま}いません。"
                val seatVi = if (reserved) "Được ghế chỉ định thì tốt." else "Không cần ghế chỉ định."
                when (random.nextInt(3)) {
                    0 -> {
                        speech = "お手数{てすう}ですが、${station}までの${trip}切符{きっぷ}を、大人{おとな}${MAI[adults]}${kids}お願{ねが}いできますでしょうか。$seat"
                        meaning = "Phiền bạn cho tôi vé $tripVi đi $stationVi: $adults người lớn$kidsVi. $seatVi"
                    }
                    1 -> {
                        val planned = 2 + random.nextInt(3)
                        adults = planned - 1
                        speech = "${station}まで大人{おとな}${MAI[planned]}の予定{よてい}だったんですが、一人{ひとり}都合{つごう}が悪{わる}くなりまして。" +
                            "残{のこ}りの人数{にんずう}分{ぶん}${kids}を、${trip}でお願{ねが}いします。$seat"
                        meaning = "Định mua $planned vé người lớn đi $stationVi nhưng một người bận. Lấy cho số người còn lại" +
                            "$kidsVi, vé $tripVi. $seatVi"
                    }
                    else -> {
                        reserved = false
                        speech = "${station}までの切符{きっぷ}を大人{おとな}${MAI[adults]}${kids}、${trip}でいただきたいのですが。" +
                            "指定席{していせき}は料金{りょうきん}がかかるそうなので、自由席{じゆうせき}で結構{けっこう}です。"
                        meaning = "Cho tôi vé $tripVi đi $stationVi: $adults người lớn$kidsVi. Ghế chỉ định tốn thêm phí " +
                            "nên lấy ghế tự do là được."
                    }
                }
            }
        }
        val fields = buildList {
            add(ChoiceField("Ga đến", STATIONS.map { it.first }, dest))
            add(CountField("Người lớn", adults, max = 4))
            if (level >= 2) add(CountField("Trẻ em", children, max = 4))
            if (level >= 3) add(ChoiceField("Loại vé", listOf("片道{かたみち}", "往復{おうふく}"), if (roundTrip) 1 else 0))
            if (level >= 4) add(ChoiceField("Chỗ ngồi", listOf("指定席{していせき}", "自由席{じゆうせき}"), if (reserved) 0 else 1))
        }
        return FormTask(speech, meaning, fields)
    }

    // ---------- Tiệm quần áo ----------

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
    private val CLOTHES_REQUESTS = listOf("試着{しちゃく}", "取{と}り寄{よ}せ", "交換{こうかん}", "返品{へんぴん}")

    fun clothes(level: Int, random: Random): FormTask {
        val item = random.nextInt(CLOTHES.size)
        var color = random.nextInt(COLORS.size)
        var size = random.nextInt(SIZES.size)
        var request = 0
        val name = CLOTHES[item].first
        val nameVi = CLOTHES[item].second
        val (colorName, colorBefore, colorVi) = COLORS[color]
        val speech: String
        val meaning: String
        when (level) {
            1 -> {
                speech = listOf(
                    "$colorBefore${name}はありますか。",
                    "$colorBefore${name}を探{さが}しているんですが。",
                    "すみません、$colorBefore${name}を見{み}せてください。",
                    "$colorBefore${name}がほしいです。",
                ).pick(random)
                meaning = "Tôi muốn tìm $nameVi màu $colorVi."
            }
            2 -> {
                speech = listOf(
                    "$colorBefore${name}の${SIZES[size]}サイズはありますか。",
                    "${name}を探{さが}しています。色{いろ}は${colorName}で、サイズは${SIZES[size]}がいいです。",
                    "この${name}、${SIZES[size]}サイズの${colorName}はありますか。",
                ).pick(random)
                meaning = "Có $nameVi màu $colorVi cỡ ${SIZES[size]} không?"
            }
            3 -> {
                val other = COLORS.indices.filter { it != color }.pick(random)
                val (otherName, _, otherVi) = COLORS[other]
                when (random.nextInt(4)) {
                    0 -> {
                        speech = "$colorBefore${name}の${SIZES[size]}サイズはありますか。あ、やっぱり${otherName}にします。"
                        meaning = "Có $nameVi màu $colorVi cỡ ${SIZES[size]} không? À, thôi lấy màu $otherVi."
                        color = other
                    }
                    1 -> {
                        val tried = random.nextInt(SIZES.size - 1)
                        size = tried + 1
                        speech = "この$colorBefore${name}、${SIZES[tried]}サイズを着{き}てみたんですが、ちょっと小{ちい}さいので、一{ひと}つ上{うえ}のサイズをください。"
                        meaning = "Tôi mặc thử $nameVi $colorVi cỡ ${SIZES[tried]} nhưng hơi chật, cho tôi cỡ lớn hơn một bậc."
                    }
                    2 -> {
                        val tried = 1 + random.nextInt(SIZES.size - 1)
                        size = tried - 1
                        speech = "この$colorBefore${name}の${SIZES[tried]}サイズは大{おお}きすぎるので、一{ひと}つ下{した}のサイズはありますか。"
                        meaning = "$nameVi $colorVi cỡ ${SIZES[tried]} này rộng quá, có cỡ nhỏ hơn một bậc không?"
                    }
                    else -> {
                        speech = "${colorName}もいいけど、汚{よご}れが目立{めだ}ちそうだから、${otherName}の${name}にします。サイズは${SIZES[size]}です。"
                        meaning = "Màu $colorVi cũng được nhưng chắc dễ lộ vết bẩn, nên tôi lấy $nameVi màu $otherVi, cỡ ${SIZES[size]}."
                        color = other
                    }
                }
            }
            else -> {
                request = random.nextInt(CLOTHES_REQUESTS.size)
                when (request) {
                    0 -> {
                        speech = "$colorBefore${name}の${SIZES[size]}サイズなんですが、買{か}う前{まえ}に一度{いちど}着{き}てみてもよろしいですか。"
                        meaning = "$nameVi màu $colorVi cỡ ${SIZES[size]}, trước khi mua tôi mặc thử được không?"
                    }
                    1 -> {
                        speech = "こちらの$colorBefore${name}、${SIZES[size]}サイズが見当{みあ}たらないんですが、他{ほか}の店{みせ}から送{おく}ってもらうことはできますか。"
                        meaning = "Tôi không thấy cỡ ${SIZES[size]} của $nameVi màu $colorVi này, có nhờ cửa hàng khác gửi về được không?"
                    }
                    2 -> {
                        val bought = random.nextInt(SIZES.size - 1)
                        size = bought + 1
                        speech = "先日{せんじつ}こちらで買{か}った$colorBefore${name}なんですが、${SIZES[bought]}だと少{すこ}しきつかったので、" +
                            "一{ひと}つ上{うえ}のサイズに替{か}えていただけないでしょうか。"
                        meaning = "$nameVi màu $colorVi tôi mua hôm trước cỡ ${SIZES[bought]} hơi chật, đổi giúp tôi sang cỡ lớn hơn một bậc được không?"
                    }
                    else -> {
                        speech = "昨日{きのう}買{か}った$colorBefore${name}の${SIZES[size]}サイズなんですが、似{に}たものが家{いえ}にありまして。" +
                            "お金{かね}を返{かえ}していただくことは可能{かのう}でしょうか。"
                        meaning = "$nameVi màu $colorVi cỡ ${SIZES[size]} tôi mua hôm qua, ở nhà đã có cái giống. Tôi được hoàn tiền không?"
                    }
                }
            }
        }
        val fields = buildList {
            add(ChoiceField("Món", CLOTHES.map { it.first }, item))
            add(ChoiceField("Màu", COLORS.map { it.first }, color))
            if (level >= 2) add(ChoiceField("Cỡ", SIZES, size))
            if (level >= 4) add(ChoiceField("Khách muốn", CLOTHES_REQUESTS, request))
        }
        return FormTask(speech, meaning, fields)
    }

    // ---------- Hiệu thuốc ----------

    private val MEDICINES = listOf(
        "頭痛薬{ずつうやく}", "風邪薬{かぜぐすり}", "胃腸薬{いちょうやく}", "目薬{めぐすり}", "湿布{しっぷ}", "かゆみ止{ど}め",
    )

    private val BOXES = listOf("", "一箱{ひとはこ}", "二箱{ふたはこ}", "三箱{さんぱこ}")

    /** Triệu chứng đơn giản (cấp 1, 2) và nghĩa tiếng Việt, theo thứ tự [MEDICINES]. */
    private val SYMPTOMS = listOf(
        listOf(
            "頭{あたま}が痛{いた}いんです。" to "Tôi bị đau đầu.",
            "朝{あさ}から頭{あたま}がずきずきします。" to "Từ sáng đầu tôi cứ đau nhói.",
            "頭痛{ずつう}がひどいんです。" to "Tôi đau đầu dữ lắm.",
        ),
        listOf(
            "熱{ねつ}があって、のどが痛{いた}いです。" to "Tôi bị sốt và đau họng.",
            "風邪{かぜ}をひいたみたいで、鼻水{はなみず}が止{と}まりません。" to "Hình như tôi bị cảm, sổ mũi không ngừng.",
            "ゆうべから、せきが出{で}ます。" to "Từ tối qua tôi bị ho.",
        ),
        listOf(
            "お腹{なか}が痛{いた}いんです。" to "Tôi bị đau bụng.",
            "食{た}べ過{す}ぎて、胃{い}の調子{ちょうし}が悪{わる}いです。" to "Tôi ăn quá nhiều, dạ dày khó chịu.",
            "お昼{ひる}を食{た}べてから、胃{い}がむかむかします。" to "Từ lúc ăn trưa xong, dạ dày tôi nôn nao.",
        ),
        listOf(
            "目{め}がかゆくて、赤{あか}くなっています。" to "Mắt tôi ngứa và bị đỏ.",
            "パソコンの見{み}過{す}ぎで、目{め}が疲{つか}れました。" to "Nhìn máy tính nhiều quá nên mắt tôi mỏi.",
            "目{め}が乾{かわ}いて、しょぼしょぼします。" to "Mắt tôi khô và cộm.",
        ),
        listOf(
            "肩{かた}がこって、痛{いた}いです。" to "Vai tôi mỏi cứng và đau.",
            "重{おも}い荷物{にもつ}を持{も}って、腰{こし}が痛{いた}くなりました。" to "Tôi mang đồ nặng nên bị đau lưng.",
            "階段{かいだん}で転{ころ}んで、足首{あしくび}が腫{は}れています。" to "Tôi ngã cầu thang, cổ chân bị sưng.",
        ),
        listOf(
            "虫{むし}に刺{さ}されて、かゆいです。" to "Tôi bị côn trùng đốt, ngứa lắm.",
            "腕{うで}がかゆくて、たまりません。" to "Cánh tay tôi ngứa không chịu nổi.",
            "蚊{か}に刺{さ}されたところがかゆいんです。" to "Chỗ bị muỗi đốt ngứa quá.",
        ),
    )

    /** Kể dài hơn (cấp 3). */
    private val STORIES = listOf(
        listOf(
            "寝不足{ねぶそく}のせいか、頭{あたま}が重{おも}くて、仕事{しごと}に集中{しゅうちゅう}できないんです。" to
                "Chắc do thiếu ngủ, đầu tôi nặng trĩu, không tập trung làm việc được.",
            "さっきから、こめかみのあたりがずきずきして困{こま}っています。" to "Từ nãy vùng thái dương cứ giật giật, khổ quá.",
        ),
        listOf(
            "昨日{きのう}雨{あめ}にぬれたからか、寒気{さむけ}がして、せきも出{で}るんです。" to
                "Chắc do hôm qua dính mưa, tôi ớn lạnh và còn ho.",
            "熱{ねつ}はそれほど高{たか}くないんですが、のどが痛{いた}くて、鼻{はな}も詰{つ}まっています。" to
                "Sốt không cao lắm nhưng đau họng và nghẹt mũi.",
        ),
        listOf(
            "ゆうべお酒{さけ}を飲{の}みすぎたようで、朝{あさ}から胃{い}が痛{いた}いんです。" to
                "Hình như tối qua uống rượu quá chén, từ sáng tôi đau dạ dày.",
            "脂{あぶら}っこいものを食{た}べたら、胃{い}がもたれてしまいました。" to "Ăn đồ nhiều dầu mỡ xong bị đầy bụng khó tiêu.",
        ),
        listOf(
            "一日中{いちにちじゅう}画面{がめん}を見{み}ていたら、目{め}がかすんできました。" to "Nhìn màn hình cả ngày, giờ mắt tôi mờ đi.",
            "花粉{かふん}の季節{きせつ}になると、目{め}がかゆくて我慢{がまん}できないんです。" to
                "Cứ đến mùa phấn hoa là mắt ngứa không chịu nổi.",
        ),
        listOf(
            "久{ひさ}しぶりに運動{うんどう}したら、ふくらはぎが痛{いた}くて歩{ある}きにくいんです。" to
                "Lâu mới vận động, bắp chân đau đến khó đi.",
            "長時間{ちょうじかん}同{おな}じ姿勢{しせい}でいたので、首{くび}から肩{かた}にかけて痛{いた}みます。" to
                "Ngồi một tư thế quá lâu nên đau từ cổ xuống vai.",
        ),
        listOf(
            "庭{にわ}の手入{てい}れをしていたら、あちこち虫{むし}に刺{さ}されてしまいました。" to "Làm vườn xong bị côn trùng đốt khắp nơi.",
            "刺{さ}されたところをかいてしまって、赤{あか}くなっています。" to "Tôi lỡ gãi chỗ bị đốt, giờ đỏ lên.",
        ),
    )

    /** Nói vòng, có triệu chứng bị phủ định để gây nhiễu (cấp 4). */
    private val COMPLAINTS = listOf(
        listOf(
            "熱{ねつ}もせきもないんですが、締{し}め付{つ}けられるような痛{いた}みが頭{あたま}に続{つづ}いていまして。" to
                "Không sốt cũng không ho, nhưng đầu cứ đau như bị siết.",
            "風邪{かぜ}ではないと思{おも}うんですが、考{かんが}え事{ごと}をするだけで頭{あたま}に響{ひび}くんです。" to
                "Tôi nghĩ không phải cảm, nhưng chỉ nghĩ ngợi thôi đầu cũng nhói.",
        ),
        listOf(
            "頭痛{ずつう}はたいしたことないんですが、くしゃみと鼻水{はなみず}が止{と}まらず、体{からだ}もだるくて。" to
                "Đau đầu thì không đáng kể, nhưng hắt hơi sổ mũi liên tục, người cũng rã rời.",
            "お腹{なか}の調子{ちょうし}は問題{もんだい}ないんですが、寒気{さむけ}がして、声{こえ}も出{で}にくくなってきまして。" to
                "Bụng dạ không sao, nhưng tôi ớn lạnh, giọng cũng khàn dần.",
        ),
        listOf(
            "風邪{かぜ}ではなさそうなんですが、食事{しょくじ}をするたびに胃{い}のあたりがしくしく痛{いた}むんです。" to
                "Có vẻ không phải cảm, nhưng cứ ăn vào là vùng dạ dày đau âm ỉ.",
            "熱{ねつ}はないんですけど、このところ食欲{しょくよく}がなくて、胸{むね}やけが続{つづ}いているんです。" to
                "Không sốt, nhưng dạo này chán ăn và cứ ợ nóng.",
        ),
        listOf(
            "頭{あたま}が痛{いた}いわけではないんですが、細{こま}かい字{じ}を見{み}続{つづ}けたせいか、目{め}の奥{おく}が重{おも}くて。" to
                "Không phải đau đầu, chắc do nhìn chữ nhỏ lâu quá nên sâu trong mắt nặng trĩu.",
            "鼻{はな}は何{なん}ともないんですが、目{め}だけがごろごろして、涙{なみだ}が出{で}てくるんです。" to
                "Mũi không sao, chỉ có mắt cộm và chảy nước mắt.",
        ),
        listOf(
            "虫{むし}に刺{さ}されたわけではないんですが、ひねった手首{てくび}が腫{は}れて、熱{ねつ}を持{も}っているんです。" to
                "Không phải bị đốt đâu, cổ tay bị trẹo sưng và nóng lên.",
            "風邪{かぜ}の関節痛{かんせつつう}とは違{ちが}って、ぶつけた膝{ひざ}がまだずきずきするんです。" to
                "Không phải đau khớp do cảm, mà đầu gối bị va đập vẫn còn nhức.",
        ),
        listOf(
            "ひねったとか打{う}ったとかではないんですが、足{あし}が赤{あか}くなって、かゆみがなかなか引{ひ}かないんです。" to
                "Không phải trẹo hay va đập, mà chân đỏ lên, ngứa mãi không hết.",
            "痛{いた}みは特{とく}にないんですが、首{くび}の後{うし}ろがむずむずして、ついかいてしまうんです。" to
                "Không đau gì, nhưng sau gáy râm ran, cứ muốn gãi.",
        ),
    )

    fun pharmacy(level: Int, random: Random): FormTask {
        val medicine = random.nextInt(MEDICINES.size)
        val bank = when {
            level >= 4 -> COMPLAINTS
            level == 3 -> STORIES
            else -> SYMPTOMS
        }
        val (symptom, symptomVi) = bank[medicine].pick(random)
        val boxes = 1 + random.nextInt(3)
        var user = 0
        var speech = symptom
        var meaning = symptomVi
        when {
            level == 2 -> {
                speech += listOf("薬{くすり}を${TSU[boxes]}ください。", "お薬{くすり}、${TSU[boxes]}お願{ねが}いします。").pick(random)
                meaning += " Cho tôi $boxes hộp thuốc."
            }
            level == 3 -> {
                speech += listOf(
                    "よく効{き}く薬{くすり}を${BOXES[boxes]}ください。",
                    "何{なに}かいい薬{くすり}はありませんか。${BOXES[boxes]}ほしいんですが。",
                ).pick(random)
                meaning += " Cho tôi $boxes hộp thuốc."
            }
            level >= 4 -> {
                user = random.nextInt(3)
                val who = listOf(
                    "自分{じぶん}で使{つか}うものを探{さが}しています。" to "Tôi mua cho mình. ",
                    "子供{こども}に使{つか}うものを探{さが}しています。" to "Chuyện là con tôi. ",
                    "実{じつ}は私{わたし}ではなく、母{はは}のことなんです。" to "Tôi đi mua thay mẹ. ",
                )[user]
                speech = who.first + symptom + listOf(
                    "念{ねん}のため、${BOXES[boxes]}いただけますか。",
                    "合{あ}いそうなお薬{くすり}を${BOXES[boxes]}いただけないでしょうか。",
                ).pick(random)
                meaning = who.second + symptomVi + " Cho tôi $boxes hộp thuốc phù hợp."
            }
        }
        val fields = buildList {
            add(ChoiceField("Thuốc", MEDICINES, medicine))
            if (level >= 2) add(CountField("Số hộp", boxes, max = 3))
            if (level >= 4) add(ChoiceField("Ai dùng", listOf("本人{ほんにん}", "子供{こども}", "親{おや}"), user))
        }
        return FormTask(speech, meaning, fields)
    }

    // ---------- Khách sạn ----------

    private val ROOMS = listOf("シングル" to "phòng đơn", "ダブル" to "phòng đôi (một giường lớn)", "ツイン" to "phòng hai giường")
    private val NIGHTS = listOf("一泊{いっぱく}", "二泊{にはく}", "三泊{さんぱく}", "四泊{よんはく}", "五泊{ごはく}")
    private val DATES = listOf(
        "三日{みっか}", "四日{よっか}", "五日{いつか}", "六日{むいか}", "七日{なのか}", "八日{ようか}", "九日{ここのか}", "十日{とおか}",
    )
    private val EXTRAS = listOf(
        "早{はや}めのチェックイン", "遅{おそ}いチェックアウト", "荷物{にもつ}の預{あず}かり", "タクシーの手配{てはい}",
    )

    /** Cách nói yêu cầu thêm (cấp 4), theo thứ tự [EXTRAS]. */
    private val EXTRA_REQUESTS = listOf(
        "それから、チェックインの時間{じかん}より早{はや}く着{つ}きそうなんですが、お部屋{へや}に入{はい}れますでしょうか。" to
            "Tôi có vẻ đến sớm hơn giờ nhận phòng, vào phòng được không?",
        "それから、最終日{さいしゅうび}は午後{ごご}まで仕事{しごと}がありまして、お昼{ひる}過{す}ぎまで部屋{へや}を使{つか}わせていただけないでしょうか。" to
            "Ngày cuối tôi làm việc tới chiều, cho dùng phòng đến quá trưa được không?",
        "それから、チェックアウトの後{あと}、夕方{ゆうがた}までかばんを置{お}かせていただけると助{たす}かります。" to
            "Trả phòng rồi, cho tôi gửi túi đến chiều tối thì tốt quá.",
        "それから、帰{かえ}る日{ひ}は朝{あさ}早{はや}い便{びん}に乗{の}るので、車{くるま}を呼{よ}んでいただくことはできますか。" to
            "Hôm về tôi bay chuyến sớm, gọi xe giúp tôi được không?",
    )

    fun hotel(level: Int, random: Random): FormTask {
        val room = random.nextInt(ROOMS.size)
        var nights = random.nextInt(NIGHTS.size)
        val smoking = random.nextInt(4) == 0
        var breakfast = random.nextBoolean()
        var extra = 0
        val (roomName, roomVi) = ROOMS[room]
        val smokeVi = if (smoking) "được hút thuốc" else "không hút thuốc"
        var speech: String
        var meaning: String
        when {
            level == 1 -> {
                speech = listOf(
                    "${roomName}の部屋{へや}を${NIGHTS[nights]}お願{ねが}いします。",
                    "${NIGHTS[nights]}で、${roomName}は空{あ}いていますか。",
                    "${roomName}を${NIGHTS[nights]}予約{よやく}したいんですが。",
                    "すみません、${NIGHTS[nights]}、${roomName}で泊{と}まりたいです。",
                ).pick(random)
                meaning = "Cho tôi $roomVi, ${nights + 1} đêm."
            }
            level == 2 -> {
                val smokePart = if (smoking) "喫煙{きつえん}の" else "禁煙{きんえん}の"
                val habit = if (smoking) "たばこを吸{す}うので、吸{す}える部屋{へや}がいいです。" else "たばこは吸{す}わないので、禁煙{きんえん}でお願{ねが}いします。"
                speech = listOf(
                    "$smokePart${roomName}の部屋{へや}を${NIGHTS[nights]}お願{ねが}いします。",
                    "${roomName}を${NIGHTS[nights]}お願{ねが}いします。$habit",
                ).pick(random)
                meaning = "Cho tôi $roomVi $smokeVi, ${nights + 1} đêm."
            }
            level == 3 -> {
                val smokePart = if (smoking) "喫煙{きつえん}の" else "禁煙{きんえん}の"
                val food = if (breakfast) {
                    listOf("朝食{ちょうしょく}も付{つ}けてください。", "朝{あさ}ご飯{はん}もホテルで食{た}べたいです。").pick(random)
                } else {
                    listOf("朝食{ちょうしょく}はいりません。", "朝{あさ}は外{そと}で食{た}べるので、食事{しょくじ}なしでいいです。").pick(random)
                }
                val breakfastVi = if (breakfast) "Kèm bữa sáng." else "Không cần bữa sáng."
                if (nights < NIGHTS.size - 1 && random.nextBoolean()) {
                    val first = nights
                    nights += 1
                    speech = "$smokePart${roomName}を${NIGHTS[first]}、あ、すみません、もう一泊{いっぱく}延{の}ばしてください。$food"
                    meaning = "$roomVi $smokeVi ${first + 1} đêm... xin lỗi, cho thêm một đêm nữa. $breakfastVi"
                } else {
                    speech = "$smokePart${roomName}の部屋{へや}を${NIGHTS[nights]}お願{ねが}いします。$food"
                    meaning = "Cho tôi $roomVi $smokeVi, ${nights + 1} đêm. $breakfastVi"
                }
            }
            else -> {
                extra = random.nextInt(EXTRAS.size)
                val from = random.nextInt(DATES.size - nights - 1)
                val smoke = if (smoking) "喫煙{きつえん}できる" else "たばこの匂{にお}いが苦手{にがて}なので、禁煙{きんえん}の"
                val food = if (breakfast) "朝食{ちょうしょく}付{つ}きのプランでお願{ねが}いします。" else "朝{あさ}は出{で}かけてしまうので、素泊{すど}まりで結構{けっこう}です。"
                speech = "予約{よやく}をお願{ねが}いしたいのですが。${DATES[from]}に伺{うかが}って、${DATES[from + nights + 1]}の朝{あさ}に発{た}つ予定{よてい}です。" +
                    "$smoke${roomName}で、$food" + EXTRA_REQUESTS[extra].first
                meaning = "Tôi muốn đặt phòng: đến ngày ${from + 3}, đi sáng ngày ${from + nights + 4}. $roomVi $smokeVi, " +
                    (if (breakfast) "gói kèm bữa sáng. " else "chỉ ngủ, không ăn. ") + EXTRA_REQUESTS[extra].second
            }
        }
        val fields = buildList {
            add(ChoiceField("Loại phòng", ROOMS.map { it.first }, room))
            add(ChoiceField("Số đêm", NIGHTS, nights))
            if (level >= 2) add(ChoiceField("Hút thuốc", listOf("禁煙{きんえん}", "喫煙{きつえん}"), if (smoking) 1 else 0))
            if (level >= 3) add(ChoiceField("Bữa sáng", listOf("朝食{ちょうしょく}付{つ}き", "朝食{ちょうしょく}なし"), if (breakfast) 0 else 1))
            if (level >= 4) add(ChoiceField("Yêu cầu thêm", EXTRAS, extra))
        }
        return FormTask(speech, meaning, fields)
    }
}
