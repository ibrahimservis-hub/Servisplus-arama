package net.servisplus.arama

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Calendar

/** Tuşlu telesekreter menüsü: karşılama → tuş bekleme → seçilen kayıt. */
object Telesekreter {
    /** adim: karsilama / bekliyor / caliyor / bitti */
    data class Durum(val adim: String, val basilan: String?, val duyuldu: Boolean, val calanAd: String?, val karsilamaAd: String?)

    val durum = MutableStateFlow<Durum?>(null)
    private val h = Handler(Looper.getMainLooper())
    private var otoAc: Runnable? = null
    private var bekleme: Runnable? = null
    private val bekleyen = HashSet<Call>()
    private var menuCagri: Call? = null
    /** Menü yerine tek karşılama çalıyorsa o ses. */
    private var tekSes: Ses? = null
    private var oturumBas = 0L
    private const val EN_UZUN_MS = 15 * 60 * 1000L

    fun hatAnahtari(call: Call) = call.details?.accountHandle?.id ?: "tek"

    fun planUygun(plan: String, m: MenuAyar = Depo.menu()): Boolean = when (plan) {
        "her" -> true
        "mesai" -> mesaiDisi(m)
        else -> false
    }

    fun mesaiDisi(m: MenuAyar): Boolean {
        val k = Calendar.getInstance()
        if (m.pazarKapali && k.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) return true
        val su = k.get(Calendar.HOUR_OF_DAY) * 60 + k.get(Calendar.MINUTE)
        fun dk(s: String) = s.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }
        val bas = dk(m.mesaiBas); val bit = dk(m.mesaiBit)
        return if (bas <= bit) su < bas || su >= bit else su >= bit && su < bas
    }

    /** Telefon çalmaya başladı: hat ayarında "kendisi açsın" varsa zamanlayıcı kurulur. */
    fun caliyor(c: Context, call: Call) {
        val ha = Depo.hat(hatAnahtari(call))
        if (!ha.acik || ha.otoAcSn <= 0 || !planUygun(ha.plan)) return
        val r = Runnable {
            if (Cagri.durum(call) == Call.STATE_RINGING) { bekleyen.add(call); Cagri.cevapla(call) }
        }
        otoAc = r
        h.postDelayed(r, ha.otoAcSn * 1000L)
    }

    fun cevaplaVeCal(call: Call) {
        otoAc?.let { h.removeCallbacks(it) }
        bekleyen.add(call)
        Cagri.cevapla(call)
    }

    fun acildi(c: Context, call: Call) {
        otoAc?.let { h.removeCallbacks(it) }; otoAc = null
        if (bekleyen.remove(call)) h.postDelayed({ karsilama(c, call) }, 600)
    }

    /** Hat ayarına göre menüyü ya da tek karşılamayı başlatır. */
    fun karsilama(c: Context, call: Call) {
        val ha = Depo.hat(hatAnahtari(call))
        if (ha.acik && ha.karsilama == "menu") { basla(c, call); return }
        val id = if (ha.acik && ha.karsilama != "yok") ha.karsilama else Depo.cevaplayincaId
        val s = Depo.ses(id) ?: Depo.sesler().firstOrNull() ?: return
        if (menuCagri != call) oturumBas = System.currentTimeMillis()
        menuCagri = call
        tekSes = s
        durum.value = Durum("caliyor", null, false, s.ad, s.ad)
        Calici.cal(c, s, Cagri.numara(call), zincir = true) { h.post { if (menuCagri == call) son(c) } }
    }

    fun basla(c: Context, call: Call) {
        val yeni = menuCagri != call
        durdur(c, geriAl = false)
        if (yeni) oturumBas = System.currentTimeMillis()
        menuCagri = call
        tekSes = null
        val m = Depo.menu()
        val s = Depo.ses(m.karsilamaId)
        durum.value = Durum("karsilama", null, false, null, s?.ad)
        if (s == null) { bekle(c, call); return }
        Calici.cal(c, s, Cagri.numara(call), zincir = true) { h.post { if (menuCagri == call && durum.value?.adim == "karsilama") bekle(c, call) } }
    }

    private fun bekle(c: Context, call: Call) {
        val m = Depo.menu()
        durum.value = durum.value?.copy(adim = "bekliyor") ?: Durum("bekliyor", null, false, null, null)
        Mikrofon.dtmfDinle(c) { ch -> h.post { if (menuCagri == call) tus(c, call, ch.toString(), true) } }
        val r = Runnable { zamanAsimi(c, call) }
        bekleme = r
        h.postDelayed(r, m.bekleSn * 1000L)
    }

    /** Arayan tuşa bastı (duyuldu=true) ya da kullanıcı elle seçti. */
    fun tus(c: Context, call: Call, no: String, duyuldu: Boolean) {
        val m = Depo.menu()
        val t = m.tuslar.firstOrNull { it.no == no } ?: return
        bekleme?.let { h.removeCallbacks(it) }; bekleme = null
        Mikrofon.dtmfDinle(c, null)
        menuCagri = call
        Calici.durdur(c, geriAl = false)
        val s = Depo.ses(t.sesId)
        durum.value = Durum("caliyor", no, duyuldu, t.ad, durum.value?.karsilamaAd)
        if (s == null) { son(c); return }
        Calici.cal(c, s, Cagri.numara(call), zincir = true) { h.post { son(c) } }
    }

    private fun zamanAsimi(c: Context, call: Call) {
        Mikrofon.dtmfDinle(c, null)
        val s = Depo.ses(Depo.menu().bekleSesId)
        if (s == null) { son(c); return }
        durum.value = durum.value?.copy(adim = "caliyor", calanAd = s.ad)
        Calici.cal(c, s, Cagri.numara(call), zincir = true) { h.post { son(c) } }
    }

    /**
     * Kayıt bitti. Görüşmeyi sen devralana kadar telesekreter sürer: bekleme sesi varsa o çalar,
     * yoksa karşılama ya da menü baştan döner (en çok 15 dakika).
     */
    private fun son(c: Context) {
        val call = menuCagri
        if (call == null || Cagri.durum(call) != Call.STATE_ACTIVE || System.currentTimeMillis() - oturumBas > EN_UZUN_MS) {
            durum.value = durum.value?.copy(adim = "bitti")
            Calici.geriAl(c)
            return
        }
        durum.value = durum.value?.copy(adim = "bekletiliyor")
        h.postDelayed({
            if (menuCagri != call || durum.value?.adim != "bekletiliyor") return@postDelayed
            val bekle = Depo.ses(Depo.menu().bekleSesId)
            val tek = tekSes
            when {
                bekle != null -> {
                    durum.value = durum.value?.copy(calanAd = bekle.ad)
                    Calici.cal(c, bekle, Cagri.numara(call), zincir = true) { h.post { if (menuCagri == call) son(c) } }
                }
                tek != null -> {
                    durum.value = durum.value?.copy(adim = "caliyor", calanAd = tek.ad)
                    Calici.cal(c, tek, Cagri.numara(call), zincir = true) { h.post { if (menuCagri == call) son(c) } }
                }
                else -> basla(c, call)
            }
        }, 1500)
    }

    /** Kullanıcı görüşmeyi devralır: ses durur, hoparlör ve ses seviyesi eski haline döner. */
    fun devral(c: Context) = durdur(c, geriAl = true)

    fun durdur(c: Context, geriAl: Boolean = true) {
        bekleme?.let { h.removeCallbacks(it) }; bekleme = null
        Mikrofon.dtmfDinle(c, null)
        Calici.durdur(c, geriAl)
        durum.value = null
        menuCagri = null
        tekSes = null
    }

    fun bitti(call: Call) {
        otoAc?.let { h.removeCallbacks(it) }; otoAc = null
        bekleyen.remove(call)
        if (menuCagri == call) {
            bekleme?.let { h.removeCallbacks(it) }; bekleme = null
            menuCagri = null
            durum.value = null
        }
    }
}
