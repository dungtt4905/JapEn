package com.funnylanguage.app.domain

import kotlin.random.Random

/**
 * Câu khách nói ở phố tiếng Anh. Mỗi nơi có nhiều tình huống cho từng cấp: 1 câu ngắn, 2 thêm chi tiết,
 * 3 đổi ý, sửa lại, 4 đoạn dài kiểu bài nghe TOEIC, nói vòng và phải suy ra đáp án.
 */
internal object EnTown {
    private val NUM = listOf("zero", "one", "two", "three", "four", "five")

    /** Món tiếng Anh: số ít (kèm mạo từ) và số nhiều. */
    private data class Thing(val icon: String, val one: String, val many: String, val vi: String) {
        val single get() = one.removePrefix("a ").removePrefix("an ")
        fun phrase(count: Int) = if (count == 1) one else "${NUM[count]} $many"
    }

    private fun joinEnglish(parts: List<String>) = when (parts.size) {
        1 -> parts[0]
        2 -> "${parts[0]} and ${parts[1]}"
        else -> parts.dropLast(1).joinToString(", ") + ", and " + parts.last()
    }

    private fun String.capital() = replaceFirstChar(Char::uppercase)

    private fun items(menu: List<Thing>, label: String, amounts: Map<Int, Int>) = ItemsField(
        label, menu.map { TownItem(it.icon, it.single.capital()) }, List(menu.size) { amounts[it] ?: 0 }, max = 5,
    )

    /** Đổi ý ở cấp 3: đổi số, thêm, bớt một hoặc bỏ hẳn một món. */
    private fun change(menu: List<Thing>, amounts: MutableMap<Int, Int>, random: Random): Pair<String, String> {
        val k = amounts.keys.toList().pick(random)
        val thing = menu[k]
        val current = amounts.getValue(k)
        val kind = buildList {
            add(0)
            if (current <= 3) add(1)
            if (current >= 2) add(2)
            if (amounts.size >= 2) add(3)
        }.pick(random)
        return when (kind) {
            0 -> {
                val changed = (1..5).filter { it != current }.pick(random)
                amounts[k] = changed
                listOf(
                    " Actually, make that ${thing.phrase(changed)}.",
                    " Oh, sorry, I meant ${thing.phrase(changed)}.",
                ).pick(random) to " À, ${thing.vi} đổi thành $changed nhé."
            }
            1 -> {
                val more = 1 + random.nextInt(2)
                amounts[k] = current + more
                " Oh, and could you add ${NUM[more]} more ${if (more == 1) thing.single else thing.many}?" to
                    " À, thêm $more ${thing.vi} nữa nhé."
            }
            2 -> {
                amounts[k] = current - 1
                " Hmm, on second thought, take one ${thing.single} off, please." to " Nghĩ lại thì bớt 1 ${thing.vi} đi."
            }
            else -> {
                amounts[k] = 0
                " Actually, forget the ${if (current == 1) thing.single else thing.many}." to " Thôi bỏ ${thing.vi} đi."
            }
        }
    }

    private fun summary(menu: List<Thing>, amounts: Map<Int, Int>) =
        "Cho tôi " + amounts.entries.joinToString(" và ") { "${it.value} ${menu[it.key].vi}" } + "."

    // ---------- Quán cà phê ----------

    private val CAFE = listOf(
        Thing("☕", "a coffee", "coffees", "cà phê"),
        Thing("🍵", "a tea", "teas", "trà"),
        Thing("🧃", "an orange juice", "orange juices", "nước cam"),
        Thing("🧁", "a muffin", "muffins", "bánh muffin"),
        Thing("🥪", "a sandwich", "sandwiches", "bánh mì kẹp"),
        Thing("🥗", "a salad", "salads", "sa lát"),
    )

    fun food(level: Int, random: Random): FormTask {
        if (level >= 4) return phoneOrder(random)
        val picks = CAFE.indices.shuffled(random).take(dishCount(level, random))
        val amounts = LinkedHashMap<Int, Int>()
        picks.forEach { amounts[it] = 1 + random.nextInt(if (level == 1) 3 else 4) }
        val list = joinEnglish(picks.map { CAFE[it].phrase(amounts.getValue(it)) })
        var speech = listOf(
            "Can I get $list, please?",
            "I'd like $list, please.",
            "Could I have $list, please?",
            "${list.capital()}, please.",
            "I'll have $list, thanks.",
            "Hi there. May I have $list?",
        ).pick(random)
        var meaning = summary(CAFE, amounts)
        if (level == 3) {
            val (said, saidVi) = change(CAFE, amounts, random)
            speech += said
            meaning += saidVi
        }
        return FormTask(speech, meaning, listOf(items(CAFE, "Món", amounts)))
    }

