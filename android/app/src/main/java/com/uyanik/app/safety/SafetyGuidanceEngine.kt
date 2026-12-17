/*
 * Copyright 2026 Uyanık Contributors
 *
 * Phase 3.4.1 (M3.4.1) — Deterministic, pure-Kotlin safety guidance engine.
 *
 * Rules:
 * - Pure Kotlin: zero Android Context, network, logging, notifications, DB, or SharedPreferences.
 * - UNKNOWN remains UNKNOWN; never converts UNKNOWN into SAFE.
 * - Never invents threat intelligence or averages risk scores.
 * - Never claims a URL or message is guaranteed safe.
 * - Distinguishes GuidanceKind (MODEL_CLASSIFIER, DETERMINISTIC_RULE, EDUCATIONAL_GUIDE, UNVERIFIED).
 * - Preserves provenance and prevents duplicate or contradictory guidance cards.
 */
package com.uyanik.app.safety

import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.protection.UnifiedProtectionResult
import com.uyanik.app.protection.UnifiedRiskCategory

object SafetyGuidanceEngine {

    private fun originFor(source: ProtectionSource?): GuidanceOrigin = when (source) {
        ProtectionSource.CALL -> GuidanceOrigin.CALL_PROTECTION
        ProtectionSource.SMS -> GuidanceOrigin.SMS_PROTECTION
        ProtectionSource.URL -> GuidanceOrigin.URL_PROTECTION
        null -> GuidanceOrigin.GENERAL_ASSISTANCE
    }

    private fun kindFor(source: ProtectionSource?, category: UnifiedRiskCategory?): GuidanceKind = when {
        category == null || category == UnifiedRiskCategory.UNKNOWN -> GuidanceKind.UNVERIFIED
        source == ProtectionSource.CALL -> GuidanceKind.MODEL_CLASSIFIER
        source == ProtectionSource.SMS || source == ProtectionSource.URL -> GuidanceKind.DETERMINISTIC_RULE
        else -> GuidanceKind.EDUCATIONAL_GUIDE
    }

