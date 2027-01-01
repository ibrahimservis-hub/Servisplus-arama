package net.servisplus.arama

import android.telecom.Call
import android.telecom.CallScreeningService

/**
 * 1.21 Odak: gelen aramayı telefon çalmadan önce süzer.
 * Reddedilecek aramada otomatik mesaj açıksa arama sessizce geçirilir, arama servisi mesajla reddeder
 * (süzgeçten kısa mesaj gönderilemiyor). Mesaj yoksa burada doğrudan reddedilir.
 */
class OdakServisi : CallScreeningService() {
    override fun onScreenCall(d: Call.Details) {
        val izin = CallResponse.Builder().build()
        try {
            if (d.callDirection != Call.Details.DIRECTION_INCOMING) { respondToCall(d, izin); return }
            val numara = d.handle?.schemeSpecificPart
            val hat = Veri.hatSirasi(this, d.accountHandle?.id)
            val (k, o) = OdakYonet.karar(this, numara, hat)
            OdakYonet.kararHatirla(numara, k)
            when {
                k == OdakKarar.IZIN || o == null -> respondToCall(d, izin)
                k == OdakKarar.SESSIZ -> {
                    OdakYonet.reddedildi(this, numara, o, "red")
                    respondToCall(d, CallResponse.Builder().setSilenceCall(true).build())
                }
                o.mesaj && !numara.isNullOrBlank() -> {
                    // Arama servisi mesajla reddedecek; çalmasın
                    OdakYonet.reddedildi(this, numara, o, "red")
                    respondToCall(d, CallResponse.Builder().setSilenceCall(true).build())
                }
                else -> {
                    OdakYonet.reddedildi(this, numara, o, "red")
                    respondToCall(d, CallResponse.Builder().setDisallowCall(true).setRejectCall(true).setSkipNotification(true).build())
                }
            }
        } catch (_: Exception) {
            try { respondToCall(d, izin) } catch (_: Exception) {}
        }
    }
}
