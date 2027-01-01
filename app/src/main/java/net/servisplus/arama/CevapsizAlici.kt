package net.servisplus.arama

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CallLog
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat

/**
 * 1.18: Varsayılan telefon uygulaması olunca cevapsız arama bildirimini telefon bize bırakır.
 * Bildirimde "Geri ara" ve "Mesaj" düğmeleri var; Son Aramalar açılınca bildirim kalkar.
 */
class CevapsizAlici : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION) return
        val adet = i.getIntExtra(TelecomManager.EXTRA_NOTIFICATION_COUNT, 0)
        val numara = i.getStringExtra(TelecomManager.EXTRA_NOTIFICATION_PHONE_NUMBER)
        goster(c, adet, numara, getPI(i, "android.telecom.extra.CALL_BACK_INTENT"), getPI(i, "android.telecom.extra.CLEAR_MISSED_CALLS_INTENT"))
    }

    @Suppress("DEPRECATION")
    private fun getPI(i: Intent, ad: String): PendingIntent? = try { i.getParcelableExtra(ad) } catch (_: Exception) { null }

    companion object {
        const val KANAL = "cevapsiz_arama"
        const val ID = 4201

        fun goster(c: Context, adet: Int, numara: String?, geriAra: PendingIntent?, temizle: PendingIntent?) {
            val nm = c.getSystemService(NotificationManager::class.java)
            if (adet <= 0) { nm.cancel(ID); return }
            nm.createNotificationChannel(NotificationChannel(KANAL, "Cevapsız aramalar", NotificationManager.IMPORTANCE_DEFAULT))
            val ad = numara?.let { Veri.adBul(c, it) }
            val kim = ad ?: numara?.let { Numara.guzel(it) } ?: "Gizli numara"
            val ac = PendingIntent.getActivity(c, 7, Intent(c, AnaEkran::class.java).putExtra("sekme", "telefon").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val b = NotificationCompat.Builder(c, KANAL)
                .setSmallIcon(android.R.drawable.sym_call_missed)
                .setContentTitle(if (adet == 1) "Cevapsız arama" else "$adet cevapsız arama")
                .setContentText(kim)
                .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
                .setContentIntent(ac)
                .setAutoCancel(true)
                .setNumber(adet)
            temizle?.let { b.setDeleteIntent(it) }
            if (!numara.isNullOrBlank()) {
                val ara = geriAra ?: PendingIntent.getActivity(c, 8, Intent(Intent.ACTION_CALL, Uri.fromParts("tel", numara, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
                b.addAction(0, "Geri ara", ara)
                b.addAction(0, "Mesaj", PendingIntent.getActivity(c, 9, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$numara")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE))
            }
            try { nm.notify(ID, b.build()) } catch (_: SecurityException) {}
        }

        /** Son Aramalar görülünce: bildirim kalkar, cevapsızlar okundu sayılır. */
        fun okundu(c: Context) {
            try { c.getSystemService(NotificationManager::class.java).cancel(ID) } catch (_: Exception) {}
            try { c.getSystemService(TelecomManager::class.java).cancelMissedCallsNotification() } catch (_: Exception) {}
            try {
                val v = android.content.ContentValues().apply { put(CallLog.Calls.NEW, 0); put(CallLog.Calls.IS_READ, 1) }
                c.contentResolver.update(CallLog.Calls.CONTENT_URI, v, "${CallLog.Calls.TYPE}=? AND ${CallLog.Calls.NEW}=1", arrayOf(CallLog.Calls.MISSED_TYPE.toString()))
            } catch (_: Exception) {}
        }
    }
}
