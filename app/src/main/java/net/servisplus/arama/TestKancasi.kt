package net.servisplus.arama

import android.content.Intent

/** Yalnız test sürümünde: emülatör testinde ekranları açmak ve örnek veri yüklemek için. */
object TestKancasi {
    fun uygula(a: AnaEkran, i: Intent) {
        if (i.hasExtra("test_ornek") && Depo.sesler().none { it.dosya.startsWith("ornek_") }) ornekSesler()
        i.getStringExtra("test_hat")?.let { v ->
            val ad = v.split(",")
            val hatlar = Veri.hatlar(a).map { it.anahtar }.ifEmpty { listOf("tek") }
            hatlar.forEach { Depo.hatYaz(it, HatAyar(true, ad.getOrElse(0) { "menu" }, ad.getOrElse(1) { "her" }, ad.getOrElse(2) { "0" }.toIntOrNull() ?: 0)) }
        }
        i.getStringExtra("test_spam")?.let { Depo.spamEkle(it) }
        i.getStringExtra("test_sekme")?.let { a.sekme.value = it; a.sifirla() }
        // 1.21 Odak: "is" ya da "is:60" (dakika) aç, "kapat" kapat; test_odak_kisi "is,05321112233,Ahmet"
        i.getStringExtra("test_odak_kisi")?.let { v ->
            val p = v.split(","); OdakDepo.baslat(a)
            OdakDepo.odak(p[0])?.let { o -> OdakDepo.kaydet(o.copy(kisiler = o.kisiler + OdakKisi(0L, p.getOrElse(2) { p[1] }, listOf(p[1])))) }
        }
        i.getStringExtra("test_odak_ayar")?.let { v ->
            // "is,reddet,mesaj" ya da "is,sessiz,-" (adb kabuğunda | boru sayılıyor)
            val p = v.split(","); OdakDepo.baslat(a)
            OdakDepo.odak(p[0])?.let { o -> OdakDepo.kaydet(o.copy(davranis = p.getOrElse(1) { o.davranis }, mesaj = p.getOrElse(2) { "-" } == "mesaj")) }
        }
        i.getStringExtra("test_odak")?.let { v ->
            OdakDepo.baslat(a)
            if (v == "kapat") OdakYonet.kapat(a) else { val p = v.split(":"); OdakYonet.ac(a, p[0], p.getOrNull(1)?.toLongOrNull()?.let { System.currentTimeMillis() + it * 60_000 } ?: 0L) }
        }
        // 1.22: "ac"/"kapat" Rahatsız etmeyin eşlemesi; test_odak_mod "is,sustur"
        i.getStringExtra("test_odak_esle")?.let { v -> OdakDepo.baslat(a); OdakDepo.zenEsle = v == "ac"; OdakYonet.guncelle(a) }
        i.getStringExtra("test_odak_mod")?.let { v -> val p = v.split(","); OdakDepo.baslat(a); OdakDepo.odak(p[0])?.let { o -> OdakDepo.kaydet(o.copy(kisiMod = p.getOrElse(1) { "izin" })); OdakYonet.guncelle(a) } }
        if (i.hasExtra("test_odak_sayfa")) OdakSayfa.ac(i.getStringExtra("test_odak_sayfa")?.ifEmpty { null })
        i.getStringExtra("test_sayfa")?.let { s ->
            a.sayfa.value = if (s == "a_hat:ilk") "a_hat:" + (Veri.hatlar(a).firstOrNull()?.anahtar ?: "tek") else s
        }
    }

    private fun ornekSesler() {
        val oran = 22050
        val liste = listOf("Hoş geldiniz" to "bant", "Bekleme müziği" to "nota", "Kampanya duyurusu" to "duyuru", "Adres tarifi" to "konum")
        val sesler = liste.mapIndexed { i, (ad, tur) ->
            val f = Depo.yeniSesDosyasi("wav").let { java.io.File(it.parentFile, "ornek_$i.wav") }
            val pcm = if (i % 2 == 0) Muzik.piyano(oran, oran * (5 + i)) else Muzik.akustik(oran, oran * (5 + i))
            Wav.yaz(f, ShortArray(pcm.size) { (pcm[it] * 20000).toInt().toShort() }, oran)
            Ses(Depo.yeniId(), ad, f.name, (5 + i) * 1000L, tur)
        }
        sesler.forEach { Depo.sesEkle(it) }
        Depo.cevaplayincaId = sesler[0].id
        val m = Depo.menu()
        Depo.menuYaz(m.copy(karsilamaId = sesler[0].id, bekleSesId = sesler[1].id,
            tuslar = listOf(TusAyar("1", "Muhasebe", sesler[2].id), TusAyar("2", "Servis", sesler[3].id), TusAyar("3", "Bayilik işlemleri", sesler[1].id))))
    }
}
