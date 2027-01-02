package net.servisplus.arama

import androidx.compose.ui.graphics.asImageBitmap
import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.ContactsContract
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * 1.22: WhatsApp aramaları da Odak'a uysun (İbrahim istedi).
 * WhatsApp aramaları telefon hattından gelmez, süzgeç onları göremez. Bunun yerine WhatsApp'ın "gelen arama"
 * bildirimi okunur; arayan izinli değilse bildirimdeki Reddet düğmesine basılır. Kullanıcı bir kez
 * "Bildirim erişimi" izni verir. Görüşme sırasındaki bildirime (Kapat) hiç dokunulmaz: yalnız hem Cevapla
 * hem Reddet düğmesi olan gelen arama bildirimi işlenir.
 */
object OdakWhatsApp {
    val paketler = setOf("com.whatsapp", "com.whatsapp.w4b")
    private val red = Regex("reddet|decline|reject|yoksay|ignore", RegexOption.IGNORE_CASE)
    private val cevap = Regex("cevapla|yanıtla|yanitla|answer|kabul|accept", RegexOption.IGNORE_CASE)

    fun bilesen(c: Context) = ComponentName(c, OdakBildirimDinleyici::class.java)
    fun erisimVar(c: Context) = try { c.getSystemService(android.app.NotificationManager::class.java).isNotificationListenerAccessGranted(bilesen(c)) } catch (_: Exception) { false }
    fun acik(c: Context): Boolean { OdakDepo.baslat(c); return OdakDepo.waAcik && erisimVar(c) }

    fun erisimSayfasi(c: Context) {
        val adaylar = listOf(
            Intent("android.settings.NOTIFICATION_LISTENER_DETAIL_SETTINGS").putExtra("android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME", bilesen(c).flattenToString()),
            Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
        )
        for (i in adaylar) try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: Exception) {}
    }

    private fun kisiAdla(c: Context, ad: String): Pair<Long, Boolean>? = try {
        c.contentResolver.query(ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.STARRED),
            "${ContactsContract.Contacts.DISPLAY_NAME} = ?", arrayOf(ad), null)?.use { if (it.moveToFirst()) it.getLong(0) to (it.getInt(1) == 1) else null }
    } catch (_: Exception) { null }

    /** Arayan (WhatsApp'taki adı ya da numarası) bu odakta arayabilir mi? */
    fun izinli(c: Context, o: Odak, arayan: String): Boolean {
        val numaraMi = arayan.count { it.isDigit() } >= 7 && arayan.none { it.isLetter() }
        if (numaraMi) return OdakYonet.izinliMi(c, o, arayan)
        val kisi = kisiAdla(c, arayan)
        val listede = o.kisiler.any { k -> k.ad.equals(arayan, ignoreCase = true) || (kisi != null && k.id != 0L && k.id == kisi.first) }
        if (o.kisiMod == "sustur") return !listede
        return when (o.izin) {
            "herkes" -> true
            "favori" -> listede || kisi?.second == true
            "rehber" -> listede || kisi != null
            else -> listede
        }
    }

    /** true: reddedildi */
    fun isle(c: Context, sbn: StatusBarNotification, test: Boolean = false): Boolean {
        OdakDepo.baslat(c)
        if (!OdakDepo.waAcik) return false
        if (!test && sbn.packageName !in paketler) return false
        val n = sbn.notification ?: return false
        val eylemler = n.actions ?: return false
        // 1.23: WhatsApp gelen arama bildirimini ilk gösterdiği anda yakala (Cevapla düğmesi sonradan eklenebiliyor)
        val redEylem = eylemler.firstOrNull { red.containsMatchIn(it.title ?: "") } ?: return false
        if (n.category != null && n.category != Notification.CATEGORY_CALL && !test) return false
        val a = OdakYonet.acik(c) ?: return false
        val o = a.odak
        val arayan = (n.extras.getCharSequence(Notification.EXTRA_TITLE) ?: "").toString().trim()
        if (arayan.isEmpty() || izinli(c, o, arayan)) return false
        val simdi = System.currentTimeMillis()
        val ad = "$arayan (WhatsApp)"
        // Aynı kişi 3 dk içinde ikinci kez ararsa geçsin
        if (o.tekrar && OdakDepo.izler().any { it.tur == "red" && it.ad == ad && simdi - it.zaman in 1..180_000 }) {
            OdakDepo.izEkle(OdakIz("", ad, simdi, o.id, "tekrar", false)); return false
        }
        val anahtar = sbn.key
        synchronized(islenen) { if (!islenen.add(anahtar + n.`when`)) return false }
        return try {
            zilKes(c)
            redEylem.actionIntent.send()
            OdakDepo.izEkle(OdakIz("", ad, simdi, o.id, "red", false))
            OdakYonet.guncelle(c)
            android.util.Log.i("OdakWhatsApp", "reddedildi: $arayan · ${o.ad}")
            true
        } catch (e: Exception) { android.util.Log.w("OdakWhatsApp", "reddedilemedi", e); false }
    }
    private val islenen = HashSet<String>()

    /** WhatsApp çalmaya başlamışsa zili hemen kes (Rahatsız etmeyin erişimi varsa), birkaç saniye sonra geri aç. */
    private fun zilKes(c: Context) {
        try {
            val am = c.getSystemService(android.media.AudioManager::class.java) ?: return
            if (am.isStreamMute(android.media.AudioManager.STREAM_RING)) return
            am.adjustStreamVolume(android.media.AudioManager.STREAM_RING, android.media.AudioManager.ADJUST_MUTE, 0)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try { am.adjustStreamVolume(android.media.AudioManager.STREAM_RING, android.media.AudioManager.ADJUST_UNMUTE, 0) } catch (_: Exception) {}
            }, 3000)
        } catch (_: Exception) {}
    }

    val bitir = Regex("kapat|bitir|sonlandır|hang ?up|end call|leave|ayrıl", RegexOption.IGNORE_CASE)
    fun gelenMi(n: Notification) = n.actions?.any { red.containsMatchIn(it.title ?: "") } == true
    fun suruyorMu(n: Notification) = !gelenMi(n) && (n.category == Notification.CATEGORY_CALL || n.extras.getBoolean("test_wa")) && n.actions?.any { bitir.containsMatchIn(it.title ?: "") } == true
}

