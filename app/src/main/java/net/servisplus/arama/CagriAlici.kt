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
        }
    }
    companion object {
        const val CEVAPLA = "net.servisplus.arama.CEVAPLA"
        const val REDDET = "net.servisplus.arama.REDDET"
        const val KAPAT = "net.servisplus.arama.KAPAT"
    }
}
