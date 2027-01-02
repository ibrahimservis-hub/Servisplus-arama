package net.servisplus.arama

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.ContactsContract
import android.service.quicksettings.TileService
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * 1.21: iPhone'daki Odak gibi (İbrahim'in onayladığı taslak odak-v2/).
 * Odak açıkken yalnız izin verilen kişiler arar; diğerleri reddedilir ya da sessize alınır.
 * Yalnız telefon aramalarına uygulanır; acil aramalar gelen arama olmadığı için hiç etkilenmez.
 */
data class OdakZaman(val bas: Int, val bit: Int, val gunler: Int, val acik: Boolean) {
    /** gunler: bit 0 = Pazartesi ... bit 6 = Pazar */
    fun gunVar(g: Int) = (gunler shr g) and 1 == 1
}

data class OdakKisi(val id: Long, val ad: String, val numaralar: List<String>)

data class Odak(
    val id: String, val ad: String, val renk: String, val simge: String, val aciklama: String,
    /** "secili", "favori", "rehber", "herkes", "kimse" */
    val izin: String, val kisiler: List<OdakKisi>, val tekrar: Boolean,
    /** "reddet" ya da "sessiz" */
    val davranis: String, val mesaj: Boolean, val mesajYazi: String,
    /** boşsa iki hat da */
    val hatlar: Set<Int>, val zamanlar: List<OdakZaman>,
    /** 1.22: "izin" = listedekiler arayabilir, "sustur" = listedekiler dışında herkes arayabilir (iPhone'daki İzin Ver / Sessize Al) */
    val kisiMod: String = "izin",
    /** 1.25: odak açıkken bildirimi gelebilecek uygulamalar (paket adları); uygMod "izin" ya da "sustur" */
    val uygulamalar: List<String> = emptyList(), val uygMod: String = "izin", val uygSesli: Boolean = true
)

/** Reddedilen ya da tekrar aradığı için geçen arama. */
data class OdakIz(val numara: String, val ad: String?, val zaman: Long, val odak: String, val tur: String, val mesaj: Boolean)

enum class OdakKarar { IZIN, REDDET, SESSIZ }

object OdakDepo {
    private lateinit var p: SharedPreferences
    val surum = MutableStateFlow(0)
    private fun degisti() { surum.value = surum.value + 1 }

    fun baslat(c: Context) { if (!::p.isInitialized) p = c.applicationContext.getSharedPreferences("odak21", Context.MODE_PRIVATE) }

    // ---------------------------------------------------------------- kayıt
    private fun zamanJson(z: OdakZaman) = JSONObject().put("b", z.bas).put("e", z.bit).put("g", z.gunler).put("a", z.acik)
    private fun odakJson(o: Odak) = JSONObject().put("id", o.id).put("ad", o.ad).put("renk", o.renk).put("simge", o.simge).put("acik", o.aciklama)
        .put("izin", o.izin).put("tekrar", o.tekrar).put("dav", o.davranis).put("mesaj", o.mesaj).put("mY", o.mesajYazi)
        .put("hat", JSONArray(o.hatlar.toList()))
        .put("kisi", JSONArray(o.kisiler.map { JSONObject().put("id", it.id).put("ad", it.ad).put("n", JSONArray(it.numaralar)) }))
        .put("zaman", JSONArray(o.zamanlar.map { zamanJson(it) })).put("km", o.kisiMod).put("uy", JSONArray(o.uygulamalar)).put("um", o.uygMod).put("us", o.uygSesli)

