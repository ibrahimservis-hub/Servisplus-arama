package net.servisplus.arama

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

/** Varsayılan arama uygulaması olunca sistem aramaları bu servise verir. */
class AramaServisi : InCallService() {
    companion object {
        /** 1.21 Odak: sessize alınan aramalar; ekran, bildirim ve kapsül gösterilmez. */
        val sessizde: MutableSet<Call> = java.util.Collections.synchronizedSet(mutableSetOf())
    }

    private val geri = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            Cagri.tikla()
            Kapsul.guncelle(this@AramaServisi)
            if (state != Call.STATE_RINGING) YukselenZil.bitir(this@AramaServisi)
            if (state == Call.STATE_ACTIVE || state == Call.STATE_DISCONNECTED) KarsiCalma.caliyor.value = false
            when (state) {
                Call.STATE_ACTIVE -> {
                    if (Cagri.baslangic[call] == null) Cagri.baslangic[call] = System.currentTimeMillis()
                    Bildirim.suruyor(this@AramaServisi, call)
                    GorusmeServisi.baslat(this@AramaServisi)
                    Kayit.acildi(this@AramaServisi, call)
                }
                Call.STATE_DISCONNECTED -> Bildirim.gelenKaldir(this@AramaServisi)
            }
        }
        override fun onDetailsChanged(call: Call, details: Call.Details) { Cagri.tikla() }
    }

    override fun onCreate() { super.onCreate(); Cagri.servis = this }

    override fun onCallAdded(call: Call) {
        if (call.details.callDirection == Call.Details.DIRECTION_OUTGOING || call.state == Call.STATE_DIALING || call.state == Call.STATE_CONNECTING) KarsiCalma.baslat(this)
        super.onCallAdded(call)
        Cagri.servis = this
        Cagri.ekle(call)
        call.registerCallback(geri)
        val d = Cagri.durum(call)
        if (d == Call.STATE_RINGING && odakSuz(call)) { Kapsul.guncelle(this); return }
        if (d == Call.STATE_RINGING) {
            YukselenZil.baslat(this)
            // 1.23: gelen aramada üstte tek görünüm. Ekran açık ve kilitsizken kapsül gösterilir, sistemin
            // açılır bildirimi çıkmaz (sessiz kanal). Kilitliyken ya da kapsül kapalıyken tam ekran / bildirim.
            val kapsulle = !AramaEkrani.acik && Kapsul.gelendeGosterilir(this)
            if (AramaEkrani.acik || kapsulle) Bildirim.gelenEkranda(this, call) else { Bildirim.gelen(this, call); ekraniAc() }
        } else {
            Bildirim.suruyor(this, call)
            GorusmeServisi.baslat(this)
            ekraniAc()
        }
        Kapsul.guncelle(this)
    }

    /** 1.21 Odak: izin verilmeyen arama. true dönerse arama ekranı açılmaz. */
    private fun odakSuz(call: Call): Boolean {
        return try {
            val numara = call.details?.handle?.schemeSpecificPart
            var k = OdakYonet.hatirlananKarar(numara)
            var odak = OdakYonet.acik(this)?.odak
            if (k == null) {
                // Süzgeç servisi çalışmadıysa kararı burada ver
                val r = OdakYonet.karar(this, numara, Cagri.hatSirasi(this, call))
                k = r.first; odak = r.second
                OdakYonet.kararHatirla(numara, k)
                if (k != OdakKarar.IZIN && odak != null) OdakYonet.reddedildi(this, numara, odak, "red")
            }
            when {
                odak == null || k == OdakKarar.IZIN -> false
                k == OdakKarar.REDDET -> {
                    val mesaj = odak.mesaj && !numara.isNullOrBlank()
                    call.reject(mesaj, if (mesaj) odak.mesajYazi else null)
                    if (mesaj && numara != null) OdakDepo.izMesajGitti(numara)
                    true
                }
                else -> {
                    try { getSystemService(android.telecom.TelecomManager::class.java).silenceRinger() } catch (_: Exception) {}
                    Calici.durdur(this)
                    sessizde.add(call)
                    true
                }
            }
        } catch (_: Exception) { false }
    }

    override fun onCallRemoved(call: Call) {
        if (calls.none { it != call }) { KarsiCalma.durdur(this); YukselenZil.bitir(this) }
        super.onCallRemoved(call)
        call.unregisterCallback(geri)
        sessizde.remove(call)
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