    private fun phoneOrder(random: Random): FormTask {
        val (a, b, c) = CAFE.indices.shuffled(random).take(3)
        val first = CAFE[a]
        val second = CAFE[b]
        val third = CAFE[c]
        val n = 2 + random.nextInt(3)
        val m = 2 + random.nextInt(2)
        val speech: String
        val meaning: String
        val amounts: Map<Int, Int>
        when (random.nextInt(4)) {
            0 -> {
                speech = "Hi, I'm calling from the accounting office upstairs to order for our two o'clock meeting. " +
                    "We'd like ${first.phrase(n)} and ${second.phrase(m)}. Actually, I just heard that one person won't be " +
                    "able to join us, so please take one ${first.single} off the order. Someone will pick everything up " +
                    "about ten minutes early."
                meaning = "Tôi gọi từ phòng kế toán tầng trên để đặt cho cuộc họp 2 giờ: $n ${first.vi} và $m ${second.vi}. " +
                    "Mới biết có một người không dự được nên bớt 1 ${first.vi}. Sẽ có người đến lấy sớm khoảng 10 phút."
                amounts = mapOf(a to n - 1, b to m)
            }
            1 -> {
                speech = "Good morning. I'd like to place an order for our training session this afternoon. Could we get " +
                    "${second.phrase(m)}? And for the ${first.many}, please make it one more than the number of " +
                    "${second.many}, because our guest speaker is coming too. Thank you so much."
                meaning = "Tôi muốn đặt cho buổi đào tạo chiều nay: $m ${second.vi}. Số ${first.vi} thì nhiều hơn số " +
                    "${second.vi} một cái, vì diễn giả khách mời cũng đến."
                amounts = mapOf(a to m + 1, b to m)
            }
            2 -> {
                speech = "Hello, this is Dana from the third floor. Earlier I asked for ${first.phrase(n)} and " +
                    "${second.phrase(m)}. Unfortunately, our supplier meeting has changed, so we won't need the " +
                    "${second.many} anymore. Could you send the same number of ${third.many} instead? Everything else " +
                    "stays as it is."
                meaning = "Dana ở tầng 3 đây. Lúc nãy tôi đặt $n ${first.vi} và $m ${second.vi}. Cuộc họp đổi nên không cần " +
                    "${second.vi} nữa, gửi ${third.vi} với số lượng y hệt. Còn lại giữ nguyên."
                amounts = mapOf(a to n, c to m)
            }
            else -> {
                speech = "Hi there. We're having a small farewell party this afternoon, so I'd like ${first.phrase(n)} and " +
                    "the same number of ${second.many}. Oh, and just ${third.one} for our manager, who skipped lunch. " +
                    "Please put it all on one bill."
                meaning = "Chiều nay có tiệc chia tay nhỏ: $n ${first.vi} và ${second.vi} cùng số lượng. Thêm đúng 1 " +
                    "${third.vi} cho sếp vì bỏ bữa trưa. Tính chung một hóa đơn."
                amounts = mapOf(a to n, b to n, c to 1)
            }
        }
        return FormTask(speech, meaning, listOf(items(CAFE, "Món", amounts)))
    }

    // ---------- Cửa hàng ----------

    private val MONEY = listOf(
        TownMoney(1, "1¢", false), TownMoney(5, "5¢", false), TownMoney(10, "10¢", false), TownMoney(25, "25¢", false),
        TownMoney(100, "$1", true), TownMoney(500, "$5", true), TownMoney(1000, "$10", true), TownMoney(2000, "$20", true),
    )

    private data class Goods(val one: String, val many: String, val price: Int, val vi: String)

    private val GOODS = listOf(
        Goods("coffee", "coffees", 350, "cà phê"), Goods("muffin", "muffins", 225, "bánh muffin"),
        Goods("notebook", "notebooks", 480, "quyển sổ"), Goods("sandwich", "sandwiches", 625, "bánh mì kẹp"),
        Goods("bottle of water", "bottles of water", 150, "chai nước"), Goods("pack of gum", "packs of gum", 99, "gói kẹo cao su"),
        Goods("magazine", "magazines", 595, "tạp chí"), Goods("pack of batteries", "packs of batteries", 799, "vỉ pin"),
    )

    /** Giá tròn đô để giảm theo phần trăm vẫn ra số xu nguyên. */
    private val SALE_GOODS = listOf(
        Goods("umbrella", "umbrellas", 1200, "ô"), Goods("desk lamp", "desk lamps", 2000, "đèn bàn"),
        Goods("water bottle", "water bottles", 800, "bình nước"), Goods("planner", "planners", 1000, "sổ kế hoạch"),
        Goods("phone case", "phone cases", 1400, "ốp điện thoại"), Goods("T-shirt", "T-shirts", 1600, "áo phông"),
    )