    /**
     * Evaluates a transient [SafetyContextSnapshot] into a deterministic, deduplicated list
     * of [SafetyGuidanceCard]s. Identical inputs always yield identical outputs.
     */
    fun generate(snapshot: SafetyContextSnapshot): List<SafetyGuidanceCard> {
        val cards = mutableListOf<SafetyGuidanceCard>()
        val seenIds = mutableSetOf<String>()

        fun addUnique(card: SafetyGuidanceCard) {
            if (seenIds.add(card.id)) {
                cards.add(card)
            }
        }

        // Empty or unclassified session -> calm educational guidance, NEVER a SAFE verdict
        if (snapshot.eventCount == 0 || snapshot.highestCategory == null || snapshot.highestCategory == UnifiedRiskCategory.UNKNOWN) {
            val isUnclassified = snapshot.eventCount > 0 && snapshot.highestCategory == UnifiedRiskCategory.UNKNOWN
            addUnique(
                SafetyGuidanceCard(
                    id = if (isUnclassified) "guidance_unknown" else "guidance_empty_welcome",
                    titleTr = if (isUnclassified) "Değerlendirilemeyen İnceleme" else "Birlikte Dikkatli Olalım",
                    explanationTr = if (isUnclassified) {
                        "Son inceleme yetersiz veya çözümlenemeyen bilgi nedeniyle tamamlanamadı. Değerlendirilemeyen bir içerik güvenli kabul edilmez."
                    } else {
                        "Bu oturumda henüz bir inceleme yapılmadı. Şüphelendiğiniz bir çağrıyı, mesajı veya bağlantıyı cihaz içinde kontrol edebilirsiniz."
                    },
                    origin = if (isUnclassified) originFor(snapshot.lastSource) else GuidanceOrigin.GENERAL_ASSISTANCE,
                    kind = if (isUnclassified) GuidanceKind.UNVERIFIED else GuidanceKind.EDUCATIONAL_GUIDE,
                    stepsTr = listOf(
                        "Polis, savcı veya banka görevlileri telefonla ya da SMS ile para, altın, şifre istemez.",
                        "Şüpheli bir SMS veya bağlantıyı Koruma sekmesinden tıklamadan inceleyin.",
                    ),
                    provenance = snapshot.lastProvenance,
                    handoffAction = SafetyHandoffAction.OpenSmsCheck,
                )
            )
            return cards
        }

        val origin = originFor(snapshot.lastSource)
        val kind = kindFor(snapshot.lastSource, snapshot.highestCategory)

        // Primary verdict-aligned guidance card (highest severity wins; no score averaging)
        when (snapshot.highestCategory) {
            UnifiedRiskCategory.HIGH_RISK -> {
                val src = snapshot.lastSource
                addUnique(
                    SafetyGuidanceCard(
                        id = "guidance_high_risk_${src?.name ?: "GENERAL"}",
                        titleTr = "Yüksek Riskli Bulgu: Acele Etmeyin",
                        explanationTr = "Bu oturumdaki incelemelerde birden fazla güçlü dolandırıcılık belirtisi görüldü. Herhangi bir işlem yapmadan durun ve doğrulayın.",
                        origin = origin,
                        kind = kind,
                        stepsTr = listOf(
                            "Bağlantılara tıklamayın; şifre, kart bilgisi veya tek kullanımlık kod paylaşmayın.",
                            "Mesajdaki veya aramadaki numarayı değil, kurumun bildiğiniz resmi numarasını kendiniz arayın.",
                            "İsterseniz Ailem sekmesinden güvendiğiniz bir yakınınızla konuşun.",
                        ),
                        provenance = snapshot.lastProvenance,
                        handoffAction = src?.let { SafetyHandoffAction.OpenFamilyHelp(UnifiedRiskCategory.HIGH_RISK, it) },
                    )
                )
            }
            UnifiedRiskCategory.SUSPICIOUS -> {
                val src = snapshot.lastSource
                addUnique(
                    SafetyGuidanceCard(
                        id = "guidance_suspicious_${src?.name ?: "GENERAL"}",
                        titleTr = "Dikkat Gerektiren İşaretler Var",
                        explanationTr = "Bu oturumdaki incelemelerde temkinli olmayı gerektiren bazı işaretler bulundu. Emin olmadan bilgi paylaşmayın.",
                        origin = origin,
                        kind = kind,
                        stepsTr = listOf(
                            "Resmi kurumun uygulamasından veya resmi telefon numarasından durumu doğrulayın.",
                            "Kısaltılmış veya tanımadığınız adreslerde giriş yapmayın.",
                        ),
                        provenance = snapshot.lastProvenance,
                        handoffAction = src?.let { SafetyHandoffAction.OpenFamilyHelp(UnifiedRiskCategory.SUSPICIOUS, it) },
                    )
                )
            }
            UnifiedRiskCategory.SAFE -> {
                addUnique(
                    SafetyGuidanceCard(
                        id = "guidance_safe_${snapshot.lastSource?.name ?: "GENERAL"}",
                        titleTr = "Bilinen Bir Tehdit Bulunamadı",
                        explanationTr = "Bu oturumdaki incelemelerde bilinen bir dolandırıcılık belirtisi saptanmadı. Bu sonuç kesin güvenlik garantisi değildir; yine de dikkatli olun.",
                        origin = origin,
                        kind = kind,
                        stepsTr = listOf(
                            "Tek kullanımlık onay kodlarını ve şifrelerinizi kimseyle paylaşmayın.",
                            "Yeni bir şüpheli durum olursa tekrar kontrol edin.",
                        ),
                        provenance = snapshot.lastProvenance,
                    )
                )
            }
            UnifiedRiskCategory.UNKNOWN -> Unit // handled above
        }

        // Secondary educational recommendation card (clearly labeled EDUCATIONAL_GUIDE, never a verdict)
        val matchedLessonId = AcademyRecommendationEngine.lessonIdForIndicators(snapshot.lastIndicatorCodes)
        val lessonMeta = matchedLessonId?.let { AcademyRecommendationEngine.findLesson(it) }
        if (lessonMeta != null) {
            addUnique(
                SafetyGuidanceCard(
                    id = "guidance_lesson_${lessonMeta.id}",
                    titleTr = "İlgili Kısa Eğitim: ${lessonMeta.titleTr}",
                    explanationTr = "Bu kart genel eğitim rehberidir; yeni bir tehdit değerlendirmesi değildir. Konuyla ilgili kısa dersi çevrimdışı okuyabilir veya dinleyebilirsiniz.",
                    origin = GuidanceOrigin.ACADEMY,
                    kind = GuidanceKind.EDUCATIONAL_GUIDE,
                    stepsTr = listOf("Kısa senaryoyu inceleyin ve dikkat işaretlerini gözden geçirin."),
                    recommendedLessonId = lessonMeta.id,
                    handoffAction = SafetyHandoffAction.OpenAcademyLesson(lessonMeta.id),
                )
            )
        }

        return cards
    }

