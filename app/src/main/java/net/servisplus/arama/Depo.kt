package net.servisplus.arama

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Kayıtlı ses (karşılama, müzik, telesekreter). Dosya uygulamanın kendi klasöründe durur. */
data class Ses(
    val id: String,
    val ad: String,
    val dosya: String,
    val sureMs: Long,
    val tur: String = "bant",
    val kez: Int = 0,
    val metin: String? = null,
    val sesHiz: Float = 1f,
    val muzik: String = "yok",
    val muzikDosya: String? = null,
    val muzikSeviye: Float = 0.25f
) {
    fun json() = JSONObject().apply {
        put("id", id); put("ad", ad); put("dosya", dosya); put("sureMs", sureMs); put("tur", tur); put("kez", kez)
        put("metin", metin ?: ""); put("sesHiz", sesHiz.toDouble()); put("muzik", muzik); put("muzikDosya", muzikDosya ?: "")
        put("muzikSeviye", muzikSeviye.toDouble())
    }
    companion object {
        fun oku(o: JSONObject) = Ses(
            o.getString("id"), o.getString("ad"), o.getString("dosya"), o.optLong("sureMs"), o.optString("tur", "bant"),
            o.optInt("kez"), o.optString("metin").ifBlank { null }, o.optDouble("sesHiz", 1.0).toFloat(),
            o.optString("muzik", "yok"), o.optString("muzikDosya").ifBlank { null }, o.optDouble("muzikSeviye", 0.25).toFloat()
        )
    }
}

data class TusAyar(val no: String, val ad: String, val sesId: String?)

data class MenuAyar(
    val karsilamaId: String?,
    val tuslar: List<TusAyar>,
    val bekleSn: Int,
    val bekleSesId: String?,
    val mesaiBas: String,
    val mesaiBit: String,
    val pazarKapali: Boolean
)

/** Hat (SIM) ayarı. plan: her / mesai / elle. karsilama: "menu" ya da bir ses id'si ya da "yok". */
data class HatAyar(val acik: Boolean, val karsilama: String, val plan: String, val otoAcSn: Int, val kapali: Boolean = false)

data class Engellenen(val numara: String, val zaman: Long, val neden: String)

data class Gorusme(val dosya: String, val numara: String, val ad: String?, val zaman: Long, val sureMs: Long, val hat: Int, val giden: Boolean = false)

data class CalmaIzi(val numara: String, val zaman: Long, val sesAd: String)

object Depo {
    private lateinit var p: SharedPreferences
    private lateinit var klasor: File
    lateinit var kayitKlasor: File
        private set
    /** Her değişiklikte artar; ekranlar bununla yenilenir. */
    val surum = MutableStateFlow(0)

    var baglam: Context? = null
        private set
    fun kur(c: Context) {
        baglam = c.applicationContext
        p = c.getSharedPreferences("depo", Context.MODE_PRIVATE)
        klasor = File(c.filesDir, "sesler").apply { mkdirs() }
        kayitKlasor = File(c.filesDir, "gorusmeler").apply { mkdirs() }
    }

    fun sesDosyasi(ad: String) = File(klasor, ad)
    fun yeniSesDosyasi(uzanti: String) = File(klasor, "ses_" + System.currentTimeMillis() + "." + uzanti)

    private fun degisti() { surum.value = surum.value + 1 }

    // ---------- Sesler ----------
    fun sesler(): List<Ses> {
        val a = JSONArray(p.getString("sesler", "[]"))
        return (0 until a.length()).map { Ses.oku(a.getJSONObject(it)) }.filter { sesDosyasi(it.dosya).exists() }
    }
    private fun sesleriYaz(l: List<Ses>) { p.edit().putString("sesler", JSONArray(l.map { it.json() }).toString()).apply(); degisti() }
    @Synchronized fun sesEkle(s: Ses) = sesleriYaz(sesler() + s)
    fun sesGuncelle(s: Ses) = sesleriYaz(sesler().map { if (it.id == s.id) s else it })
    fun sesSil(id: String) {
        sesler().firstOrNull { it.id == id }?.let { sesDosyasi(it.dosya).delete() }
        sesleriYaz(sesler().filter { it.id != id })
    }
    fun ses(id: String?) = if (id == null) null else sesler().firstOrNull { it.id == id }
    fun sesCalindi(id: String) { ses(id)?.let { sesGuncelle(it.copy(kez = it.kez + 1)) } }
    fun yeniId() = UUID.randomUUID().toString().take(8)

