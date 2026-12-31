package net.servisplus.arama

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CagriAlici : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.action) {
            CEVAPLA -> Cagri.calan()?.let {
                Cagri.cevapla(it)
                c.startActivity(Intent(c, AramaEkrani::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            REDDET -> Cagri.calan()?.let { Cagri.reddet(it) }
            KAPAT -> Cagri.ekrandaki()?.let { Cagri.kapat(it) }
            HOPARLOR -> Cagri.hoparlor(!Cagri.hoparlorMu)
            DEVRAL -> {
                Telesekreter.devral(c)
                try { c.startActivity(Intent(c, AramaEkrani::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) } catch (_: Exception) {}
            }
        }
    }
    companion object {
        const val CEVAPLA = "net.servisplus.arama.CEVAPLA"
        const val REDDET = "net.servisplus.arama.REDDET"
        const val KAPAT = "net.servisplus.arama.KAPAT"
        const val HOPARLOR = "net.servisplus.arama.HOPARLOR"
        const val DEVRAL = "net.servisplus.arama.DEVRAL"
    }
}
