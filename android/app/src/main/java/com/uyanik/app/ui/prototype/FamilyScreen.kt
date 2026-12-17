package com.uyanik.app.ui.prototype

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.notify.ContactStorageStatus
import com.uyanik.app.notify.FamilyMessage
import com.uyanik.app.notify.IntentFamilyNotifier
import com.uyanik.app.notify.TrustedContact
import com.uyanik.app.notify.TrustedContactStore
import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.protection.UnifiedRiskCategory
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes

/**
 * Pure, unit-testable helper for masking phone numbers and validating trusted-contact forms.
 * Never logs names or phone numbers.
 */
object FamilyContactValidator {
    data class ValidationResult(
        val isValid: Boolean,
        val normalizedPhone: String? = null,
        val errorMessage: String? = null,
    )

    /** Masks middle digits of a normalized Turkish E.164 number (+90 532 ••• 45 67) to limit exposure. */
    fun maskPhoneNumber(rawPhone: String): String {
        val norm = FamilyMessage.normalizePhone(rawPhone) ?: return "••••••••••"
        // norm is "+90XXXXXXXXXX" (length 13)
        val area = norm.substring(3, 6)
        val last4a = norm.substring(9, 11)
        val last4b = norm.substring(11, 13)
        return "+90 $area ••• $last4a $last4b"
    }

    fun validate(
        rawName: String,
        rawPhone: String,
        existingContact: TrustedContact?,
        isEditing: Boolean,
    ): ValidationResult {
        val cleanName = rawName.trim()
        if (cleanName.isEmpty()) {
            return ValidationResult(false, errorMessage = "Lütfen yakınınızın adını ve soyadını yazın.")
        }
        val normalized = FamilyMessage.normalizePhone(rawPhone)
            ?: return ValidationResult(
                false,
                errorMessage = "Geçerli bir Türkiye telefon numarası girin (ör. 05XX XXX XX XX).",
            )
        val existingNorm = existingContact?.takeIf { it.isConfigured }?.let {
            FamilyMessage.normalizePhone(it.phone)
        }
        if (!isEditing && existingNorm != null && existingNorm == normalized) {
            return ValidationResult(
                false,
                errorMessage = "Bu telefon numarası zaten güvenilir yakın olarak kayıtlı.",
            )
        }
        return ValidationResult(true, normalizedPhone = normalized)
    }
}

/**
 * Phase 3.1 Family & Trusted Contacts experience ("Ailem").
 *
 * Strictly reuses:
 * - [TrustedContactStore] (Android Keystore AES-256-GCM + field-bound AAD, fail-closed recovery)
 * - [IntentFamilyNotifier] (ACTION_SENDTO + smsto:, zero SEND_SMS or INTERNET permissions)
 * Never stores plaintext contact caches or introduces secondary SharedPreferences.
 */
