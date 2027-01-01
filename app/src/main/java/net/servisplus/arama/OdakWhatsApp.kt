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
        val redEylem = eylemler.firstOrNull { red.containsMatchIn(it.title ?: "") } ?: return false
        if (eylemler.none { cevap.containsMatchIn(it.title ?: "") }) return false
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
            redEylem.actionIntent.send()
            OdakDepo.izEkle(OdakIz("", ad, simdi, o.id, "red", false))
            OdakYonet.guncelle(c)
            android.util.Log.i("OdakWhatsApp", "reddedildi: $arayan · ${o.ad}")
            true
        } catch (e: Exception) { android.util.Log.w("OdakWhatsApp", "reddedilemedi", e); false }
    }
    private val islenen = HashSet<String>()
}

class OdakBildirimDinleyici : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val test = BuildConfig.DEBUG && sbn.packageName == packageName && sbn.notification?.extras?.getBoolean("test_wa") == true
        if (sbn.packageName !in OdakWhatsApp.paketler && !test) return
        try { OdakWhatsApp.isle(this, sbn, test) } catch (_: Exception) {}
    }
}
