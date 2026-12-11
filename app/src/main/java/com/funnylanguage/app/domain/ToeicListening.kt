package com.funnylanguage.app.domain

import kotlin.random.Random

/** Người nói trong bài nghe: [pitch] để bộ đọc phân biệt giọng. */
enum class VoiceRole(val label: String, val pitch: Float) {
    WOMAN("W", 1.2f),
    MAN("M", 0.75f),
    NARRATOR("", 1.0f),
}

data class ScriptLine(val role: VoiceRole, val text: String, val vi: String)

/** Bảng thông tin in kèm câu hỏi. */
data class Graphic(val title: String, val header: List<String>, val rows: List<List<String>>)

/** [graphic] là câu "Look at the graphic": phải vừa nghe vừa tra bảng mới trả lời được. */
data class ListeningQuestion(
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
    val graphic: Boolean = false,
)

/** Một bài nghe như TOEIC: Part 3 hội thoại, Part 4 bài nói; mỗi bài một bảng và ba câu hỏi. */
data class ListeningSet(
    val id: String,
    val part: Int,
    val title: String,
    val graphic: Graphic,
    val lines: List<ScriptLine>,
    val questions: List<ListeningQuestion>,
) {
    /** Xáo phương án; câu tra bảng giữ thứ tự như trong bảng. */
    fun shuffled(random: Random) = copy(
        questions = questions.map { q ->
            if (q.graphic) {
                q
            } else {
                val options = q.options.shuffled(random)
                q.copy(options = options, answer = options.indexOf(q.options[q.answer]))
            }
        },
    )
}

object ToeicListening {
    private fun w(text: String, vi: String) = ScriptLine(VoiceRole.WOMAN, text, vi)
    private fun m(text: String, vi: String) = ScriptLine(VoiceRole.MAN, text, vi)
    private fun n(text: String, vi: String) = ScriptLine(VoiceRole.NARRATOR, text, vi)
    private fun q(prompt: String, options: List<String>, answer: Int, explanation: String) =
        ListeningQuestion(prompt, options, answer, explanation)
    private fun look(prompt: String, options: List<String>, answer: Int, explanation: String) =
        ListeningQuestion(prompt, options, answer, explanation, graphic = true)