    // ---------- Genel ayarlar ----------
    var cevaplayincaId: String?
        get() = p.getString("cevaplayinca", null)
        set(v) { p.edit().putString("cevaplayinca", v).apply(); degisti() }
    var hoparlorAc: Boolean
        get() = p.getBoolean("hoparlor", true)
        set(v) { p.edit().putBoolean("hoparlor", v).apply(); degisti() }
    var sesiYukselt: Boolean
        get() = p.getBoolean("yukselt", true)
        set(v) { p.edit().putBoolean("yukselt", v).apply(); degisti() }
    /**
     * Ses hoparlörden çalar, mikrofon karşıya taşır. "arama" kanalını telefonun yankı engelleyicisi kendi sesi sayıp siliyor
     * (İbrahim Honor 400'de karşı taraf duymadı), o yüzden varsayılan medya. Telefona göre medya/alarm/zil denenir.
     */
    var sesYolu: String
        get() = p.getString("sesyolu2", "medya") ?: "medya"
        set(v) { p.edit().putString("sesyolu2", v).apply(); degisti() }
    val sesYollari = listOf("medya", "alarm", "zil", "arama")
    fun sesYoluAdi(y: String = sesYolu) = when (y) { "medya" -> "Medya sesi"; "alarm" -> "Alarm sesi"; "zil" -> "Zil sesi"; else -> "Arama sesi" }
    // ---- 1.26
    /** Ekran açıkken gelen arama: kapsül (true) ya da tam ekran */
    var gelenKapsul: Boolean
        get() = p.getBoolean("gelenkapsul", true)
        set(v) { p.edit().putBoolean("gelenkapsul", v).apply(); degisti() }
    fun hazirMi() = ::p.isInitialized
    /** Telefonun yazı tipi (Honor'da tema yazı tipi) ya da uygulamanın Inter yazı tipi */
    var telefonYazisi: Boolean
        get() = if (hazirMi()) p.getBoolean("telyazi", true) else true
        set(v) { p.edit().putBoolean("telyazi", v).apply(); degisti() }
    /** Kullanıcının SIM'e verdiği ad (boşsa telefonun verdiği ad) */
    fun simAdi(anahtar: String): String? = p.getString("simad_$anahtar", null)?.ifBlank { null }
    fun simAdiYaz(anahtar: String, ad: String) { p.edit().putString("simad_$anahtar", ad.trim()).apply(); degisti() }
    /** Son aramaları grupla: "zaman" (arka arkaya olanlar) ya da "kisi" (aynı gün aynı kişi) */
    var aramaGrupla: String
        get() = p.getString("grupla", "zaman") ?: "zaman"
        set(v) { p.edit().putString("grupla", v).apply(); degisti() }
    var yukselenZil: Boolean
        get() = p.getBoolean("yukselen", false)
        set(v) { p.edit().putBoolean("yukselen", v).apply(); degisti() }
    /** SIM'e göre zil sesi (boşsa telefonun zil sesi) */
    fun zilSesi(anahtar: String): String? = p.getString("zil_$anahtar", null)?.ifBlank { null }
    fun zilSesiYaz(anahtar: String, uri: String?) { p.edit().putString("zil_$anahtar", uri ?: "").apply(); degisti() }
    /** Kayıtların ayrıca kopyalanacağı klasör (SAF ağaç adresi) */
    var kayitKlasoru: String?
        get() = p.getString("kayitklasoru", null)?.ifBlank { null }
        set(v) { p.edit().putString("kayitklasoru", v ?: "").apply(); degisti() }
    /** Hızlı arama: tuş (2-9) → numara */
    fun hizliArama(tus: String): String? = p.getString("hizli_$tus", null)?.ifBlank { null }
    fun hizliAramaYaz(tus: String, numara: String?) { p.edit().putString("hizli_$tus", numara ?: "").apply(); degisti() }
    /** "sor" ya da hat sırası "0"/"1". */
    var varsayilanHat: String
        get() = p.getString("varsayilanhat", "sor") ?: "sor"
        set(v) { p.edit().putString("varsayilanhat", v).apply(); degisti() }
    /** Metin okuma sesi (telefonun Türkçe seslerinden biri). */
    var ttsSes: String?
        get() = p.getString("ttsses", null)
        set(v) { p.edit().putString("ttsses", v).apply(); degisti() }
    var kurulumGoruldu: Boolean
        get() = p.getBoolean("kurulum", false)
        set(v) { p.edit().putBoolean("kurulum", v).apply(); degisti() }
    var hazirMesajlar: List<String>
        get() = JSONArray(p.getString("mesajlar", null) ?: JSONArray(listOf(
            "Görüşmedeyim, 10 dakika sonra arayacağım.",
            "Şu an yoldayım, müsait olunca dönüş yapacağım.",
            "Mesaj atarsanız hemen dönüş yaparım."
        )).toString()).let { a -> (0 until a.length()).map { a.getString(it) } }
        set(v) { p.edit().putString("mesajlar", JSONArray(v).toString()).apply(); degisti() }