    private fun odakOku(j: JSONObject): Odak {
        val kl = j.optJSONArray("kisi") ?: JSONArray()
        val zl = j.optJSONArray("zaman") ?: JSONArray()
        val hl = j.optJSONArray("hat") ?: JSONArray()
        val id = j.getString("id")
        // 1.22: iPhone renkleri ve adları (eski kayıtlar da)
        var renk = j.optString("renk", "teal"); var ad = j.optString("ad")
        if (id == "uyku" && renk == "tur") renk = "nane"
        if (id == "arac" && renk == "yes") renk = "mavi"
        if (id == "arac" && ad == "Araç") ad = "Araç Kullanma"
        return Odak(
            id, ad, renk, j.optString("simge", "ay"), j.optString("acik"),
            j.optString("izin", "secili"),
            (0 until kl.length()).map { i -> kl.getJSONObject(i).let { k -> OdakKisi(k.optLong("id"), k.optString("ad"), k.optJSONArray("n")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()) } },
            j.optBoolean("tekrar", true), j.optString("dav", "reddet"), j.optBoolean("mesaj", false), j.optString("mY"),
            (0 until hl.length()).map { hl.getInt(it) }.toSet(),
            (0 until zl.length()).map { i -> zl.getJSONObject(i).let { z -> OdakZaman(z.getInt("b"), z.getInt("e"), z.getInt("g"), z.optBoolean("a", true)) } },
            j.optString("km", "izin"),
            j.optJSONArray("uy")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(),
            j.optString("um", "izin"), j.optBoolean("us", true)
        )
    }

    private val varsayilan: List<Odak> get() = listOf(
        Odak("rahatsiz", "Rahatsız Etme", "ind", "ay", "Favorilerin dışındaki aramalar sessizce gelir", "favori", emptyList(), true, "sessiz", false, "Şu an müsait değilim, sonra dönerim.", emptySet(), emptyList()),
        Odak("is", "İş", "teal", "canta", "Çalışırken yalnız iş arkadaşların arasın", "secili", emptyList(), true, "reddet", true, "Şu an işteyim, müsait olunca hemen dönerim.", emptySet(), listOf(OdakZaman(9 * 60, 18 * 60, 0b0011111, false))),
        Odak("kisisel", "Kişisel", "mor", "kisi", "Ailen ve yakınların ulaşsın", "favori", emptyList(), true, "reddet", false, "Şu an müsait değilim, sonra dönerim.", emptySet(), emptyList()),
        Odak("uyku", "Uyku", "nane", "yatak", "Gece yalnız acil durumda ulaşılsın", "favori", emptyList(), true, "sessiz", false, "Uyuyorum, sabah dönerim.", emptySet(), listOf(OdakZaman(23 * 60, 7 * 60, 0b1111111, false))),
        Odak("arac", "Araç Kullanma", "mavi", "araba", "Araç kullanırken aramalar beklesin", "favori", emptyList(), true, "reddet", true, "Araç kullanıyorum, sonra dönerim.", emptySet(), emptyList())
    )

    fun odaklar(): List<Odak> {
        val s = p.getString("liste", null) ?: return varsayilan.also { kaydetHepsi(it) }
        return try { JSONArray(s).let { a -> (0 until a.length()).map { odakOku(a.getJSONObject(it)) } } } catch (_: Exception) { varsayilan }
    }
    private fun kaydetHepsi(l: List<Odak>) { p.edit().putString("liste", JSONArray(l.map { odakJson(it) }).toString()).apply(); degisti() }
    fun odak(id: String?) = odaklar().firstOrNull { it.id == id }
    fun kaydet(o: Odak) { val l = odaklar().toMutableList(); val i = l.indexOfFirst { it.id == o.id }; if (i >= 0) l[i] = o else l.add(o); kaydetHepsi(l) }
    fun sil(id: String) { kaydetHepsi(odaklar().filter { it.id != id }); if (p.getString("aktif", null) == id) p.edit().remove("aktif").apply() }
    fun yeniId() = "o" + System.currentTimeMillis().toString(36)