/** 1.23: WhatsApp aramalarının uygulamadaki geçmişi (WhatsApp'ın kendi geçmişine erişilemez; bildirimlerden tutulur). */
object WaGecmis {
    data class Kayit(val id: String, val ad: String, val zaman: Long, val tur: String, val sure: Long)
    val surum = kotlinx.coroutines.flow.MutableStateFlow(0)
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("wa23", Context.MODE_PRIVATE)
    fun hepsi(c: Context): List<Kayit> = try {
        org.json.JSONArray(p(c).getString("l", "[]")).let { a -> (0 until a.length()).map { i -> a.getJSONObject(i).let { j -> Kayit(j.getString("id"), j.optString("ad"), j.getLong("t"), j.optString("tur"), j.optLong("s")) } } }
    } catch (_: Exception) { emptyList() }
    private fun yaz(c: Context, l: List<Kayit>) {
        p(c).edit().putString("l", org.json.JSONArray(l.take(500).map { org.json.JSONObject().put("id", it.id).put("ad", it.ad).put("t", it.zaman).put("tur", it.tur).put("s", it.sure) }).toString()).apply()
        surum.value = surum.value + 1
    }
    @Synchronized fun kaydet(c: Context, k: Kayit) { val l = hepsi(c).toMutableList(); val i = l.indexOfFirst { it.id == k.id }; if (i >= 0) l[i] = k else l.add(0, k); yaz(c, l.sortedByDescending { it.zaman }) }
    @Synchronized fun sil(c: Context, idler: Set<String>) = yaz(c, hepsi(c).filter { it.id !in idler })
    @Synchronized fun temizle(c: Context) = yaz(c, emptyList())