    // ---------- Telesekreter menüsü ----------
    fun menu(): MenuAyar {
        val o = JSONObject(p.getString("menu", "{}") ?: "{}")
        val t = o.optJSONArray("tuslar")
        val tuslar = if (t == null) listOf(TusAyar("1", "Muhasebe", null), TusAyar("2", "Servis", null), TusAyar("3", "Bayilik işlemleri", null))
        else (0 until t.length()).map { val x = t.getJSONObject(it); TusAyar(x.getString("no"), x.getString("ad"), x.optString("ses").ifBlank { null }) }
        return MenuAyar(
            o.optString("karsilama").ifBlank { null }, tuslar, o.optInt("bekle", 8), o.optString("bekleSes").ifBlank { null },
            o.optString("bas", "09:00"), o.optString("bit", "18:00"), o.optBoolean("pazar", true)
        )
    }
    fun menuYaz(m: MenuAyar) {
        val o = JSONObject().apply {
            put("karsilama", m.karsilamaId ?: ""); put("bekle", m.bekleSn); put("bekleSes", m.bekleSesId ?: "")
            put("bas", m.mesaiBas); put("bit", m.mesaiBit); put("pazar", m.pazarKapali)
            put("tuslar", JSONArray(m.tuslar.map { JSONObject().put("no", it.no).put("ad", it.ad).put("ses", it.sesId ?: "") }))
        }
        p.edit().putString("menu", o.toString()).apply(); degisti()
    }

    // ---------- Hatlar ----------
    fun hat(anahtar: String): HatAyar {
        val o = JSONObject(p.getString("hat_$anahtar", "{}") ?: "{}")
        return HatAyar(o.optBoolean("acik", false), o.optString("karsilama", "menu"), o.optString("plan", "her"), o.optInt("otoAc", 0), o.optBoolean("kapali", false))
    }
    fun hatKayitli(anahtar: String) = p.contains("hat_$anahtar")
    fun hatYaz(anahtar: String, h: HatAyar) {
        p.edit().putString("hat_$anahtar", JSONObject().put("acik", h.acik).put("karsilama", h.karsilama).put("plan", h.plan).put("otoAc", h.otoAcSn).put("kapali", h.kapali).toString()).apply()
        degisti()
    }