    private fun dollars(cents: Int) = TownCurrency.USD.format(cents)
    private fun viDollars(cents: Int) = "${cents / 100},${(cents % 100).toString().padStart(2, '0')} đô"

    private fun cashier(speech: String, meaning: String, amount: Int, level: Int) = PayTask(
        speech, meaning, amount, MONEY, TownCurrency.USD,
        when {
            level == 1 -> "Trả đúng số tiền nhân viên nói."
            level >= 3 -> "Tính cả số lượng, giảm giá, phụ phí rồi trả đúng tổng."
            else -> "Cộng giá các món rồi trả đúng tổng."
        },
    )

    fun pay(level: Int, random: Random): PayTask {
        if (level == 1) {
            val amount = (1 + random.nextInt(19)) * 100 + random.nextInt(20) * 5
            val price = dollars(amount)
            val speech = listOf(
                "That'll be $price, please.", "Your total is $price.", "That comes to $price.",
                "It's $price altogether.", "You owe $price today.", "All right, that's $price.",
            ).pick(random)
            return cashier(speech, "Tổng cộng ${viDollars(amount)}.", amount, level)
        }
        if (level >= 4) return longReceipt(random)
        val (a, b) = GOODS.shuffled(random).take(2)
        val sum = a.price + b.price
        val pa = dollars(a.price)
        val pb = dollars(b.price)
        val pairVi = "${a.vi} ${viDollars(a.price)}, ${b.vi} ${viDollars(b.price)}"
        if (level == 2) {
            val speech = listOf(
                "The ${a.one} is $pa and the ${b.one} is $pb.",
                "That's $pa for the ${a.one} and $pb for the ${b.one}.",
                "You've got the ${a.one} for $pa and the ${b.one} for $pb.",
                "Let's see. The ${a.one} costs $pa, and the ${b.one} costs $pb.",
            ).pick(random)
            return cashier(speech, "$pairVi. (Tổng ${viDollars(sum)})", sum, level)
        }
        return when (random.nextInt(3)) {
            0 -> {
                val total = a.price * 2 + b.price
                cashier(
                    "So that's two ${a.many} at $pa each, plus the ${b.one} for $pb.",
                    "2 ${a.vi}, mỗi cái ${viDollars(a.price)}, thêm ${b.vi} ${viDollars(b.price)}. (Tổng ${viDollars(total)})",
                    total, level,
                )
            }
            1 -> cashier(
                "The ${a.one} is $pa and the ${b.one} is $pb, but I'll take fifty cents off the total.",
                "$pairVi, được bớt 0,50 đô trên tổng. (Còn ${viDollars(sum - 50)})",
                sum - 50, level,
            )
            else -> cashier(
                "That's $pa for the ${a.one} and $pb for the ${b.one}, plus a ten-cent charge for the bag.",
                "$pairVi, thêm 0,10 đô tiền túi. (Tổng ${viDollars(sum + 10)})",
                sum + 10, level,
            )
        }
    }

    private fun longReceipt(random: Random): PayTask {
        val (a, b) = SALE_GOODS.shuffled(random).take(2)
        val sum = a.price + b.price
        val pa = dollars(a.price)
        val pb = dollars(b.price)
        return when (random.nextInt(4)) {
            0 -> {
                val percent = listOf(10, 25, 50).pick(random)
                val total = a.price * (100 - percent) / 100 + b.price
                cashier(
                    "Thanks for shopping with us today. The ${a.one} is normally $pa, but all items in that section are " +
                        "$percent percent off until closing time. The ${b.one} is $pb, and I'm afraid that one isn't part " +
                        "of the sale.",
                    "${a.vi} giá thường ${viDollars(a.price)}, giảm $percent% đến lúc đóng cửa. ${b.vi} ${viDollars(b.price)}, " +
                        "không được giảm. (Tổng ${viDollars(total)})",
                    total, 4,
                )
            }
            1 -> cashier(
                "Okay, so we have the ${a.one} at $pa and the ${b.one} at $pb. Since you're a member of our rewards program, " +
                    "you get two dollars off your total. Oh, and the paper bag is an extra ten cents.",
                "${a.vi} ${viDollars(a.price)}, ${b.vi} ${viDollars(b.price)}. Là thành viên nên bớt 2 đô; túi giấy thêm " +
                    "0,10 đô. (Còn ${viDollars(sum - 190)})",
                sum - 190, 4,
            )
            2 -> cashier(
                "Good news. We're running a buy-one-get-one-free offer on ${a.many} this week, so even though you've " +
                    "picked up two, you'll only pay for one at $pa. The ${b.one} is $pb as marked.",
                "Tuần này ${a.vi} mua 1 tặng 1, lấy 2 nhưng chỉ trả 1 cái ${viDollars(a.price)}. ${b.vi} giá niêm yết " +
                    "${viDollars(b.price)}. (Tổng ${viDollars(sum)})",
                sum, 4,
            )
            else -> cashier(
                "Your total comes to ${dollars(sum + b.price)}. Hmm, wait a moment. It looks like I scanned the ${b.one}, " +
                    "which is $pb, twice. Let me take one of those off for you.",
                "Tổng ${viDollars(sum + b.price)}... khoan, tôi quét ${b.vi} giá ${viDollars(b.price)} hai lần, để tôi trừ " +
                    "một lần. (Còn ${viDollars(sum)})",
                sum, 4,
            )
        }
    }

