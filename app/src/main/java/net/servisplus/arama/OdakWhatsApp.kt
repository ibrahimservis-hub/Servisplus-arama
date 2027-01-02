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
    override fun onListenerConnected() { ornek = this; android.util.Log.i("OdakUyg", "dinleyici bağlandı"); OdakUygulama.ipucuEsitle(this) }
    override fun onListenerHintsChanged(hints: Int) { android.util.Log.i("OdakUyg", "bildirim efektleri ipucu: $hints") }
    override fun onDestroy() { if (ornek === this) ornek = null; super.onDestroy() }
    companion object { @Volatile var ornek: OdakBildirimDinleyici? = null }
    override fun onListenerDisconnected() {
        if (ornek === this) ornek = null
        // 1.28: Honor dinleyiciyi kapatırsa yeniden bağlan
        android.util.Log.w("OdakUyg", "dinleyici koptu, yeniden bağlanıyor")
        try { requestRebind(android.content.ComponentName(this, OdakBildirimDinleyici::class.java)) } catch (_: Exception) {}
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName != packageName) OdakUygulama.kopyaKaldir(this, sbn)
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
        val zen = OdakZen.acik(c)
        // 1.30: Rahatsız etmeyin yerine uygulama bildirim efektlerini kapattıysa izinlinin sesini uygulama verir
        val ipucu = !zen && ipucuEtkin()
        if (!zen && !ipucu) return // bildirimler zaten susturulmuyor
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
        val rVar = siralama != null && siralama.getRanking(sbn.key, r)
        if (rVar && r.importance < android.app.NotificationManager.IMPORTANCE_DEFAULT) return
        // 1.29: çift bildirim olmasın. Telefon bu bildirimi Rahatsız etmeyin'den zaten geçirdiyse (örn. favori kişi)
        // sesi WhatsApp'ın kendi bildirimi vermiştir; uygulama ikinci kez ses vermez.
        if (zen && rVar && r.matchesInterruptionFilter()) { android.util.Log.i("OdakUyg", "telefon zaten sesle geçirdi, ikinci ses yok ($paket)"); return }
        val anahtar = sbn.key + "|" + n.`when`
        synchronized(uyarilan) { if (!uyarilan.add(anahtar)) return; if (uyarilan.size > 200) uyarilan.remove(uyarilan.first()) }
        val simdi = System.currentTimeMillis()
        if (simdi - sonUyari < 2000) return
        sonUyari = simdi
        if (ipucu) sesliUyar(c) else uyar(c, sbn)
        android.util.Log.i("OdakUyg", "uyarıldı $paket")
    }

    // ---- 1.28: Honor'da izinli kişinin mesajı sessiz kalıyordu. Artık uyarı, Rahatsız etmeyin'i aşma izni olan
    // kendi bildirim kanalımızla veriliyor: ses telefonun bildirim sesi seviyesinde, titreşim telefonun ayarında.
    // Kanal Rahatsız etmeyin'i aşamıyorsa (erişim yoksa) eski yolla (alarm sesiyle) çalınır.
    private const val KANAL_ON = "odak_izinli_"
    private fun kanal(c: Context): String? {
        val nm = c.getSystemService(android.app.NotificationManager::class.java)
        val p = c.getSharedPreferences("odakuyg", Context.MODE_PRIVATE)
        var no = p.getInt("kanal", 1)
        var id = KANAL_ON + no
        val mevcut = nm.getNotificationChannel(id)
        val erisim = nm.isNotificationPolicyAccessGranted
        if (mevcut != null && (mevcut.canBypassDnd() || !erisim) && mevcut.importance >= android.app.NotificationManager.IMPORTANCE_DEFAULT) return id
        if (mevcut != null && mevcut.importance < android.app.NotificationManager.IMPORTANCE_DEFAULT) return null // kullanıcı kanalı sessize almış
        if (mevcut != null) { nm.deleteNotificationChannel(id); no++; id = KANAL_ON + no; p.edit().putInt("kanal", no).apply() }
        val k = android.app.NotificationChannel(id, "Odakta izin verilenler", android.app.NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Odak açıkken izin verdiğin kişilerden ve uygulamalardan gelen bildirimler için ses"
            setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            enableVibration(true); vibrationPattern = longArrayOf(0, 180, 120, 180)
            setBypassDnd(true)
            setShowBadge(false)
        }
        nm.createNotificationChannel(k)
        android.util.Log.i("OdakUyg", "kanal $id rahatsız etmeyini aşar: ${nm.getNotificationChannel(id)?.canBypassDnd()}")
        return id
    }

    /** Kaynak bildirimin kopyasını kendi kanalımızda sesle gösterir. true: ses verildi. */
    private fun kopyaGoster(c: Context, sbn: StatusBarNotification?, baslik: String, metin: String): Boolean = try {
        val id = kanal(c)
        val nm = c.getSystemService(android.app.NotificationManager::class.java)
        if (id == null || !nm.areNotificationsEnabled()) false
        else if (nm.currentInterruptionFilter > android.app.NotificationManager.INTERRUPTION_FILTER_ALL && nm.getNotificationChannel(id)?.canBypassDnd() != true) false
        else {
            val b = Notification.Builder(c, id).setSmallIcon(R.drawable.odak_ay).setContentTitle(baslik).setContentText(metin)
                .setCategory(Notification.CATEGORY_MESSAGE).setAutoCancel(true)
                // 1.29: yalnız ses ve kısa bir üst bildirim için; birkaç saniye sonra kalkar, asıl bildirim perdede kalır
                .setTimeoutAfter(6_000).setGroup("odak_izinli_uyari")
                .setStyle(Notification.BigTextStyle().bigText(metin))
            sbn?.notification?.contentIntent?.let { b.setContentIntent(it) }
            sbn?.packageName?.let { b.setSubText(OdakUygulama.ad(c, it)) }
            nm.notify(kopyaNo(sbn), b.build())
            true
        }
    } catch (e: Exception) { android.util.Log.w("OdakUyg", "kopya gösterilemedi", e); false }

    fun kopyaNo(sbn: StatusBarNotification?) = 5100 + ((sbn?.key?.hashCode() ?: 0) and 0x3FF)
    fun kopyaKaldir(c: Context, sbn: StatusBarNotification) { try { c.getSystemService(android.app.NotificationManager::class.java).cancel(kopyaNo(sbn)) } catch (_: Exception) {} }

    private fun uyar(c: Context, sbn: StatusBarNotification? = null) {
        val e = sbn?.notification?.extras
        val baslik = e?.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "Bildirim"
        val metin = e?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: e?.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        if (kopyaGoster(c, sbn, baslik, metin)) { android.util.Log.i("OdakUyg", "kanalla uyarıldı"); return }
        try {
            val am = c.getSystemService(android.media.AudioManager::class.java)
            fun oran(s: Int) = am.getStreamVolume(s).toFloat() / am.getStreamMaxVolume(s).coerceAtLeast(1)
            // bildirim sesi susturulmuşsa zil sesi seviyesini, o da yoksa orta seviyeyi kullan
            val hedef = oran(android.media.AudioManager.STREAM_NOTIFICATION).takeIf { it > 0f } ?: oran(android.media.AudioManager.STREAM_RING).takeIf { it > 0f } ?: 0.6f
            val nitelik = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            if (am.ringerMode == android.media.AudioManager.RINGER_MODE_NORMAL) {
                val mp = android.media.MediaPlayer()
                mp.setAudioAttributes(nitelik)
                mp.setDataSource(c, android.provider.Settings.System.DEFAULT_NOTIFICATION_URI)
                val alarmOran = oran(android.media.AudioManager.STREAM_ALARM)
                val v = if (alarmOran > 0f) (hedef / alarmOran).coerceIn(0.1f, 1f) else 1f
                mp.setVolume(v, v)
                mp.setOnCompletionListener { it.release() }
                mp.prepare(); mp.start()
                android.util.Log.i("OdakUyg", "alarm sesiyle uyarıldı ($v)")
            }
            if (am.ringerMode != android.media.AudioManager.RINGER_MODE_SILENT) {
                val vib = c.getSystemService(android.os.Vibrator::class.java)
                @Suppress("DEPRECATION") vib?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1), nitelik)
            }
        } catch (ex: Exception) { android.util.Log.w("OdakUyg", "uyarı çalınamadı", ex) }
    }

    /** Ayarlar'daki "Sesli uyarıyı dene" */
    fun dene(c: Context) { if (ipucuEtkin()) sesliUyar(c) else if (!kopyaGoster(c, null, "Odak", "İzin verdiğin kişilerin bildirimleri böyle sesle gelir")) uyar(c, null) }

    // ---- 1.30: Rahatsız etmeyin olmadan susturma. Bildirim dinleyicisi telefondan "bildirim ses ve titreşimlerini
    // kapat" ister (saat ve bileklik uygulamalarının kullandığı yol). Ay simgesi çıkmaz, aramalar ve alarmlar etkilenmez.
    // İzinli kişinin/uygulamanın bildirim sesini uygulama kendisi, telefonun bildirim sesi seviyesinde çalar.
    fun ipucuIstenir(c: Context): Boolean { OdakDepo.baslat(c); return OdakDepo.bildirimSustur && !OdakZen.acik(c) && OdakYonet.acik(c) != null }
    fun ipucuEtkin(): Boolean = try { ((OdakBildirimDinleyici.ornek?.currentListenerHints ?: 0) and NotificationListenerService.HINT_HOST_DISABLE_NOTIFICATION_EFFECTS) != 0 } catch (_: Exception) { false }
    fun ipucuEsitle(c: Context) {
        val l = OdakBildirimDinleyici.ornek
        if (l == null) { if (ipucuIstenir(c)) dinleyiciyiUyandir(c); return }
        try {
            val iste = if (ipucuIstenir(c)) NotificationListenerService.HINT_HOST_DISABLE_NOTIFICATION_EFFECTS else 0
            if (l.currentListenerHints != iste) l.requestListenerHints(iste)
            android.util.Log.i("OdakUyg", "bildirim sesleri ${if (iste != 0) "kapatıldı" else "açıldı"} (ipucu ${l.currentListenerHints})")
        } catch (e: Exception) { android.util.Log.w("OdakUyg", "ipucu istenemedi", e) }
    }
    private var sonCalma: android.media.MediaPlayer? = null
    fun sesliUyar(c: Context) {
        try {
            val am = c.getSystemService(android.media.AudioManager::class.java)
            if (am.ringerMode == android.media.AudioManager.RINGER_MODE_NORMAL && am.getStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION) > 0) {
                try { sonCalma?.release() } catch (_: Exception) {}
                val mp = android.media.MediaPlayer()
                mp.setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                mp.setDataSource(c, android.provider.Settings.System.DEFAULT_NOTIFICATION_URI)
                mp.setOnCompletionListener { it.release(); if (sonCalma === it) sonCalma = null }
                mp.prepare(); mp.start(); sonCalma = mp
                android.util.Log.i("OdakUyg", "uygulama sesle uyardı")
            }
            if (am.ringerMode != android.media.AudioManager.RINGER_MODE_SILENT) {
                val vib = c.getSystemService(android.os.Vibrator::class.java)
                vib?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1),
                    android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build())
            }
        } catch (e: Exception) { android.util.Log.w("OdakUyg", "sesli uyarı verilemedi", e) }
    }

    /** Uygulama açılınca ve odak açılınca: Honor dinleyiciyi kapattıysa yeniden bağla */
    fun dinleyiciyiUyandir(c: Context) {
        try { if (OdakWhatsApp.erisimVar(c)) NotificationListenerService.requestRebind(android.content.ComponentName(c, OdakBildirimDinleyici::class.java)) } catch (_: Exception) {}
    }
    fun pilKisitliMi(c: Context): Boolean = try { !c.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName) } catch (_: Exception) { false }
    fun pilIzniSor(c: Context): Boolean = try {
        c.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + c.packageName)).apply { if (c !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }); true
    } catch (_: Exception) { try { c.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply { if (c !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }); true } catch (_: Exception) { false } }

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
            val u = p.uri
            if (u != null && u.startsWith("tel:")) numaralar.add(u.removePrefix("tel:"))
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