    /**
     * Convenience helper explaining a single [UnifiedProtectionResult] using its redacted summary.
     */
    fun explainResult(unified: UnifiedProtectionResult): List<SafetyGuidanceCard> =
        explainRedactedSummary(RedactedProtectionSummary.from(unified))

    /**
     * Explains an already-redacted [RedactedProtectionSummary] without requiring raw content.
     */
    fun explainRedactedSummary(summary: RedactedProtectionSummary): List<SafetyGuidanceCard> {
        val snapshot = SafetyContextSnapshot.of(
            highestCategory = summary.category,
            eventCount = 1,
            lastSource = summary.source,
            lastProvenance = summary.provenance,
            lastIndicatorCodes = summary.indicatorCodes,
        )
        return generate(snapshot)
    }

    /**
     * Human-readable, calm Turkish explanation for a single allowlisted indicator/signal code.
     * Unknown codes are never echoed verbatim to avoid leaking unintended strings.
     */
    fun explainIndicatorCodeTr(code: String): String = when (code) {
        // Call classifier signals
        "resmi_kimlik_iddiasi" -> "Resmi kurum veya görevli (polis, savcı, banka) kimliği iddiası."
        "para_altin_talebi" -> "Para, altın veya değerli eşya gönderimi talebi."
        "sifre_bilgi_talebi" -> "Şifre, kart bilgisi veya tek kullanımlık doğrulama kodu talebi."
        "tehdit_aciliyet" -> "Korku, tehdit veya hemen işlem yapma baskısı."
        "gizlilik_telkini" -> "Kimseye söylememe veya görüşmeyi gizli tutma telkini."
        "kurye_teslim" -> "Adrese kurye/görevli yönlendirme veya elden teslim talebi."
        "CALL_UNCLASSIFIED" -> "Görüşme özeti alınamadı veya değerlendirilemedi."
        "CALL_NO_SIGNAL" -> "Bilinen çağrı dolandırıcılığı sinyali saptanmadı."
        // SMS indicators
        "URL_INDICATOR" -> "Mesaj içinde dış bir internet bağlantısı bulunuyor."
        "FOREIGN_SENDER" -> "Gönderici bilgisi yabancı veya olağandışı biçimde."
        "PREMIUM_SENDER" -> "Özel/ücretli hat veya olağandışı kısa kod işareti."
        "SENDER_BRAND_MISMATCH" -> "Gönderici adı ile mesajda adı geçen kurum uyuşmuyor."
        "CARGO_FEE" -> "Kargo teslimatı veya ek ücret/gümrük talebi ifadesi."
        "HGS_LEGAL" -> "HGS borcu, icra veya yasal takip baskısı ifadesi."
        "EDEVLET_AID" -> "e-Devlet, yardım veya ödeme iadesi vaadi."
        "BANK_BLOCK" -> "Hesap/kart bloke veya güvenlik doğrulaması iddiası."
        "PRIZE_SCAM" -> "Beklenmedik ödül, çekiliş veya hediye vaadi."
        "CREDENTIAL_ASK" -> "Şifre, kimlik veya onay kodu istenmesi."
        "URGENCY" -> "Aciliyet ve hızlı hareket etme baskısı."
        "IBAN_PAYMENT" -> "IBAN'a para transferi veya ödeme yönlendirmesi."
        "BENIGN_OTP" -> "Tek kullanımlık doğrulama kodu kalıbı (yine de paylaşmayın)."
        "EMPTY_INPUT" -> "İncelenecek metin boş bırakıldı."
        "TOO_SHORT" -> "Metin güvenilir bir değerlendirme için çok kısa."
        "NO_KNOWN_INDICATOR" -> "Bilinen bir dolandırıcılık işareti tespit edilmedi."
        // URL indicators
        "DANGEROUS_SCHEME" -> "Güvensiz veya olağandışı bağlantı protokolü."
        "MALFORMED_URL" -> "Bağlantı adresi çözümlenemedi."
        "IP_HOST" -> "Alan adı yerine doğrudan sayısal IP adresi kullanılıyor."
        "URL_SHORTENER" -> "Gerçek hedefi gizleyen kısaltılmış bağlantı servisi."
        "PUNYCODE_IDN" -> "Farklı alfabe kodlaması (xn--) içeriyor."
        "HOMOGRAPH_SCRIPT" -> "Birbirine benzeyen farklı alfabe karakterleri içeriyor."
        "SUSPICIOUS_SUBDOMAIN" -> "Kurum adını taklit edebilecek alt alan adı yapısı."
        "BRAND_IMPERSONATION" -> "Bilinen bir kurum adına benzer alan adı."
        "EXCESSIVE_SUBDOMAINS" -> "Alışılmadık derecede çok sayıda alt alan adı."
        "RISKY_TLD" -> "Dolandırıcılıkta sık rastlanan alan adı uzantısı."
        "AT_USERINFO" -> "Adreste gerçek hedefi gizleyebilen '@' işareti."
        "NON_STANDARD_PORT" -> "Standart dışı bağlantı portu belirtilmiş."
        "TRAILING_DOT" -> "Alan adı sonunda olağandışı nokta karakteri."
        "CONTROL_CHARS" -> "Görünmeyen veya geçersiz kontrol karakterleri."
        "DOUBLE_ENCODING" -> "Çift katmanlı kodlanmış adres karakterleri."
        "MALFORMED_ENCODING" -> "Bozuk yüzde kodlaması."
        "EXCESSIVE_LENGTH" -> "Olağandışı derecede uzun bağlantı adresi."
        "CREDENTIAL_LURE" -> "Giriş/şifre sayfası yönlendirmesi ifadesi."
        "BANKING_PAYMENT_LURE" -> "Bankacılık veya ödeme sayfası ifadesi."
        "SUSPICIOUS_EXTENSION" -> "Riskli indirilebilir dosya uzantısı."
        "MISLEADING_PATH" -> "Kurum adı içeren yanıltıcı yol yapısı."
        else -> "Bilinen genel bir dikkat işareti."
    }