    // ---------- Sân bay ----------

    private val CITIES = listOf("Chicago", "Boston", "Seattle", "Denver", "Toronto", "Vancouver")
    private val AIR_REQUESTS = listOf("Early boarding", "Extra legroom", "Special meal", "Connection help")

    /** Cách nói yêu cầu (cấp 4), theo thứ tự [AIR_REQUESTS]. */
    private val AIR_REQUEST_LINES = listOf(
        "One more thing: I hurt my knee last week, so I'd appreciate a little extra time getting on the plane." to
            "Thêm nữa: tuần trước tôi đau đầu gối, nên mong có thêm thời gian lúc lên máy bay.",
        "One more thing: I'm rather tall, so if there's a seat with more space in front of it, I'd gladly pay for it." to
            "Thêm nữa: tôi khá cao, nếu có ghế rộng chỗ để chân hơn thì tôi sẵn lòng trả thêm.",
        "One more thing: I don't eat meat, and I completely forgot to mention that when I booked." to
            "Thêm nữa: tôi không ăn thịt mà lúc đặt vé quên báo.",
        "One more thing: I only have forty minutes to catch my next flight, so could you tell me where to go when we land?" to
            "Thêm nữa: tôi chỉ có 40 phút để nối chuyến, hạ cánh thì tôi phải đi đâu?",
    )

    private fun seat(aisle: Boolean) = if (aisle) "an aisle" else "a window"
    private fun seatVi(aisle: Boolean) = if (aisle) "cạnh lối đi" else "cạnh cửa sổ"
    private fun bagCount(bags: Int) = "${NUM[bags]} ${if (bags == 1) "bag" else "bags"}"