    // ---------------------------------------------------------------- ayarlar
    var ozetGoster: Boolean get() = p.getBoolean("ozet", true); set(v) { p.edit().putBoolean("ozet", v).apply(); degisti() }
    var kutucukEkli: Boolean get() = p.getBoolean("kutucuk", false); set(v) { p.edit().putBoolean("kutucuk", v).apply(); degisti() }
    var kutucukSoruldu: Boolean get() = p.getBoolean("kutucukSor", false); set(v) { p.edit().putBoolean("kutucukSor", v).apply() }
    /** 1.22: odaklar telefonun Rahatsız etmeyin kurallarıyla eşlensin */
    // 1.30: varsayılan kapalı (yeni anahtar): bildirimleri uygulama kendisi susturur, telefonun Rahatsız etmeyin'i açılmaz
    var zenEsle: Boolean get() = p.getBoolean("zenEsle130", false); set(v) { p.edit().putBoolean("zenEsle130", v).apply(); degisti() }
    /** 1.30: odak açıkken bildirim sesini ve titreşimini uygulama kendisi kapatsın (ay simgesi olmadan) */
    var bildirimSustur: Boolean get() = p.getBoolean("bildirimSustur", true); set(v) { p.edit().putBoolean("bildirimSustur", v).apply(); degisti() }
    /** 1.22: WhatsApp aramaları da odağa uysun */
    var waAcik: Boolean get() = p.getBoolean("waAcik", false); set(v) { p.edit().putBoolean("waAcik", v).apply(); degisti() }
    var waIstendi: Boolean get() = p.getBoolean("waIstendi", false); set(v) { p.edit().putBoolean("waIstendi", v).apply() }
    var zenSoruldu: Boolean get() = p.getBoolean("zenSoruldu", false); set(v) { p.edit().putBoolean("zenSoruldu", v).apply() }
    var zenIstendi: Boolean get() = p.getBoolean("zenIstendi", false); set(v) { p.edit().putBoolean("zenIstendi", v).apply() }
    fun zenKural(id: String): String? = p.getString("zk_$id", null)
    fun zenKuralYaz(id: String, kural: String?, imza: String?) { p.edit().apply { if (kural == null) { remove("zk_$id"); remove("zi_$id") } else { putString("zk_$id", kural); putString("zi_$id", imza) } }.apply() }
    fun zenImza(id: String): String? = p.getString("zi_$id", null)
    fun zenOdakBul(kural: String?): String? = if (kural == null) null else p.all.entries.firstOrNull { it.key.startsWith("zk_") && it.value == kural }?.key?.removePrefix("zk_")
    var sonOdak: String get() = p.getString("son", "rahatsiz") ?: "rahatsiz"; set(v) { p.edit().putString("son", v).apply() }

    // ---------------------------------------------------------------- açık odak
    /** Elle açılan odak: id, bitiş (0 = kapatana kadar). */
    fun elle(): Pair<String, Long>? = p.getString("aktif", null)?.let { it to p.getLong("bitis", 0L) }
    fun elleAc(id: String, bitis: Long) { p.edit().putString("aktif", id).putLong("bitis", bitis).putLong("acilis", System.currentTimeMillis()).remove("bastir").remove("bastirId").apply(); sonOdak = id; degisti() }
    /** Zamanlamayla açık olan odağı elle kapatınca o pencerenin sonuna kadar bir daha açılmasın. */
    fun elleKapat(zamanlaAcikId: String?, pencereSonu: Long) {
        val e = p.edit().remove("aktif").remove("bitis")
        if (zamanlaAcikId != null) e.putString("bastirId", zamanlaAcikId).putLong("bastir", pencereSonu)
        e.apply(); degisti()
    }
    fun bastirildi(id: String, simdi: Long) = p.getString("bastirId", null) == id && simdi < p.getLong("bastir", 0L)

    // ---------------------------------------------------------------- izler
    fun izler(): List<OdakIz> = try {
        JSONArray(p.getString("izler", "[]")).let { a -> (0 until a.length()).map { i -> a.getJSONObject(i).let { j -> OdakIz(j.getString("n"), j.optString("ad").ifEmpty { null }, j.getLong("t"), j.optString("o"), j.optString("tur", "red"), j.optBoolean("m")) } } }
    } catch (_: Exception) { emptyList() }
    fun izEkle(iz: OdakIz) {
        val l = (listOf(iz) + izler()).take(300)
        p.edit().putString("izler", JSONArray(l.map { JSONObject().put("n", it.numara).put("ad", it.ad ?: "").put("t", it.zaman).put("o", it.odak).put("tur", it.tur).put("m", it.mesaj) }).toString()).commit()
        degisti()
    }
    fun izMesajGitti(numara: String) {
        val l = izler().toMutableList(); val i = l.indexOfFirst { Numara.sade(it.numara) == Numara.sade(numara) && System.currentTimeMillis() - it.zaman < 120_000 }
        if (i < 0) return
        l[i] = l[i].copy(mesaj = true)
        p.edit().putString("izler", JSONArray(l.map { JSONObject().put("n", it.numara).put("ad", it.ad ?: "").put("t", it.zaman).put("o", it.odak).put("tur", it.tur).put("m", it.mesaj) }).toString()).apply()
        degisti()
    }