    val sets: List<ListeningSet> = listOf(
        ListeningSet(
            "p3-lunch", 3, "Đặt cơm trưa cho buổi hội thảo",
            Graphic(
                "Harbor Deli – Lunch Packages", listOf("Package", "Includes", "Per person"),
                listOf(
                    listOf("Basic", "sandwich", "$8"),
                    listOf("Plus", "sandwich, drink", "$11"),
                    listOf("Garden", "salad, drink", "$12"),
                    listOf("Premium", "sandwich, drink, dessert", "$15"),
                ),
            ),
            listOf(
                w("Kenji, have you ordered lunch for Thursday's workshop yet?", "Kenji, anh đặt cơm trưa cho buổi hội thảo thứ Năm chưa?"),
                m("Not yet. I was just about to call Harbor Deli. How many people are we expecting?", "Chưa. Tôi đang định gọi Harbor Deli. Dự kiến bao nhiêu người?"),
                w("Eighteen signed up, but two cancelled this morning, so it's sixteen.", "18 người đăng ký, nhưng sáng nay 2 người huỷ, còn 16."),
                m("Got it. Should I just get the same thing we had last time?", "Hiểu rồi. Đặt giống lần trước nhé?"),
                w("Not quite. Last time people said they felt sleepy after dessert, so let's leave that out. But they'll definitely want something to drink, because the vending machine on our floor is broken.", "Không hẳn. Lần trước mọi người bảo ăn tráng miệng xong buồn ngủ, nên bỏ đi. Nhưng chắc chắn cần đồ uống vì máy bán nước tầng mình hỏng rồi."),
                m("Makes sense. And would they rather have sandwiches or salads?", "Hợp lý. Họ thích bánh mì kẹp hay sa lát?"),
                w("Sandwiches. They're easier to eat while we keep working.", "Bánh mì kẹp. Vừa làm vừa ăn dễ hơn."),
                m("All right. I'll call them now. Should I ask them to deliver at noon?", "Được. Tôi gọi ngay. Bảo họ giao lúc 12 giờ nhé?"),
                w("Make it a quarter to twelve, so we have time to set everything up before the break.", "Bảo 12 giờ kém 15, để kịp bày ra trước giờ nghỉ."),
            ),
            listOf(
                q("What are the speakers preparing for?", listOf("A workshop", "A retirement party", "A client dinner", "A job fair"), 0, "Người phụ nữ hỏi về bữa trưa cho \"Thursday's workshop\"."),
                look("Look at the graphic. How much will each lunch most likely cost?", listOf("$8", "$11", "$12", "$15"), 1, "Cần bánh mì kẹp + đồ uống, không tráng miệng → gói Plus, 11 đô."),
                q("What time should the food arrive?", listOf("At 11:45", "At 12:00", "At 12:15", "At 11:15"), 0, "\"a quarter to twelve\" là 11:45, sớm hơn giờ người đàn ông đề nghị."),
            ),
        ),
        ListeningSet(
            "p3-gate", 3, "Lo lỡ chuyến bay nối",
            Graphic(
                "Departures – Terminal 2", listOf("Flight", "To", "Time", "Gate"),
                listOf(
                    listOf("NA 204", "Denver", "2:10", "B4"),
                    listOf("NA 318", "Boston", "2:45", "C7"),
                    listOf("NA 422", "Chicago", "3:30", "B9"),
                    listOf("NA 506", "Seattle", "4:15", "A2"),
                ),
            ),
            listOf(
                m("Excuse me. I've just gotten off a delayed flight, and I'm worried I'll miss my connection.", "Xin lỗi. Tôi vừa xuống một chuyến bị trễ và lo lỡ chuyến nối."),
                w("Let me take a look. May I see your boarding pass? Ah, you're on the two forty-five to Boston.", "Để tôi xem. Cho tôi thẻ lên máy bay. À, anh đi chuyến 2 giờ 45 đến Boston."),
                m("That's right. I have a client presentation there first thing tomorrow, so I really can't miss it.", "Đúng vậy. Sáng sớm mai tôi phải thuyết trình cho khách ở đó, không lỡ được."),
                w("The good news is that you have enough time. However, your boarding pass shows an old gate. There's been a change, and your flight will now leave from the gate the Seattle flight was assigned to.", "Tin tốt là anh còn đủ giờ. Nhưng thẻ của anh ghi cổng cũ. Có thay đổi, chuyến của anh giờ khởi hành từ cổng vốn dành cho chuyến Seattle."),
                m("Oh, is that far from here? My knee has been bothering me, so I can't walk very fast.", "Ồ, xa không? Đầu gối tôi đang đau, không đi nhanh được."),
                w("It's at the other end of the terminal. Don't worry, though. I'll call for one of our electric carts to drive you over.", "Ở đầu kia nhà ga. Đừng lo, tôi sẽ gọi xe điện chở anh qua."),
                m("That would be a huge help. Thank you.", "Vậy thì tốt quá. Cảm ơn chị."),
            ),
            listOf(
                q("Why is the man concerned?", listOf("He may miss a connecting flight.", "He has lost a suitcase.", "His ticket was cancelled.", "His passport has expired."), 0, "\"I'm worried I'll miss my connection.\""),
                look("Look at the graphic. Which gate should the man go to?", listOf("B4", "C7", "B9", "A2"), 3, "Chuyến của anh chuyển sang cổng của chuyến Seattle → A2."),
                q("What does the woman offer to do?", listOf("Arrange transportation across the terminal", "Refund his ticket", "Upgrade his seat", "Contact his clients"), 0, "Cô ấy gọi xe điện: \"electric carts to drive you over\"."),
            ),
        ),
        ListeningSet(
            "p3-room", 3, "Đổi phòng họp",
            Graphic(
                "Meeting Rooms – Wednesday", listOf("Room", "Seats", "Projector", "Free"),
                listOf(
                    listOf("Maple", "6", "No", "1:00–5:00"),
                    listOf("Cedar", "14", "Yes", "9:00–11:00"),
                    listOf("Birch", "14", "Yes", "1:00–4:00"),
                    listOf("Willow", "20", "No", "1:00–5:00"),
                ),
            ),
            listOf(
                w("Omar, about Wednesday's design review. Could you find us another room? There's water damage in the one we booked.", "Omar, về buổi duyệt thiết kế thứ Tư. Anh tìm phòng khác được không? Phòng mình đặt bị hư do ngấm nước."),
                m("Sure. Are we still starting at ten o'clock?", "Được. Vẫn bắt đầu lúc 10 giờ chứ?"),
                w("No, the client's flight doesn't get in until late morning, so we've moved it to two in the afternoon.", "Không, chuyến bay của khách gần trưa mới đến, nên dời sang 2 giờ chiều."),
                m("Okay. And how many people will be there?", "Được. Có bao nhiêu người dự?"),
                w("It was going to be eight, but their engineering team has decided to join us, so count on twelve.", "Ban đầu là 8, nhưng nhóm kỹ sư bên họ cũng dự, cứ tính 12."),
                m("Will you need any equipment?", "Có cần thiết bị gì không?"),
                w("Definitely something to show our slides on. We're walking them through the new package designs.", "Chắc chắn cần thứ để chiếu slide. Mình sẽ giới thiệu mẫu bao bì mới."),
                m("I know which one to reserve, then.", "Vậy tôi biết nên giữ phòng nào rồi."),
                w("Great. Once it's booked, could you email the client the name of the room? I'll take care of ordering the coffee.", "Tốt. Đặt xong, anh gửi email báo khách tên phòng nhé? Cà phê để tôi lo."),
            ),
            listOf(
                q("Why does the room need to be changed?", listOf("It has been damaged.", "It is too noisy.", "The projector was borrowed.", "Another team reserved it."), 0, "\"There's water damage in the one we booked.\""),
                look("Look at the graphic. Which room will the man most likely reserve?", listOf("Maple", "Cedar", "Birch", "Willow"), 2, "2 giờ chiều, 12 người, có máy chiếu → Birch. Cedar chỉ trống buổi sáng, Willow không có máy chiếu."),
                q("What does the woman ask the man to do next?", listOf("Send the client an e-mail", "Order refreshments", "Print the slides", "Cancel the review"), 0, "\"could you email the client the name of the room?\" Cà phê thì cô ấy tự lo."),
            ),
        ),
        ListeningSet(
            "p3-chairs", 3, "Mua ghế cho thực tập sinh",
            Graphic(
                "Office Chairs – Autumn Sale", listOf("Model", "Armrests", "Colors", "Price"),
                listOf(
                    listOf("Aria", "No", "black", "$79"),
                    listOf("Bento", "Yes", "black, gray", "$119"),
                    listOf("Cora", "Yes", "black, blue", "$149"),
                    listOf("Delta", "No", "gray, blue", "$99"),
                ),
            ),
            listOf(
                w("The new interns start on the first of the month, and we still don't have chairs for them.", "Thực tập sinh mới bắt đầu từ mùng 1, mà mình vẫn chưa có ghế cho họ."),
                m("I was just looking at the supplier's catalog. We've set aside about six hundred dollars. How many do we need?", "Tôi đang xem danh mục của nhà cung cấp. Mình dành khoảng 600 đô. Cần mấy cái?"),
                w("Four. And since they'll be sitting at their desks all day, I'd like chairs with armrests.", "Bốn. Họ ngồi bàn cả ngày nên tôi muốn ghế có tay vịn."),
                m("The Bento has those, and it would leave us some money to spare.", "Mẫu Bento có tay vịn, mà còn dư tiền."),
                w("True, but facilities has just put up those blue partitions, and I'd like everything to match.", "Đúng, nhưng bộ phận cơ sở vật chất vừa dựng vách ngăn màu xanh dương, tôi muốn đồng bộ."),
                m("Then there's only one choice, and it still fits our budget.", "Vậy chỉ còn một lựa chọn, và vẫn trong ngân sách."),
                w("Perfect. Can they get here in time?", "Tuyệt. Có kịp giao không?"),
                m("I'm not sure. I'll call the supplier this afternoon and check whether they can deliver before the first.", "Tôi chưa chắc. Chiều nay tôi gọi nhà cung cấp hỏi xem có giao trước mùng 1 được không."),
            ),
            listOf(
                q("Why do the speakers need new chairs?", listOf("Some interns will be starting.", "The office is moving.", "Several chairs are broken.", "A conference room is being added."), 0, "\"The new interns start on the first of the month.\""),
                look("Look at the graphic. Which model will the speakers most likely order?", listOf("Aria", "Bento", "Cora", "Delta"), 2, "Có tay vịn và màu xanh dương → Cora. 4 × 149 = 596 đô, vẫn trong 600."),
                q("What does the man say he will do this afternoon?", listOf("Check a delivery date", "Ask for a larger budget", "Visit a furniture store", "Put the chairs together"), 0, "\"I'll call the supplier ... check whether they can deliver before the first.\""),
            ),
        ),
        ListeningSet(
            "p3-shift", 3, "Xin đổi ca làm",
            Graphic(
                "Saturday Shifts – Garden Center", listOf("Time", "Employee"),
                listOf(
                    listOf("8:00–11:00", "Rosa"),
                    listOf("11:00–2:00", "Daniel"),
                    listOf("2:00–5:00", "Mei"),
                    listOf("5:00–8:00", "Victor"),
                ),
            ),
            listOf(
                w("Mr. Grant, do you have a minute? I've got a problem with Saturday's schedule.", "Anh Grant, anh rảnh một chút không? Lịch thứ Bảy của tôi có vấn đề."),
                m("Of course. What's going on?", "Được. Chuyện gì vậy?"),
                w("My cousin moved her wedding up, and it's now on Saturday afternoon. I can't work my two-to-five shift.", "Em họ tôi dời đám cưới lên sớm, giờ rơi vào chiều thứ Bảy. Tôi không làm ca 2 đến 5 giờ được."),
                m("I see. Saturday is our spring plant sale, so we can't be short-handed. Have you asked anyone to trade with you?", "Ra vậy. Thứ Bảy có đợt bán cây mùa xuân, không thể thiếu người. Chị đã nhờ ai đổi chưa?"),
                w("Not yet. I wasn't sure who to ask.", "Chưa. Tôi không biết nên hỏi ai."),
                m("I'd try whoever is working right before you. That person will already be here and might like a few extra hours.", "Tôi sẽ thử người làm ca ngay trước chị. Người đó đã ở sẵn đây và có thể muốn làm thêm giờ."),
                w("Good idea. I'll send a message at lunchtime.", "Ý hay. Trưa tôi nhắn tin."),
                m("Great. If it works out, don't forget to update the online calendar so the rest of the team can see the change.", "Tốt. Nếu được thì nhớ cập nhật lịch trực tuyến để cả nhóm thấy."),
            ),
            listOf(
                q("Why is the woman unable to work her shift?", listOf("She will attend a wedding.", "She has a medical appointment.", "She is taking a class.", "Her car needs repairs."), 0, "\"My cousin moved her wedding up.\""),
                look("Look at the graphic. Who will the woman most likely contact?", listOf("Rosa", "Daniel", "Mei", "Victor"), 1, "Người phụ nữ làm ca 2–5 giờ (là Mei). Ca ngay trước là 11–2 giờ: Daniel."),
                q("What does the man remind the woman to do?", listOf("Update an online calendar", "Water the plants", "Print some price tags", "Call a customer"), 0, "\"don't forget to update the online calendar.\""),
            ),
        ),
        ListeningSet(
            "p3-shipping", 3, "Gửi gấp hàng mẫu",
            Graphic(
                "Shipping Services (up to 5 kg)", listOf("Service", "Delivery time", "Cost"),
                listOf(
                    listOf("Economy", "5–7 days", "$12"),
                    listOf("Standard", "3–4 days", "$18"),
                    listOf("Express", "2 days", "$27"),
                    listOf("Priority", "Next day", "$40"),
                ),
            ),
            listOf(
                w("Hi. I need to send some product samples to a buyer. The package weighs about three kilos.", "Chào anh. Tôi cần gửi hàng mẫu cho một bên mua. Kiện nặng khoảng 3 kg."),
                m("Certainly. When do they need to arrive?", "Vâng. Khi nào cần đến nơi?"),
                w("The trade fair opens on Friday, but the buyer wants to have them in hand by Wednesday so there's time to set up the booth.", "Hội chợ khai mạc thứ Sáu, nhưng bên mua muốn nhận trước thứ Tư để kịp dựng gian hàng."),
                m("Today's Monday, and I'm afraid the last pickup has already left, so the package won't go out until tomorrow morning.", "Hôm nay thứ Hai, mà chuyến lấy hàng cuối đã đi rồi, nên sáng mai kiện mới xuất."),
                w("Oh. Then I don't have much of a choice, do I? I'll take whatever gets it there in time.", "Ồ. Vậy tôi không có nhiều lựa chọn nhỉ? Dịch vụ nào đến kịp thì tôi lấy."),
                m("Understood. Please fill out this label, and be sure to include the buyer's phone number in case the driver has any trouble finding the place.", "Tôi hiểu. Chị điền nhãn này, nhớ ghi số điện thoại bên mua phòng khi tài xế khó tìm địa chỉ."),
                w("Sure. I have it right here.", "Được. Tôi có sẵn đây."),
            ),
            listOf(
                q("What is the woman sending?", listOf("Product samples", "Contracts", "A replacement part", "Event tickets"), 0, "\"I need to send some product samples to a buyer.\""),
                look("Look at the graphic. How much will the woman most likely pay?", listOf("$12", "$18", "$27", "$40"), 3, "Xuất đi thứ Ba, phải đến vào thứ Tư → giao ngày kế tiếp (Priority), 40 đô. Express 2 ngày sẽ đến thứ Năm."),
                q("What does the man ask the woman to include?", listOf("A telephone number", "A signature", "A copy of an invoice", "An e-mail address"), 0, "\"be sure to include the buyer's phone number.\""),
            ),
        ),
        ListeningSet(
            "p4-conference", 4, "Thông báo đổi chương trình hội thảo",
            Graphic(
                "Marketing Conference – Day 2", listOf("Time", "Session", "Room"),
                listOf(
                    listOf("9:00", "Social Media Trends", "Hall A"),
                    listOf("10:30", "Branding on a Budget", "Hall B"),
                    listOf("1:00", "Customer Data", "Hall D"),
                    listOf("2:30", "Writing Better Ads", "Hall C"),
                ),
            ),
            listOf(
                n("Good morning, everyone, and welcome back to the second day of our marketing conference.", "Chào buổi sáng, chào mừng mọi người trở lại ngày thứ hai của hội thảo marketing."),
                n("Before we get started, I have one change to today's program. Our speaker on customer data has been held up at the airport and won't arrive until this afternoon.", "Trước khi bắt đầu, chương trình hôm nay có một thay đổi. Diễn giả về dữ liệu khách hàng bị kẹt ở sân bay, đến chiều mới tới nơi."),
                n("So we've simply swapped her talk with the final session of the day. The room for each time slot stays exactly as it's printed in your booklet.", "Vì vậy chúng tôi đổi bài của cô ấy với phiên cuối ngày. Phòng của từng khung giờ giữ nguyên như in trong sổ."),
                n("In other words, you'll want to look at the time, not the title, to know where to go.", "Nói cách khác, muốn biết đi đâu thì hãy nhìn giờ, đừng nhìn tên bài."),
                n("Coffee will be served in the lobby during the morning break. And at the end of the day, please drop your feedback forms in the box by the registration desk. We read every one of them when planning next year's event.", "Giờ nghỉ sáng có cà phê ở sảnh. Cuối ngày, xin bỏ phiếu góp ý vào hộp cạnh bàn đăng ký. Chúng tôi đọc hết khi lên kế hoạch cho năm sau."),
            ),
            listOf(
                q("Why has the program been changed?", listOf("A speaker has been delayed.", "A room is unavailable.", "Too few people registered.", "A projector is not working."), 0, "\"has been held up at the airport\"."),
                look("Look at the graphic. Where will the talk on customer data be held?", listOf("Hall A", "Hall B", "Hall D", "Hall C"), 3, "Bài đổi với phiên cuối (2:30); phòng theo khung giờ → Hall C."),
                q("What are listeners asked to do at the end of the day?", listOf("Submit feedback forms", "Return their name badges", "Sign up for next year", "Collect a certificate"), 0, "\"drop your feedback forms in the box\"."),
            ),
        ),
        ListeningSet(
            "p4-sale", 4, "Thông báo khuyến mãi ở cửa hàng",
            Graphic(
                "Millbrook Department Store", listOf("Floor", "Department"),
                listOf(
                    listOf("1", "Cosmetics"),
                    listOf("2", "Women's Clothing"),
                    listOf("3", "Kitchen Goods"),
                    listOf("4", "Electronics"),
                ),
            ),
            listOf(
                n("Attention, Millbrook shoppers. We're delighted to announce a special offer that starts right now and runs for just one hour.", "Quý khách Millbrook chú ý. Chúng tôi vui mừng thông báo ưu đãi đặc biệt bắt đầu ngay bây giờ, chỉ kéo dài một giờ."),
                n("Everything on the floor where you'd shop for pots, pans, and other cookware is now thirty percent off. This includes items that were already marked down.", "Mọi thứ ở tầng bán nồi, chảo và đồ nấu bếp đang giảm 30%, kể cả hàng đã giảm sẵn."),
                n("Members of our loyalty program will also receive a free gift with any purchase. Please note that the service desk, where gifts are handed out, has been moved temporarily. You'll find it next to the elevators one floor above the sale.", "Thành viên thân thiết còn được tặng quà cho mọi đơn. Lưu ý quầy dịch vụ phát quà đã tạm dời, nằm cạnh thang máy ở trên tầng khuyến mãi một tầng."),
                n("Finally, a reminder that we'll be closing at eight this evening, an hour earlier than usual, so that our staff can count the stock. Thank you, and happy shopping.", "Cuối cùng, tối nay chúng tôi đóng cửa lúc 8 giờ, sớm hơn thường lệ một giờ, để nhân viên kiểm kê. Cảm ơn và chúc mua sắm vui vẻ."),
            ),
            listOf(
                q("How long will the special offer last?", listOf("One hour", "Until closing time", "Three days", "One week"), 0, "\"runs for just one hour\"."),
                look("Look at the graphic. Which floor should members go to for a free gift?", listOf("Floor 1", "Floor 2", "Floor 3", "Floor 4"), 3, "Khuyến mãi ở tầng đồ bếp (tầng 3); quầy quà ở trên một tầng → tầng 4."),
                q("Why will the store close early?", listOf("To take inventory", "For a staff party", "Because of the weather", "To repair the elevators"), 0, "\"so that our staff can count the stock\" nghĩa là kiểm kê."),
            ),
        ),
        ListeningSet(
            "p4-train", 4, "Thông báo ở nhà ga",
            Graphic(
                "Northline – Central Station", listOf("Train", "To", "Departs", "Platform"),
                listOf(
                    listOf("18", "Oakdale", "5:05", "2"),
                    listOf("22", "Riverton", "5:20", "4"),
                    listOf("35", "Hillcrest", "5:40", "1"),
                    listOf("41", "Lakeside", "6:00", "3"),
                ),
            ),
            listOf(
                n("Good evening, passengers. This is an important announcement from Northline Rail.", "Chào buổi tối quý khách. Đây là thông báo quan trọng từ Northline Rail."),
                n("Due to repair work on the signals just outside the station, the five-twenty service will not be leaving from its usual platform. Passengers for that train should instead wait on the platform that the Lakeside train departs from.", "Do sửa tín hiệu ngay ngoài ga, chuyến 5 giờ 20 sẽ không đi từ sân ga thường lệ. Khách đi chuyến đó xin đợi ở sân ga của chuyến đi Lakeside."),
                n("The same service is also expected to leave about fifteen minutes behind schedule. All other trains are running on time.", "Chuyến này cũng dự kiến khởi hành trễ khoảng 15 phút. Các chuyến khác đúng giờ."),
                n("We apologize for the inconvenience. If you're affected by the delay, simply show your ticket at the café in the main hall to receive a complimentary hot drink. Please listen for further announcements.", "Xin lỗi vì sự bất tiện. Nếu bị ảnh hưởng, quý khách đưa vé tại quán cà phê ở sảnh chính để nhận đồ uống nóng miễn phí. Xin chú ý các thông báo tiếp theo."),
            ),
            listOf(
                q("What has caused the problem?", listOf("Signal repairs", "Bad weather", "A staff shortage", "A broken train door"), 0, "\"repair work on the signals\"."),
                look("Look at the graphic. Which platform should passengers going to Riverton use?", listOf("2", "4", "1", "3"), 3, "Chuyến 5:20 là đi Riverton; chuyển sang sân ga của chuyến Lakeside → số 3."),
                q("What can affected passengers get?", listOf("A free beverage", "A full refund", "A seat upgrade", "A discount on their next trip"), 0, "\"a complimentary hot drink\"."),
            ),
        ),
        ListeningSet(
            "p4-museum", 4, "Hướng dẫn viên ở bảo tàng",
            Graphic(
                "City Science Museum – Tickets", listOf("Ticket", "Includes", "Price"),
                listOf(
                    listOf("General", "exhibits", "$12"),
                    listOf("Explorer", "exhibits, planetarium", "$17"),
                    listOf("Discovery", "exhibits, workshop", "$19"),
                    listOf("All Access", "everything", "$25"),
                ),
            ),
            listOf(
                n("Welcome, everyone from Brightwell Software. I'm Alicia, and I'll be showing your team around the museum on this year's company outing.", "Chào mừng các bạn từ Brightwell Software. Tôi là Alicia, sẽ dẫn nhóm đi quanh bảo tàng trong chuyến dã ngoại công ty năm nay."),
                n("Your employer has paid for general admission for all of you, so you're free to explore any of the exhibit halls.", "Công ty đã trả vé phổ thông cho tất cả, nên các bạn tham quan thoải mái các phòng trưng bày."),
                n("If you'd also like to see the star show under our giant dome at two o'clock, you'll need to upgrade your ticket. Just pay the difference at the front desk before one thirty.", "Nếu muốn xem trình chiếu bầu trời sao dưới mái vòm lớn lúc 2 giờ thì cần nâng vé. Chỉ cần trả phần chênh lệch ở quầy trước 1 giờ 30."),
                n("One more thing before we begin. Photos are welcome, but please switch off the flash on your cameras, since bright light can damage some of the older items. Now, let's head to the first hall.", "Thêm một điều. Được chụp ảnh nhưng xin tắt đèn flash, vì ánh sáng mạnh làm hỏng một số hiện vật cũ. Nào, ta đến phòng đầu tiên."),
            ),
            listOf(
                q("Who most likely are the listeners?", listOf("Employees of a company", "Students on a field trip", "New museum staff", "Foreign journalists"), 0, "\"your team ... company outing\"."),
                look("Look at the graphic. How much extra should a listener pay to see the star show?", listOf("$5", "$7", "$12", "$13"), 0, "Xem sao là planetarium (Explorer 17 đô), đã có vé General 12 đô → trả thêm 5 đô."),
                q("What are the listeners asked not to do?", listOf("Use a camera flash", "Take any photos", "Bring drinks inside", "Touch the displays"), 0, "\"please switch off the flash\"; chụp ảnh vẫn được."),
            ),
        ),
        ListeningSet(
            "p4-print", 4, "Tin nhắn thoại từ xưởng in",
            Graphic(
                "Quickline Printing – Order 5821", listOf("Item", "Quantity", "Unit price"),
                listOf(
                    listOf("Brochures", "500", "$0.40"),
                    listOf("Posters", "20", "$6.00"),
                    listOf("Business cards", "1,000", "$0.05"),
                    listOf("Banners", "2", "$45.00"),
                ),
            ),
            listOf(
                n("Hello, Ms. Alvarez. This is Ben calling from Quickline Printing about the order you placed on Monday.", "Chào chị Alvarez. Tôi là Ben ở xưởng in Quickline, gọi về đơn chị đặt hôm thứ Hai."),
                n("I've been checking your files, and most of them look great. However, the logo image you sent is rather small. It will print clearly on the smaller items, but I'm afraid it'll look blurry on the biggest one, the two that you plan to hang at your entrance.", "Tôi đã kiểm tra file, phần lớn rất ổn. Nhưng ảnh logo chị gửi khá nhỏ. In trên đồ nhỏ thì rõ, nhưng tôi e sẽ bị nhoè trên món lớn nhất, hai cái chị định treo ở lối vào."),
                n("Could you send us a higher-resolution version? As long as we get it by noon on Wednesday, everything will still be ready for your grand opening.", "Chị gửi bản độ phân giải cao hơn được không? Miễn nhận được trước trưa thứ Tư thì mọi thứ vẫn kịp lễ khai trương."),
                n("If you don't have one, our designer can redraw the logo for a small fee. Just give me a call back and let me know which you'd prefer.", "Nếu chị không có, thiết kế viên bên tôi có thể vẽ lại logo với phí nhỏ. Chị gọi lại cho tôi biết chị chọn cách nào nhé."),
            ),
            listOf(
                q("Why is the man calling?", listOf("There is a problem with an image file.", "A payment has not been received.", "A delivery address is missing.", "An item is out of stock."), 0, "Logo quá nhỏ, in lớn bị nhoè."),
                look("Look at the graphic. What is the total price of the item that has a problem?", listOf("$50", "$90", "$120", "$200"), 1, "Món lớn nhất, đặt 2 cái treo ở lối vào là banner: 2 × 45 = 90 đô."),
                q("What does the man say the designer can do?", listOf("Redraw a logo for a fee", "Visit the store", "Deliver the order", "Change the paper size"), 0, "\"our designer can redraw the logo for a small fee\"."),
            ),
        ),
        ListeningSet(
            "p4-survey", 4, "Trưởng phòng công bố kết quả khảo sát",
            Graphic(
                "Staff Survey: What should we improve?", listOf("Area", "Votes"),
                listOf(
                    listOf("Parking", "48"),
                    listOf("Cafeteria", "36"),
                    listOf("Meeting rooms", "27"),
                    listOf("Break areas", "19"),
                ),
            ),
            listOf(
                n("Thanks for staying a few extra minutes, everyone. I'd like to share the results of last month's staff survey.", "Cảm ơn mọi người nán lại vài phút. Tôi muốn chia sẻ kết quả khảo sát nhân viên tháng trước."),
                n("Over a hundred and thirty of you responded, which is far more than last year, so thank you.", "Hơn 130 người trả lời, nhiều hơn năm ngoái rất nhiều, cảm ơn các bạn."),
                n("As you can see on the screen, one issue clearly came out on top. Unfortunately, it isn't something we can fix right away, because the building owner controls that space and our lease won't be renegotiated until next spring.", "Như trên màn hình, có một vấn đề đứng đầu rõ rệt. Tiếc là chưa sửa ngay được, vì khu đó do chủ toà nhà quản lý và mãi mùa xuân tới mới thương lượng lại hợp đồng thuê."),
                n("So we're going to begin with the runner-up. Starting next month, you'll notice some real changes there, including longer opening hours.", "Vì vậy ta sẽ bắt đầu với mục đứng thứ hai. Từ tháng sau các bạn sẽ thấy thay đổi rõ, gồm cả giờ mở cửa dài hơn."),
                n("If you have specific suggestions, please send them to Joanne in human resources by Friday.", "Nếu có đề xuất cụ thể, xin gửi cho Joanne ở phòng nhân sự trước thứ Sáu."),
            ),
            listOf(
                q("What is the speaker mainly discussing?", listOf("The results of a survey", "A new lease agreement", "A hiring plan", "Safety regulations"), 0, "\"share the results of last month's staff survey\"."),
                look("Look at the graphic. Which area will be improved first?", listOf("Parking", "Cafeteria", "Meeting rooms", "Break areas"), 1, "Mục đứng đầu (Parking) chưa sửa được; làm mục thứ hai → Cafeteria."),
                q("What should listeners do by Friday?", listOf("Send suggestions to a colleague", "Complete a second survey", "Move their cars", "Sign a document"), 0, "\"send them to Joanne in human resources by Friday\"."),
            ),
        ),
    )
}
