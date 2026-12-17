package com.uyanik.app.ui.prototype

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.call.CallTracker
import com.uyanik.app.notify.ContactStorageStatus
import com.uyanik.app.notify.LocalDataCleaner
import com.uyanik.app.notify.TrustedContactStore
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes

/**
 * Redesigned unified Settings, Call-Protection Setup, Recovery & KVKK Privacy screen.
 * Strictly reuses CallTracker, TrustedContactStore, and LocalDataCleaner (surfacing exact
 * LocalDataDeletionResult failures verbatim without ever claiming false deletion success).
 */
@Composable
fun SettingsPrivacyScreen(
    hasPermissions: Boolean,
    hasCallScreeningRole: Boolean,
    onRequestPermissions: () -> Unit,
    onRequestCallScreeningRole: () -> Unit,
    onBack: () -> Unit,
    onStateMutated: () -> Unit,
) {
    val context = LocalContext.current
    val tracker = remember(context) { CallTracker(context) }
    val contactStore = remember(context) { TrustedContactStore(context) }

    var contactLoad by remember { mutableStateOf(contactStore.loadWithStatus()) }
    var deleteDialog by remember { mutableStateOf(false) }
    var privacyBanner by remember { mutableStateOf<String?>(null) }
    var privacyBannerIsError by remember { mutableStateOf(false) }
    var localRefresh by remember { mutableStateOf(0) }

    val needsRecovery = contactLoad.status == ContactStorageStatus.NEEDS_RECOVERY
    val fullyReady = hasPermissions && hasCallScreeningRole

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Back Row
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onBack)
                .semantics {
                    role = Role.Button
                    contentDescription = "Koruma ekranına geri dön"
                }
                .padding(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = UyanikIcons.ArrowBack,
                contentDescription = null,
                tint = UyanikColors.TrustNavy,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "Koruma Ekranına Dön",
                color = UyanikColors.TrustNavy,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        // Header
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "SİSTEM VE GİZLİLİK",
                color = UyanikColors.TrustNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Text(
                text = "Ayarlar ve Gizlilik",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                color = UyanikColors.DeepInk,
            )
            Text(
                text = "Çağrı koruma izinleri, şifreli veri yönetimi ve KVKK kontrolleri.",
                style = MaterialTheme.typography.bodyLarge,
                color = UyanikColors.MutedSlate,
            )
        }

        // 1. Call Protection Setup Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "ÇAĞRI KORUMA KURULUMU",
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
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = if (fullyReady) "Kurulum Tamamlandı" else "Kurulum Bekleniyor",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (fullyReady) UyanikColors.SafeGreen else UyanikColors.CautionAmberDark,
                    )
                    Text(
                        text = "Rehber dışı arama: ${tracker.unknownCount} • Toplam ${tracker.unknownTotalSeconds} sn • Güvenli numara: ${tracker.safeHashCount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                    OutlinedButton(
                        onClick = onRequestPermissions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                        shape = UyanikShapes.medium,
                    ) {
                        Text(
                            text = if (hasPermissions) "✓ 1) Mikrofon ve Rehber İzinleri Verildi" else "1) Gerekli İzinleri Ver",
                            color = if (hasPermissions) UyanikColors.SafeGreen else UyanikColors.TrustNavy,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestCallScreeningRole,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                        shape = UyanikShapes.medium,
                    ) {
                        Text(
                            text = if (hasCallScreeningRole) "✓ 2) Arama Filtreleme Rolü Verildi" else "2) Arama Filtreleme Rolünü Ver",
                            color = if (hasCallScreeningRole) UyanikColors.SafeGreen else UyanikColors.TrustNavy,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    val safeHashCount = remember(localRefresh) { tracker.safeHashCount }
                    if (safeHashCount > 0) {
                        TextButton(
                            onClick = {
                                tracker.clearSafeHashes()
                                localRefresh++
                                onStateMutated()
                                privacyBanner = "Güvenli numara özetleri sıfırlandı."
                                privacyBannerIsError = false
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Güvenli numara listesini sıfırla ($safeHashCount)",
                                color = UyanikColors.MutedSlate,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // 2. Trusted Contact Keystore Status / Recovery
        if (needsRecovery) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        liveRegion = LiveRegionMode.Assertive
                        stateDescription = "Güvenilir yakın anahtarı kurtarma gerektiriyor"
                    },
                shape = UyanikShapes.large,
                color = UyanikColors.DangerRedSoft,
                border = BorderStroke(1.dp, UyanikColors.DangerRedBorder),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Güvenilir Yakın Anahtarı Yenilendi",
                        style = MaterialTheme.typography.titleMedium,
                        color = UyanikColors.DangerRed,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Cihaz anahtarı değiştiği için kayıtlı yakın açılamadı. Sıfırlayıp Aile sekmesinden yeniden ekleyebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                    Button(
                        onClick = {
                            val ok = contactStore.recoverAndReset()
                            contactLoad = contactStore.loadWithStatus()
                            privacyBanner = if (ok) {
                                "Kayıt güvenli biçimde sıfırlandı."
                            } else {
                                "Anahtar sıfırlanamadı. Lütfen tekrar deneyin."
                            }
                            privacyBannerIsError = !ok
                            onStateMutated()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = UyanikShapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UyanikColors.DangerRed,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("Anahtarı Sıfırla", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. KVKK & Local Data Deletion Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "KVKK VE GİZLİLİK",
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
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Çevrimdışı Gizlilik Güvencesi",
                        style = MaterialTheme.typography.titleLarge,
                        color = UyanikColors.DeepInk,
                    )
                    Text(
                        text = "Uyanık tamamen cihaz içinde çalışır ve internet izni kullanmaz. " +
                            "Sesiniz diske kaydedilmez. Güvenilir yakın bilginiz Android Keystore (AES-256-GCM) ile şifrelenir; " +
                            "güvenli numaralar yalnızca tek yönlü HMAC özeti olarak saklanır.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = UyanikColors.MutedSlate,
                    )
                    if (privacyBanner != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Assertive },
                            shape = UyanikShapes.small,
                            color = if (privacyBannerIsError) UyanikColors.DangerRedSoft else UyanikColors.SafeGreenSoft,
                            border = BorderStroke(
                                1.dp,
                                if (privacyBannerIsError) UyanikColors.DangerRedBorder else UyanikColors.SafeGreenBorder,
                            ),
                        ) {
                            Text(
                                text = privacyBanner!!,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                color = if (privacyBannerIsError) UyanikColors.DangerRed else UyanikColors.SafeGreen,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = UyanikColors.CardBorder)
                    OutlinedButton(
                        onClick = { deleteDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .semantics { contentDescription = "Tüm yerel kişisel verileri kalıcı olarak sil" },
                        shape = UyanikShapes.medium,
                        border = BorderStroke(1.5.dp, UyanikColors.DangerRed),
                    ) {
                        Text(
                            text = "Tüm Yerel Verileri Sil",
                            color = UyanikColors.DangerRed,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 4. Application Info
        Surface(
            shape = UyanikShapes.large,
            color = UyanikColors.NeutralSlateSoft,
            border = BorderStroke(1.dp, UyanikColors.NeutralSlateBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "UYGULAMA BİLGİSİ",
                    color = UyanikColors.MutedSlate,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = "Uyanık V2 • Sürüm 0.1.0",
                    style = MaterialTheme.typography.titleMedium,
                    color = UyanikColors.DeepInk,
                )
                Text(
                    text = "İnternetsiz çalışır • Ses kaydedilmez • Konuşma tanıma: SEDA v0.2 (CC-BY-SA-4.0)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UyanikColors.MutedSlate,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    if (deleteDialog) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            title = {
                Text("Tüm Yerel Verileri Sil", style = MaterialTheme.typography.titleLarge, color = UyanikColors.DeepInk)
            },
            text = {
                Text(
                    text = "Güvenilir yakın bilginiz, güvenlik anahtarları, güvenli numara listesi ve yerel arama sayaçları " +
                        "kalıcı olarak silinecek. Çevrimdışı yapay zekâ modelleri silinmez.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = UyanikColors.DeepInk,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val result = LocalDataCleaner.deleteAllPersonalData(context, contactStore)
                        contactLoad = contactStore.loadWithStatus()
                        localRefresh++
                        if (result.succeeded) {
                            privacyBanner = "✓ Tüm yerel kişisel verileriniz silindi."
                            privacyBannerIsError = false
                        } else {
                            privacyBanner = "Yerel verilerin bir kısmı silinemedi. Lütfen tekrar deneyin."
                            privacyBannerIsError = true
                        }
                        deleteDialog = false
                        onStateMutated()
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
                    onClick = { deleteDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("İptal", color = UyanikColors.DeepInk, fontSize = 16.sp)
                }
            },
        )
    }
}
