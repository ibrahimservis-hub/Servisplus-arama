package net.servisplus.arama

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/** Görüşme sürerken uygulamayı ayakta tutar; tuş algılama ve kayıt için mikrofonu kullanabilmesini sağlar. */
class GorusmeServisi : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = Bildirim.suruyorBildirimi(this, Cagri.ekrandaki(), stil = true)
        val mik = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val denemeler = if (Build.VERSION.SDK_INT >= 30) listOfNotNull(
            if (mik) ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else null,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
        ) else listOf(0)
        var oldu = false
        for (tur in denemeler) {
            try {
                if (Build.VERSION.SDK_INT >= 30) startForeground(Bildirim.ID_SURUYOR, n, tur) else startForeground(Bildirim.ID_SURUYOR, n)
                oldu = true; break
            } catch (_: Exception) {}
        }
        if (!oldu) stopSelf()
        return START_NOT_STICKY
    }

    companion object {
        fun baslat(c: Context) {
            try { c.startForegroundService(Intent(c, GorusmeServisi::class.java)) } catch (_: Exception) {}
        }
        fun durdur(c: Context) {
            try { c.stopService(Intent(c, GorusmeServisi::class.java)) } catch (_: Exception) {}
        }
    }
}
