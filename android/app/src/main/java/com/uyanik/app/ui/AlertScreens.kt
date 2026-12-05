package com.uyanik.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision

/** Alert -> ekranda ve sesli okunacak metin (buyuk yazi). */
fun spokenText(alert: Alert, signals: Set<String>): String = when (alert) {
    Alert.RED -> "Dikkat! Bu bir dolandırıcılık olabilir. Para, altın ya da şifre vermeyin. " +
        "Telefonu kapatın ve yakınınızla konuşun. Yakınınıza haber veriliyor."
    Alert.YELLOW -> "Dikkatli olun. Bu görüşmede şüpheli işaretler var. " +
        "Para, altın ya da şifre vermeyin. Emin değilseniz yakınınıza danışın."
    Alert.GREEN -> "Şüpheli bir işaret görmedim. Yine de para ya da şifre isteyenlere dikkat edin."
}

@Composable
fun AlertScreen(alert: Alert, signals: Set<String>, onClose: () -> Unit, onReplay: () -> Unit) {
    val (bg, title) = when (alert) {
        Alert.RED -> Color(0xFFB71C1C) to "TEHLİKE"
        Alert.YELLOW -> Color(0xFFFFC107) to "DİKKAT"
        Alert.GREEN -> Color(0xFF2E7D32) to "SORUN GÖRÜNMÜYOR"
    }
    val fg = if (alert == Alert.YELLOW) Color.Black else Color.White
    Column(
        Modifier.fillMaxSize().background(bg).padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(title, color = fg, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(spokenText(alert, signals), color = fg, fontSize = 28.sp, lineHeight = 38.sp, textAlign = TextAlign.Center)
        if (signals.isNotEmpty()) {
            Text("Fark ettiklerim:", color = fg, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            signals.forEach { Text("• " + (Decision.DESCRIPTIONS[it] ?: it), color = fg, fontSize = 24.sp, lineHeight = 32.sp) }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onReplay, modifier = Modifier.fillMaxWidth().height(72.dp),
            colors = ButtonDefaults.buttonColors(containerColor = fg, contentColor = bg)) {
            Text("Tekrar dinle", fontSize = 26.sp)
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth().height(72.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
            Text("Tamam", fontSize = 26.sp)
        }
    }
}

@Composable
fun StatusScreen(title: String, subtitle: String) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(title, fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Text(subtitle, fontSize = 26.sp, lineHeight = 34.sp, textAlign = TextAlign.Center)
    }
}
