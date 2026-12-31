package net.servisplus.arama

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager

/** Gizli, spam listesindeki, rehberde olmayan yurt dışı ve reklam hatlarını sessizce engeller (iki hatta da). */
class EngelServisi : CallScreeningService() {
    override fun onScreenCall(d: Call.Details) {
        if (d.callDirection != Call.Details.DIRECTION_INCOMING) { izinVer(d); return }
        val numara = d.handle?.schemeSpecificPart
        val hat = d.accountHandle?.id
        val gizli = numara.isNullOrBlank() || d.handlePresentation != TelecomManager.PRESENTATION_ALLOWED
        val neden: String? = when {
            hat != null && Depo.hat(hat).kapali -> "Hat kapalı"
            gizli && Depo.engelGizli -> "Gizli numara"
            !gizli && Depo.engelSpam && Depo.engelliMi(numara, hat) -> "Engel listesi"
            !gizli && Depo.engelYurtdisi && Numara.yurtdisi(numara) && !Veri.rehberdeMi(this, numara) -> "Yurt dışı"
            !gizli && Depo.engelReklam && Numara.reklam(numara) && !Veri.rehberdeMi(this, numara) -> "Reklam hattı"
            else -> null
        }
        if (neden == null) { izinVer(d); return }
        Depo.engellendi(numara ?: "", neden)
        respondToCall(d, CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipCallLog(true)
            .setSkipNotification(true)
            .build())
        izSil(numara)
    }

    /** Bazı telefonlar "geçmişe yazma" isteğine uymuyor: engellenen aramanın kaydını birkaç saniye sonra biz sileriz. */
    private fun izSil(numara: String?) {
        val uyg = applicationContext
        val son = Numara.sade(numara)
        if (son.isNotBlank() && son.length < 7) return
        val h = android.os.Handler(android.os.Looper.getMainLooper())
        listOf(3000L, 12000L).forEach { gecik ->
            h.postDelayed({
                try {
                    val sinir = (System.currentTimeMillis() - 180_000).toString()
                    if (son.isBlank()) {
                        uyg.contentResolver.delete(android.provider.CallLog.Calls.CONTENT_URI,
                            "${android.provider.CallLog.Calls.DATE} > ? AND (${android.provider.CallLog.Calls.NUMBER} IS NULL OR ${android.provider.CallLog.Calls.NUMBER} = '' OR ${android.provider.CallLog.Calls.NUMBER_PRESENTATION} != ${android.provider.CallLog.Calls.PRESENTATION_ALLOWED})",
                            arrayOf(sinir))
                    } else {
                        uyg.contentResolver.delete(android.provider.CallLog.Calls.CONTENT_URI,
                            "${android.provider.CallLog.Calls.DATE} > ? AND ${android.provider.CallLog.Calls.NUMBER} LIKE ?", arrayOf(sinir, "%$son"))
                    }
                } catch (_: Exception) {}
            }, gecik)
        }
    }

    private fun izinVer(d: Call.Details) {
        respondToCall(d, CallResponse.Builder().build())
    }
}