    /**
     * Builds a complete, structured, deterministic Turkish explanation for a
     * [RedactedProtectionSummary] — used by Uyanık Asistan without exposing raw PII.
     */
    fun buildStructuredExplanation(summary: RedactedProtectionSummary): StructuredProtectionExplanation {
        val origin = originFor(summary.source)
        val kind = summary.kind
        val filteredCodes = SafetyCodeAllowlist.filterCodes(summary.indicatorCodes).toList()
        val indicatorLines = filteredCodes.map { explainIndicatorCodeTr(it) }
        val lessonId = AcademyRecommendationEngine.lessonIdForIndicators(filteredCodes)

        val headline = when (summary.category) {
            UnifiedRiskCategory.HIGH_RISK -> "${summary.source.labelTr}: Yüksek Riskli Bulgu"
            UnifiedRiskCategory.SUSPICIOUS -> "${summary.source.labelTr}: Dikkat Gerektiren İşaretler"
            UnifiedRiskCategory.SAFE -> "${summary.source.labelTr}: Bilinen Tehdit Bulunamadı"
            UnifiedRiskCategory.UNKNOWN -> "${summary.source.labelTr}: Değerlendirilemedi"
        }

        val whatItMeans = when (summary.category) {
            UnifiedRiskCategory.HIGH_RISK ->
                "İnceleme, dolandırıcılık girişimlerinde sık görülen birden fazla güçlü belirti saptadı. İşlem yapmadan önce durup bağımsız kanallardan doğrulamanız gerekir."
            UnifiedRiskCategory.SUSPICIOUS ->
                "İnceleme bazı temkin gerektiren işaretler buldu. Bu durum tek başına kesin dolandırıcılık kanıtı değildir ancak ek doğrulama gerektirir."
            UnifiedRiskCategory.SAFE ->
                "Cihaz içi inceleme bilinen bir dolandırıcılık işareti bulmadı. Yine de bu sonuç kesin güvenlik garantisi vermez."
            UnifiedRiskCategory.UNKNOWN ->
                "Girilen bilgi eksik, çok kısa veya çözümlenemediği için bir risk kararı üretilemedi. Değerlendirilemeyen bir içerik güvenli kabul edilmez."
        }

        val whatItEstablishes = when (kind) {
            GuidanceKind.MODEL_CLASSIFIER ->
                "Cihaz içi çağrı modeli (clf4), aktardığınız ifadelerde yukarıdaki risk kalıplarının olup olmadığını değerlendirdi."
            GuidanceKind.DETERMINISTIC_RULE ->
                "Çevrimdışı kural motoru, metin veya adres yapısındaki teknik ve sezgisel işaretleri kontrol etti."
            GuidanceKind.UNVERIFIED ->
                "Bu inceleme yalnızca eldeki bilginin karar vermeye yetmediğini gösterir."
            GuidanceKind.EDUCATIONAL_GUIDE ->
                "Bu açıklama genel güvenlik rehberliği sunar."
        }

        val whatItDoesNotEstablish = when (summary.source) {
            ProtectionSource.CALL ->
                "Canlı telefon görüşmesi sesi dinlenmez, arayan kişinin gerçek kimliği doğrulanmaz ve yeni/bilinmeyen yöntemler kaçırılabilir."
            ProtectionSource.SMS ->
                "Gönderenin gerçek kimliği operatör üzerinden doğrulanmaz ve mesajdaki bağlantıların hedef sayfası internete bağlanılarak açılmaz."
            ProtectionSource.URL ->
                "Siteye bağlanılmaz, sayfa içeriği veya canlı itibar veritabanı sorgulanmaz; temiz görünen bir alan adı bile yeni açılmış sahte bir site olabilir."
        }

        val whyUnknown = if (summary.category == UnifiedRiskCategory.UNKNOWN) {
            "Uyanık, emin olamadığı veya eksik kalan bir girdiyi asla 'güvenli' olarak işaretlemez. Daha net bilgiyle tekrar deneyebilir veya doğrudan bir yakınınıza danışabilirsiniz."
        } else {
            null
        }

        val nextSteps = when (summary.category) {
            UnifiedRiskCategory.HIGH_RISK -> listOf(
                "Bağlantılara tıklamayın; şifre, kart bilgisi, para veya tek kullanımlık kod paylaşmayın.",
                "İlgili kurumu kendi bildiğiniz resmi telefon numarasından arayarak doğrulayın.",
                "İsterseniz Ailem sekmesinden güvendiğiniz bir yakınınızdan yardım isteyin.",
            )
            UnifiedRiskCategory.SUSPICIOUS -> listOf(
                "Acele etmeyin; göndereni veya arayanı resmi kanallardan teyit edin.",
                "Kişisel bilgi veya onay kodu isteniyorsa paylaşmayın.",
                "Emin olamıyorsanız güvendiğiniz bir yakınınıza sorun.",
            )
            UnifiedRiskCategory.SAFE -> listOf(
                "Tek kullanımlık onay kodlarını ve şifrelerinizi hiç kimseyle paylaşmayın.",
                "Sonradan şüpheli bir talep gelirse yeniden kontrol edin.",
            )
            UnifiedRiskCategory.UNKNOWN -> listOf(
                "Elinizde daha açık bir metin veya geçerli bir adres varsa yeniden inceleyin.",
                "Şüpheniz sürüyorsa işlem yapmadan bir yakınınıza veya ilgili kurumun resmi hattına danışın.",
            )
        }

        return StructuredProtectionExplanation(
            summary = summary,
            headlineTr = headline,
            whatItMeansTr = whatItMeans,
            indicatorExplanationsTr = indicatorLines,
            whatItEstablishesTr = whatItEstablishes,
            whatItDoesNotEstablishTr = whatItDoesNotEstablish,
            whyUnknownTr = whyUnknown,
            nextStepsTr = nextSteps,
            origin = origin,
            kind = kind,
            recommendedLessonId = lessonId,
        )
    }
}

/**
 * Immutable, deterministic, non-PII structured explanation of a [RedactedProtectionSummary].
 */
data class StructuredProtectionExplanation(
    val summary: RedactedProtectionSummary,
    val headlineTr: String,
    val whatItMeansTr: String,
    val indicatorExplanationsTr: List<String>,
    val whatItEstablishesTr: String,
    val whatItDoesNotEstablishTr: String,
    val whyUnknownTr: String?,
    val nextStepsTr: List<String>,
    val origin: GuidanceOrigin,
    val kind: GuidanceKind,
    val recommendedLessonId: String?,
)
