package net.servisplus.arama

import android.content.Context
import android.media.MediaRecorder.AudioSource
import android.telecom.Call
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.File

/** Görüşme kaydı: mikrofondan yazılır. Hoparlör açıkken iki tarafın sesi de girer. */
object Kayit {
    val kaydediyor = MutableStateFlow(false)
    private var cagri: Call? = null
    private var dosya: File? = null
    private var baslangic = 0L
    private val alan = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    const val BILGI_METNI = "Bu görüşme hizmet kalitesi için kaydedilmektedir."

    fun acildi(c: Context, call: Call) {
        val n = Cagri.numara(call)
        when (Depo.kayitModu) {
            "hepsi" -> if (Telesekreter.hatAnahtari(call) !in Depo.kayitKapaliHatlar()) basla(c, call)
            "secili" -> if (Numara.sade(n) in Depo.kayitKisiler()) basla(c, call)
        }
    }

    /** Bu kayıt Honor'un kendi kayıt servisiyle mi alınıyor. */
    private var honorla = false
    private var honorNotu: String? = null
    private var hoparloruAcik = false

    private fun kaynakAdi(k: Int) = when (k) {
        AudioSource.VOICE_CALL -> "arama sesi"
        AudioSource.VOICE_COMMUNICATION -> "iletişim sesi"
        AudioSource.VOICE_RECOGNITION -> "mikrofon (dinleyici izniyle)"
        AudioSource.MIC -> "mikrofon"
        else -> "kaynak $k"
    }

    private fun kaynakListesi(y: String) = when (y) {
        "arama", "oto", "honor" -> listOf(AudioSource.VOICE_CALL, AudioSource.VOICE_RECOGNITION, AudioSource.MIC)
        "iletisim" -> listOf(AudioSource.VOICE_COMMUNICATION, AudioSource.VOICE_RECOGNITION, AudioSource.MIC)
        "mikrofon" -> listOf(AudioSource.MIC, AudioSource.VOICE_RECOGNITION)
        else -> listOf(AudioSource.VOICE_RECOGNITION, AudioSource.MIC)
    }

    fun basla(c: Context, call: Call) {
        if (kaydediyor.value) return
        val y = Depo.kayitYontemi
        val numara = Cagri.numara(call)
        baslangic = System.currentTimeMillis()
        cagri = call; honorla = false; honorNotu = null; hoparloruAcik = false
        kaydediyor.value = true
        if (Depo.kayitBilgilendir) bilgilendir(c, numara)
        if ((y == "oto" || y == "honor") && HonorKayit.varMi(c)) {
            honorla = true
            HonorKayit.basla(c, Veri.adBul(c, numara), numara) { ok ->
                if (!kaydediyor.value || cagri != call) return@basla
                if (!ok) { honorla = false; honorNotu = HonorKayit.sonHata ?: "Honor kayıt servisi kullanılamadı"; mikrofonla(c, y) }
            }
            return
        }
        mikrofonla(c, y)
    }

    private fun mikrofonla(c: Context, y: String) {
        val f = File(Depo.kayitKlasor, "gorusme_" + System.currentTimeMillis() + ".wav")
        dosya = f
        Mikrofon.kayitBasla(c, f, kaynakListesi(y))
        if (y == "hoparlor" || Depo.kayitHoparlor) { Cagri.hoparlor(true); hoparloruAcik = true }
    }

    private fun bilgilendir(c: Context, numara: String?) {
        alan.launch {
            val f = Depo.sesDosyasi("bilgilendirme.wav")
            if (!f.exists() || f.length() < 1000) Tts.olustur(c, BILGI_METNI, 1f, "yok", null, 0f, f)
            if (f.exists() && f.length() > 1000 && Calici.calan.value == null) Calici.dosyaCal(c, f, null, "Kayıt bilgilendirmesi", null)
        }
    }

    fun durdur(c: Context) {
        if (!kaydediyor.value) return
        val call = cagri; val f = dosya
        val numara = call?.let { Cagri.numara(it) } ?: ""
        val ad = Veri.adBul(c, numara)
        val hat = call?.let { Cagri.hatSirasi(c, it) } ?: -1
        val giden = call?.details?.callDirection == Call.Details.DIRECTION_OUTGOING
        val bas = baslangic
        kaydediyor.value = false
        cagri = null; dosya = null
        if (honorla) {
            honorla = false
            HonorKayit.durdur(c, ad, numara)
            // Honor dosyayı kapatıp kaydedince alıp uygulamadaki listeye ekle
            alan.launch {
                var bulunan: Pair<File, Long>? = null
                repeat(4) { if (bulunan == null) { kotlinx.coroutines.delay(2500); bulunan = HonorKayit.dosyayiAl(c, bas, "gorusme_$bas") } }
                val b = bulunan
                if (b != null && b.second >= 1500) {
                    Depo.gorusmeEkle(Gorusme(b.first.name, numara, ad, bas, b.second, hat, giden))
                    Depo.kayitSonuc = "Son kayıt Honor'un kendi kayıt servisiyle alındı. İki tarafın sesi de olmalı, dinleyip kontrol et."
                } else Depo.kayitSonuc = "Honor kayıt servisi kayda başladı ama dosyasını bulamadım. Müzik ve ses izni verilmemiş olabilir; kayıt telefonun kendi Kayıtlar klasöründe duruyor olabilir."
            }
            return
        }
        val ms = Mikrofon.kayitBitir(c)
        val atlanan = Mikrofon.atlananlar.toList()
        val kullanilan = Mikrofon.aktifKaynak
        if (hoparloruAcik && call != null && Cagri.aramalar.value.contains(call)) Cagri.hoparlor(false)
        hoparloruAcik = false
        if (f == null) return
        if (ms < 1500) { f.delete(); return }
        WavSes.normallestir(f)
        Depo.gorusmeEkle(Gorusme(f.name, numara, ad, bas, ms, hat, giden))
        val notlar = listOfNotNull(
            honorNotu,
            if (atlanan.isNotEmpty()) atlanan.joinToString(", ") { kaynakAdi(it) }.replaceFirstChar { it.uppercase() } + " bu telefonda sessiz geldi." else null,
            "Son kayıt ${kaynakAdi(kullanilan)} ile alındı" + when (kullanilan) {
                AudioSource.VOICE_CALL -> ", iki tarafın sesi de olmalı."
                else -> if (Depo.kayitYontemi == "hoparlor" || Depo.kayitHoparlor) ", hoparlör açıktı." else ". Karşı tarafın sesi kısık ya da hiç olmayabilir; dinleyip kontrol et."
            }
        )
        Depo.kayitSonuc = notlar.joinToString(" ")
    }

    fun bitti(c: Context, call: Call) { if (cagri == call) durdur(c) }
}
