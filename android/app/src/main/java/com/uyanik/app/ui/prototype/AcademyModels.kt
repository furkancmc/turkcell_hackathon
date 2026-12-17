package com.uyanik.app.ui.prototype

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Bundled offline learning categories and Turkish anti-fraud lessons for Uyanık Akademi.
 * Zero network or cloud dependencies; written in calm, plain Turkish for 65+ readers.
 */
enum class AcademyCategory(
    val title: String,
    val description: String,
) {
    TELEFON(
        title = "Telefon Dolandırıcılığı",
        description = "Sahte polis, savcı ve banka aramalarını tanıyın.",
    ),
    SMS(
        title = "Sahte SMS ve Mesajlar",
        description = "Sahte kargo ve ödül mesajlarını ayırt edin.",
    ),
    INTERNET(
        title = "İnternet Güvenliği",
        description = "Sahte internet siteleri ve bağlantı tuzaklarına dikkat edin.",
    ),
    BANKA(
        title = "Para ve Bankacılık Güvenliği",
        description = "IBAN, kart ve para transferi kurallarını öğrenin.",
    ),
    GUNLUK(
        title = "Günlük Hayatta Dolandırıcılık",
        description = "Şifre, doğrulama kodu ve günlük baskı yöntemlerini tanıyın.",
    );

    fun icon(): ImageVector = when (this) {
        TELEFON -> UyanikIcons.Phone
        SMS -> UyanikIcons.Message
        INTERNET -> UyanikIcons.Globe
        BANKA -> UyanikIcons.Bank
        GUNLUK -> UyanikIcons.Shield
    }
}