    // ---------------------------------------------------------------- oturum (özet için)
    var oturumId: String? get() = p.getString("oturum", null); set(v) { p.edit().putString("oturum", v).apply() }
    var oturumBas: Long get() = p.getLong("oturumBas", 0L); set(v) { p.edit().putLong("oturumBas", v).apply() }
    fun sonOzetYaz(id: String, bas: Long, bit: Long) { p.edit().putString("ozetId", id).putLong("ozetBas", bas).putLong("ozetBit", bit).apply(); degisti() }
    fun sonOzet(): Triple<String, Long, Long>? = p.getString("ozetId", null)?.let { Triple(it, p.getLong("ozetBas", 0), p.getLong("ozetBit", 0)) }
}

object OdakYonet {
    const val KANAL = "odak_durum"
    const val KANAL_OZET = "odak_ozet"
    const val BILDIRIM = 4301
    const val BILDIRIM_OZET = 4302

    data class Acik(val odak: Odak, val bitis: Long, val zamanla: Boolean, val pencereSonu: Long)

    fun simdikiDakika(cal: Calendar) = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    /** Calendar.DAY_OF_WEEK -> 0=Pzt..6=Paz */
    fun gun(cal: Calendar) = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

    /** Zamanlama şu an açıksa pencerenin bittiği an, değilse null. */
    fun pencere(z: OdakZaman, simdi: Long): Long? {
        if (!z.acik || z.gunler == 0) return null
        val cal = Calendar.getInstance().apply { timeInMillis = simdi }
        val dk = simdikiDakika(cal); val g = gun(cal)
        fun an(gunFark: Int, dakika: Int) = Calendar.getInstance().apply { timeInMillis = simdi; add(Calendar.DAY_OF_YEAR, gunFark); set(Calendar.HOUR_OF_DAY, dakika / 60); set(Calendar.MINUTE, dakika % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        return if (z.bas < z.bit) {
            if (z.gunVar(g) && dk >= z.bas && dk < z.bit) an(0, z.bit) else null
        } else if (z.bas > z.bit) {
            // gece yarısını geçen (23:00-07:00): başladığı günün ayarı geçerli
            if (z.gunVar(g) && dk >= z.bas) an(1, z.bit)
            else if (z.gunVar((g + 6) % 7) && dk < z.bit) an(0, z.bit) else null
        } else null
    }

    fun acik(c: Context, simdi: Long = System.currentTimeMillis()): Acik? {
        OdakDepo.baslat(c)
        OdakDepo.elle()?.let { (id, bitis) ->
            val o = OdakDepo.odak(id)
            if (o != null && (bitis == 0L || simdi < bitis)) return Acik(o, bitis, false, bitis)
        }
        for (o in OdakDepo.odaklar()) for (z in o.zamanlar) {
            val son = pencere(z, simdi) ?: continue
            if (OdakDepo.bastirildi(o.id, simdi)) continue
            return Acik(o, son, true, son)
        }
        return null
    }

    fun ac(c: Context, id: String, bitis: Long) { OdakDepo.baslat(c); OdakDepo.elleAc(id, bitis); guncelle(c); OdakUygulama.dinleyiciyiUyandir(c) }

    fun kapat(c: Context) {
        val a = acik(c)
        OdakDepo.elleKapat(if (a?.zamanla == true) a.odak.id else null, a?.pencereSonu ?: 0L)
        guncelle(c)
    }

    /** "18:00'e", "19:00'a", "14:30'a" */
    fun saatEkli(z: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = z }
        val m = cal.get(Calendar.MINUTE); val n = if (m == 0) cal.get(Calendar.HOUR_OF_DAY) else m
        val ek = if (n % 10 != 0) when (n % 10) { 2, 7 -> "'ye"; 6 -> "'ya"; 9 -> "'a"; else -> "'e" }
                 else when (n) { 20, 50 -> "'ye"; else -> "'a" }
        return Zaman.saat(z) + ek
    }
    fun bitisYazi(a: Acik): String = if (a.bitis == 0L) "Kapatana kadar" else saatEkli(a.bitis) + " kadar"

    fun bugunReddedilen(id: String?): Int {
        val bas = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
        return OdakDepo.izler().count { it.tur == "red" && it.zaman >= bas && (id == null || it.odak == id) }
    }

    // ---------------------------------------------------------------- karar
    private fun kisiBul(c: Context, numara: String): Pair<Long, Boolean>? = try {
        val u = android.net.Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, android.net.Uri.encode(numara))
        c.contentResolver.query(u, arrayOf(ContactsContract.PhoneLookup.CONTACT_ID, ContactsContract.PhoneLookup.STARRED), null, null, null)?.use {
            if (it.moveToFirst()) it.getLong(0) to (it.getInt(1) == 1) else null
        }
    } catch (_: Exception) { null }

