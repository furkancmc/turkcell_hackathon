package com.uyanik.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import com.uyanik.app.ui.prototype.*
import com.uyanik.app.ui.UyanikColors as C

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
private fun Flow(title: String, content: @Composable ColumnScope.() -> Unit) {
    ResponsiveContentContainer {
        Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState())) {
            UyanikCockpitHeader(title)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
        }
    }
}

@Composable
private fun Panel(accent: Color, side: Boolean = false, active: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = UyanikShapes.large, color = Color.White, border = if (active) BorderStroke(2.dp,C.TrustNavy) else BorderStroke(1.dp,C.NeutralSlateBorder)) {
        Column(Modifier.fillMaxWidth().stripe(accent, if (side) 4 else 5, !side).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun Command(label: String, icon: ImageVector, action: () -> Unit, bg: Color = Color.White, ink: Color = C.TrustNavy, height: Int = 58, edge: Color = ink) {
    Surface(onClick = action, color = bg, shape = UyanikShapes.medium, border = BorderStroke(if (height == 60) 2.dp else 1.5.dp,edge)) {
        Row(Modifier.fillMaxWidth().heightIn(min = height.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon,null,tint = ink)
            Text(label,color = ink,fontWeight = FontWeight.Bold,fontSize = 18.sp,lineHeight = 25.sp)
        }
    }
}

@Composable
fun QuestionFlowScreen(stepIndex: Int, question: String, heard: String, onFinishListening: (() -> Unit)? = null, onRepeatQuestion: (() -> Unit)? = null, onMarkSafeCaller: (() -> Unit)? = null) {
    val listening = stepIndex == 1
    Flow("UYANIK KORUMA • SESLİ ANALİZ") {
        Column(Modifier.background(C.TrustNavy,UyanikShapes.large).padding(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("1. Soruyor", "2. Dinliyor", "3. İnceliyor").forEachIndexed { i, label ->
                    val active = i == stepIndex
                    Text(
                        text = label,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { selected = active }
                            .background(if (active) C.BrandAmberBright else Color.White.copy(.12f), UyanikShapes.small)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        color = if (active) C.DeepInk else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Row(Modifier.fillMaxWidth().height(78.dp),horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                val wave = if (listening) rememberInfiniteTransition(label = "Ses") else null
                repeat(16) { i ->
                    val h = wave?.animateFloat(6f, 30f + (i * 17 % 37), infiniteRepeatable(tween(260 + i * 19),RepeatMode.Reverse),label = "Bar $i")?.value ?: 5f
                    Box(Modifier.width(7.dp).height(h.dp).background(if (i % 3 == 0) Color(0xFF93C5FD) else C.BrandAmberBright,RoundedCornerShape(2.dp)))
                }
            }
        }
        Panel(C.TrustNavy, side = true) {
            Text("UYANIK SORUYOR",color = C.TrustNavy,fontWeight = FontWeight.Bold)
            Text(question,Modifier.semantics { heading() },fontSize = 22.sp,lineHeight = 31.sp,fontWeight = FontWeight.Bold)
        }
        Panel(Color.Transparent, active = listening) {
            Text("ALGILANAN KONUŞMA (CİHAZ İÇİ)", color = C.TrustNavy, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(heard.ifBlank { listOf("Soru okunuyor…", "Sizi dinliyorum…", "İnceliyorum…").getOrElse(stepIndex) { "Hazırlanıyor…" } }, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = C.DeepInk, fontSize = 20.sp, lineHeight = 29.sp)
        }
        if (listening && onFinishListening != null) Command("Cevabımı Bitirdim, İncele",UyanikIcons.Mic,onFinishListening,C.TrustNavy,Color.White,64,C.TrustNavy)
        if (stepIndex != 2 && onRepeatQuestion != null) Command("Soruyu Tekrar Oku",UyanikIcons.VolumeUp,onRepeatQuestion,height = 56)
        if (stepIndex != 2 && onMarkSafeCaller != null) Command("Tanıdığımdı, Bir Daha Sorma",UyanikIcons.ShieldCheck,onMarkSafeCaller,C.SafeGreenSoft,C.SafeGreen,56,C.SafeGreenBorder)
    }
}

@Composable
fun AlertScreen(alert: Alert, signals: Set<String>, relativeName: String = "", onCallRelative: (() -> Unit)? = null, onMessageRelative: (() -> Unit)? = null, onClose: () -> Unit, onReplay: () -> Unit) {
    val red = alert == Alert.RED
    val green = alert == Alert.GREEN
    val (accent,soft,badge) = when (alert) {
        Alert.RED -> Triple(C.DangerRed,C.DangerRedSoft,"DOLANDIRICILIK ŞÜPHESİ")
        Alert.YELLOW -> Triple(C.CautionAmberDark,C.CautionAmberSoft,"DİKKAT GEREKTİREN İŞARETLER")
        Alert.GREEN -> Triple(C.SafeGreen,C.SafeGreenSoft,"BİLİNEN TEHDİT BULUNAMADI")
    }
    val title = when (alert) {
        Alert.RED -> "Telefonu Kapatın, Ödeme Yapmayın"
        Alert.YELLOW -> "Bu Görüşmede Şüpheli İşaretler Var"
        Alert.GREEN -> "Şüpheli Bir İşaret Algılanmadı"
    }
    Flow("UYANIK KORUMA • İNCELEME SONUCU") {
        Panel(accent) {
            Row(Modifier.background(soft, UyanikShapes.small).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(if (green) UyanikIcons.ShieldCheck else UyanikIcons.Warning, null, tint = accent, modifier = Modifier.size(18.dp))
                Text(badge, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Text(title, Modifier.semantics { heading(); liveRegion = if (red) LiveRegionMode.Assertive else LiveRegionMode.Polite; stateDescription = badge }, C.DeepInk, 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold)
            Text(spokenText(alert, signals, relativeName), color = C.DeepInk, fontSize = 20.sp, lineHeight = 29.sp)
            if (green) Text("Sesiniz kaydedilmedi • İnternet kullanılmadı", Modifier.fillMaxWidth().background(C.NeutralSlateSoft, UyanikShapes.small).padding(horizontal = 12.dp, vertical = 10.dp), color = C.MutedSlate, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            else if (signals.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().background(soft, UyanikShapes.medium).border(1.dp, if (red) C.DangerRedBorder else C.CautionAmberBorder, UyanikShapes.medium).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TESPİT EDİLEN TUZAK İŞARETLERİ:", color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    signals.forEach { s ->
                        Text("■ " + (Decision.DESCRIPTIONS[s] ?: s), color = C.DeepInk, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (!green && onCallRelative != null) {
            val label = if (!red) "Yakınıma Danış" else if (relativeName.isBlank()) "Güvenilir Yakınımı Hemen Ara" else "Güvenilir Yakınımı Ara ($relativeName)"
            val bg = if (red) C.SafeGreen else C.TrustNavy
            Command(label,UyanikIcons.Phone,onCallRelative,bg,Color.White,68,bg)
        }
        if (red && onMessageRelative != null) Command("Yakınıma Hazır Mesaj Gönder",UyanikIcons.Message,onMessageRelative,height = 60)
        Command("Tekrar Dinle",UyanikIcons.VolumeUp,onReplay)
        Command("Anladım, Kapat",UyanikIcons.Shield,onClose,C.NeutralSlateSoft)
    }
}

@Composable
fun StatusScreen(title: String, subtitle: String, badgeSymbol: String = "?", onRetry: (() -> Unit)? = null, onClose: (() -> Unit)? = null) {
    Flow("UYANIK KORUMA • İNCELEME SONUCU") {
        Panel(C.CautionAmberDark) {
            Icon(if (badgeSymbol == "?") UyanikIcons.Info else UyanikIcons.Warning,null,tint = C.CautionAmberDark)
            Text(title,Modifier.semantics { heading(); liveRegion = LiveRegionMode.Assertive },style = MaterialTheme.typography.headlineMedium)
            Text(subtitle,fontSize = 20.sp,lineHeight = 29.sp)
        }
        if (onRetry != null) Command("Tekrar Dene",UyanikIcons.Mic,onRetry,C.TrustNavy,Color.White,64,C.TrustNavy)
        if (onClose != null) Command("Anladım, Kapat",UyanikIcons.Shield,onClose)
    }
}