data class AcademyQuiz(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

data class AcademyLesson(
    val id: String,
    val category: AcademyCategory,
    val title: String,
    val summary: String,
    val durationMinutes: Int,
    val isFeatured: Boolean = false,
    val scenario: String,
    val whatHappened: String,
    val warningSigns: List<String>,
    val whatToDo: List<String>,
    val quiz: AcademyQuiz,
) {
    /** Spoken Turkish segments for elderly-friendly pause/resume playback via SpeechTts. */
    fun audioSegments(): List<String> = listOf(
        "$title. Örnek durum: $scenario",
        "Ne oldu? $whatHappened",
        "Dikkat işaretleri: " + warningSigns.joinToString(". "),
        "Ne yapmalısınız? " + whatToDo.joinToString(". "),
    )
}

object AcademyCatalog {
    val LESSONS: List<AcademyLesson> = listOf(
        AcademyLesson(
            id = "telefon_polis_savci",
            category = AcademyCategory.TELEFON,
            title = "Telefonla Aradılar, Ne Yapmalıyım?",
            summary = "Kendini polis veya savcı olarak tanıtan aramalarda sakin kalıp doğru adımı atın.",
            durationMinutes = 3,
            isFeatured = true,
            scenario = "Tanımadığınız bir numara aradı. Arayan kişi kendini savcı olarak tanıttı, kimlik bilgilerinizin bir olaya karıştığını söyledi ve kimseye haber vermeden evdeki altınları güvenceye almanızı istedi.",
            whatHappened = "Arayan kişi korku ve acele duygusu oluşturarak düşünmenize fırsat vermeden sizi yönlendirmeye çalıştı. Resmi görevliler telefonla para, altın veya gizlilik istemez.",
            warningSigns = listOf(
                "Kendini polis, savcı veya asker olarak tanıtıp para ya da altın istemek",
                "\"Eşinize ya da çocuklarınıza bile söylemeyin\" diyerek gizlilik istemek",
                "Telefonu kapatmamanız için baskı yapmak ve acele ettirmek",
            ),
            whatToDo = listOf(
                "Sakin kalın ve görüşmeyi hemen sonlandırın.",
                "Para, altın veya kimlik bilgisi paylaşmayın.",
                "Güvendiğiniz bir yakınınızı arayın; gerekirse 112'yi kendiniz tuşlayarak bilgi alın.",
            ),
            quiz = AcademyQuiz(
                question = "Telefonda kendini savcı olarak tanıtan biri evdeki altınları bir görevliye vermenizi isterse ne yapmalısınız?",
                options = listOf(
                    "Telefonu hemen kapatıp bir yakınıma danışırım.",
                    "Kimseye söylemeden isteneni hazırlarım.",
                    "Arayanın söylediği numarayı geri ararım.",
                ),
                correctIndex = 0,
                explanation = "Doğru. Polis veya savcı telefonla para ya da altın istemez; telefonu kapatıp yakınınıza danışmak en güvenli adımdır.",
            ),
        ),
        AcademyLesson(
            id = "telefon_banka",
            category = AcademyCategory.TELEFON,
            title = "Banka Görevlisi Taklidi",
            summary = "Hesabınız risk altında diyerek şifre veya onay kodu isteyen aramaları tanıyın.",
            durationMinutes = 3,
            scenario = "Kendini bankanızın güvenlik biriminden olarak tanıtan biri, kartınızdan şüpheli bir işlem yapıldığını söyledi ve işlemi iptal etmek için telefonunuza gelen kodu okumanızı istedi.",
            whatHappened = "Arayan kişi bankanızın adını kullanarak güven kazanmaya ve tek kullanımlık onay kodunuzu ele geçirmeye çalıştı.",
            warningSigns = listOf(
                "Telefonunuza SMS ile gelen onay kodunu sözlü olarak istemek",
                "\"Hemen vermezseniz hesabınız kapanır\" diyerek telaşlandırmak",
                "Kart şifresi veya mobil bankacılık parolasını sormak",
            ),
            whatToDo = listOf(
                "Hiçbir onay kodunu veya şifreyi telefonda okumayın.",
                "Görüşmeyi sonlandırın.",
                "Bankanızın kart arkasında yazan resmi numarasını kendiniz arayarak durumu teyit edin.",
            ),
            quiz = AcademyQuiz(
                question = "Bankadan aradığını söyleyen bir kişi telefonunuza gelen SMS onay kodunu isterse ne yapmalısınız?",
                options = listOf(
                    "Kodu paylaşmam, görüşmeyi kapatıp bankanın resmi numarasını kendim ararım.",
                    "İşlem iptal olsun diye kodu hemen söylerim.",
                    "Sadece ilk üç rakamını paylaşırım.",
                ),
                correctIndex = 0,
                explanation = "Doğru. Banka çalışanları SMS onay kodunu veya şifrenizi sizden istemez.",
            ),
        ),
        AcademyLesson(
            id = "sms_kargo",
            category = AcademyCategory.SMS,
            title = "Sahte Kargo Mesajları",
            summary = "Beklemediğiniz bir kargo için adres güncelleme bağlantısı içeren mesajları ayırt edin.",
            durationMinutes = 2,
            scenario = "Telefonunuza \"Kargonuz adres eksikliği nedeniyle teslim edilemedi, hemen güncellemek için bağlantıya dokunun\" yazılı bir kısa mesaj geldi.",
            whatHappened = "Mesajdaki bağlantı gerçek bir kargo firmasına değil, kart ve kişisel bilgi toplamak için hazırlanmış sahte bir sayfaya yönlendirebilir.",
            warningSigns = listOf(
                "Sipariş vermediğiniz hâlde acil teslimat mesajı gelmesi",
                "Kısaltılmış veya tanımadığınız internet adresleri içermesi",
                "Küçük bir yeniden gönderim ücreti için kart bilgisi istemesi",
            ),
            whatToDo = listOf(
                "Mesaj içindeki bağlantıya dokunmayın.",
                "Gerçekten bir kargonuz varsa alışveriş yaptığınız siteden veya resmi kargo numarasından kontrol edin.",
                "Emin değilseniz bir yakınınıza gösterin.",
            ),
            quiz = AcademyQuiz(
                question = "Beklemediğiniz bir kargo için bağlantı içeren SMS geldiğinde en doğru davranış hangisidir?",
                options = listOf(
                    "Bağlantıya dokunmadan mesajı görmezden gelirim veya yakınlarıma sorarım.",
                    "Bağlantıyı açıp kart bilgilerimi girerim.",
                    "Mesajı gönderen numaraya kimlik numaramı yazarım.",
                ),
                correctIndex = 0,
                explanation = "Doğru. Tanımadığınız mesajlardaki bağlantılara dokunmamak sizi sahte sayfalardan korur.",
            ),
        ),
        AcademyLesson(
            id = "sms_odul",
            category = AcademyCategory.SMS,
            title = "Ödül ve Hediye Dolandırıcılığı",
            summary = "Katılmadığınız çekilişlerden ödül kazandığınızı söyleyen mesajlara karşı dikkatli olun.",
            durationMinutes = 2,
            scenario = "\"Tebrikler, 50.000 TL ödül kazandınız! Ödülünüzü almak için işlem ücretini bugün yatırın\" şeklinde bir mesaj aldınız.",
            whatHappened = "Heyecan ve fırsat hissi oluşturularak sizden ön ödeme veya kişisel bilgi alınmaya çalışıldı.",
            warningSigns = listOf(
                "Katılmadığınız bir çekilişten büyük ödül kazandığınızın söylenmesi",
                "Ödülü almak için önceden vergi veya işlem ücreti istenmesi",
                "\"Sadece bugün geçerli\" diyerek acele ettirilmesi",
            ),
            whatToDo = listOf(
                "Hiçbir ön ödeme yapmayın ve bağlantılara dokunmayın.",
                "Mesajı silin ve gönderenle iletişim kurmayın.",
                "Şüphe duyarsanız bir yakınınızla paylaşın.",
            ),
            quiz = AcademyQuiz(
                question = "Katılmadığınız bir çekilişten ödül kazandınız diyerek küçük bir işlem ücreti istenirse ne yapmalısınız?",
                options = listOf(
                    "Para göndermem, bunun dolandırıcılık girişimi olabileceğini bilirim.",
                    "Ödül büyük olduğu için ücreti gönderirim.",
                    "Banka kartımın fotoğrafını gönderirim.",
                ),
                correctIndex = 0,
                explanation = "Doğru. Gerçek bir ödül için sizden önceden para veya kart bilgisi istenmez.",
            ),
        ),
        AcademyLesson(
            id = "banka_iban",
            category = AcademyCategory.BANKA,
            title = "IBAN Üzerinden Para İsteme",
            summary = "Acil durum bahanesiyle tanımadığınız bir IBAN hesabına para göndermeden önce durup kontrol edin.",
            durationMinutes = 3,
            scenario = "Kendini bir yakınınızın arkadaşı ya da resmi görevli gibi tanıtan biri, acil bir ödeme gerektiğini söyleyerek verdiği IBAN numarasına hemen para göndermenizi istedi.",
            whatHappened = "Farklı bir kişinin adına kayıtlı IBAN'a yapılan para transferleri geri alınması çok zor işlemlere dönüşebilir.",
            warningSigns = listOf(
                "Alıcı adı ile arayan kişinin anlattığı kurum veya kişinin uyuşmaması",
                "\"Hemen gönderin, sonra konuşuruz\" şeklinde baskı kurulması",
                "Yakınınızla doğrudan görüşmenizin engellenmeye çalışılması",
            ),
            whatToDo = listOf(
                "Para göndermeden önce mutlaka bahsedilen yakınınızı kendi kayıtlı numarasından arayın.",
                "Alıcı adı uyuşmayan IBAN numaralarına transfer yapmayın.",
                "Emin olmadığınız hiçbir ödemeyi aceleyle onaylamayın.",
            ),
            quiz = AcademyQuiz(
                question = "Bir yakınınız adına acil para istendiğinde ilk yapmanız gereken nedir?",
                options = listOf(
                    "Yakınımı kendi rehberimdeki numarasından arayıp doğrudan teyit ederim.",
                    "Verilen IBAN numarasına hemen havale yaparım.",
                    "Tanımadığım kişiye kart bilgilerimi veririm.",
                ),
                correctIndex = 0,
                explanation = "Doğru. Kendi rehberinizden doğrudan teyit almak en güvenilir kontrol yöntemidir.",
            ),
        ),
        AcademyLesson(
            id = "internet_site",
            category = AcademyCategory.INTERNET,
            title = "Sahte İnternet Siteleri",
            summary = "Resmi kurum veya banka sayfalarına benzeyen sahte adresleri fark etmeyi öğrenin.",
            durationMinutes = 3,
            scenario = "Bir mesajdaki bağlantıya dokunduğunuzda e-Devlet veya bankanıza çok benzeyen bir sayfa açıldı ve sizden T.C. kimlik numaranızla şifrenizi girmenizi istedi.",
            whatHappened = "Görünüşü resmi sayfalara benzeyen sahte siteler, girdiğiniz şifreleri doğrudan karşı tarafa iletebilir.",
            warningSigns = listOf(
                "Adres çubuğunda harf hataları veya garip uzantılar bulunması",
                "Sitenin yalnızca bir mesaj veya reklam bağlantısından açılmış olması",
                "Normalde istenmeyen kart veya ek şifre bilgilerinin sorulması",
            ),
            whatToDo = listOf(
                "Mesajdan gelen bağlantılarda şifre veya kimlik bilgisi girmeyin.",
                "Resmi kurum ve banka işlemlerini yalnızca kendi bildiğiniz resmi uygulamadan yapın.",
                "Şüpheli bir sayfa açıldıysa hemen kapatın.",
            ),
            quiz = AcademyQuiz(
                question = "e-Devlet veya banka işlemlerini yaparken en güvenli yol hangisidir?",
                options = listOf(
                    "Telefonumdaki resmi uygulamayı kendim açarak giriş yapmak.",
                    "SMS ile gelen bağlantıya dokunup şifre girmek.",
                    "Arama sonucundaki ilk reklama tıklayıp bilgimi yazmak.",
                ),
                correctIndex = 0,
                explanation = "Doğru. Resmi uygulamayı kendiniz açmanız sahte internet sitelerinden korunmanıza yardımcı olur.",
            ),
        ),
        AcademyLesson(
            id = "gunluk_sifre",
            category = AcademyCategory.GUNLUK,
            title = "Şifre ve Doğrulama Kodu Talepleri",
            summary = "Telefonunuza gelen tek kullanımlık kodların neden yalnızca size özel olduğunu öğrenin.",
            durationMinutes = 2,
            scenario = "Tanıdık bir numara gibi görünen bir hesaptan \"Yanlışlıkla senin telefonuna bir kod gitti, bana hemen iletir misin?\" mesajı geldi.",
            whatHappened = "Hesabı ele geçirilmiş bir tanıdık üzerinden, sizin mesajlaşma veya banka hesabınıza giriş yapmak için doğrulama kodunuz istenebilir.",
            warningSigns = listOf(
                "\"Yanlışlıkla sana kod geldi\" bahanesiyle 6 haneli kod istenmesi",
                "Aynı kişinin normal konuşma tarzından farklı ve aceleci yazması",
                "Kodun gelme sebebinin telefonunuzdaki mesajda farklı bir uygulama olarak görünmesi",
            ),
            whatToDo = listOf(
                "Telefonunuza gelen doğrulama kodlarını hiç kimseyle paylaşmayın.",
                "Mesajı gönderen tanıdığınızı sesli olarak arayıp durumu sorun.",
                "Şüpheli bir durum fark ederseniz güvendiğiniz bir yakınınıza haber verin.",
            ),
            quiz = AcademyQuiz(
                question = "Bir tanıdığınız mesaj atıp telefonunuza yanlışlıkla gelen 6 haneli kodu isterse ne yapmalısınız?",
                options = listOf(
                    "Kodu paylaşmam, tanıdığımı telefonla arayıp kontrol ederim.",
                    "Tanıdığım olduğu için kodu hemen gönderirim.",
                    "Kodu ekran görüntüsü alıp paylaşırım.",
                ),
                correctIndex = 0,
                explanation = "Doğru. Doğrulama kodları yalnızca size özeldir ve tanıdık hesaplardan gelse bile paylaşılmamalıdır.",
            ),
        ),
    )

    val FEATURED_LESSON: AcademyLesson
        get() = LESSONS.first { it.isFeatured }

    fun lessonsFor(category: AcademyCategory): List<AcademyLesson> =
        LESSONS.filter { it.category == category }

    fun lessonById(id: String): AcademyLesson? =
        LESSONS.firstOrNull { it.id == id }

    fun categoryById(id: String): AcademyCategory? =
        AcademyCategory.entries.firstOrNull { it.name == id }
}