    // ---------- Engelleme ----------
    var engelGizli: Boolean
        get() = p.getBoolean("eg_gizli", true)
        set(v) { p.edit().putBoolean("eg_gizli", v).apply(); degisti() }
    var engelSpam: Boolean
        get() = p.getBoolean("eg_spam", true)
        set(v) { p.edit().putBoolean("eg_spam", v).apply(); degisti() }
    var engelYurtdisi: Boolean
        get() = p.getBoolean("eg_yd", true)
        set(v) { p.edit().putBoolean("eg_yd", v).apply(); degisti() }
    var engelReklam: Boolean
        get() = p.getBoolean("eg_reklam", false)
        set(v) { p.edit().putBoolean("eg_reklam", v).apply(); degisti() }
    /** Engel listesi: numara → hangi hatlarda engelli ("*" iki hatta da). */
    fun engelKurallari(): Map<String, Set<String>> = p.getStringSet("spam", emptySet())!!.associate { k ->
        val parca = k.split("|")
        parca[0] to (parca.getOrNull(1)?.split(",")?.filter { it.isNotBlank() }?.toSet()?.ifEmpty { null } ?: setOf("*"))
    }
    private fun kurallariYaz(m: Map<String, Set<String>>) {
        p.edit().putStringSet("spam", m.filter { it.value.isNotEmpty() }.map { (n, h) -> n + "|" + h.joinToString(",") }.toSet()).apply(); degisti()
    }
    fun spamListe(): Set<String> = engelKurallari().keys
    /** Toplu engelleme. hatlar: hat anahtarları ya da "*". */
    fun engelEkle(numaralar: Collection<String>, hatlar: Set<String>) {
        val m = engelKurallari().toMutableMap()
        numaralar.map { Numara.sade(it) }.filter { it.length >= 3 }.forEach { n ->
            m[n] = if ("*" in hatlar) setOf("*") else ((m[n]?.minus("*") ?: emptySet()) + hatlar)
        }
        kurallariYaz(m)
    }
    /** Bir numaranın tek bir hattaki engelini kaldırır; "*" ise öbür hatlarda engelli kalır. */
    fun engelHatCikar(numara: String, hat: String, tumHatlar: Collection<String>) {
        val n = Numara.sade(numara); val m = engelKurallari().toMutableMap()
        val h = m[n] ?: return
        m[n] = if ("*" in h) tumHatlar.toSet() - hat else h - hat
        kurallariYaz(m)
    }
    fun engelCikar(numaralar: Collection<String>) { kurallariYaz(engelKurallari() - numaralar.map { Numara.sade(it) }.toSet()) }
    fun engelliMi(numara: String?, hatAnahtar: String?): Boolean {
        val h = engelKurallari()[Numara.sade(numara)] ?: return false
        return "*" in h || (hatAnahtar != null && hatAnahtar in h)
    }
    fun spamEkle(n: String) = engelEkle(listOf(n), setOf("*"))
    fun spamCikar(n: String) = engelCikar(listOf(n))
    fun engellenenler(): List<Engellenen> {
        val a = JSONArray(p.getString("engellenen", "[]"))
        return (0 until a.length()).map { val o = a.getJSONObject(it); Engellenen(o.getString("n"), o.getLong("z"), o.optString("s")) }
    }
    fun engellendi(numara: String, neden: String) {
        val l = (listOf(Engellenen(numara, System.currentTimeMillis(), neden)) + engellenenler()).take(300)
        p.edit().putString("engellenen", JSONArray(l.map { JSONObject().put("n", it.numara).put("z", it.zaman).put("s", it.neden) }).toString()).apply()
        degisti()
    }

