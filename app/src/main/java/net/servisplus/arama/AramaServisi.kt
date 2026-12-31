package net.servisplus.arama

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

/** Varsayılan arama uygulaması olunca sistem aramaları bu servise verir. */
class AramaServisi : InCallService() {

    private val geri = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            Cagri.tikla()
            Kapsul.guncelle(this@AramaServisi)
            when (state) {
                Call.STATE_ACTIVE -> {
                    if (Cagri.baslangic[call] == null) Cagri.baslangic[call] = System.currentTimeMillis()
                    Bildirim.suruyor(this@AramaServisi, call)
                    GorusmeServisi.baslat(this@AramaServisi)
                    Telesekreter.acildi(this@AramaServisi, call)
                    Kayit.acildi(this@AramaServisi, call)
                }
                Call.STATE_DISCONNECTED -> Bildirim.gelenKaldir(this@AramaServisi)
            }
        }
        override fun onDetailsChanged(call: Call, details: Call.Details) { Cagri.tikla() }
    }

    override fun onCreate() { super.onCreate(); Cagri.servis = this }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        Cagri.servis = this
        Cagri.ekle(call)
        call.registerCallback(geri)
        val d = Cagri.durum(call)
        if (d == Call.STATE_RINGING) {
            if (AramaEkrani.acik) Bildirim.gelenEkranda(this, call) else Bildirim.gelen(this, call)
            Telesekreter.caliyor(this, call)
        } else {
            val hat = call.details?.accountHandle?.id
            if (hat != null && Depo.hat(hat).kapali) {
                android.widget.Toast.makeText(this, "Bu hat aramalara kapalı", android.widget.Toast.LENGTH_LONG).show()
                Cagri.kapat(call)
                return
            }
            Bildirim.suruyor(this, call)
            GorusmeServisi.baslat(this)
        }
        ekraniAc()
        Kapsul.guncelle(this)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(geri)
        Telesekreter.bitti(call)
        Kayit.bitti(this, call)
        Cagri.cikar(call)
        if (Cagri.aramalar.value.isEmpty()) {
            Calici.durdur(this)
            Bildirim.hepsiniKaldir(this)
            GorusmeServisi.durdur(this)
        }
        Kapsul.guncelle(this)
    }

    @Deprecated("API 34 öncesi ile uyum")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        Cagri.sesDurumu.value = audioState
    }

    private fun ekraniAc() {
        try {
            startActivity(Intent(this, AramaEkrani::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        } catch (_: Exception) {
            // Arka planda açılamazsa bildirimdeki tam ekran izni devreye girer.
        }
    }

    override fun onDestroy() { if (Cagri.servis === this) Cagri.servis = null; super.onDestroy() }
}