    fun airport(level: Int, random: Random): FormTask {
        val city = random.nextInt(CITIES.size)
        var aisle = random.nextBoolean()
        var bags = random.nextInt(4)
        var request = 0
        val place = CITIES[city]
        var speech: String
        var meaning: String
        if (level >= 4) {
            request = random.nextInt(AIR_REQUESTS.size)
            val seatLine = if (aisle) {
                "I'll need to get up and walk around quite often, so please don't put me where I'd have to climb over anyone."
            } else {
                "I'm hoping to sleep the whole way, so I'd like somewhere I can lean against the wall and not be disturbed."
            }
            val seatLineVi = if (aisle) {
                "Tôi phải đứng dậy đi lại thường xuyên, đừng xếp tôi chỗ phải bước qua người khác."
            } else {
                "Tôi định ngủ suốt chuyến, nên muốn chỗ tựa được vào thành và không bị làm phiền."
            }
            val (bagLine, bagLineVi) = when (random.nextInt(3)) {
                0 -> {
                    bags = 2
                    "I've got three suitcases, although one of them is small enough to take on board with me." to
                        "Tôi có 3 va li, nhưng một cái đủ nhỏ để xách lên máy bay."
                }
                1 -> {
                    bags = 1
                    "My coworker is carrying the display materials, so I only have a single suitcase to check." to
                        "Đồng nghiệp mang giúp đồ trưng bày nên tôi chỉ ký gửi một va li."
                }
                else -> {
                    bags = 0
                    "I'm only staying one night, so everything I need is in the backpack I'm taking on board." to
                        "Tôi chỉ ở một đêm, đồ đều nằm trong ba lô xách theo."
                }
            }
            val (requestLine, requestLineVi) = AIR_REQUEST_LINES[request]
            speech = "Good afternoon. I booked a ticket to $place for a trade show, and I'd like to check in. $seatLine " +
                "$bagLine $requestLine"
            meaning = "Tôi có vé đi $place dự hội chợ, cho tôi làm thủ tục. $seatLineVi $bagLineVi $requestLineVi"
        } else {
            speech = listOf(
                "I'm flying to $place. Could I have ${seat(aisle)} seat?",
                "I'm on the flight to $place, and I'd like ${seat(aisle)} seat, please.",
                "Checking in for $place. ${seat(aisle).capital()} seat, please, if there's one.",
                "Hi, I'm going to $place. Do you have ${seat(aisle)} seat left?",
            ).pick(random)
            meaning = "Tôi bay đi $place. Cho tôi ghế ${seatVi(aisle)} nhé?"
            if (level >= 2) {
                speech += if (bags == 0) {
                    listOf(" I don't have any bags to check.", " Just my carry-on today.").pick(random)
                } else {
                    listOf(" I have ${bagCount(bags)} to check.", " I'm checking ${bagCount(bags)}.").pick(random)
                }
                meaning += if (bags == 0) " Tôi không ký gửi hành lý." else " Tôi ký gửi $bags kiện hành lý."
            }
            if (level == 3) {
                when (random.nextInt(if (bags > 0) 3 else 2)) {
                    0 -> {
                        aisle = !aisle
                        speech += " Actually, ${seat(aisle)} seat would be better."
                        meaning += " À, ghế ${seatVi(aisle)} thì hơn."
                    }
                    1 -> {
                        val other = CITIES.indices.filter { it != city }.pick(random)
                        speech = "I'm booked to ${CITIES[other]}... no, sorry, that's next month's trip. " + speech
                        meaning = "Tôi bay đi ${CITIES[other]}... à không, đó là chuyến tháng sau. $meaning"
                    }
                    else -> {
                        bags -= 1
                        speech += " Oh, wait. I'll keep one of those with me on the plane."
                        meaning += " À khoan, một kiện tôi xách theo lên máy bay."
                    }
                }
            }
        }
        val fields = buildList {
            add(ChoiceField("Thành phố", CITIES, city))
            add(ChoiceField("Ghế", listOf("Window", "Aisle"), if (aisle) 1 else 0))
            if (level >= 2) add(CountField("Hành lý ký gửi", bags, max = 3))
            if (level >= 4) add(ChoiceField("Yêu cầu", AIR_REQUESTS, request))
        }
        return FormTask(speech, meaning, fields)
    }

    // ---------- Văn phòng phẩm ----------

    private val SUPPLIES = listOf(
        Thing("🖊️", "a pen", "pens", "bút"),
        Thing("📓", "a notebook", "notebooks", "sổ"),
        Thing("📁", "a folder", "folders", "bìa hồ sơ"),
        Thing("✉️", "an envelope", "envelopes", "phong bì"),
        Thing("📦", "a box of printer paper", "boxes of printer paper", "hộp giấy in"),
        Thing("🗒️", "a pack of sticky notes", "packs of sticky notes", "xấp giấy nhớ"),
    )

    private val DAYS = listOf(
        "Monday" to "thứ Hai", "Tuesday" to "thứ Ba", "Wednesday" to "thứ Tư", "Thursday" to "thứ Năm", "Friday" to "thứ Sáu",
    )

    fun office(level: Int, random: Random): FormTask {
        if (level >= 4) return voicemailOrder(random)
        val picks = SUPPLIES.indices.shuffled(random).take(dishCount(level, random))
        val amounts = LinkedHashMap<Int, Int>()
        picks.forEach { amounts[it] = 1 + random.nextInt(if (level == 1) 3 else 4) }
        val list = joinEnglish(picks.map { SUPPLIES[it].phrase(amounts.getValue(it)) })
        var speech = listOf(
            "We need $list.",
            "Could you order $list?",
            "Please order $list for the office.",
            "We're running low, so can you get us $list?",
            "When you have a moment, I could use $list.",
            "Would you mind picking up $list?",
        ).pick(random)
        var meaning = "Nhờ lấy giúp " + amounts.entries.joinToString(" và ") { "${it.value} ${SUPPLIES[it.key].vi}" } + "."
        if (level == 3) {
            val (said, saidVi) = change(SUPPLIES, amounts, random)
            speech += said
            meaning += saidVi
        }
        return FormTask(speech, meaning, listOf(items(SUPPLIES, "Đồ cần đặt", amounts)))
    }

