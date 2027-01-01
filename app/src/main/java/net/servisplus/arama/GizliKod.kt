package net.servisplus.arama

import android.annotation.SuppressLint
import android.app.AlertDialog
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
            n == "*#06#" -> {
                temizle()
                AlertDialog.Builder(a).setTitle("IMEI")
                    .setMessage("Android 10'dan sonra IMEI numarasını yalnız telefonun kendi sistemi gösterebiliyor. Ayarlar > Telefon hakkında bölümünde görünür.")
                    .setPositiveButton("Telefon hakkında") { _, _ -> try { a.startActivity(Intent(android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS)) } catch (_: Exception) {} }
                    .setNegativeButton("Kapat", null).show()
            }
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
