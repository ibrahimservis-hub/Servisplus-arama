package net.servisplus.arama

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