    /** Son Aramalar'da gösterilmek üzere telefon geçmişi biçiminde */
    fun aramaKaydi(k: Kayit) = AramaKaydi("wa:" + k.id, k.ad, when (k.tur) {
        "reddedildi" -> android.provider.CallLog.Calls.REJECTED_TYPE; "cevapsiz" -> android.provider.CallLog.Calls.MISSED_TYPE
        "giden" -> android.provider.CallLog.Calls.OUTGOING_TYPE; else -> android.provider.CallLog.Calls.INCOMING_TYPE
    }, k.zaman, k.sure / 1000, "whatsapp")

    // bildirimlerden durum takibi
    private val gelenler = HashMap<String, Kayit>()      // bildirim anahtarı -> kayıt
    private val suruyor = HashMap<String, Pair<String, Long>>() // bildirim anahtarı -> (kayıt id, başlama)

    fun gelen(c: Context, anahtar: String, ad: String, reddedildi: Boolean) {
        if (gelenler.containsKey(anahtar)) return
        val k = Kayit("w" + System.currentTimeMillis().toString(36) + (anahtar.hashCode() and 0xffff).toString(36), ad, System.currentTimeMillis(), if (reddedildi) "reddedildi" else "cevapsiz", 0)
        gelenler[anahtar] = k; kaydet(c, k)
    }
    fun basladi(c: Context, anahtar: String, ad: String) {
        if (suruyor.containsKey(anahtar)) return
        val simdi = System.currentTimeMillis()
        val bekleyen = hepsi(c).firstOrNull { it.ad == ad && it.tur == "cevapsiz" && simdi - it.zaman < 120_000 }
        val k = bekleyen?.copy(tur = "gelen") ?: Kayit("w" + simdi.toString(36), ad, simdi, "giden", 0)
        kaydet(c, k); suruyor[anahtar] = k.id to simdi
    }
    fun kalkti(c: Context, anahtar: String) {
        gelenler.remove(anahtar)
        val (id, bas) = suruyor.remove(anahtar) ?: return
        hepsi(c).firstOrNull { it.id == id }?.let { kaydet(c, it.copy(sure = System.currentTimeMillis() - bas)) }
    }
}

class OdakBildirimDinleyici : NotificationListenerService() {
    private fun bizim(sbn: StatusBarNotification): Boolean {
        val test = BuildConfig.DEBUG && sbn.packageName == packageName && sbn.notification?.extras?.getBoolean("test_wa") == true
        return sbn.packageName in OdakWhatsApp.paketler || test
    }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try { OdakUygulama.isle(this, sbn, currentRanking) } catch (_: Exception) {}
        if (!bizim(sbn)) return
        val test = sbn.packageName == packageName
        try {
            val n = sbn.notification ?: return
            val ad = (n.extras.getCharSequence(Notification.EXTRA_TITLE) ?: "").toString().trim()
            if (OdakWhatsApp.gelenMi(n) && ad.isNotEmpty()) {
                val red = OdakWhatsApp.isle(this, sbn, test)
                WaGecmis.gelen(this, sbn.key, ad, red)
            } else if (OdakWhatsApp.suruyorMu(n) && ad.isNotEmpty()) WaGecmis.basladi(this, sbn.key, ad)
        } catch (_: Exception) {}
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (!bizim(sbn)) return
        try { WaGecmis.kalkti(this, sbn.key) } catch (_: Exception) {}
    }
}


/**
 * 1.25: odakta izin verilen uygulamalar (iPhone'daki gibi). Odak açıkken telefonun Rahatsız etmeyin modu her
 * bildirimi susturur; izin verilen bir uygulamadan bildirim gelince uygulama o bildirim için sesi ve titreşimi
 * kendisi verir. Diğerleri sessizce bildirim perdesinde bekler.
 */
object OdakUygulama {
    private var sonUyari = 0L
    private val uyarilan = java.util.LinkedHashSet<String>()

    fun izinli(o: Odak, paket: String) = if (o.uygMod == "sustur") paket !in o.uygulamalar else paket in o.uygulamalar