    private fun voicemailOrder(random: Random): FormTask {
        val (a, b, c) = SUPPLIES.indices.shuffled(random).take(3)
        val first = SUPPLIES[a]
        val second = SUPPLIES[b]
        val third = SUPPLIES[c]
        val n = 2 + random.nextInt(2)
        val m = 2 + random.nextInt(3)
        var day = random.nextInt(DAYS.size - 1)
        val opening = "Hi, it's Priya from marketing. "
        val openingVi = "Priya ở phòng marketing đây. "
        val amounts: Map<Int, Int>
        var speech: String
        var meaning: String
        when (random.nextInt(3)) {
            0 -> {
                speech = "We're putting together welcome kits for the new hires. I'll need ${first.phrase(n)} and " +
                    "${second.phrase(m)}. I was also going to ask for ${third.many}, but I found a full box of them in the " +
                    "storage room, so skip those."
                meaning = "Bọn tôi đang làm bộ quà cho người mới: cần $n ${first.vi} và $m ${second.vi}. Định xin thêm " +
                    "${third.vi} nhưng thấy trong kho còn cả hộp nên thôi."
                amounts = mapOf(a to n, b to m)
            }
            1 -> {
                speech = "Last month we ordered ${first.phrase(n)}, and that turned out not to be quite enough, so this " +
                    "time please get one extra. We also need ${second.phrase(m)}."
                meaning = "Tháng trước đặt $n ${first.vi} mà hơi thiếu, lần này lấy thêm 1. Cũng cần $m ${second.vi}."
                amounts = mapOf(a to n + 1, b to m)
            }
            else -> {
                speech = "For the client workshop, could you order ${first.phrase(n)}? Then, for the ${second.many}, we'll " +
                    "want two more than the number of ${first.many}, since some guests are bringing their assistants."
                meaning = "Cho buổi hội thảo khách hàng: $n ${first.vi}. Số ${second.vi} thì nhiều hơn số ${first.vi} hai cái, " +
                    "vì có khách dẫn theo trợ lý."
                amounts = mapOf(a to n, b to n + 2)
            }
        }
        // Hạn giao nói vòng hoặc nói thẳng rồi đổi.
        if (random.nextBoolean()) {
            speech += " Some visitors are coming on ${DAYS[day + 1].first}, so please make sure everything arrives the day before."
            meaning += " Có khách đến thăm vào ${DAYS[day + 1].second}, nhớ để đồ đến từ hôm trước."
        } else {
            val first1 = DAYS.indices.filter { it != day }.pick(random)
            speech += " I originally said ${DAYS[first1].first} for delivery, but ${DAYS[day].first} is the latest we can accept now."
            meaning += " Lúc đầu tôi bảo giao ${DAYS[first1].second}, nhưng giờ muộn nhất là ${DAYS[day].second}."
        }
        val fields = listOf(
            items(SUPPLIES, "Đồ cần đặt", amounts),
            ChoiceField("Ngày giao", DAYS.map { it.first }, day),
        )
        return FormTask(opening + speech, openingVi + meaning, fields)
    }

    // ---------- Lịch họp ----------

    private val TIMES = listOf("9 AM", "10 AM", "11 AM", "1 PM", "2 PM", "3 PM", "4 PM")
    private val TIMES_VI = listOf("9 giờ sáng", "10 giờ sáng", "11 giờ sáng", "1 giờ chiều", "2 giờ chiều", "3 giờ chiều", "4 giờ chiều")

    /** Những giờ mà ô kế tiếp đúng là một tiếng sau. */
    private val HOUR_BEFORE_NEXT = listOf(0, 1, 3, 4, 5)
    private val ROOMS = listOf("Room A", "Room B", "Room C")