@Composable
fun FamilyScreen(
    onOpenSettings: () -> Unit,
    helpContextCategory: UnifiedRiskCategory? = null,
    helpContextSource: ProtectionSource? = null,
    onClearHelpContext: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val contactStore = remember(context) { TrustedContactStore(context) }
    val notifier = remember(context, contactStore) { IntentFamilyNotifier(context, contactStore) }

    var loadResult by remember { mutableStateOf(contactStore.loadWithStatus()) }
    val trusted = loadResult.contact
    val needsRecovery = loadResult.status == ContactStorageStatus.NEEDS_RECOVERY

    var showFormDialog by remember { mutableStateOf(false) }
    var isEditingMode by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showHelpSelectDialog by remember { mutableStateOf(false) }
    var showHelpConfirmDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var statusBannerIsError by remember { mutableStateOf(false) }
    var lastFailedHelpBody by remember { mutableStateOf<String?>(null) }

    fun reloadContact() {
        loadResult = contactStore.loadWithStatus()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // 1. Calm Editorial Header
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "GÜVENİLİR ÇEVRE",
                        color = UyanikColors.TrustNavy,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "Ailem",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge,
                        color = UyanikColors.DeepInk,
                    )
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onOpenSettings)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Gizlilik ve KVKK ayarlarını aç"
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = UyanikIcons.Settings,
                        contentDescription = null,
                        tint = UyanikColors.TrustNavy,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Ayarlar",
                        color = UyanikColors.TrustNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Text(
                text = "Yardıma ihtiyaç duyduğunuzda güvendiğiniz kişiler yanınızda.",
                style = MaterialTheme.typography.bodyLarge,
                color = UyanikColors.MutedSlate,
            )
        }

        // Cross-domain handoff context banner (strictly closed enums — zero raw SMS/URL/PII)
        if (helpContextCategory != null && helpContextSource != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = UyanikShapes.medium,
                color = UyanikColors.TrustNavySoft,
                border = BorderStroke(1.dp, UyanikColors.TrustNavy.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Yönlendirme: ${helpContextSource.labelTr} — ${helpContextCategory.titleTr}",
                            style = MaterialTheme.typography.titleSmall,
                            color = UyanikColors.DeepInk,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Hiçbir ham mesaj veya bağlantı aktarılmadı. Aşağıdan yalnızca siz onaylarsanız SMS uygulamanız açılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = UyanikColors.MutedSlate,
                        )
                    }
                    if (onClearHelpContext != null) {
                        TextButton(
                            onClick = onClearHelpContext,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Kapat", color = UyanikColors.TrustNavy, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Feedback banner (live region for TalkBack)
        if (statusBanner != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = UyanikShapes.medium,
                color = if (statusBannerIsError) UyanikColors.DangerRedSoft else UyanikColors.SafeGreenSoft,
                border = BorderStroke(
                    1.dp,
                    if (statusBannerIsError) UyanikColors.DangerRedBorder else UyanikColors.SafeGreenBorder,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = statusBanner!!,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (statusBannerIsError) UyanikColors.DangerRed else UyanikColors.SafeGreen,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TextButton(
                            onClick = {
                                statusBanner = null
                                lastFailedHelpBody = null
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Kapat",
                                color = if (statusBannerIsError) UyanikColors.DangerRed else UyanikColors.SafeGreen,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    if (statusBannerIsError && lastFailedHelpBody != null) {
                        OutlinedButton(
                            onClick = {
                                val retryBody = lastFailedHelpBody!!
                                val opened = notifier.openHelpSms(retryBody)
                                if (opened) {
                                    statusBanner = "Mesaj ekranı hazırlandı."
                                    statusBannerIsError = false
                                    lastFailedHelpBody = null
                                } else {
                                    statusBanner = "Bu cihazda mesaj uygulaması açılamadı. Telefon uygulaması veya SMS yüklü olduğundan emin olun."
                                    statusBannerIsError = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 10.dp, bottom = 4.dp)
                                .heightIn(min = 48.dp),
                            shape = UyanikShapes.medium,
                        ) {
                            Text("Tekrar Dene", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Fail-closed Keystore recovery banner if NEEDS_RECOVERY
        if (needsRecovery) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        liveRegion = LiveRegionMode.Assertive
                        stateDescription = "Güvenlik anahtarı yenilendi, yakın bilgisi yeniden eklenmeli"
                    },
                shape = UyanikShapes.large,
                color = UyanikColors.DangerRedSoft,
                border = BorderStroke(1.dp, UyanikColors.DangerRedBorder),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = UyanikIcons.Warning,
                            contentDescription = null,
                            tint = UyanikColors.DangerRed,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Güvenlik Anahtarı Yenilendi",
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            color = UyanikColors.DangerRed,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Cihaz güvenlik anahtarı değiştiği için kayıtlı yakın bilgisi açılamadı. " +
                            "Güvenliğiniz için eski kayıt sıfırlanarak yeniden eklenmelidir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                    Button(
                        onClick = {
                            val resetOk = contactStore.recoverAndReset()
                            reloadContact()
                            if (resetOk) {
                                isEditingMode = false
                                showFormDialog = true
                            } else {
                                statusBanner = "Kayıt sıfırlanamadı. Lütfen tekrar deneyin."
                                statusBannerIsError = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = UyanikShapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UyanikColors.DangerRed,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = "Sıfırla ve Yeniden Ekle",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 2. Trusted Contacts Section ("Güvendiğim Kişiler")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "GÜVENDİĞİM KİŞİLER",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.MutedSlate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )

            if (!trusted.isConfigured) {
                // B. Calm Human-Centered Empty State
                Surface(
                    shape = UyanikShapes.large,
                    color = UyanikColors.CardWhite,
                    border = BorderStroke(1.dp, UyanikColors.CardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = UyanikShapes.medium,
                            color = UyanikColors.TrustNavySoft,
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = UyanikIcons.Family,
                                    contentDescription = null,
                                    tint = UyanikColors.TrustNavy,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Text(
                            text = "Henüz bir yakın eklemediniz.",
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleLarge,
                            color = UyanikColors.DeepInk,
                        )
                        Text(
                            text = "Güvendiğiniz bir kişiyi ekleyerek ihtiyaç duyduğunuzda kolayca yardım isteyebilirsiniz.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = UyanikColors.MutedSlate,
                        )
                        Button(
                            onClick = {
                                isEditingMode = false
                                showFormDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .semantics { contentDescription = "Yeni güvenilir yakın ekle" },
                            shape = UyanikShapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = UyanikColors.TrustNavy,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = "Yakın Ekle",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            } else {
                // A. Clean Compact Contact Row (Masked Phone + Edit & Delete Actions)
                val maskedPhone = FamilyContactValidator.maskPhoneNumber(trusted.phone)
                Surface(
                    shape = UyanikShapes.large,
                    color = UyanikColors.CardWhite,
                    border = BorderStroke(1.dp, UyanikColors.CardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = UyanikShapes.small,
                                color = UyanikColors.SafeGreenSoft,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = UyanikIcons.Family,
                                        contentDescription = null,
                                        tint = UyanikColors.SafeGreen,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = trusted.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = UyanikColors.DeepInk,
                                )
                                Text(
                                    text = maskedPhone,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = UyanikColors.MutedSlate,
                                )
                                Text(
                                    text = "Cihaz içinde şifreli (AES-256-GCM)",
                                    color = UyanikColors.SafeGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = UyanikColors.CardBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                onClick = {
                                    isEditingMode = true
                                    showFormDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics { contentDescription = "${trusted.name} bilgisini düzenle" },
                            ) {
                                Text(
                                    text = "Düzenle",
                                    color = UyanikColors.TrustNavy,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            TextButton(
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics { contentDescription = "${trusted.name} kaydını sil" },
                            ) {
                                Text(
                                    text = "Sil",
                                    color = UyanikColors.DangerRed,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Prominent Restrained "Yardım İste" Action
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "ACİL DESTEK",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.MutedSlate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Surface(
                shape = UyanikShapes.large,
                color = UyanikColors.SafeGreenSoft,
                border = BorderStroke(1.dp, UyanikColors.SafeGreenBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = UyanikShapes.small,
                            color = UyanikColors.SafeGreen,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = UyanikIcons.HelpHeart,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Yardım İste",
                                style = MaterialTheme.typography.titleLarge,
                                color = UyanikColors.DeepInk,
                            )
                            Text(
                                text = "Bir yakınınızla iletişim kurun.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = UyanikColors.DeepInk.copy(alpha = 0.82f),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (trusted.isConfigured) {
                                showHelpSelectDialog = true
                            } else {
                                isEditingMode = false
                                showFormDialog = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .semantics {
                                contentDescription = "Yardım iste. Bir yakınınızla iletişim kurun."
                            },
                        shape = UyanikShapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UyanikColors.SafeGreen,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = if (trusted.isConfigured) "Yardım İste" else "Önce Yakın Ekle",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Otomatik mesaj gönderilmez; onayınızdan sonra telefonunuzun mesaj ekranı açılır.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                }
            }
        }

        // 4. Transparent Privacy & Local-vs-External Action Explanation (Version 3.5)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "NASIL ÇALIŞIR VE GİZLİLİK",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.MutedSlate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Surface(
                shape = UyanikShapes.large,
                color = UyanikColors.CardWhite,
                border = BorderStroke(1.dp, UyanikColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "• Yalnızca cihaz içi işlemler: Yakın ekleme, düzenleme ve silme kayıtları telefonunuzda AES-256-GCM ile şifreli saklanır.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                    Text(
                        text = "• Dışa açık işlemler (sizin onayınızla): Arama veya SMS yalnızca siz onayladıktan sonra telefonunuzun kendi uygulamasında açılır. Otomatik veya sessiz bildirim gönderilmez.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                    Text(
                        text = "• Kilit ekranı gizliliği: Uzun görüşme bildirimlerinde yakınınızın adı gizlenir ve kilitli ekrandan mesaj açmak için cihaz kilidinin açılması gerekir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                    Text(
                        text = "• Paylaşılmayanlar: Ham SMS içerikleri, şüpheli bağlantılar, çağrı kayıtları ve konum bilgisi paylaşılmaz veya takip edilmez.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
    }

    // C & D. Add / Edit Trusted Contact Form + Confirmation Dialog
    if (showFormDialog) {
        TrustedContactFormDialog(
            initialName = if (isEditingMode) trusted.name else "",
            initialPhone = if (isEditingMode) trusted.phone else "",
            existingContact = trusted,
            isEditing = isEditingMode,
            onDismiss = { showFormDialog = false },
            onConfirmedSave = { cleanName, normalizedPhone ->
                val ok = contactStore.save(cleanName, normalizedPhone)
                reloadContact()
                if (ok) {
                    statusBanner = if (isEditingMode) {
                        "Güvenilir yakın bilgisi güncellendi."
                    } else {
                        "Güvenilir yakın şifreli olarak kaydedildi."
                    }
                    statusBannerIsError = false
                    showFormDialog = false
                } else {
                    statusBanner = "Yakın kaydedilemedi. Lütfen bilgileri kontrol edip tekrar deneyin."
                    statusBannerIsError = true
                }
            },
        )
    }

    // E. Explicit Delete Confirmation Dialog
    if (showDeleteDialog && trusted.isConfigured) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text("Yakını Sil", style = MaterialTheme.typography.titleLarge, color = UyanikColors.DeepInk)
            },
            text = {
                Text(
                    text = "${trusted.name} artık güvenilir yakınınız olarak kayıtlı olmayacak ve " +
                        "yardım isteği listesinde yer almayacak. Silmek istediğinizden emin misiniz?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = UyanikColors.DeepInk,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleared = contactStore.clear()
                        reloadContact()
                        showDeleteDialog = false
                        if (cleared) {
                            statusBanner = "Güvenilir yakın kaydı silindi."
                            statusBannerIsError = false
                        } else {
                            statusBanner = "Kayıt silinemedi. Lütfen tekrar deneyin."
                            statusBannerIsError = true
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.DangerRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Evet, Sil", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("İptal", color = UyanikColors.DeepInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    // F Step 1: Select Contact for Help Request
    if (showHelpSelectDialog && trusted.isConfigured) {
        val masked = FamilyContactValidator.maskPhoneNumber(trusted.phone)
        AlertDialog(
            onDismissRequest = { showHelpSelectDialog = false },
            title = {
                Text("Yakın Seçin", style = MaterialTheme.typography.titleLarge, color = UyanikColors.DeepInk)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Yardım isteği göndermek istediğiniz güvenilir yakınınızı seçin:",
                        style = MaterialTheme.typography.bodyLarge,
                        color = UyanikColors.MutedSlate,
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable {
                                showHelpSelectDialog = false
                                showHelpConfirmDialog = true
                            }
                            .semantics {
                                role = Role.Button
                                contentDescription = "${trusted.name}, $masked seç"
                            },
                        shape = UyanikShapes.medium,
                        color = UyanikColors.WarmCream,
                        border = BorderStroke(1.dp, UyanikColors.CardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = trusted.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = UyanikColors.DeepInk,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = masked,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UyanikColors.MutedSlate,
                                )
                            }
                            Icon(
                                imageVector = UyanikIcons.ChevronRight,
                                contentDescription = null,
                                tint = UyanikColors.TrustNavy,
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(
                    onClick = { showHelpSelectDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("İptal", color = UyanikColors.DeepInk, fontSize = 16.sp)
                }
            },
        )
    }

    // F Step 2: Explicit Confirmation Before Opening User's SMS App (ACTION_SENDTO, no SEND_SMS)
    if (showHelpConfirmDialog && trusted.isConfigured) {
        val masked = FamilyContactValidator.maskPhoneNumber(trusted.phone)
        val previewBody = remember(helpContextSource, helpContextCategory) {
            FamilyMessage.helpRequestBody(
                sourceLabelTr = helpContextSource?.labelTr,
                categoryTitleTr = helpContextCategory?.titleTr,
            )
        }
        AlertDialog(
            onDismissRequest = { showHelpConfirmDialog = false },
            title = {
                Text("Yardım İsteğini Onaylayın", style = MaterialTheme.typography.titleLarge, color = UyanikColors.DeepInk)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${trusted.name} ($masked) için aşağıdaki hazır mesajla telefonunuzun " +
                            "mesaj uygulaması açılacak. Mesajı siz onaylayıp göndereceksiniz.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = UyanikColors.DeepInk,
                    )
                    Surface(
                        shape = UyanikShapes.medium,
                        color = UyanikColors.WarmCream,
                        border = BorderStroke(1.dp, UyanikColors.CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "PAYLAŞILACAK ÖZET MESAJ",
                                color = UyanikColors.MutedSlate,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            )
                            Text(
                                text = previewBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = UyanikColors.DeepInk,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    Text(
                        text = "Ham SMS içeriği, bağlantılar ve konum bilgisi paylaşılmaz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = UyanikColors.MutedSlate,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHelpConfirmDialog = false
                        val opened = notifier.openHelpSms(previewBody)
                        if (!opened) {
                            statusBanner = "Bu cihazda mesaj uygulaması açılamadı. Telefon uygulaması veya SMS yüklü olduğundan emin olun."
                            statusBannerIsError = true
                            lastFailedHelpBody = previewBody
                        } else {
                            statusBanner = "Mesaj ekranı hazırlandı."
                            statusBannerIsError = false
                            lastFailedHelpBody = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.SafeGreen,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Mesaj Ekranını Aç", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showHelpConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Vazgeç", color = UyanikColors.DeepInk, fontSize = 16.sp)
                }
            },
        )
    }
}

@Composable
private fun TrustedContactFormDialog(
    initialName: String,
    initialPhone: String,
    existingContact: TrustedContact?,
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onConfirmedSave: (cleanName: String, normalizedPhone: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pendingSave by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (pendingSave != null) {
        val (confirmName, confirmPhone) = pendingSave!!
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = {
                Text("Kaydetmeden Önce Onaylayın", style = MaterialTheme.typography.titleLarge, color = UyanikColors.DeepInk)
            },
            text = {
                Text(
                    text = "$confirmName (${FamilyContactValidator.maskPhoneNumber(confirmPhone)}) " +
                        "cihaz içinde şifreli güvenilir yakın olarak kaydedilecek. Onaylıyor musunuz?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = UyanikColors.DeepInk,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingSave = null
                        onConfirmedSave(confirmName, confirmPhone)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.TrustNavy,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Onayla ve Kaydet", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { pendingSave = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Geri Dön", color = UyanikColors.DeepInk, fontSize = 16.sp)
                }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Yakını Düzenle" else "Yakın Ekle",
                style = MaterialTheme.typography.titleLarge,
                color = UyanikColors.DeepInk,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Bu bilgiler yalnızca telefonunuzda şifreli olarak saklanır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UyanikColors.MutedSlate,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Ad Soyad") },
                    placeholder = { Text("Örn. Ayşe Yılmaz") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = UyanikShapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UyanikColors.TrustNavy,
                        unfocusedBorderColor = UyanikColors.CardBorder,
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        errorMsg = null
                    },
                    label = { Text("Telefon Numarası") },
                    placeholder = { Text("05XX XXX XX XX") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = UyanikShapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UyanikColors.TrustNavy,
                        unfocusedBorderColor = UyanikColors.CardBorder,
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done,
                    ),
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                        color = UyanikColors.DangerRed,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val res = FamilyContactValidator.validate(name, phone, existingContact, isEditing)
                    if (res.isValid && res.normalizedPhone != null) {
                        pendingSave = name.trim() to res.normalizedPhone
                    } else {
                        errorMsg = res.errorMessage
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UyanikColors.TrustNavy,
                    contentColor = Color.White,
                ),
            ) {
                Text("Devam Et", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("İptal", color = UyanikColors.DeepInk, fontSize = 16.sp)
            }
        },
    )
}
