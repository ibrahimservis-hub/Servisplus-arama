package net.servisplus.arama

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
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

    /*
     * Mikrofon (İbrahim, 1.11): telesekreter çalışırken senin sesin karşıya gitmesin.
     * Ses karşıya hoparlör + mikrofonla gittiği için ses çalarken mikrofon açık kalmak zorunda;
     * tuş beklerken de arayanın tuşu mikrofondan duyulur (ayarla kapatılabilir). Diğer anlarda kapatılır.
     */
    private var otoSessiz = false
    private val mikAlan = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)
    init {
        mikAlan.launch {
            kotlinx.coroutines.flow.combine(durum, Calici.calan) { d, cl -> d to cl }.collect { (d, cl) -> mikrofon(d, cl) }
        }
    }
    private fun mikrofon(d: Durum?, cl: Calici.Calan?) {
        if (d == null || d.adim == "bitti") { if (otoSessiz) { Cagri.sessiz(false); otoSessiz = false }; return }
        val ac = cl != null || (d.adim == "bekliyor" && !Depo.tusBeklerkenSessiz)
        if (ac) { if (otoSessiz) { Cagri.sessiz(false); otoSessiz = false } }
        else if (!Cagri.sessizMi) { Cagri.sessiz(true); otoSessiz = true }
    }
    /** Görüşme ekranında gösterilir: mikrofon şu an telesekreter yüzünden kapalı mı. */
    val mikrofonKapali: Boolean get() = otoSessiz

    /**
     * Aramanın hattı. Telefon arama sırasında hattı farklı bir kimlikle bildirebilir (Honor'da görüldü);
     * o kimlikle kayıtlı ayar yoksa hat listesindeki sırasıyla, tek hat varsa o hatla eşleşir.
     */
    fun hatAnahtari(call: Call): String {
        val id = call.details?.accountHandle?.id ?: return tekHat() ?: "tek"
        if (Depo.hatKayitli(id)) return id
        val c = Cagri.servis ?: return id
        val hatlar = Veri.hatlar(c)
        hatlar.firstOrNull { it.anahtar.equals(id, ignoreCase = true) }?.let { return it.anahtar }
        if (hatlar.size == 1) return hatlar[0].anahtar
        val hesap = call.details?.accountHandle
        hatlar.firstOrNull { hesap != null && it.handle.componentName == hesap.componentName && (it.anahtar.endsWith(id) || id.endsWith(it.anahtar)) }?.let { return it.anahtar }
        return id
    }
    private fun tekHat(): String? = Cagri.servis?.let { Veri.hatlar(it) }?.singleOrNull()?.anahtar

    /** Son aramada telesekreterin ne yaptığı; telefonda neden açmadığını görmek için ayarlarda gösterilir. */
    fun olay(metin: String) {
        Depo.metinYaz("son_olay", "${System.currentTimeMillis()}|$metin")
        android.util.Log.i("Telesekreter", metin)
    }
    fun sonOlay(): Pair<Long, String>? = Depo.metinOku("son_olay").split("|", limit = 2).takeIf { it.size == 2 }?.let { (it[0].toLongOrNull() ?: 0L) to it[1] }

    private fun hatAdi(c: Context, anahtar: String) = Veri.hatlar(c).firstOrNull { it.anahtar == anahtar }?.baslik ?: "Hat"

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
        val an = hatAnahtari(call)
        val ha = Depo.hat(an)
        val hat = hatAdi(c, an)
        if (ha.acik) hazirKarsilama(c)
        when {
            !ha.acik -> { olay("$hat çaldı · telesekreter bu hatta kapalı, kendisi açmadı"); return }
            ha.otoAcSn <= 0 -> { olay("$hat çaldı · \"Kendisi açsın\" kapalı, sen açınca menü başlar"); return }
            !planUygun(ha.plan) -> { olay("$hat çaldı · " + (if (ha.plan == "mesai") "mesai saati içinde olduğu için" else "\"Ben başlatınca\" seçili olduğu için") + " kendisi açmadı"); return }
        }
        olay("$hat çaldı · ${if (ha.otoAcSn == 1) "hemen" else "${ha.otoAcSn} sn sonra"} kendisi açacak")
        val r = Runnable {
            if (Cagri.durum(call) == Call.STATE_RINGING) { bekleyen.add(call); Cagri.cevapla(call); olay("$hat · telefon kendisi açtı, karşılama başlıyor") }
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
        val s = Depo.ses(id) ?: Depo.sesler().firstOrNull() ?: hazirSes(c) ?: run { olay("Karşılama sesi yok · Sesler'den bir ses kaydet"); return }
        if (menuCagri != call) oturumBas = System.currentTimeMillis()
        menuCagri = call
        tekSes = s
        olay("Karşılama çalıyor: ${s.ad}")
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
        val s = Depo.ses(m.karsilamaId) ?: hazirSes(c)
        if (s == null) olay("Karşılama sesi seçilmemiş · menü sessiz bekliyor") else olay("Karşılama çalıyor: ${s.ad}")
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
        }, if (Depo.ses(Depo.menu().bekleSesId) != null) 200L else 1500L)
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

    // ---------- Hazır karşılama: hiç ses kaydedilmemişse telefonun Türkçe okuma sesiyle oluşturulur ----------
    private val alan = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
    fun hazirMetinYazisi(): String = hazirMetin()

    /** Bir hatta telesekreteri aç/kapat. Açarken "Kendisi açsın" kapalıysa 5 sn yapılır (İbrahim otomatik açma istiyor). */
    fun hatAcKapat(anahtar: String, acik: Boolean) {
        val h = Depo.hat(anahtar)
        Depo.hatYaz(anahtar, h.copy(acik = acik, otoAcSn = if (acik && h.otoAcSn == 0) 5 else h.otoAcSn))
    }
    /** Telesekreter sekmesinde hazır karşılamayı dinlemek için: hazırsa hemen, değilse oluşturup çalar. */
    fun hazirDinle(c: Context, cal: (java.io.File) -> Unit) {
        val f = hazirDosya(c)
        if (f.length() > 1000) { cal(f); return }
        alan.launch {
            val ok = try { Tts.olustur(c, hazirMetin(), 1f, "yok", null, 0f, f) } catch (_: Exception) { null }
            h.post { if (ok != null && f.length() > 1000) cal(f) else android.widget.Toast.makeText(c, Tts.sonHata ?: "Telefonda Türkçe okuma sesi yok", android.widget.Toast.LENGTH_LONG).show() }
        }
    }
    private fun hazirMetin(): String {
        val m = Depo.menu()
        val tuslar = m.tuslar.joinToString(", ") { "${it.ad} için ${it.no}" }
        return "Merhaba, hoş geldiniz." + if (tuslar.isNotBlank()) " $tuslar tuşuna basabilirsiniz." else " Lütfen hatta kalın."
    }
    private fun hazirDosya(c: Context) = java.io.File(c.filesDir, "hazir_karsilama_${hazirMetin().hashCode().toUInt()}.wav")

    /** Arama çalarken arka planda hazırlanır; açıldığında hazır olsun. */
    fun hazirKarsilama(c: Context) {
        if (Depo.ses(Depo.menu().karsilamaId) != null) return
        val f = hazirDosya(c)
        if (f.length() > 1000) return
        alan.launch { try { Tts.olustur(c, hazirMetin(), 1f, "yok", null, 0f, f) } catch (_: Exception) {} }
    }

    private fun hazirSes(c: Context): Ses? {
        val f = hazirDosya(c)
        if (f.length() <= 1000) {
            hazirKarsilama(c)
            olay("Kayıtlı ses yok · hazır karşılama hazırlanıyor (telefonda Türkçe okuma sesi gerekir)")
            return null
        }
        return Ses("hazir", "Hazır karşılama", "../" + f.name, 0L, "bant")
    }
}
