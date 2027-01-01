package net.servisplus.arama

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Kontrol panelindeki Odak düğmesi. 1.22: dokununca da basılı tutunca da iPhone'daki gibi odak listesi açılır. */
class OdakKutucuk : TileService() {
    override fun onTileAdded() { OdakDepo.baslat(this); OdakDepo.kutucukEkli = true; yenile() }
    override fun onTileRemoved() { OdakDepo.baslat(this); OdakDepo.kutucukEkli = false }
    override fun onStartListening() { OdakDepo.baslat(this); if (!OdakDepo.kutucukEkli) OdakDepo.kutucukEkli = true; yenile() }

    override fun onClick() {
        OdakDepo.baslat(this)
        val i = android.content.Intent(this, OdakPanelEkran::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        val ac = {
            if (android.os.Build.VERSION.SDK_INT >= 34)
                startActivityAndCollapse(android.app.PendingIntent.getActivity(this, 4320, i, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT))
            else @Suppress("DEPRECATION") startActivityAndCollapse(i)
        }
        if (isLocked) unlockAndRun { ac() } else ac()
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