    fun isle(c: Context, sbn: StatusBarNotification, siralama: NotificationListenerService.RankingMap?) {
        val n = sbn.notification ?: return
        var paket = sbn.packageName
        if (paket == c.packageName) {
            // test: kendi bildirimimiz başka bir uygulamanınmış gibi
            paket = if (BuildConfig.DEBUG) n.extras.getString("test_uyg_paket") ?: return else return
        }
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0 || n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.category == Notification.CATEGORY_CALL && paket in OdakWhatsApp.paketler) return // WhatsApp aramaları ayrı
        val a = OdakYonet.acik(c) ?: return
        if (!OdakZen.acik(c)) return // bildirimler zaten susturulmuyor
        val o = a.odak
        // 1.26: odakta izin verilen kişiden gelen her bildirim (WhatsApp, mesaj, hangi uygulama olursa) sesle gelir
        val kisi = try { izinliKisi(c, o, n) } catch (_: Exception) { null }
        if (kisi != null) android.util.Log.i("OdakUyg", "izinli kişi $kisi ($paket)")
        else {
            if (!izinli(o, paket)) { android.util.Log.i("OdakUyg", "sessizde kaldı $paket"); return }
            if (!o.uygSesli) return
        }
        // aynı bildirimin güncellemesi ya da sessiz kanal için ses verme
        val r = NotificationListenerService.Ranking()
        if (siralama != null && siralama.getRanking(sbn.key, r) && r.importance < android.app.NotificationManager.IMPORTANCE_DEFAULT) return
        val anahtar = sbn.key + "|" + n.`when`
        synchronized(uyarilan) { if (!uyarilan.add(anahtar)) return; if (uyarilan.size > 200) uyarilan.remove(uyarilan.first()) }
        val simdi = System.currentTimeMillis()
        if (simdi - sonUyari < 2000) return
        sonUyari = simdi
        uyar(c)
        android.util.Log.i("OdakUyg", "uyarıldı $paket")
    }

    private fun uyar(c: Context) {
        try {
            val am = c.getSystemService(android.media.AudioManager::class.java)
            val oran = am.getStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION).toFloat() / am.getStreamMaxVolume(android.media.AudioManager.STREAM_NOTIFICATION).coerceAtLeast(1)
            val nitelik = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            if (am.ringerMode == android.media.AudioManager.RINGER_MODE_NORMAL && oran > 0f) {
                val mp = android.media.MediaPlayer()
                mp.setAudioAttributes(nitelik)
                mp.setDataSource(c, android.provider.Settings.System.DEFAULT_NOTIFICATION_URI)
                // alarm sesi yüksek olabilir: bildirim sesi seviyesine göre kıs
                val alarmOran = am.getStreamVolume(android.media.AudioManager.STREAM_ALARM).toFloat() / am.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM).coerceAtLeast(1)
                val v = if (alarmOran > 0f) (oran / alarmOran).coerceIn(0.05f, 1f) else oran
                mp.setVolume(v, v)
                mp.setOnCompletionListener { it.release() }
                mp.prepare(); mp.start()
            }
            if (am.ringerMode != android.media.AudioManager.RINGER_MODE_SILENT) {
                val vib = c.getSystemService(android.os.Vibrator::class.java)
                @Suppress("DEPRECATION") vib?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1), nitelik)
            }
        } catch (e: Exception) { android.util.Log.w("OdakUyg", "uyarı çalınamadı", e) }
    }

    // ---- 1.26: bildirimi gönderen kişi
    private var rehber: List<Kisi> = emptyList(); private var rehberZaman = 0L
    private fun rehber(c: Context): List<Kisi> {
        if (System.currentTimeMillis() - rehberZaman > 60_000) { rehber = try { Veri.kisiler(c) } catch (_: Exception) { emptyList() }; rehberZaman = System.currentTimeMillis() }
        return rehber
    }
    private fun adSade(t: String) = t.replace(Regex("\\s*\\(\\d+ (yeni )?(mesaj|message)[a-zı]*\\)\\s*$", RegexOption.IGNORE_CASE), "").replace("\u202A", "").replace("\u202C", "").trim()

    /** Bildirimde görünen gönderen adları ve numaraları */
    private fun gonderenler(n: Notification): Pair<Set<String>, Set<String>> {
        val adlar = LinkedHashSet<String>(); val numaralar = LinkedHashSet<String>()
        val e = n.extras ?: return adlar to numaralar
        fun kisi(p: android.app.Person?) {
            p ?: return
            p.name?.toString()?.let { adlar.add(adSade(it)) }
            p.uri?.let { u -> if (u.startsWith("tel:")) numaralar.add(u.removePrefix("tel:")) else if (u.startsWith("mailto:").not()) adlar.add(adSade(u.substringAfterLast('/'))) }
        }
        try {
            @Suppress("DEPRECATION") (e.getParcelableArrayList<android.app.Person>(Notification.EXTRA_PEOPLE_LIST))?.forEach { kisi(it) }
        } catch (_: Exception) {}
        try {
            val mesajlar = e.getParcelableArray(Notification.EXTRA_MESSAGES)
            mesajlar?.lastOrNull()?.let { b -> (b as? android.os.Bundle)?.let { bb ->
                @Suppress("DEPRECATION") kisi(bb.getParcelable("sender_person"))
                bb.getCharSequence("sender")?.toString()?.let { adlar.add(adSade(it)) }
            } }
        } catch (_: Exception) {}
        val grup = e.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        if (!grup) e.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.let { t ->
            // WhatsApp grupta "Grup adı: Gönderen" yazar
            adlar.add(adSade(t.substringAfterLast(": ")))
        }
        e.getString("test_uyg_kisi")?.let { adlar.add(it) }
        return adlar.filter { it.isNotBlank() }.toSet() to numaralar
    }

    /** İzin verilen bir kişiden mi? İzinliyse kişinin adını döndürür. */
    fun izinliKisi(c: Context, o: Odak, n: Notification): String? {
        val (adlar, numaralar) = gonderenler(n)
        if (adlar.isEmpty() && numaralar.isEmpty()) return null
        numaralar.firstOrNull { OdakYonet.izinliMi(c, o, it) && (o.kisiMod != "sustur") }?.let { return Numara.guzel(it) }
        val r = rehber(c)
        for (ad in adlar) {
            val kisiler = r.filter { it.ad.equals(ad, true) }
            if (kisiler.isEmpty()) continue
            if (o.kisiMod == "sustur") { if (kisiler.none { k -> !OdakYonet.izinliMi(c, o, k.numara) }) continue else return ad }
            if (kisiler.any { OdakYonet.izinliMi(c, o, it.numara) }) return ad
        }
        return null
    }

    data class Uyg(val paket: String, val ad: String)
    /** Telefondaki açılabilir uygulamalar */
    fun liste(c: Context): List<Uyg> = try {
        val pm = c.packageManager
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { Uyg(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.paket != c.packageName }.distinctBy { it.paket }
            .sortedWith(compareBy(java.text.Collator.getInstance(Veri.tr)) { it.ad })
    } catch (_: Exception) { emptyList() }

    fun oneriler(c: Context, hepsi: List<Uyg>): List<Uyg> {
        val sms = try { android.provider.Telephony.Sms.getDefaultSmsPackage(c) } catch (_: Exception) { null }
        val istenen = listOfNotNull(sms, "com.whatsapp", "com.whatsapp.w4b")
        return hepsi.filter { it.paket in istenen || it.paket.contains("calendar") || it.paket.contains("takvim") }.take(5)
    }

    private val simgeler = HashMap<String, androidx.compose.ui.graphics.ImageBitmap?>()
    fun simge(c: Context, paket: String): androidx.compose.ui.graphics.ImageBitmap? = simgeler.getOrPut(paket) {
        try {
            val d = c.packageManager.getApplicationIcon(paket)
            val b = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
            val cv = android.graphics.Canvas(b); d.setBounds(0, 0, 96, 96); d.draw(cv)
            b.asImageBitmap()
        } catch (_: Exception) { null }
    }
    fun ad(c: Context, paket: String): String = try { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(paket, 0)).toString() } catch (_: Exception) { paket.substringAfterLast('.') }
}