    fun izinliMi(c: Context, o: Odak, numara: String?): Boolean {
        if (o.kisiMod == "sustur") {
            // Sessize Al: yalnız listedekiler susturulur, diğer herkes arar
            if (numara.isNullOrBlank()) return true
            val sade = Numara.sade(numara); val kisi = kisiBul(c, numara)
            return o.kisiler.none { k -> (kisi != null && k.id != 0L && k.id == kisi.first) || k.numaralar.any { Numara.sade(it) == sade } }
        }
        if (o.izin == "herkes") return true
        if (numara.isNullOrBlank()) return false
        val sade = Numara.sade(numara)
        val kisi = kisiBul(c, numara)
        val secili = o.kisiler.any { k -> (kisi != null && k.id == kisi.first) || k.numaralar.any { Numara.sade(it) == sade } }
        return when (o.izin) {
            "secili" -> secili
            "favori" -> secili || kisi?.second == true
            "rehber" -> secili || kisi != null
            else -> secili
        }
    }

    /** Gelen arama için karar. hat: 0/1, bilinmiyorsa -1. */
    fun karar(c: Context, numara: String?, hat: Int, simdi: Long = System.currentTimeMillis()): Pair<OdakKarar, Odak?> {
        val a = acik(c, simdi) ?: return OdakKarar.IZIN to null
        val o = a.odak
        if (o.hatlar.isNotEmpty() && hat >= 0 && hat !in o.hatlar) return OdakKarar.IZIN to o
        if (izinliMi(c, o, numara)) return OdakKarar.IZIN to o
        val sade = Numara.sade(numara)
        if (o.tekrar && sade.isNotBlank() && OdakDepo.izler().any { it.tur == "red" && Numara.sade(it.numara) == sade && simdi - it.zaman in 1..180_000 }) {
            OdakDepo.izEkle(OdakIz(numara ?: "", Veri.adBul(c, numara), simdi, o.id, "tekrar", false))
            return OdakKarar.IZIN to o
        }
        return (if (o.davranis == "sessiz") OdakKarar.SESSIZ else OdakKarar.REDDET) to o
    }

    /** Aynı arama için hem süzgeç servisi hem arama servisi çalışabilir; ikinci kez sayılmasın. */
    private val sonKararlar = HashMap<String, Pair<Long, OdakKarar>>()
    fun kararHatirla(numara: String?, k: OdakKarar) { synchronized(sonKararlar) { sonKararlar[Numara.sade(numara)] = System.currentTimeMillis() to k } }
    fun hatirlananKarar(numara: String?): OdakKarar? = synchronized(sonKararlar) {
        sonKararlar[Numara.sade(numara)]?.takeIf { System.currentTimeMillis() - it.first < 30_000 }?.second
    }

    fun reddedildi(c: Context, numara: String?, o: Odak, tur: String) {
        OdakDepo.izEkle(OdakIz(numara ?: "", Veri.adBul(c, numara), System.currentTimeMillis(), o.id, tur, false))
        guncelle(c)
    }

