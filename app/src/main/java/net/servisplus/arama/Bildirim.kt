package net.servisplus.arama

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.telecom.Call
import androidx.core.app.NotificationCompat
import androidx.core.app.Person

object Bildirim {
    const val KANAL_GELEN = "gelen_arama"
    const val KANAL_SURUYOR = "suren_arama"
    const val KANAL_GELEN_SESSIZ = "gelen_arama_ekranda"
    const val ID_GELEN = 41
    const val ID_SURUYOR = 42

    fun kanallar(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(KANAL_GELEN, "Gelen aramalar", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null) // zil sesini sistem çalar
            enableVibration(false)
        })
        nm.createNotificationChannel(NotificationChannel(KANAL_SURUYOR, "Süren görüşme", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(KANAL_GELEN_SESSIZ, "Gelen arama (ekran açıkken)", NotificationManager.IMPORTANCE_LOW))
    }

    private fun ekranPI(c: Context) = PendingIntent.getActivity(
        c, 1, Intent(c, AramaEkrani::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun eylemPI(c: Context, eylem: String, kod: Int) = PendingIntent.getBroadcast(
        c, kod, Intent(c, CagriAlici::class.java).setAction(eylem), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun baslik(c: Context, call: Call): String {
        val n = Cagri.numara(call)
        return Veri.adBul(c, n) ?: Numara.guzel(n)
    }

    private fun hatYazisi(c: Context, call: Call): String {
        val s = Cagri.hatSirasi(c, call)
        if (s < 0) return ""
        val h = Veri.hatlar(c).getOrNull(s) ?: return ""
        return "${h.baslik} · ${h.ad}"
    }

    /** Arama ekranı zaten açıkken üstte ikinci bir şerit çıkmasın diye bildirimi sessiz kanala alır. */
    fun gelenEkranda(c: Context, call: Call) {
        gelenKaldir(c)
        gelen(c, call, KANAL_GELEN_SESSIZ)
    }

    fun gelen(c: Context, call: Call, kanal: String = KANAL_GELEN) {
        val ad = baslik(c, call)
        val kisi = Person.Builder().setName(ad).setImportant(true).build()
        val b = NotificationCompat.Builder(c, kanal)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(ad)
            .setContentText("Gelen arama " + hatYazisi(c, call))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(ekranPI(c))
            .apply { if (kanal == KANAL_GELEN) setFullScreenIntent(ekranPI(c), true) }
            .setColor(0xFF0A1F44.toInt())
        try {
            b.setStyle(NotificationCompat.CallStyle.forIncomingCall(kisi, eylemPI(c, CagriAlici.REDDET, 2), eylemPI(c, CagriAlici.CEVAPLA, 3)))
        } catch (_: Exception) {
            b.addAction(0, "Reddet", eylemPI(c, CagriAlici.REDDET, 2)).addAction(0, "Cevapla", eylemPI(c, CagriAlici.CEVAPLA, 3))
        }
        goster(c, ID_GELEN, b.build())
    }

    /** stil = true yalnız ön plan servisinden: Android arama bildirimi (CallStyle) ister ki perdede en üstte dursun. */
    fun suruyorBildirimi(c: Context, call: Call?, stil: Boolean = false): Notification {
        val ad = if (call != null) baslik(c, call) else "Görüşme"
        val sek = Telesekreter.durum.value != null
        val b = NotificationCompat.Builder(c, KANAL_SURUYOR)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(ad)
            .setContentText(if (sek) "Telesekreter karşılıyor" else "Görüşme sürüyor")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setUsesChronometer(true)
            .setContentIntent(ekranPI(c))
            .setColor(0xFF0A1F44.toInt())
        call?.let { Cagri.baslangic[it] }?.let { b.setWhen(it).setShowWhen(true) }
        b.addAction(0, "Hoparlör", eylemPI(c, CagriAlici.HOPARLOR, 5))
        if (sek) b.addAction(0, "Devral", eylemPI(c, CagriAlici.DEVRAL, 6))
        if (stil) {
            try {
                b.setStyle(NotificationCompat.CallStyle.forOngoingCall(Person.Builder().setName(ad).setImportant(true).build(), eylemPI(c, CagriAlici.KAPAT, 4)))
                return b.build()
            } catch (_: Exception) {}
        }
        return b.addAction(0, "Bitir", eylemPI(c, CagriAlici.KAPAT, 4)).build()
    }

    fun suruyor(c: Context, call: Call) {
        gelenKaldir(c)
        goster(c, ID_SURUYOR, suruyorBildirimi(c, call))
    }

    private fun goster(c: Context, id: Int, n: Notification) {
        try { c.getSystemService(NotificationManager::class.java).notify(id, n) } catch (_: Exception) {}
    }

    fun gelenKaldir(c: Context) { c.getSystemService(NotificationManager::class.java).cancel(ID_GELEN) }
    fun hepsiniKaldir(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.cancel(ID_GELEN); nm.cancel(ID_SURUYOR)
    }
}
