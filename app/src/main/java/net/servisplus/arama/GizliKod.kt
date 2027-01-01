package net.servisplus.arama

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import android.widget.Toast

/** 1.18: hazır telefon uygulamasındaki gibi tuş kodları ve sesli mesaj. */
object GizliKod {
    @SuppressLint("MissingPermission")
    fun kontrol(a: AnaEkran, n: String, temizle: () -> Unit) {
        when {
            n == "*#06#" -> { temizle(); a.uyari.value = "imei" }
            n.length > 8 && n.startsWith("*#*#") && n.endsWith("#*#*") -> {
                temizle()
                try { a.getSystemService(TelephonyManager::class.java).sendDialerSpecialCode(n.removePrefix("*#*#").removeSuffix("#*#*")) }
                catch (_: Exception) { Toast.makeText(a, "Kod gönderilemedi", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun sesliMesaj(a: AnaEkran) {
        try {
            a.getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("voicemail", "", null), null)
        } catch (_: Exception) { Toast.makeText(a, "Sesli mesaj numarası tanımlı değil", Toast.LENGTH_SHORT).show() }
    }
}