    // ---------------------------------------------------------------- bildirim, kutucuk, alarm
    fun kanallar(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(KANAL, "Odak durumu", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        nm.createNotificationChannel(NotificationChannel(KANAL_OZET, "Odak özeti", NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun simgeKaynak(simge: String) = when (simge) {
        "ay" -> R.drawable.odak_ay; "canta" -> R.drawable.odak_canta; "kisi" -> R.drawable.odak_kisi; "yatak" -> R.drawable.odak_yatak
        "araba" -> R.drawable.odak_araba; "kitap" -> R.drawable.odak_kitap; "kalp" -> R.drawable.odak_kalp; else -> R.drawable.odak_top
    }

    fun renk(k: String): Int = when (k) {
        "ind" -> 0xFF5E5CE6.toInt(); "teal" -> 0xFF30B0C7.toInt(); "nane" -> 0xFF00C7BE.toInt(); "mavi" -> 0xFF0A84FF.toInt(); "mor" -> 0xFFBF5AF2.toInt(); "tur" -> 0xFFFF9F0A.toInt()
        "yes" -> 0xFF30D158.toInt(); "pembe" -> 0xFFFF375F.toInt(); "kirmizi" -> 0xFFFF453A.toInt(); else -> 0xFF8E8E93.toInt()
    }

    private fun acIntent(c: Context, ek: String, kod: Int) = PendingIntent.getActivity(c, kod,
        Intent(c, AnaEkran::class.java).putExtra(ek, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Açık odak değişince: oturum, bildirim, kontrol paneli düğmesi ve bir sonraki kontrol zamanı. */
    fun guncelle(c: Context) {
        OdakDepo.baslat(c)
        val simdi = System.currentTimeMillis()
        val a = acik(c, simdi)
        val eski = OdakDepo.oturumId
        if (eski != a?.odak?.id) {
            if (eski != null) oturumBitti(c, eski, OdakDepo.oturumBas, simdi)
            OdakDepo.oturumId = a?.odak?.id
            OdakDepo.oturumBas = if (a != null) simdi else 0L
        }
        val nm = c.getSystemService(NotificationManager::class.java)
        kanallar(c)
        if (a == null) nm.cancel(BILDIRIM) else try {
            val red = OdakDepo.izler().count { it.tur == "red" && it.odak == a.odak.id && it.zaman >= OdakDepo.oturumBas }
            val kapat = PendingIntent.getBroadcast(c, 4311, Intent(c, OdakAlici::class.java).setAction("net.servisplus.arama.ODAK_KAPAT"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val izinliYazi = izinYazi(a.odak)
            val b = android.app.Notification.Builder(c, KANAL)
                .setSmallIcon(simgeKaynak(a.odak.simge))
                .setColor(renk(a.odak.renk))
                .setContentTitle("${a.odak.ad} odağı açık · ${bitisYazi(a)}")
                .setContentText(if (red > 0) "$red arama reddedildi · $izinliYazi" else izinliYazi)
                .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
                .setContentIntent(acIntent(c, "odak_sec", 4312))
                .addAction(android.app.Notification.Action.Builder(null, "Odağı kapat", kapat).build())
            nm.notify(BILDIRIM, b.build())
        } catch (_: SecurityException) {}
        kutucukYenile(c)
        alarmKur(c, a, simdi)
        OdakZen.esitle(c, a)
        OdakUygulama.ipucuEsitle(c)
    }

    fun izinYazi(o: Odak): String = if (o.kisiMod == "sustur") (if (o.kisiler.isEmpty()) "Herkes arayabilir" else "${o.kisiler.size} kişi dışında herkes arayabilir") else when (o.izin) {
        "herkes" -> "Herkes arayabilir"
        "rehber" -> "Rehberindekiler arayabilir"
        "favori" -> if (o.kisiler.isEmpty()) "Favorilerin arayabilir" else "Favorilerin ve ${o.kisiler.size} kişi arayabilir"
        "kimse" -> "Kimse aramaz"
        else -> if (o.kisiler.isEmpty()) "Kimse aramaz, kişi ekle" else "Yalnız izin verdiğin ${o.kisiler.size} kişi arayabilir"
    }

    private fun oturumBitti(c: Context, id: String, bas: Long, bit: Long) {
        val o = OdakDepo.odak(id) ?: return
        val red = OdakDepo.izler().filter { it.tur == "red" && it.odak == id && it.zaman in bas..bit }
        // Kısa ve boş bir açılış, kaçan aramaları olan önceki özetin üstüne yazılmasın
        if (red.isNotEmpty() || bit - bas > 5 * 60_000 || OdakDepo.sonOzet() == null) OdakDepo.sonOzetYaz(id, bas, bit)
        if (red.isEmpty() || !OdakDepo.ozetGoster) return
        try {
            val kisiler = red.map { it.ad ?: Numara.guzel(it.numara) }.distinct()
            val b = android.app.Notification.Builder(c, KANAL_OZET)
                .setSmallIcon(simgeKaynak(o.simge)).setColor(renk(o.renk))
                .setContentTitle("${o.ad} odağı bitti")
                .setContentText("Sen odaktayken ${red.size} arama reddedildi: " + kisiler.take(3).joinToString(", ") + if (kisiler.size > 3) "…" else "")
                .setStyle(android.app.Notification.BigTextStyle().bigText("Sen odaktayken ${red.size} arama reddedildi.\n" + kisiler.take(5).joinToString("\n")))
                .setAutoCancel(true)
                .setContentIntent(acIntent(c, "odak_ozet", 4313))
            c.getSystemService(NotificationManager::class.java).notify(BILDIRIM_OZET, b.build())
        } catch (_: SecurityException) {}
    }

    fun kutucukYenile(c: Context) {
        try { TileService.requestListeningState(c, ComponentName(c, OdakKutucuk::class.java)) } catch (_: Exception) {}
    }

    private fun alarmKur(c: Context, a: Acik?, simdi: Long) {
        val sonraki = mutableListOf<Long>()
        if (a != null && a.bitis > 0) sonraki.add(a.bitis)
        // zamanlamaların önümüzdeki 8 gündeki ilk başlangıcı
        for (o in OdakDepo.odaklar()) for (z in o.zamanlar) if (z.acik && z.gunler != 0) {
            for (gf in 0..7) {
                val cal = Calendar.getInstance().apply { timeInMillis = simdi; add(Calendar.DAY_OF_YEAR, gf); set(Calendar.HOUR_OF_DAY, z.bas / 60); set(Calendar.MINUTE, z.bas % 60); set(Calendar.SECOND, 5) }
                if (cal.timeInMillis > simdi && z.gunVar(gun(cal))) { sonraki.add(cal.timeInMillis); break }
            }
        }
        val pi = PendingIntent.getBroadcast(c, 4310, Intent(c, OdakAlici::class.java).setAction("net.servisplus.arama.ODAK_ZAMAN"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = c.getSystemService(AlarmManager::class.java)
        val ilk = sonraki.minOrNull()
        if (ilk == null) am.cancel(pi) else try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ilk + 2000, pi) } catch (_: Exception) {}
    }

    /** Android 13+: düğmeyi kontrol paneline ekleme sorusu (telefonun kendi penceresi). */
    fun kutucukEkleSor(c: android.app.Activity, sonuc: (Boolean) -> Unit = {}) {
        if (android.os.Build.VERSION.SDK_INT < 33) { sonuc(false); return }
        try {
            val sbm = c.getSystemService(android.app.StatusBarManager::class.java)
            sbm.requestAddTileService(ComponentName(c, OdakKutucuk::class.java), "Odak",
                android.graphics.drawable.Icon.createWithResource(c, R.drawable.odak_ay), c.mainExecutor) { r ->
                val ok = r == android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED || r == android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                if (ok) OdakDepo.kutucukEkli = true
                sonuc(ok)
            }
            OdakDepo.kutucukSoruldu = true
        } catch (_: Exception) { sonuc(false) }
    }
}

class OdakAlici : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        OdakDepo.baslat(c)
        when (i.action) {
            "net.servisplus.arama.ODAK_KAPAT" -> OdakYonet.kapat(c)
            "net.servisplus.arama.TEST_WA_RED" -> { android.util.Log.i("OdakWhatsApp", "TEST_WA_REDDEDILDI " + i.getStringExtra("ad")); c.getSystemService(NotificationManager::class.java).cancel(4399) }
            NotificationManager.ACTION_AUTOMATIC_ZEN_RULE_STATUS_CHANGED -> OdakZen.durumDegisti(c, i)
            else -> OdakYonet.guncelle(c)
        }
    }
}
