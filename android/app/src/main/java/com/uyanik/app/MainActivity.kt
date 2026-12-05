package com.uyanik.app

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.call.CallTracker
import com.uyanik.app.ui.QuestionActivity

/** Kurulum ekrani: izinler + "arama filtreleme uygulamasi" rolu + sayaclar + elle deneme. */
class MainActivity : ComponentActivity() {
    private var refresh by mutableIntStateOf(0)

    private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    private val role = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val tracker = remember(refresh) { CallTracker(this) }
            val hasRole = remember(refresh) { getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING) }
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Uyanık", fontSize = 36.sp)
                Text("Rehber dışı arama: ${tracker.unknownCount} | toplam ${tracker.unknownTotalSeconds} sn", fontSize = 20.sp)
                Text("Soru eşiği: ${tracker.minSeconds} sn. Ses kaydedilmez, internet kullanılmaz.", fontSize = 18.sp)
                Text("Arama filtreleme rolü: ${if (hasRole) "verildi" else "GEREKLİ"}", fontSize = 20.sp)
                Button(onClick = {
                    perms.launch(arrayOf(
                        Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CONTACTS,
                        Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS,
                    ))
                }) { Text("1) İzinleri ver", fontSize = 20.sp) }
                Button(onClick = {
                    role.launch(getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                }) { Text("2) Arama filtreleme rolünü ver", fontSize = 20.sp) }
                Button(onClick = { startActivity(Intent(this@MainActivity, QuestionActivity::class.java)) }) {
                    Text("Soru ekranını şimdi dene", fontSize = 20.sp)
                }
            }
        }
    }
}
