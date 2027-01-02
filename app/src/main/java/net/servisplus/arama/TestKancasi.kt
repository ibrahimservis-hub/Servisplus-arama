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
        // 1.22 WhatsApp: test_wa "ac"/"kapat"; test_wa_arama "Arayan Adı" (WhatsApp'ın gelen arama bildirimi gibi)
        i.getStringExtra("test_wa")?.let { v -> OdakDepo.baslat(a); OdakDepo.waAcik = v == "ac" }
        i.getStringExtra("test_wa_arama")?.replace('_', ' ')?.let { ad ->
            OdakYonet.kanallar(a)
            val pi = { eylem: String, kod: Int -> android.app.PendingIntent.getBroadcast(a, kod, Intent(a, OdakAlici::class.java).setAction(eylem).putExtra("ad", ad), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT) }
            val n = android.app.Notification.Builder(a, OdakYonet.KANAL_OZET).setSmallIcon(R.drawable.odak_ay).setContentTitle(ad).setContentText("Gelen sesli arama")
                .setCategory(android.app.Notification.CATEGORY_CALL).setOngoing(true)
                .addExtras(android.os.Bundle().apply { putBoolean("test_wa", true) })
                .addAction(android.app.Notification.Action.Builder(null, "Reddet", pi("net.servisplus.arama.TEST_WA_RED", 4398)).build())
                .addAction(android.app.Notification.Action.Builder(null, "Cevapla", pi("net.servisplus.arama.TEST_WA_CEVAP", 4397)).build())
                .build()
            a.getSystemService(android.app.NotificationManager::class.java).notify(4399, n)
        }
        i.getStringExtra("test_wa_gorusme")?.replace('_', ' ')?.let { ad ->
            OdakYonet.kanallar(a)
            val nm = a.getSystemService(android.app.NotificationManager::class.java)
            nm.cancel(4399)
            val pi = android.app.PendingIntent.getBroadcast(a, 4396, Intent(a, OdakAlici::class.java).setAction("net.servisplus.arama.TEST_WA_KAPAT"), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            nm.notify(4395, android.app.Notification.Builder(a, OdakYonet.KANAL_OZET).setSmallIcon(R.drawable.odak_ay).setContentTitle(ad).setContentText("Sesli arama sürüyor")
                .setCategory(android.app.Notification.CATEGORY_CALL).setOngoing(true).addExtras(android.os.Bundle().apply { putBoolean("test_wa", true) })
                .addAction(android.app.Notification.Action.Builder(null, "Kapat", pi).build()).build())
        }
        // 1.25 izinli uygulamalar: test_uyg "is,izin,paket1|paket2"; test_uyg_bildirim "paket" (o uygulamanın bildirimi gibi)
        i.getStringExtra("test_uyg")?.let { v -> val p = v.split(","); OdakDepo.baslat(a); OdakDepo.odak(p[0])?.let { o ->
            OdakDepo.kaydet(o.copy(uygMod = p.getOrElse(1) { "izin" }, uygulamalar = p.getOrElse(2) { "" }.split("|").filter { it.isNotBlank() })); OdakYonet.guncelle(a) } }
        // 1.26: test_uyg_kisi "com.whatsapp,Ali_Demir": izinli kişiden WhatsApp mesajı gibi
        i.getStringExtra("test_uyg_kisi")?.let { v ->
            val p = v.split(","); val ad = p.getOrElse(1) { "" }.replace('_', ' ')
            val nm = a.getSystemService(android.app.NotificationManager::class.java)
            nm.createNotificationChannel(android.app.NotificationChannel("test_uyg", "Test uygulama", android.app.NotificationManager.IMPORTANCE_DEFAULT))
            nm.notify(4370 + (ad.hashCode() and 7), android.app.Notification.Builder(a, "test_uyg").setSmallIcon(R.drawable.odak_ay).setContentTitle(ad).setContentText("Merhaba")
                .addExtras(android.os.Bundle().apply { putString("test_uyg_paket", p[0]); putString("test_uyg_kisi", ad) }).build())
        }
        // 1.29: test_odak_izin "is,favori"; test_uyg_kisi_tel "Ahmet_Yılmaz,05324182790": kişisi belli bir mesaj bildirimi
        i.getStringExtra("test_sustur")?.let { OdakDepo.baslat(a); OdakDepo.bildirimSustur = it == "ac"; OdakYonet.guncelle(a) }
        i.getStringExtra("test_zen")?.let { OdakDepo.baslat(a); OdakDepo.zenEsle = it == "ac"; OdakYonet.guncelle(a) }
        i.getStringExtra("test_odak_izin")?.let { v -> val p = v.split(","); OdakDepo.baslat(a); OdakDepo.odak(p[0])?.let { o -> OdakDepo.kaydet(o.copy(izin = p.getOrElse(1) { "secili" })); OdakYonet.guncelle(a) } }
        i.getStringExtra("test_uyg_kisi_tel")?.let { v ->
            val p = v.split(","); val ad = p[0].replace('_', ' '); val no = p.getOrElse(1) { "" }
            val nm = a.getSystemService(android.app.NotificationManager::class.java)
            nm.createNotificationChannel(android.app.NotificationChannel("test_uyg", "Test uygulama", android.app.NotificationManager.IMPORTANCE_DEFAULT))
            val kisi = android.app.Person.Builder().setName(ad).setUri("tel:$no").build()
            val stil = android.app.Notification.MessagingStyle(android.app.Person.Builder().setName("Ben").build()).addMessage("Selam", System.currentTimeMillis(), kisi)
            nm.notify(4360, android.app.Notification.Builder(a, "test_uyg").setSmallIcon(R.drawable.odak_ay).setStyle(stil).setCategory(android.app.Notification.CATEGORY_MESSAGE)
                .addPerson(kisi).addExtras(android.os.Bundle().apply { putString("test_uyg_paket", "com.whatsapp") }).build())
        }
        i.getStringExtra("test_uyg_bildirim")?.let { paket ->
            val nm = a.getSystemService(android.app.NotificationManager::class.java)
            nm.createNotificationChannel(android.app.NotificationChannel("test_uyg", "Test uygulama", android.app.NotificationManager.IMPORTANCE_DEFAULT))
            nm.notify(4380 + (paket.hashCode() and 15), android.app.Notification.Builder(a, "test_uyg").setSmallIcon(R.drawable.odak_ay).setContentTitle("Test bildirimi").setContentText(paket)
                .addExtras(android.os.Bundle().apply { putString("test_uyg_paket", paket) }).build())
        }
        // 1.26: aynı numaralı iki ayrı kişi (yinelenen kişi birleştirme denemesi)
        if (i.hasExtra("test_yinele")) {
            fun ekle(ad: String, no: String) {
                val ops = arrayListOf(
                    android.content.ContentProviderOperation.newInsert(android.provider.ContactsContract.RawContacts.CONTENT_URI)
                        .withValue(android.provider.ContactsContract.RawContacts.ACCOUNT_TYPE, null).withValue(android.provider.ContactsContract.RawContacts.ACCOUNT_NAME, null)
                        .withValue(android.provider.ContactsContract.RawContacts.AGGREGATION_MODE, android.provider.ContactsContract.RawContacts.AGGREGATION_MODE_DISABLED).build(),
                    android.content.ContentProviderOperation.newInsert(android.provider.ContactsContract.Data.CONTENT_URI).withValueBackReference(android.provider.ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(android.provider.ContactsContract.Data.MIMETYPE, android.provider.ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        .withValue(android.provider.ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, ad).build(),
                    android.content.ContentProviderOperation.newInsert(android.provider.ContactsContract.Data.CONTENT_URI).withValueBackReference(android.provider.ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(android.provider.ContactsContract.Data.MIMETYPE, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER, no).withValue(android.provider.ContactsContract.CommonDataKinds.Phone.TYPE, 2).build())
                try { a.contentResolver.applyBatch(android.provider.ContactsContract.AUTHORITY, ops) } catch (e: Exception) { android.util.Log.w("Test", "kişi eklenemedi", e) }
            }
            ekle("Serkan Usta", "05329990011"); ekle("Serkan", "0532 999 00 11"); a.yenile()
        }
        i.getStringExtra("test_hizli")?.let { v -> val p = v.split(","); Depo.hizliAramaYaz(p[0], p.getOrNull(1)) }
        i.getStringExtra("test_son_ara")?.let { SonAramaTest.ara.value = it.replace('_', ' ').trim() }
        if (i.hasExtra("test_wa_bitir")) a.getSystemService(android.app.NotificationManager::class.java).cancel(4395)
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
