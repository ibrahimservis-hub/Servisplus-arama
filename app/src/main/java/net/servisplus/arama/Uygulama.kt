package net.servisplus.arama

import android.app.Application
import kotlinx.coroutines.launch

class Uygulama : Application() {
    override fun onCreate() {
        super.onCreate()
        Depo.kur(this)
        Bildirim.kanallar(this)
        OdakDepo.baslat(this)
        try { OdakYonet.guncelle(this) } catch (_: Exception) {}
        OdakUygulama.dinleyiciyiUyandir(this)
        kotlinx.coroutines.MainScope().launch { Telesekreter.durum.collect { Kapsul.guncelle(this@Uygulama) } }
    }
}

/**
 * İbrahim (1.12): arayan tuşa bastıktan sonra sen devralana kadar fon müziği çalsın.
 * Yeni kurulumda hiç müzik olmadığı için iki bekleme müziği uygulamanın içinde üretilip Seslerim'e eklenir.
 */
object HazirSesler {
    fun kur() {
        if (Depo.metinOku("hazir_muzik") == "1") return
        val oran = 22050
        val liste = listOf("Bekleme müziği · piyano" to "piyano", "Bekleme müziği · akustik" to "akustik")
        val eklenen = liste.map { (ad, tur) ->
            val f = Depo.yeniSesDosyasi("wav").let { java.io.File(it.parentFile, "bekleme_$tur.wav") }
            val pcm = if (tur == "piyano") Muzik.piyano(oran, oran * 40) else Muzik.akustik(oran, oran * 40)
            Wav.yaz(f, ShortArray(pcm.size) { (pcm[it] * 20000).toInt().coerceIn(-32767, 32767).toShort() }, oran)
            Ses(Depo.yeniId(), ad, f.name, 40_000L, "nota").also { Depo.sesEkle(it) }
        }
        val m = Depo.menu()
        if (Depo.ses(m.bekleSesId) == null) Depo.menuYaz(m.copy(bekleSesId = eklenen[0].id))
        Depo.metinYaz("hazir_muzik", "1")
    }
}
