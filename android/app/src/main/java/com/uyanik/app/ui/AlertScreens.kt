package com.uyanik.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import java.util.Locale

private val TR_LOCALE = Locale("tr", "TR")

/** Alert -> ekranda ve sesli okunacak metin (buyuk yazi, yalin Turkce). */
fun spokenText(alert: Alert, signals: Set<String>, relativeName: String = ""): String = when (alert) {
    Alert.RED -> {
        val who = if (relativeName.isNotBlank()) "$relativeName'i arayın ya da ekrandaki düğmeyle ona mesaj gönderin." else "Bir yakınınızı arayın."
        "Dikkat! Bu bir dolandırıcılık olabilir. Para, altın ya da şifre vermeyin. " +
            "Telefonu kapatın. $who"
    }
    Alert.YELLOW -> "Dikkatli olun. Bu görüşmede şüpheli işaretler var. " +
        "Para, altın ya da şifre vermeyin. Emin değilseniz yakınınıza danışın."
    Alert.GREEN -> "Şüpheli bir işaret görmedim. Yine de para, altın ya da şifre isteyenlere dikkat edin."
}

@Composable
fun QuestionFlowScreen(
    stepIndex: Int, // 0=Soruyor, 1=Dinliyor, 2=Inceliyor
    question: String,
    heard: String,
    onFinishListening: (() -> Unit)? = null,
    onRepeatQuestion: (() -> Unit)? = null,
    onMarkSafeCaller: (() -> Unit)? = null,
) {
    val pulse = rememberInfiniteTransition(label = "micPulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "ringScale",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Adim gostergesi
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepPill("1. Soruyor", active = stepIndex == 0)
                StepPill("2. Dinliyor", active = stepIndex == 1)
                StepPill("3. İnceliyor", active = stepIndex == 2)
            }

            // Soru karti
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = UyanikColors.CardWhite,
                border = BorderStroke(1.5.dp, UyanikColors.CardBorder),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "UYANIK SORUYOR",
                        modifier = Modifier.semantics { heading() },
                        color = UyanikColors.TrustNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "“$question”",
                        color = UyanikColors.DeepInk,
                        fontSize = 22.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Canli mikrofon / durum halkasi
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(132.dp)) {
                if (stepIndex == 1) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .scale(ringScale)
                            .background(UyanikColors.TrustNavy.copy(alpha = 0.22f), CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .background(
                            if (stepIndex == 1) UyanikColors.TrustNavy else UyanikColors.SafeGreen,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = when (stepIndex) {
                            0 -> "🔊"
                            1 -> "🎙"
                            else -> "⏳"
                        },
                        fontSize = 36.sp,
                    )
                }
            }

            val statusMessage = when (stepIndex) {
                0 -> "Soruyu okuyorum. Bitince mikrofon açılacak, rahatça anlatın."
                1 -> "Sizi dinliyorum, rahatça anlatın..."
                else -> "Cihaz içinde inceliyorum..."
            }
            Text(
                text = statusMessage,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = statusMessage
                },
                color = UyanikColors.TrustNavy,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )

            // Canli ASR transkript kutusu
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = UyanikColors.CardWhite,
                border = BorderStroke(1.5.dp, UyanikColors.CardBorder),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DUYDUKLARIM (CİHAZ İÇİ)",
                        color = UyanikColors.MutedSlate,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (heard.isBlank()) "Konuşmanız bekleniyor…" else heard,
                        color = if (heard.isBlank()) UyanikColors.MutedSlate else UyanikColors.DeepInk,
                        fontSize = 20.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (stepIndex == 1 && onFinishListening != null) {
                Button(
                    onClick = onFinishListening,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .semantics { contentDescription = "Cevabımı bitirdim, incelemeyi başlat" },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.DeepInk,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Cevabımı Bitirdim", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                }
            }
            if (onRepeatQuestion != null && stepIndex != 2) {
                OutlinedButton(
                    onClick = onRepeatQuestion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .semantics { contentDescription = "Soruyu sesli olarak tekrar oku" },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, UyanikColors.CardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = UyanikColors.CardWhite,
                        contentColor = UyanikColors.TrustNavy,
                    ),
                ) {
                    Text("🔊 Soruyu Tekrar Oku", fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
            if (onMarkSafeCaller != null && stepIndex != 2) {
                OutlinedButton(
                    onClick = onMarkSafeCaller,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .semantics { contentDescription = "Bu numarayı tanıdık olarak işaretle ve bir daha sorma" },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, UyanikColors.SafeGreenBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = UyanikColors.SafeGreenSoft,
                        contentColor = UyanikColors.SafeGreen,
                    ),
                ) {
                    Text("✓ Tanıdığımdı, Bir Daha Sorma", fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun StepPill(label: String, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (active) UyanikColors.TrustNavySoft else UyanikColors.CardBorder,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (active) UyanikColors.TrustNavy else UyanikColors.MutedSlate,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
fun AlertScreen(
    alert: Alert,
    signals: Set<String>,
    relativeName: String = "",
    onCallRelative: (() -> Unit)? = null,
    onMessageRelative: (() -> Unit)? = null,
    onClose: () -> Unit,
    onReplay: () -> Unit,
) {
    val bg = when (alert) {
        Alert.RED -> UyanikColors.DangerRed
        Alert.YELLOW -> UyanikColors.CautionAmberSoft
        Alert.GREEN -> UyanikColors.SafeGreen
    }
    val fg = if (alert == Alert.YELLOW) UyanikColors.DeepInk else Color.White
    val titleColor = if (alert == Alert.YELLOW) UyanikColors.CautionAmberDark else Color.White
    val title = when (alert) {
        Alert.RED -> "TEHLİKE!"
        Alert.YELLOW -> "DİKKATLİ OLUN"
        Alert.GREEN -> "BİLİNEN TEHDİT BULUNAMADI"
    }
    val semanticState = when (alert) {
        Alert.RED -> "Yüksek riskli dolandırıcılık uyarısı"
        Alert.YELLOW -> "Dikkat gerektiren şüpheli işaretler"
        Alert.GREEN -> "Bilinen bir tehdit bulunamadı"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (alert == Alert.RED) {
                // Durust rozet: otomatik bildirim yok (Faz 2'de FCM/BiP). Yakina haber, asagidaki dugmelerle.
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = UyanikColors.AlertYellowBadge,
                ) {
                    Text(
                        text = "YAKININIZA HABER VERİN",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = UyanikColors.DeepInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(
                        when (alert) {
                            Alert.RED -> Color.White.copy(alpha = 0.18f)
                            Alert.YELLOW -> UyanikColors.CautionAmber
                            Alert.GREEN -> Color.White.copy(alpha = 0.18f)
                        },
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when (alert) {
                        Alert.RED -> "!"
                        Alert.YELLOW -> "⚠"
                        Alert.GREEN -> "✓"
                    },
                    color = Color.White,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                )
            }

            Text(
                text = title,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = if (alert == Alert.RED) LiveRegionMode.Assertive else LiveRegionMode.Polite
                    stateDescription = semanticState
                },
                color = titleColor,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                lineHeight = 42.sp,
            )

            Text(
                text = spokenText(alert, signals, relativeName),
                color = fg,
                fontSize = 23.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            if (signals.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = if (alert == Alert.YELLOW) UyanikColors.CardWhite else UyanikColors.DangerRedDarkOverlay,
                    border = if (alert == Alert.YELLOW) BorderStroke(2.dp, UyanikColors.CautionAmberBorder) else null,
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "FARK ETTİKLERİM:",
                            color = if (alert == Alert.YELLOW) UyanikColors.CautionAmberDark else Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        signals.forEach { s ->
                            Text(
                                text = "• " + (Decision.DESCRIPTIONS[s] ?: s),
                                color = fg,
                                fontSize = 20.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            } else if (alert == Alert.GREEN) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "Sesiniz kaydedilmedi • İnternet kullanılmadı",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onCallRelative != null && (alert == Alert.RED || alert == Alert.YELLOW)) {
                val callLabel = if (relativeName.isNotBlank()) {
                    if (alert == Alert.RED) "📞 HEMEN ARA: ${relativeName.uppercase(TR_LOCALE)}" else "📞 Yakınıma Danış ($relativeName)"
                } else {
                    if (alert == Alert.RED) "📞 YAKINIMI HEMEN ARA" else "📞 Yakınıma Danış"
                }
                Button(
                    onClick = onCallRelative,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .semantics { contentDescription = callLabel },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (alert == Alert.RED) Color.White else UyanikColors.CautionAmberDark,
                        contentColor = if (alert == Alert.RED) UyanikColors.DangerRed else Color.White,
                    ),
                ) {
                    Text(callLabel, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                }
            }

            if (onMessageRelative != null && alert == Alert.RED) {
                Button(
                    onClick = onMessageRelative,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .semantics { contentDescription = "Yakınıma acil durum mesajı gönder" },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.AlertYellowBadge,
                        contentColor = UyanikColors.DeepInk,
                    ),
                ) {
                    Text("✉ YAKINIMA MESAJ GÖNDER", fontSize = 21.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                }
            }

            Button(
                onClick = onReplay,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .semantics { contentDescription = "Uyarı sonucunu sesli olarak tekrar dinle" },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (alert == Alert.YELLOW) UyanikColors.CardWhite else Color.White.copy(alpha = 0.2f),
                    contentColor = if (alert == Alert.YELLOW) UyanikColors.CautionAmberDark else Color.White,
                ),
            ) {
                Text("🔊 Tekrar Dinle", fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }

            Button(
                onClick = onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .semantics { contentDescription = "Uyarı ekranını kapat" },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (alert) {
                        Alert.GREEN -> Color.White
                        Alert.YELLOW -> UyanikColors.CardWhite
                        Alert.RED -> UyanikColors.DangerRedDarkOverlay
                    },
                    contentColor = when (alert) {
                        Alert.GREEN -> UyanikColors.SafeGreen
                        Alert.YELLOW -> UyanikColors.DeepInk
                        Alert.RED -> Color.White
                    },
                ),
            ) {
                Text(
                    text = if (alert == Alert.GREEN) "Tamam, Kapat" else "Anladım, Kapat",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun StatusScreen(
    title: String,
    subtitle: String,
    badgeSymbol: String = "?",
    onRetry: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .padding(28.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .background(UyanikColors.CautionAmberSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badgeSymbol,
                color = UyanikColors.CautionAmberDark,
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Assertive
                stateDescription = "İnceleme sonucu üretilemedi"
            },
            color = UyanikColors.DeepInk,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = subtitle,
            modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
            },
            color = UyanikColors.MutedSlate,
            fontSize = 22.sp,
            lineHeight = 32.sp,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null || onClose != null) {
            Spacer(Modifier.height(28.dp))
            if (onRetry != null) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .semantics { contentDescription = "Sesli incelemeyi tekrar dene" },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = UyanikColors.TrustNavy, contentColor = Color.White),
                ) {
                    Text("Tekrar Dene", fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(12.dp))
            }
            if (onClose != null) {
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .semantics { contentDescription = "Ekranı kapat ve ana sayfaya dön" },
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text("Kapat", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = UyanikColors.DeepInk, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