    // ---------- Görüşme kaydı ----------
    /** hepsi / secili / elle / kapali */
    var kayitModu: String
        get() = p.getString("kayitmod", "hepsi") ?: "hepsi"
        set(v) { p.edit().putString("kayitmod", v).apply(); degisti() }
    /** Telesekreter tuş beklerken arama mikrofonu kapatılsın mı (kapatılırsa arayanın tuşu duyulmaz). */
    var tusBeklerkenSessiz: Boolean
        get() = p.getBoolean("tus_sessiz", false)
        set(v) { p.edit().putBoolean("tus_sessiz", v).apply(); degisti() }
    // ---------- Arama kapsülü (1.13) ----------
    var kapsulAcik: Boolean
        get() = p.getBoolean("kapsul", true)
        set(v) { p.edit().putBoolean("kapsul", v).apply(); degisti() }
    var kapsulBuyuk: Boolean
        get() = p.getBoolean("kapsul_buyuk", true)
        set(v) { p.edit().putBoolean("kapsul_buyuk", v).apply(); degisti() }
    var kapsulTasi: Boolean
        get() = p.getBoolean("kapsul_tasi", true)
        set(v) { p.edit().putBoolean("kapsul_tasi", v).apply(); degisti() }
    var kapsulX: Int
        get() = p.getInt("kapsul_x", 0)
        set(v) { p.edit().putInt("kapsul_x", v).apply() }
    var kapsulY: Int
        get() = p.getInt("kapsul_y", -1)
        set(v) { p.edit().putInt("kapsul_y", v).apply() }
    fun metinOku(k: String): String = p.getString("m_$k", "") ?: ""
    fun metinYaz(k: String, v: String) { p.edit().putString("m_$k", v).apply() }
    var kayitBilgilendir: Boolean
        get() = p.getBoolean("kayitbilgi", false)
        set(v) { p.edit().putBoolean("kayitbilgi", v).apply(); degisti() }
    /** oto / honor / arama / iletisim / tanima / mikrofon / hoparlor */
    var kayitYontemi: String
        get() = p.getString("kayityontem", "oto") ?: "oto"
        set(v) { p.edit().putString("kayityontem", v).apply(); degisti() }
    /** Son kaydın nasıl alındığı, kullanıcıya gösterilir. */
    var kayitSonuc: String
        get() = p.getString("kayitsonuc", "") ?: ""
        set(v) { p.edit().putString("kayitsonuc", v).apply(); degisti() }
    var kayitHoparlor: Boolean
        get() = p.getBoolean("kayithop", false)
        set(v) { p.edit().putBoolean("kayithop", v).apply(); degisti() }
    /** Kayıt kapalı hatlar (hat anahtarı). Boşsa bütün hatlar kaydedilir. */
    fun kayitKapaliHatlar(): Set<String> = p.getStringSet("kayitkapalihat", emptySet())!!.toSet()
    fun kayitHatAyarla(anahtar: String, acik: Boolean) {
        val s = if (acik) kayitKapaliHatlar() - anahtar else kayitKapaliHatlar() + anahtar
        p.edit().putStringSet("kayitkapalihat", s).apply(); degisti()
    }
    fun kayitKisiler(): Set<String> = p.getStringSet("kayitkisi", emptySet())!!.toSet()
    fun kayitKisiDegistir(n: String, ekle: Boolean) {
        val s = if (ekle) kayitKisiler() + Numara.sade(n) else kayitKisiler() - Numara.sade(n)
        p.edit().putStringSet("kayitkisi", s).apply(); degisti()
    }
    fun gorusmeler(): List<Gorusme> {
        val a = JSONArray(p.getString("gorusmeler", "[]"))
        return (0 until a.length()).map { val o = a.getJSONObject(it)
            Gorusme(o.getString("d"), o.getString("n"), o.optString("a").ifBlank { null }, o.getLong("z"), o.getLong("s"), o.optInt("h"), o.optBoolean("g")) }
            .filter { File(kayitKlasor, it.dosya).exists() }
    }
    fun gorusmeEkle(g: Gorusme) {
        val l = listOf(g) + gorusmeler()
        p.edit().putString("gorusmeler", JSONArray(l.map { JSONObject().put("d", it.dosya).put("n", it.numara).put("a", it.ad ?: "").put("z", it.zaman).put("s", it.sureMs).put("h", it.hat).put("g", it.giden) }).toString()).apply()
        degisti()
        baglam?.let { KayitKlasoru.kopyala(it, g) }
    }
    fun gorusmeSil(dosya: String) {
        File(kayitKlasor, dosya).delete()
        val l = gorusmeler().filter { it.dosya != dosya }
        p.edit().putString("gorusmeler", JSONArray(l.map { JSONObject().put("d", it.dosya).put("n", it.numara).put("a", it.ad ?: "").put("z", it.zaman).put("s", it.sureMs).put("h", it.hat).put("g", it.giden) }).toString()).apply()
        degisti()
    }

    // ---------- Hangi aramada hangi ses çalındı ----------
    fun calmaIzleri(): List<CalmaIzi> {
        val a = JSONArray(p.getString("izler", "[]"))
        return (0 until a.length()).map { val o = a.getJSONObject(it); CalmaIzi(o.getString("n"), o.getLong("z"), o.getString("s")) }
    }
    fun calmaIziEkle(numara: String, sesAd: String) {
        val l = (listOf(CalmaIzi(Numara.sade(numara), System.currentTimeMillis(), sesAd)) + calmaIzleri()).take(500)
        p.edit().putString("izler", JSONArray(l.map { JSONObject().put("n", it.numara).put("z", it.zaman).put("s", it.sesAd) }).toString()).apply()
        degisti()
    }
}

object Numara {
    /** Karşılaştırma için: rakamlar, 0 ya da +90 başı atılmış son 10 hane. */
    fun sade(n: String?): String {
        val d = (n ?: "").filter { it.isDigit() }
        return if (d.length > 10) d.takeLast(10) else d.trimStart('0').ifEmpty { d }
    }
    /** 05324182790 → 0532 418 27 90 */
    fun guzel(n: String?): String {
        if (n.isNullOrBlank()) return "Gizli numara"
        val d = n.filter { it.isDigit() || it == '+' }
        val s = if (d.startsWith("+90") && d.length == 13) "0" + d.drop(3) else d
        return if (s.length == 11 && s.startsWith("0")) "${s.substring(0, 4)} ${s.substring(4, 7)} ${s.substring(7, 9)} ${s.substring(9)}" else s
    }
    fun yurtdisi(n: String?): Boolean {
        val d = (n ?: "").replace(" ", "")
        return (d.startsWith("+") && !d.startsWith("+90")) || (d.startsWith("00") && !d.startsWith("0090"))
    }
    fun reklam(n: String?): Boolean {
        val s = sade(n)
        return s.startsWith("850") || s.startsWith("444")
    }
}
