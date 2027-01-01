package net.servisplus.arama

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** 1.21: kontrol panelindeki Odak düğmesi. Dokun: aç/kapat. Basılı tut: uygulamada odak seçimi açılır. */
class OdakKutucuk : TileService() {
    override fun onTileAdded() { OdakDepo.baslat(this); OdakDepo.kutucukEkli = true; yenile() }
    override fun onTileRemoved() { OdakDepo.baslat(this); OdakDepo.kutucukEkli = false }
    override fun onStartListening() { OdakDepo.baslat(this); if (!OdakDepo.kutucukEkli) OdakDepo.kutucukEkli = true; yenile() }

    override fun onClick() {
        OdakDepo.baslat(this)
        if (OdakYonet.acik(this) != null) OdakYonet.kapat(this)
        else OdakYonet.ac(this, OdakDepo.odak(OdakDepo.sonOdak)?.id ?: "rahatsiz", 0L)
        yenile()
    }

    private fun yenile() {
        val t = qsTile ?: return
        val a = OdakYonet.acik(this)
        if (a != null) {
            t.state = Tile.STATE_ACTIVE
            t.label = a.odak.ad
            if (android.os.Build.VERSION.SDK_INT >= 29) t.subtitle = OdakYonet.bitisYazi(a)
            t.icon = Icon.createWithResource(this, OdakYonet.simgeKaynak(a.odak.simge))
            t.contentDescription = "${a.odak.ad} odağı açık"
        } else {
            t.state = Tile.STATE_INACTIVE
            t.label = "Odak"
            if (android.os.Build.VERSION.SDK_INT >= 29) t.subtitle = "Kapalı"
            t.icon = Icon.createWithResource(this, R.drawable.odak_ay)
            t.contentDescription = "Odak kapalı"
        }
        t.updateTile()
    }
}
