package net.servisplus.arama

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat

/** 1.22: kontrol panelindeki Odak düğmesinden açılan, arkası görünen odak listesi (iPhone Denetim Merkezi gibi). */
class OdakPanelEkran : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        OdakDepo.baslat(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 31) try {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = 80 }
        } catch (_: Exception) {}
        setContent {
            UygulamaTemasi {
                // Telefon arkayı bulanıklaştıramıyorsa (bazı Honor ayarları) perde koyu olsun
                val bulanikVar = Build.VERSION.SDK_INT >= 31 && (getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true)
                OdakPanel(karartma = if (bulanikVar) 0.45f else 0.85f, kapat = { finish() }, ayarlar = {
                    startActivity(Intent(this, AnaEkran::class.java).putExtra("odak_ayar", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                    finish()
                })
            }
        }
    }

    override fun onResume() { super.onResume(); OdakYonet.kutucukYenile(this) }
}

class OdakZenAlici : android.content.BroadcastReceiver() {
    override fun onReceive(c: android.content.Context, i: Intent) { OdakZen.durumDegisti(c, i) }
}