    fun meeting(level: Int, random: Random): FormTask {
        var day = random.nextInt(DAYS.size)
        var time = random.nextInt(TIMES.size)
        var room = random.nextInt(ROOMS.size)
        var speech: String
        var meaning: String
        if (level >= 4) {
            val topic = listOf("budget review" to "họp ngân sách", "product demo" to "buổi demo sản phẩm", "hiring discussion" to "họp tuyển dụng")
                .pick(random)
            val oldRoom = ROOMS.indices.filter { it != room }.pick(random)
            val roomLine = " As for the room, ${ROOMS[oldRoom]} is going to be repainted then, so I've reserved ${ROOMS[room]} instead."
            val roomVi = " Phòng ${ROOMS[oldRoom]} sẽ sơn lại nên tôi đã giữ ${ROOMS[room]}."
            val opening = "Hi, this is Marco. It's about the ${topic.first}. "
            val openingVi = "Marco đây, về ${topic.second}. "
            when (random.nextInt(3)) {
                0 -> {
                    day = 1 + random.nextInt(DAYS.size - 1)
                    speech = "We had it down for ${DAYS[day - 1].first} at ${TIMES[time]}. Unfortunately, something has come up " +
                        "that morning, so could we push it back by one day? The time still works fine."
                    meaning = "Ta đã ghi ${DAYS[day - 1].second} lúc ${TIMES_VI[time]}. Sáng đó có việc đột xuất, lùi lại một " +
                        "ngày được không? Giờ giữ nguyên."
                }
                1 -> {
                    val before = HOUR_BEFORE_NEXT.pick(random)
                    time = before + 1
                    speech = "It's still on ${DAYS[day].first}, but we planned to begin at ${TIMES[before]}, and the client's train " +
                        "now gets in later than expected. Let's start an hour after our original time."
                    meaning = "Vẫn ${DAYS[day].second}, nhưng định bắt đầu lúc ${TIMES_VI[before]} mà tàu của khách đến muộn. " +
                        "Ta bắt đầu muộn hơn giờ cũ một tiếng."
                }
                else -> {
                    day = random.nextInt(DAYS.size - 1)
                    speech = "It's currently set for ${DAYS[day + 1].first} at ${TIMES[time]}. Our director will be away then, " +
                        "though, so I'd like to move it up a day and keep the same time."
                    meaning = "Hiện đang xếp ${DAYS[day + 1].second} lúc ${TIMES_VI[time]}, nhưng giám đốc đi vắng, tôi muốn " +
                        "đẩy sớm lên một ngày, giữ nguyên giờ."
                }
            }
            speech = opening + speech + roomLine
            meaning = openingVi + meaning + roomVi
        } else {
            val where = if (level >= 2) " in ${ROOMS[room]}" else ""
            val whereVi = if (level >= 2) " ở ${ROOMS[room]}" else ""
            speech = listOf(
                "Could we schedule the meeting for ${DAYS[day].first} at ${TIMES[time]}$where?",
                "Are you free on ${DAYS[day].first} at ${TIMES[time]}$where?",
                "Let's meet on ${DAYS[day].first} at ${TIMES[time]}$where.",
                "How about ${DAYS[day].first} at ${TIMES[time]}$where for the meeting?",
                "I've penciled us in for ${DAYS[day].first}, ${TIMES[time]}$where.",
            ).pick(random)
            meaning = "Mình họp ${DAYS[day].second} lúc ${TIMES_VI[time]}$whereVi nhé."
            if (level == 3) {
                when (random.nextInt(3)) {
                    0 -> {
                        day = DAYS.indices.filter { it != day }.pick(random)
                        speech += " Actually, ${DAYS[day].first} works better for me."
                        meaning += " À, ${DAYS[day].second} thì tiện cho tôi hơn."
                    }
                    1 -> {
                        time = TIMES.indices.filter { it != time }.pick(random)
                        speech += " Sorry, could we start at ${TIMES[time]} instead?"
                        meaning += " Xin lỗi, đổi sang bắt đầu lúc ${TIMES_VI[time]} được không?"
                    }
                    else -> {
                        val booked = room
                        room = ROOMS.indices.filter { it != booked }.pick(random)
                        speech += " Oh, it looks like ${ROOMS[booked]} is taken, so let's use ${ROOMS[room]}."
                        meaning += " À, ${ROOMS[booked]} có người dùng rồi, ta dùng ${ROOMS[room]}."
                    }
                }
            }
        }
        val fields = buildList {
            add(ChoiceField("Ngày", DAYS.map { it.first }, day))
            add(ChoiceField("Giờ", TIMES, time))
            if (level >= 2) add(ChoiceField("Phòng", ROOMS, room))
        }
        return FormTask(speech, meaning, fields)
    }

    // ---------- Khách sạn ----------

    private val HOTEL_ROOMS = listOf(
        Triple("Single", "a single room", "phòng đơn"),
        Triple("Double", "a double room", "phòng đôi (một giường lớn)"),
        Triple("Twin", "a twin room", "phòng hai giường"),
    )
    private val NIGHTS = listOf("1 night", "2 nights", "3 nights", "4 nights", "5 nights")
    private val ORDINALS = listOf("3rd", "4th", "5th", "6th", "7th", "8th", "9th", "10th")
    private val EXTRAS = listOf("Early check-in", "Late check-out", "Luggage storage", "Airport taxi")

