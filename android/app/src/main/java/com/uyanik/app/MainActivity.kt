package com.uyanik.app

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.uyanik.app.call.CallTracker
import com.uyanik.app.notify.TrustedContactStore
import com.uyanik.app.ui.QuestionActivity
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikTheme

/** 65+ yas dostu ana ekran: koruma kalkani, guvenilir yakin karti, sade aile kurulumu, sesli deneme. */
class MainActivity : ComponentActivity() {
    private var refresh by mutableIntStateOf(0)

    private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    private val role = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }

    private fun requiredPermissions(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.RECORD_AUDIO,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list.toTypedArray()
    }

    private fun hasAllPermissions(): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UyanikTheme {
                val tracker = remember(refresh) { CallTracker(this) }
                val contactStore = remember { TrustedContactStore(this) }
                var trusted by remember(refresh) { mutableStateOf(contactStore.load()) }
                val hasRole = remember(refresh) {
                    getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
                }
                val hasPerms = remember(refresh) { hasAllPermissions() }
                val fullyReady = hasRole && hasPerms

                var showSetup by remember(fullyReady) { mutableStateOf(!fullyReady) }
                var editDialog by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(UyanikColors.WarmCream)
                        .padding(22.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Ust baslik
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Uyanık",
                                color = UyanikColors.TrustNavy,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = "Telefon Koruma Asistanı",
                                color = UyanikColors.MutedSlate,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = UyanikColors.SafeGreenSoft,
                        ) {
                            Text(
                                text = "ÇEVRİMDIŞI",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = UyanikColors.SafeGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    // Koruma durumu kalkani
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = if (fullyReady) UyanikColors.SafeGreenSoft else UyanikColors.CautionAmberSoft,
                        border = BorderStroke(
                            2.dp,
                            if (fullyReady) UyanikColors.SafeGreenBorder else UyanikColors.CautionAmberBorder,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .background(
                                        if (fullyReady) UyanikColors.SafeGreen else UyanikColors.CautionAmber,
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (fullyReady) "✓" else "!",
                                    color = Color.White,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                            Text(
                                text = if (fullyReady) "Koruma Açık" else "Kurulum Bekleniyor",
                                color = if (fullyReady) UyanikColors.SafeGreen else UyanikColors.CautionAmberDark,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (fullyReady) {
                                    "1) Bilinmeyen görüşme 4 dk'yı geçerse hatırlatma\n" +
                                        "2) İstediğiniz an tek tuşla sesli danışma\n" +
                                        "3) Yalnız ${tracker.minSeconds}+ sn yabancı aramada kontrol"
                                } else {
                                    "Uyanık'ın çalışması için aşağıdaki 2 izni bir kez vermeniz yeterlidir."
                                },
                                color = if (fullyReady) UyanikColors.SafeGreenInk else UyanikColors.DeepInk,
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = if (fullyReady) TextAlign.Start else TextAlign.Center,
                            )
                        }
                    }

                    // Guvenilir yakin karti
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = UyanikColors.CardWhite,
                        border = BorderStroke(1.5.dp, UyanikColors.CardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "GÜVENİLİR YAKIN",
                                    color = UyanikColors.MutedSlate,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = if (trusted.isConfigured) trusted.name else "Henüz eklenmedi",
                                    color = UyanikColors.DeepInk,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = if (trusted.isConfigured) trusted.phone else "Tehlikede tek tuşla aramak için ekleyin",
                                    color = UyanikColors.MutedSlate,
                                    fontSize = 16.sp,
                                )
                            }
                            TextButton(onClick = { editDialog = true }) {
                                Text(
                                    text = if (trusted.isConfigured) "Düzenle" else "Ekle",
                                    color = UyanikColors.TrustNavy,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }

                    // Katman 2 — Ana eylem: tek tus sesli danisman
                    Button(
                        onClick = {
                            startActivity(
                                Intent(this@MainActivity, QuestionActivity::class.java)
                                    .putExtra(QuestionActivity.EXTRA_POST_CALL, false)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UyanikColors.TrustNavy,
                            contentColor = Color.White,
                        ),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🎤 Biri Aradı / Şüphelendim", fontSize = 21.sp, fontWeight = FontWeight.Black)
                            Text("Anlatın, 2 saniyede inceleyeyim", fontSize = 14.sp, color = Color.White.copy(alpha = 0.9f))
                        }
                    }

                    // Aile / kurulum bolumu (kurulum tamsa katlanabilir)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = UyanikColors.CardWhite,
                        border = BorderStroke(1.5.dp, UyanikColors.CardBorder),
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (fullyReady) "✓ Kurulum Tamamlandı" else "Aile Kurulum Adımları",
                                    color = if (fullyReady) UyanikColors.SafeGreen else UyanikColors.DeepInk,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                TextButton(onClick = { showSetup = !showSetup }) {
                                    Text(
                                        text = if (showSetup) "Gizle" else "Ayarlar",
                                        color = UyanikColors.TrustNavy,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            if (showSetup) {
                                Text(
                                    text = "Rehber dışı arama: ${tracker.unknownCount} • Toplam ${tracker.unknownTotalSeconds} sn • Güvenli işaretli: ${tracker.safeHashCount}",
                                    color = UyanikColors.MutedSlate,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "Çağrı sonrası soru eşiği (kısa aramaları elemek için):",
                                    color = UyanikColors.DeepInk,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(30, 45, 60).forEach { sec ->
                                        val selected = tracker.minSeconds == sec
                                        OutlinedButton(
                                            onClick = {
                                                tracker.minSeconds = sec
                                                refresh++
                                            },
                                            modifier = Modifier.weight(1f).height(46.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (selected) UyanikColors.TrustNavy else UyanikColors.CardWhite,
                                                contentColor = if (selected) Color.White else UyanikColors.TrustNavy,
                                            ),
                                        ) {
                                            Text("$sec sn", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                                if (tracker.safeHashCount > 0) {
                                    TextButton(
                                        onClick = {
                                            tracker.clearSafeHashes()
                                            refresh++
                                        },
                                    ) {
                                        Text(
                                            text = "Güvenli numara listesini sıfırla (${tracker.safeHashCount})",
                                            color = UyanikColors.MutedSlate,
                                            fontSize = 14.sp,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { perms.launch(requiredPermissions()) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp),
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Text(
                                        text = if (hasPerms) "✓ 1) Mikrofon & Rehber İzinleri Verildi" else "1) İzinleri Ver",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasPerms) UyanikColors.SafeGreen else UyanikColors.TrustNavy,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        role.launch(
                                            getSystemService(RoleManager::class.java)
                                                .createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp),
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Text(
                                        text = if (hasRole) "✓ 2) Arama Filtreleme Rolü Verildi" else "2) Arama Filtreleme Rolünü Ver",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasRole) UyanikColors.SafeGreen else UyanikColors.TrustNavy,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "İnternetsiz çalışır • Ses kaydedilmez • Konuşma tanıma: seda-v0.2 (CC-BY-SA-4.0)",
                        modifier = Modifier.fillMaxWidth(),
                        color = UyanikColors.MutedSlate,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                if (editDialog) {
                    TrustedContactDialog(
                        initialName = trusted.name,
                        initialPhone = trusted.phone,
                        onDismiss = { editDialog = false },
                        onSave = { name, phone ->
                            contactStore.save(name, phone)
                            trusted = contactStore.load()
                            editDialog = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrustedContactDialog(
    initialName: String,
    initialPhone: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Güvenilir Yakın", fontSize = 22.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Kırmızı uyarıda tek tuşla aramak için yalnızca bu telefonda saklanır.",
                    fontSize = 15.sp,
                    color = UyanikColors.MutedSlate,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ad (örn. Oğlum Ahmet)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon (örn. 0532 000 00 00)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone) },
                colors = ButtonDefaults.buttonColors(containerColor = UyanikColors.TrustNavy),
            ) {
                Text("Kaydet", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", fontSize = 17.sp)
            }
        },
    )
}