    /** Cách nói yêu cầu thêm (cấp 4), theo thứ tự [EXTRAS]. */
    private val EXTRA_LINES = listOf(
        "Also, my flight lands at eight in the morning, so I'm hoping the room will be ready when I get there." to
            "Máy bay tôi đáp lúc 8 giờ sáng, mong đến nơi là có phòng.",
        "Also, my presentation on the last day runs until one, and I'd love to hold on to the room until then." to
            "Ngày cuối tôi thuyết trình đến 1 giờ, mong được giữ phòng đến lúc đó.",
        "Also, my train home isn't until the evening, so could you look after my suitcases once I've left the room?" to
            "Tàu về tối mới chạy, trả phòng rồi giữ giúp tôi va li được không?",
        "Also, I have a very early flight home, so could you arrange a ride to the terminal for me?" to
            "Tôi bay về rất sớm, thu xếp giúp xe ra nhà ga sân bay được không?",
    )

    fun hotel(level: Int, random: Random): FormTask {
        val room = random.nextInt(HOTEL_ROOMS.size)
        var nights = random.nextInt(NIGHTS.size)
        val smoking = random.nextInt(4) == 0
        var breakfast = random.nextBoolean()
        var extra = 0
        val (_, roomEn, roomVi) = HOTEL_ROOMS[room]
        fun stay(count: Int) = if (count == 0) "one night" else "${NUM[count + 1]} nights"
        val smokeVi = if (smoking) "được hút thuốc" else "không hút thuốc"
        var speech: String
        var meaning: String
        if (level >= 4) {
            extra = random.nextInt(EXTRAS.size)
            val from = random.nextInt(ORDINALS.size - nights - 1)
            val smokeLine = if (smoking) {
                "I do smoke, so I'd appreciate a room where that's allowed."
            } else {
                "Cigarette smoke gives me headaches, so a smoke-free floor would be best."
            }
            val foodLine = if (breakfast) {
                "I'll have early meetings, so I'd like to eat at the hotel before heading out each day."
            } else {
                "I'll be having breakfast meetings with clients elsewhere, so there's no need to include it."
            }
            speech = "Hello, I'd like to make a reservation. I'm arriving on the ${ORDINALS[from]} and checking out on the " +
                "${ORDINALS[from + nights + 1]}. ${roomEn.capital()}, please. $smokeLine $foodLine " + EXTRA_LINES[extra].first
            meaning = "Tôi muốn đặt phòng: đến ngày ${from + 3}, trả phòng ngày ${from + nights + 4}, $roomVi $smokeVi. " +
                (if (breakfast) "Tôi ăn sáng ở khách sạn. " else "Không cần bữa sáng. ") + EXTRA_LINES[extra].second
        } else {
            val first = nights
            speech = listOf(
                "I'd like $roomEn for ${stay(first)}",
                "Do you have $roomEn available for ${stay(first)}",
                "I need $roomEn for ${stay(first)}",
                "Could I book $roomEn for ${stay(first)}",
            ).pick(random)
            // Câu mở đầu là câu hỏi thì kết thúc bằng dấu hỏi.
            val end = if (speech.startsWith("Do ") || speech.startsWith("Could ")) "?" else "."
            meaning = "Cho tôi $roomVi, ${first + 1} đêm"
            if (level >= 2) {
                speech += if (smoking) ", smoking, please$end" else listOf(", non-smoking, please$end", "$end I don't smoke.").pick(random)
                meaning += ", $smokeVi."
            } else {
                speech += ", please$end"
                meaning += "."
            }
            if (level == 3) {
                speech += if (breakfast) {
                    listOf(" And I'd like breakfast included.", " Could you add breakfast?").pick(random)
                } else {
                    listOf(" I won't need breakfast.", " I'll skip breakfast, thanks.").pick(random)
                }
                meaning += if (breakfast) " Kèm bữa sáng nhé." else " Không cần bữa sáng."
                if (random.nextBoolean()) {
                    if (nights < NIGHTS.size - 1) {
                        nights += 1
                        speech += " Oh, actually, I'd like to stay one more night than I said."
                        meaning += " À, tôi muốn ở thêm một đêm so với lúc nãy."
                    } else {
                        nights -= 1
                        speech += " Oh, actually, I'll be leaving a day earlier than that."
                        meaning += " À, tôi sẽ đi sớm hơn một ngày."
                    }
                }
            }
        }
        val fields = buildList {
            add(ChoiceField("Loại phòng", HOTEL_ROOMS.map { it.first }, room))
            add(ChoiceField("Số đêm", NIGHTS, nights))
            if (level >= 2) add(ChoiceField("Hút thuốc", listOf("Non-smoking", "Smoking"), if (smoking) 1 else 0))
            if (level >= 3) add(ChoiceField("Bữa sáng", listOf("Breakfast", "No breakfast"), if (breakfast) 0 else 1))
            if (level >= 4) add(ChoiceField("Yêu cầu thêm", EXTRAS, extra))
        }
        return FormTask(speech, meaning, fields)
    }
}
