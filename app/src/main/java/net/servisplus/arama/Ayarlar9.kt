package net.servisplus.arama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Calendar

/*
 * 1.9 menü düzeni (İbrahim'in onayladığı taslak, 31 Ara): sağ üstteki menü > Ayarlar.
 * Ayarlar ana sayfası 6 başlık; her başlığın kendi sayfası, bazı satırlar bir alt sayfa daha açar.
 * Telesekreter sekmesi ile Ayarlar > Telesekreter aynı içerik.
 */

// ---------------------------------------------------------------- ORTAK PARÇALAR
object Renk9 {
    val yesil = Brush.linearGradient(listOf(Color(0xFF5BE07A), Color(0xFF21A33E)))
    val turuncu = Brush.linearGradient(listOf(Color(0xFFFFB443), Color(0xFFF07A00)))
    val kirmizi = Brush.linearGradient(listOf(Color(0xFFFF6A5F), Color(0xFFD9241A)))
    val mavi = Brush.linearGradient(listOf(Color(0xFF4AA8FF), Color(0xFF0A6CE0)))
    val mor = Brush.linearGradient(listOf(Color(0xFF8A88FF), Color(0xFF4B48D6)))
    val gri = Brush.linearGradient(listOf(Color(0xFFA3A3A8), Color(0xFF6C6C72)))
    val heroYesil = Brush.linearGradient(listOf(Color(0xFF1F3A28), Color(0xFF16241B), Color(0xFF121416)))
    val heroKirmizi = Brush.linearGradient(listOf(Color(0xFF3D1F1D), Color(0xFF231615), Color(0xFF141213)))
    val heroMor = Brush.linearGradient(listOf(Color(0xFF26254A), Color(0xFF18172B), Color(0xFF121216)))
    val sim1 = Brush.linearGradient(listOf(Color(0xFF2A6FD6), Color(0xFF173E80)))
    val sim2 = Brush.linearGradient(listOf(Color(0xFFE2B33A), Color(0xFF9C6E0E)))
    fun sim(i: Int) = if (i % 2 == 0) sim1 else sim2
    val yesilYazi = Color(0xFFA9C7B1)
    val kirmiziYazi = Color(0xFFD9AFA9)
    val morYazi = Color(0xFFB3B1E6)
}

@Composable
fun RenkKutu(firca: Brush, ikon: String, boy: Dp = 32.dp) {
    Box(Modifier.size(boy).clip(RoundedCornerShape(boy * 0.28f)).background(firca), contentAlignment = Alignment.Center) {
        CizgiIkon(ikon, boy * 0.62f, Color.White, 1.9f)
    }
}

/** Renkli simgeli satır. anahtar null ise sağda ok, değilse aç/kapat. */
@Composable
fun Satir9(firca: Brush, ikon: String, baslik: String, alt: String, son: Boolean, deger: String? = null, anahtar: Boolean? = null, degis: (Boolean) -> Unit = {}, tik: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable { if (anahtar != null) degis(!anahtar) else tik() }.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            RenkKutu(firca, ikon); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Yazi(baslik, 15.5.sp, R2.yazi, FontWeight.Medium)
                if (alt.isNotEmpty()) Yazi(alt, 12.5.sp, R2.alt, satir = 2)
            }
            if (deger != null) { Spacer(Modifier.width(8.dp)); Yazi(deger, 13.sp, R2.alt) }
            Spacer(Modifier.width(8.dp))
            if (anahtar != null) Anahtar(anahtar, degis) else CizgiIkon("ok", 20.dp, Color(0xFF636366), 2f)
        }
        if (!son) Box(Modifier.fillMaxWidth().padding(start = 60.dp, end = 14.dp).height(1.dp).background(R2.cizgi))
    }
}

@Composable
fun Kart9(modifier: Modifier = Modifier, icerik: @Composable ColumnScope.() -> Unit) =
    Column(modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(R2.kart), content = icerik)

@Composable
fun Hero9(firca: Brush, kenar: Color, icerik: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(firca).border(1.dp, kenar, RoundedCornerShape(20.dp)).padding(16.dp), content = icerik)

@Composable
fun SayfaBasligi9(a: AnaEkran, baslik: String, yol: String? = null, geri: () -> Unit = { a.geri() }) {
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 10.dp, top = 6.dp, bottom = 6.dp)) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(R2.kart).semantics { contentDescription = "Geri" }.clickable { Onizleme.durdur(); geri() }, contentAlignment = Alignment.Center) {
            CizgiIkon("geri", 22.dp, R2.yazi, 2f)
        }
        Yazi(baslik, 29.sp, R2.yazi, FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp, top = 10.dp))
        if (yol != null) Yazi(yol, 12.5.sp, R2.alt, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
    }
}

/** Yuvarlak bölmeli seçim (Her aramada / Mesai dışında / Ben başlatınca gibi). */
@Composable
fun Bolmeli9(secenekler: List<Pair<String, String>>, secili: String, sec: (String) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(R2.kart).padding(4.dp)) {
        secenekler.forEach { (k, t) ->
            val on = k == secili
            Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(19.dp)).background(if (on) R2.turuncu else Color.Transparent).clickable { sec(k) }, contentAlignment = Alignment.Center) {
                Yazi(t, 12.5.sp, if (on) Color.Black else R2.yazi, if (on) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

@Composable
fun Hap9(t: String, on: Boolean, tik: () -> Unit) {
    Box(Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(if (on) R2.turuncu else Color(0xFF2C2C2E)).clickable { tik() }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        Yazi(t, 13.sp, if (on) Color.Black else R2.yazi, FontWeight.SemiBold)
    }
}

@Composable
private fun Not9(t: String) = Yazi(t, 12.sp, R2.alt, modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 10.dp), satir = 3)

private fun hatListesi(a: AnaEkran): List<Triple<String, String, String>> =
    a.hatlar.value.let { l -> if (l.isEmpty()) listOf(Triple("tek", "Hat", "Telefon hattı")) else l.map { Triple(it.anahtar, it.baslik, it.ad) } }

private fun planYazi(p: String) = when (p) { "her" -> "Her aramada"; "mesai" -> "Mesai dışında"; else -> "Ben başlatınca" }
private fun otoYazi(sn: Int) = when (sn) { 0 -> "kendisi açmaz"; 1 -> "hemen açar"; else -> "$sn sn sonra açar" }

private fun bugunBasi(): Long = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
private const val GUN = 24L * 3600 * 1000

// ---------------------------------------------------------------- HIZLI AÇ / KAPAT
object Hizli9 {
    fun sekreterAcik(a: AnaEkran) = hatListesi(a).any { Depo.hat(it.first).acik }
    fun sekreter(a: AnaEkran, ac: Boolean) {
        val hatlar = hatListesi(a).map { it.first }
        if (!ac) {
            Depo.metinYaz("sekreter_once", hatlar.filter { Depo.hat(it).acik }.joinToString(","))
            hatlar.forEach { Depo.hatYaz(it, Depo.hat(it).copy(acik = false)) }
        } else {
            val once = Depo.metinOku("sekreter_once").split(",").filter { it.isNotBlank() && it in hatlar }
            (once.ifEmpty { hatlar }).forEach { Depo.hatYaz(it, Depo.hat(it).copy(acik = true)) }
        }
    }
    fun kayitAcik() = Depo.kayitModu != "kapali"
    fun kayit(ac: Boolean) {
        if (!ac) { Depo.metinYaz("kayit_once", Depo.kayitModu); Depo.kayitModu = "kapali" }
        else Depo.kayitModu = Depo.metinOku("kayit_once").ifBlank { "hepsi" }.let { if (it == "kapali") "hepsi" else it }
    }
    fun engelAcik() = Depo.engelGizli || Depo.engelSpam || Depo.engelYurtdisi || Depo.engelReklam
    fun engel(ac: Boolean) {
        if (!ac) {
            Depo.metinYaz("engel_once", listOf(Depo.engelGizli, Depo.engelSpam, Depo.engelYurtdisi, Depo.engelReklam).joinToString(",") { if (it) "1" else "0" })
            Depo.engelGizli = false; Depo.engelSpam = false; Depo.engelYurtdisi = false; Depo.engelReklam = false
        } else {
            val o = Depo.metinOku("engel_once").split(",").map { it == "1" }
            if (o.size == 4 && o.any { it }) { Depo.engelGizli = o[0]; Depo.engelSpam = o[1]; Depo.engelYurtdisi = o[2]; Depo.engelReklam = o[3] }
            else { Depo.engelGizli = true; Depo.engelSpam = true; Depo.engelYurtdisi = true }
        }
    }
}

@Composable
private fun RowScope.HizliKart(firca: Brush, ikon: String, ad: String, durum: String, on: Boolean, tik: () -> Unit) {
    Column(Modifier.weight(1f).height(88.dp).clip(RoundedCornerShape(18.dp)).background(R2.kart).semantics { contentDescription = "$ad $durum" }.clickable { tik() }.padding(10.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(if (on) firca else Brush.linearGradient(listOf(Color(0xFF3A3A3C), Color(0xFF3A3A3C)))), contentAlignment = Alignment.Center) {
            CizgiIkon(ikon, 19.dp, Color.White, 1.9f)
        }
        Spacer(Modifier.weight(1f))
        Yazi(ad, 12.5.sp, R2.yazi, FontWeight.SemiBold)
        Yazi(durum, 11.sp, if (on) R2.turuncuAcik else R2.alt, FontWeight.Medium)
    }
}

// ---------------------------------------------------------------- AYARLAR ANA SAYFA
@Composable
fun AyarlarAna9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val hatlar = hatListesi(a)
    val sekreterHatlari = hatlar.filter { Depo.hat(it.first).acik }
    val bugunKayit = Depo.gorusmeler().count { it.zaman >= bugunBasi() }
    val haftaEngel = Depo.engellenenler().count { it.zaman > System.currentTimeMillis() - 7 * GUN }
    val surum = remember { try { a.packageManager.getPackageInfo(a.packageName, 0).versionName ?: "" } catch (_: Exception) { "" } }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Ayarlar")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            Hero9(Renk9.heroYesil, Color(0xFF2F5A3B)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Renk9.yesil), contentAlignment = Alignment.Center) { CizgiIkon("tel", 24.dp, Color.White, 2.1f) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Yazi("ServisPlus Arama", 16.5.sp, R2.yazi, FontWeight.SemiBold)
                        Yazi("Sürüm $surum · " + (if (a.kurulumTam.value) "varsayılan arama uygulaması" else "kurulum eksik"), 12.sp, Renk9.yesilYazi)
                    }
                    Box(Modifier.size(20.dp).clip(CircleShape).background(if (a.kurulumTam.value) R2.turuncu else R2.kirmizi), contentAlignment = Alignment.Center) {
                        CizgiIkon(if (a.kurulumTam.value) "tik" else "bilgi", 14.dp, Color.Black, 2.6f)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row {
                    listOf(
                        (if (sekreterHatlari.isEmpty()) "Kapalı" else sekreterHatlari.joinToString(", ") { it.second }) to "Telesekreter",
                        "$bugunKayit" to "Bugün kayıt",
                        "$haftaEngel" to "Bu hafta engel"
                    ).forEachIndexed { i, (v, e) ->
                        if (i > 0) Box(Modifier.padding(horizontal = 10.dp).width(1.dp).height(34.dp).background(Color(0xFF2F5A3B)))
                        Column(Modifier.weight(1f)) { Yazi(v, 17.sp, R2.yazi, FontWeight.SemiBold); Yazi(e, 11.5.sp, Renk9.yesilYazi) }
                    }
                }
            }
            ListeBolum("Hızlı aç / kapat")
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val sek = Hizli9.sekreterAcik(a)
                HizliKart(Renk9.yesil, "bant", "Sekreter", if (sek) sekreterHatlari.joinToString(", ") { it.second } else "Kapalı", sek) { Hizli9.sekreter(a, !sek) }
                val ky = Hizli9.kayitAcik()
                HizliKart(Renk9.kirmizi, "mik", "Kayıt", if (ky) "Açık" else "Kapalı", ky) { Hizli9.kayit(!ky) }
                val en = Hizli9.engelAcik()
                HizliKart(Renk9.mor, "kalkan", "Engelleme", if (en) "Açık" else "Kapalı", en) { Hizli9.engel(!en) }
                val hp = Depo.hoparlorAc
                HizliKart(Renk9.turuncu, "hop", "Hoparlör", if (hp) "Açık" else "Kapalı", hp) { Depo.hoparlorAc = !hp }
            }
            ListeBolum("Ayarlar")
            Kart9 {
                val m = Depo.menu()
                Satir9(Renk9.yesil, "bant", "Telesekreter",
                    (if (sekreterHatlari.isEmpty()) "Kapalı" else sekreterHatlari.joinToString(", ") { it.second } + " · " + planYazi(Depo.hat(sekreterHatlari[0].first).plan).lowercase(Veri.tr)) + " · tuşlu menü", false) { a.git("a_telesekreter") }
                Satir9(Renk9.turuncu, "nota", "Sesler", "${Depo.sesler().size} ses · yazıdan ses · çalma ayarı", false) { a.git("a_sesler") }
                Satir9(Renk9.kirmizi, "mik", "Görüşme kaydı", kayitOzeti(a), false) { a.git("a_kayit") }
                Satir9(Renk9.mavi, "sim", "Hatlar", hatlar.joinToString(" · ") { (k, b, ad) -> "$ad " + if (Depo.hat(k).kapali) "kapalı" else "açık" }, false) { a.git("a_hatlar") }
                val n = Depo.spamListe().size
                Satir9(Renk9.mor, "kalkan", "Engelleme", listOfNotNull(if (Depo.engelGizli) "Gizli" else null, if (Depo.engelYurtdisi) "yurt dışı" else null, if (Depo.engelReklam) "reklam" else null).joinToString(", ").ifEmpty { "Kendiliğinden engel kapalı" } + " · $n numara listede", true) { a.git("a_engel") }
            }
            ListeBolum("Uygulama")
            Kart9 {
                Satir9(Renk9.gri, "ayar", "İzinler ve kurulum", if (a.kurulumTam.value) "Hepsi tamam" else "Eksik izin var, dokunup tamamla", false, deger = if (a.kurulumTam.value) "Tamam" else "Eksik") { a.git("kurulum") }
                Satir9(Renk9.gri, "bilgi", "Hakkında", "ServisPlus Arama $surum · internetsiz çalışır", true) { }
            }
        }
    }
}

private fun kayitOzeti(a: AnaEkran): String {
    val kapali = Depo.kayitKapaliHatlar()
    val acik = hatListesi(a).filter { it.first !in kapali }.map { it.second }
    return when (Depo.kayitModu) {
        "hepsi" -> if (acik.isEmpty()) "Otomatik kayıt kapalı" else "Bütün aramalar · " + acik.joinToString(" ve ")
        "secili" -> "Seçtiğin kişiler · ${Depo.kayitKisiler().size} kişi"
        "kapali" -> "Kapalı"
        else -> "Görüşmede Kayıt'a basınca"
    }
}

// ---------------------------------------------------------------- TELESEKRETER
/** Son aramada telesekreterin ne yaptığı: telefonda neden açmadığını gösterir. */
@Composable
fun SonOlayKarti() {
    val o = Telesekreter.sonOlay() ?: return
    val ne = when {
        System.currentTimeMillis() - o.first < GUN -> Zaman.saat(o.first)
        else -> Zaman.gunAdi(o.first) + " " + Zaman.saat(o.first)
    }
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(R2.kart).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        CizgiIkon("saat", 18.dp, R2.alt, 1.8f); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Yazi("Son arama · $ne", 11.5.sp, R2.alt, FontWeight.Medium)
            Yazi(o.second, 13.sp, R2.yazi, satir = 3)
        }
    }
}

/** Hat ayarı şu an kendisi açmayı engelliyorsa nedenini söyler. */
@Composable
private fun AcmamaUyarisi(h: HatAyar, ac: () -> Unit, hat: String? = null) {
    val m = Depo.menu()
    val neden = when {
        !h.acik -> "Telesekreter bu hatta kapalı. Açınca aramalar karşılanır."
        h.otoAcSn == 0 -> "\"Kendisi açsın\" kapalı. Telefon kendisi açmaz, sen açınca menü başlar."
        h.plan == "mesai" && !Telesekreter.mesaiDisi(m) -> "Şu an mesai saati (${m.mesaiBas}–${m.mesaiBit}). Menü ${m.mesaiBit}'den sonra devreye girer. Hemen denemek için \"Her aramada\" seç."
        h.plan == "elle" -> "\"Ben başlatınca\" seçili. Telefon kendisi açmaz."
        else -> null
    } ?: return
    Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF3A2A12)).clickable { ac() }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        CizgiIkon("bilgi", 18.dp, Color(0xFFFFB443), 1.8f); Spacer(Modifier.width(10.dp))
        Yazi((if (hat != null) "$hat: " else "") + neden, 12.5.sp, Color(0xFFFFD79A), satir = 4, modifier = Modifier.weight(1f))
    }
}

@Composable
fun TelesekreterSayfa9(a: AnaEkran, sekmede: Boolean) {
    Depo.surum.collectAsState().value
    val durum by Onizleme.durum.collectAsState()
    val m = Depo.menu()
    val karsilama = Depo.ses(m.karsilamaId)
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        if (sekmede) TelefonBasligi("Telesekreter") { kapat -> UcNoktaMenusu(a, kapat) } else SayfaBasligi9(a, "Telesekreter", "Ayarlar > Telesekreter")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 20.dp)) {
            Hero9(Renk9.heroYesil, Color(0xFF2F5A3B)) {
                Yazi("ARAYAN NE DUYUYOR", 11.sp, Renk9.yesilYazi, FontWeight.SemiBold, aralik = 1.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val calan = karsilama != null && durum?.anahtar == "k9" + karsilama.id
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Renk9.yesil).semantics { contentDescription = "Karşılamayı dinle" }.clickable {
                        if (karsilama == null) a.git("menu") else if (calan) Onizleme.durdur() else Onizleme.cal(Depo.sesDosyasi(karsilama.dosya), "k9" + karsilama.id)
                    }, contentAlignment = Alignment.Center) { CizgiIkon(if (calan) "duraklat" else "oynat", 18.dp, Color.Black) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Yazi(karsilama?.ad ?: "Karşılama seçilmedi", 16.sp, R2.yazi, FontWeight.SemiBold)
                        Yazi(if (karsilama != null) SesAraclari.sureYazi(karsilama.sureMs) + (if (karsilama.muzik != "yok") " · fon müziği" else "") else "Tuşlu menüden seç", 12.sp, Renk9.yesilYazi)
                    }
                    Dalga(Modifier.width(92.dp).height(28.dp), tohum = 2, oran = durum?.let { if (it.anahtar == "k9" + karsilama?.id && it.sureMs > 0) it.pozMs / it.sureMs.toFloat() else 0f } ?: 0f, renk1 = R2.turuncuAcik, renk2 = Color(0xFF4CD964).copy(alpha = 0.55f), adet = 20)
                }
                if (m.tuslar.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        m.tuslar.forEach { t ->
                            Row(Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(Color.White.copy(alpha = 0.08f)).clickable { a.git("menu") }.padding(start = 5.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(24.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Yazi(t.no, 13.sp, Color.Black, FontWeight.Bold) }
                                Spacer(Modifier.width(7.dp)); Yazi(t.ad.split(" ").first(), 13.sp, R2.yazi, FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            ListeBolum("Hatlara göre")
            val hatlar = hatListesi(a)
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                hatlar.forEachIndexed { i, (k, b, ad) ->
                    val h = Depo.hat(k)
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(R2.kart).clickable { a.git("a_hat:$k") }.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(24.dp, 30.dp).clip(RoundedCornerShape(4.dp)).background(Renk9.sim(i)), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(12.dp, 10.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.6f)))
                            }
                            Spacer(Modifier.weight(1f))
                            Anahtar(h.acik) { Depo.hatYaz(k, h.copy(acik = it)) }
                        }
                        Spacer(Modifier.height(14.dp))
                        Yazi(if (ad.isNotBlank() && b != ad) "$b · $ad" else b, 14.sp, R2.yazi, FontWeight.SemiBold)
                        Yazi(when { h.kapali -> "Aramalara kapalı"; !h.acik -> "Normal çalar"; else -> planYazi(h.plan) }, 12.sp, if (h.acik && !h.kapali) R2.turuncuAcik else R2.alt, FontWeight.Medium)
                    }
                }
                if (hatlar.size == 1) Spacer(Modifier.weight(1f))
            }
            hatlar.forEach { (k, b, _) ->
                val h = Depo.hat(k)
                if (h.acik) AcmamaUyarisi(h, { a.git("a_hat:$k") }, b)
            }
            Spacer(Modifier.height(8.dp))
            SonOlayKarti()
            ListeBolum("Menü ve zaman")
            Kart9 {
                Satir9(Renk9.yesil, "bant", "Tuşlu menü", m.tuslar.joinToString(" · ") { "${it.no} ${it.ad.split(" ").first()}" }.ifBlank { "Karşılama ve tuşlar" }, false) { a.git("menu") }
                Satir9(Renk9.mavi, "takvim", "Mesai saatleri", "${m.mesaiBas}–${m.mesaiBit} · " + if (m.pazarKapali) "Pazar kapalı" else "Pazar açık", false) { a.git("a_mesai") }
                Satir9(Renk9.turuncu, "saat", "Tuşa basılmazsa", "${m.bekleSn} sn sonra " + (Depo.ses(m.bekleSesId)?.ad?.lowercase(Veri.tr) ?: "menü tekrar çalar"), true) { a.git("a_bekle") }
            }
            Not9(if (sekmede) "Sesleri ve diğer ayarları sağ üstteki menü > Ayarlar'da bulursun." else "Bu sayfa Telesekreter sekmesiyle aynıdır.")
        }
    }
}

@Composable
fun HatSayfa9(a: AnaEkran, anahtar: String) {
    Depo.surum.collectAsState().value
    val hatlar = hatListesi(a)
    val i = hatlar.indexOfFirst { it.first == anahtar }.coerceAtLeast(0)
    val (_, b, ad) = hatlar.getOrElse(i) { Triple(anahtar, "Hat", "") }
    val h = Depo.hat(anahtar)
    val bugun = Depo.calmaIzleri().count { it.zaman >= bugunBasi() }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, if (ad.isNotBlank() && ad != b) "$b · $ad" else b, "Telesekreter > $b")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(R2.kart).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp, 50.dp).clip(RoundedCornerShape(6.dp)).background(Renk9.sim(i)), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(20.dp, 16.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.6f)))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Yazi("Telesekreter", 16.sp, R2.yazi, FontWeight.SemiBold)
                    Yazi(if (h.acik) "Bugün $bugun kez ses çalındı" else "Kapalı · bu hat normal çalar", 12.5.sp, R2.alt)
                }
                Anahtar(h.acik) { Depo.hatYaz(anahtar, h.copy(acik = it)) }
            }
            AcmamaUyarisi(h, {})
            ListeBolum("Ne zaman çalışsın")
            Bolmeli9(listOf("her" to "Her aramada", "mesai" to "Mesai dışında", "elle" to "Ben başlatınca"), h.plan) { Depo.hatYaz(anahtar, h.copy(plan = it)) }
            val m = Depo.menu()
            Not9(when (h.plan) {
                "her" -> "Bu hattan gelen bütün aramalar menüye düşer."
                "mesai" -> "${m.mesaiBas} öncesi, ${m.mesaiBit} sonrası" + (if (m.pazarKapali) " ve Pazar" else "") + " menü devreye girer."
                else -> "Görüşmede Telesekreter'e basınca başlar."
            })
            ListeBolum("Açmazsam kendisi açsın")
            Kart9 {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(0, 1, 5, 10, 15, 20).forEach { sn -> Hap9(when (sn) { 0 -> "Kapalı"; 1 -> "Hemen"; else -> "$sn sn" }, h.otoAcSn == sn) { Depo.hatYaz(anahtar, h.copy(otoAcSn = sn)) } }
                }
                Yazi(if (h.otoAcSn == 0) "Telefon normal çalar, sen açınca menü başlar." else (if (h.otoAcSn == 1) "Arama gelir gelmez" else "${h.otoAcSn} saniye içinde açmazsan") + " telefon kendisi açar, menü başlar. İstediğin an Görüşmeyi devral.",
                    12.sp, R2.alt, modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), satir = 3)
            }
            Spacer(Modifier.height(10.dp))
            SonOlayKarti()
            ListeBolum("Karşılama")
            Kart9 {
                var sec by remember { mutableStateOf(false) }
                Satir9(Renk9.yesil, "bant", "Arayana ilk çalan", when (h.karsilama) { "menu" -> "Tuşlu telesekreter menüsü"; "yok" -> "Karşılama yok, normal çalsın"; else -> Depo.ses(h.karsilama)?.ad ?: "Seç" }, true) { sec = true }
                if (sec) SesSecici("Karşılama", "Karşılama yok, normal çalsın", ekstra = listOf("menu" to "Tuşlu telesekreter menüsü"), sec = { id ->
                    Depo.hatYaz(anahtar, Depo.hat(anahtar).copy(karsilama = id ?: "yok")); sec = false
                }, vazgec = { sec = false })
            }
            ListeBolum("Bu hatta")
            Kart9 {
                val kayitAcik = anahtar !in Depo.kayitKapaliHatlar() && Depo.kayitModu == "hepsi"
                Satir9(Renk9.kirmizi, "mik", "Görüşme kaydı", if (kayitAcik) "Bu hattaki aramalar kaydediliyor" else "Bu hatta otomatik kayıt yok", false, deger = if (kayitAcik) "Açık" else "Kapalı") { a.git("a_kayit") }
                Satir9(Renk9.mavi, "tel", "Aramaları al", if (h.kapali) "Kapalı · bu hattan gelenler çalmaz" else "Bu hattan gelen aramalar çalar", true, anahtar = !h.kapali, degis = { Depo.hatYaz(anahtar, h.copy(kapali = !it)) }) {}
            }
        }
    }
}

private val SAATLER = (6..23).flatMap { s -> listOf("%02d:00".format(s), "%02d:30".format(s)) }

@Composable
fun MesaiSayfa9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val m = Depo.menu()
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Mesai saatleri", "Telesekreter > Mesai saatleri")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            Hero9(Renk9.heroYesil, Color(0xFF2F5A3B)) {
                Yazi("${m.mesaiBas} – ${m.mesaiBit}", 26.sp, R2.yazi, FontWeight.SemiBold)
                Yazi("Pazartesi–Cumartesi" + if (m.pazarKapali) " · Pazar kapalı" else " · Pazar da açık", 12.5.sp, Renk9.yesilYazi)
                Spacer(Modifier.height(12.dp))
                // gün çizgisi: mesai dilimi yeşil
                val bas = SAATLER.indexOf(m.mesaiBas).coerceAtLeast(0) / SAATLER.size.toFloat()
                val bit = SAATLER.indexOf(m.mesaiBit).coerceAtLeast(0) / SAATLER.size.toFloat()
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.12f))) {
                    Row(Modifier.fillMaxSize()) {
                        if (bas > 0f) Spacer(Modifier.weight(bas))
                        Box(Modifier.weight((bit - bas).coerceAtLeast(0.01f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Renk9.yesil))
                        if (1f - bit > 0f) Spacer(Modifier.weight(1f - bit))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) { Yazi("06:00", 11.sp, Renk9.yesilYazi); Spacer(Modifier.weight(1f)); Yazi("24:00", 11.sp, Renk9.yesilYazi) }
            }
            listOf("bas" to "Başlangıç", "bit" to "Bitiş").forEach { (k, t) ->
                ListeBolum(t)
                Kart9 {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        SAATLER.forEach { s -> Hap9(s, s == (if (k == "bas") m.mesaiBas else m.mesaiBit)) { Depo.menuYaz(if (k == "bas") m.copy(mesaiBas = s) else m.copy(mesaiBit = s)) } }
                    }
                }
            }
            ListeBolum("Pazar")
            Kart9 { Satir9(Renk9.mavi, "takvim", "Pazar kapalı", "Pazar günü bütün gün mesai dışı sayılır", true, anahtar = m.pazarKapali, degis = { Depo.menuYaz(m.copy(pazarKapali = it)) }) {} }
            Not9("\"Mesai dışında\" seçili hatlarda menü bu saatlerin dışında devreye girer.")
        }
    }
}

@Composable
fun BekleSayfa9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val m = Depo.menu()
    var sec by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Tuşa basılmazsa", "Telesekreter > Tuşa basılmazsa")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            ListeBolum("Ne kadar beklesin")
            Kart9 {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 8, 12, 20).forEach { sn -> Hap9("$sn sn", m.bekleSn == sn) { Depo.menuYaz(m.copy(bekleSn = sn)) } }
                }
            }
            ListeBolum("Sonra ne çalsın")
            Kart9 { Satir9(Renk9.turuncu, "nota", "Bekleme sesi", Depo.ses(m.bekleSesId)?.ad ?: "Menü tekrar çalar", true) { sec = true } }
            Not9("Arayan ${m.bekleSn} saniye içinde tuşa basmazsa bu ses çalar. Sen istediğin an görüşmeyi devralabilirsin.")
        }
    }
    if (sec) SesSecici("Bekleme sesi", "Menü tekrar çalsın", sec = { id -> Depo.menuYaz(Depo.menu().copy(bekleSesId = id)); sec = false }, vazgec = { sec = false })
}

// ---------------------------------------------------------------- SESLER
@Composable
fun SeslerSayfa9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val durum by Onizleme.durum.collectAsState()
    val sesler = Depo.sesler()
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Sesler")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            ListeBolum("Seslerim · ${sesler.size} ses")
            if (sesler.isEmpty()) Kart9 { Yazi("Henüz ses yok. Kendi sesinle kaydet ya da yazıdan ses oluştur.", 13.sp, R2.alt, modifier = Modifier.padding(16.dp), satir = 2) }
            else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val renkler = listOf(Renk9.yesil, Renk9.turuncu, Renk9.mor, Renk9.mavi)
                sesler.forEachIndexed { i, s ->
                    val calan = durum?.anahtar == "s9" + s.id
                    Column(Modifier.width(112.dp).clip(RoundedCornerShape(18.dp)).background(R2.kart).clickable {
                        if (calan) Onizleme.durdur() else Onizleme.cal(Depo.sesDosyasi(s.dosya), "s9" + s.id)
                    }.padding(12.dp)) {
                        Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(renkler[i % renkler.size]), contentAlignment = Alignment.Center) {
                            CizgiIkon(if (calan) "duraklat" else "oynat", 16.dp, Color.White)
                        }
                        Spacer(Modifier.height(12.dp))
                        Dalga(Modifier.fillMaxWidth().height(22.dp), tohum = i * 3 + 2, oran = if (calan && durum!!.sureMs > 0) durum!!.pozMs / durum!!.sureMs.toFloat() else 0f, renk1 = R2.turuncuAcik, renk2 = Color(0xFF636366), adet = 16)
                        Spacer(Modifier.height(10.dp))
                        Yazi(s.ad, 13.sp, R2.yazi, FontWeight.SemiBold)
                        Yazi(SesAraclari.sureYazi(s.sureMs), 11.5.sp, R2.alt)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Kart9 {
                Satir9(Renk9.yesil, "dalga", "Seslerim", "Bütün sesler, ad değiştir, sil", false, deger = "${sesler.size}") { a.git("seslerim") }
                Satir9(Renk9.kirmizi, "mik", "Yeni ses kaydet", "Kendi sesinle oku", false) { a.git("seslerim") }
                Satir9(Renk9.mor, "yazi", "Yazıdan ses", "Metni yaz, Türkçe okunsun, müzik ekle", true) { a.git("yazidan") }
            }
            ListeBolum("Karşıya çalarken")
            Kart9 {
                Satir9(Renk9.turuncu, "hop", "Hoparlörü aç", "Ses mikrofondan karşıya gider", false, anahtar = Depo.hoparlorAc, degis = { Depo.hoparlorAc = it }) {}
                Satir9(Renk9.turuncu, "hop", "Sesi en yükseğe al", "Bitince eski seviyeye döner", false, anahtar = Depo.sesiYukselt, degis = { Depo.sesiYukselt = it }) {}
                Satir9(Renk9.mavi, "dalga", "Ses yolu", "Karşı taraf kısık duyarsa değiştir", true, deger = if (Depo.sesYolu == "medya") "Medya sesi" else "Arama sesi") {
                    Depo.sesYolu = if (Depo.sesYolu == "medya") "arama" else "medya"
                }
            }
        }
    }
}

// ---------------------------------------------------------------- GÖRÜŞME KAYDI
@Composable
fun KayitSayfa9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val kayitlar = Depo.gorusmeler()
    val ayBasi = remember { Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0) }.timeInMillis }
    val boyut = remember(kayitlar.size) { kayitlar.sumOf { File(Depo.kayitKlasor, it.dosya).length() } }
    val bos = remember { try { Depo.kayitKlasor.usableSpace } catch (_: Exception) { 0L } }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Görüşme kaydı")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            Hero9(Renk9.heroKirmizi, Color(0xFF5A2F2C)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(if (Hizli9.kayitAcik()) Renk9.kirmizi else Renk9.gri), contentAlignment = Alignment.Center) { Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Yazi(when (Depo.kayitModu) { "hepsi" -> "Bütün aramalar kaydediliyor"; "secili" -> "Seçtiğin kişiler kaydediliyor"; "kapali" -> "Kayıt kapalı"; else -> "Görüşmede Kayıt'a basınca" }, 15.5.sp, R2.yazi, FontWeight.SemiBold)
                        Yazi(kayitOzeti(a).substringAfter(" · ", "") .ifEmpty { "Kayıtlar yalnızca bu telefonda durur" }, 12.sp, Renk9.kirmiziYazi)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) { Yazi("${kayitlar.count { it.zaman >= ayBasi }} kayıt", 17.sp, R2.yazi, FontWeight.SemiBold); Yazi("Bu ay", 11.5.sp, Renk9.kirmiziYazi) }
                    Column(Modifier.weight(1f)) { Yazi(boyutYazi(boyut), 17.sp, R2.yazi, FontWeight.SemiBold); Yazi("Telefonda", 11.5.sp, Renk9.kirmiziYazi) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        val oran = if (bos + boyut > 0) boyut.toFloat() / (bos + boyut) else 0f
                        Box(Modifier.width(80.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.15f))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(oran.coerceIn(0.03f, 1f)).clip(RoundedCornerShape(4.dp)).background(Renk9.kirmizi))
                        }
                        Spacer(Modifier.height(5.dp))
                        Yazi("${boyutYazi(bos)} boş", 11.5.sp, Renk9.kirmiziYazi)
                    }
                }
            }
            ListeBolum("Ne kaydedilsin")
            Bolmeli9(listOf("hepsi" to "Hepsi", "secili" to "Seçtiklerim", "elle" to "Elle", "kapali" to "Kapalı"), Depo.kayitModu) { Depo.kayitModu = it }
            Not9(when (Depo.kayitModu) {
                "hepsi" -> "Aşağıda açık olan hatlardaki bütün aramalar kaydedilir."
                "secili" -> "Yalnızca seçtiğin kişilerle görüşmeler kaydedilir."
                "elle" -> "Görüşme ekranında Kayıt'a basınca kaydeder."
                else -> "Hiçbir görüşme kaydedilmez."
            })
            if (Depo.kayitModu == "hepsi") {
                ListeBolum("Hatlara göre")
                Kart9 {
                    val hatlar = hatListesi(a); val kapali = Depo.kayitKapaliHatlar()
                    hatlar.forEachIndexed { i, (k, b, ad) ->
                        Satir9(Renk9.mavi, "sim", if (ad.isNotBlank() && ad != b) "$b · $ad" else b, "Bu hattaki bütün aramalar", i == hatlar.size - 1, anahtar = k !in kapali, degis = { Depo.kayitHatAyarla(k, it) }) {}
                    }
                }
            }
            if (Depo.kayitModu == "secili") {
                ListeBolum("Kişiler")
                Kart9 { Satir9(Renk9.mavi, "kisiler", "Kaydedilecek kişiler", "Listeye kişi ekle ya da çıkar", true, deger = "${Depo.kayitKisiler().size}") { a.git("kayitlar") } }
            }
            ListeBolum("Kayıt nasıl yapılsın")
            Kart9 {
                val yontem = when (Depo.kayitYontemi) { "honor" -> "Honor servisi"; "arama" -> "Arama sesi"; "iletisim" -> "İletişim sesi"; "tanima" -> "Mikrofon"; "hoparlor" -> "Hoparlör"; else -> "Otomatik" }
                Satir9(Renk9.kirmizi, "dalga", "Karşı tarafın sesi", "En iyi yolu kendisi seçer", false, deger = yontem) { a.git("a_yontem") }
                Satir9(Renk9.turuncu, "duyuru", "Başta bilgilendirme", "\"Bu görüşme kaydedilmektedir\"", true, anahtar = Depo.kayitBilgilendir, degis = { Depo.kayitBilgilendir = it }) {}
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(R2.kart).clickable { a.sifirla(); a.sekme.value = "kayitlar" },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CizgiIkon("liste", 22.dp, R2.turuncuAcik, 1.8f); Spacer(Modifier.width(10.dp)); Yazi("Kayıtları gör", 15.sp, R2.turuncuAcik, FontWeight.SemiBold)
            }
            Not9("Kayıtlar yalnızca bu telefonda saklanır. Karşı tarafa haber vermeden kayıt almak yasal sorun doğurabilir.")
        }
    }
}

private fun boyutYazi(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / (1L shl 30).toFloat())
    b >= 1L shl 20 -> "${b shr 20} MB"
    else -> "${(b shr 10).coerceAtLeast(0)} KB"
}

@Composable
fun YontemSayfa9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Karşı tarafın sesi", "Görüşme kaydı > Karşı tarafın sesi")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) { KayitYontemi(a) }
    }
}

// ---------------------------------------------------------------- HATLAR
@Composable
fun HatlarSayfa9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val bugun = remember(a.gecmis.value) { a.gecmis.value.filter { it.zaman >= bugunBasi() } }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Hatlar")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            val hatlar = hatListesi(a)
            hatlar.forEachIndexed { i, (k, b, ad) ->
                val h = Depo.hat(k)
                val adet = bugun.count { it.hesap == k || hatlar.size == 1 }
                Spacer(Modifier.height(if (i == 0) 6.dp else 14.dp))
                Kart9 {
                    Box(Modifier.padding(14.dp).fillMaxWidth().height(78.dp).clip(RoundedCornerShape(14.dp)).background(Renk9.sim(i)).padding(16.dp)) {
                        Box(Modifier.size(32.dp, 26.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = 0.55f)).align(Alignment.CenterStart))
                        Column(Modifier.align(Alignment.CenterEnd), horizontalAlignment = Alignment.End) {
                            Yazi(ad.ifBlank { b }, 18.sp, Color.White, FontWeight.Bold)
                            Yazi("$b · bugün $adet arama", 12.sp, Color.White.copy(alpha = 0.85f), FontWeight.Medium)
                        }
                    }
                    Row(Modifier.fillMaxWidth().clickable { Depo.hatYaz(k, h.copy(kapali = !h.kapali)) }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Yazi("Aramaları al", 15.5.sp, R2.yazi, FontWeight.Medium)
                            Yazi(if (h.kapali) "Kapalı · bu hattan gelenler çalmaz" else "Kapatınca bu hattan gelenler çalmaz", 12.5.sp, R2.alt)
                        }
                        Anahtar(!h.kapali) { Depo.hatYaz(k, h.copy(kapali = !it)) }
                    }
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().height(1.dp).background(R2.cizgi))
                    Row(Modifier.fillMaxWidth().clickable { a.simAyari() }.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Yazi("SIM ayarlarını aç", 13.5.sp, R2.turuncuAcik, FontWeight.Medium, modifier = Modifier.weight(1f))
                        CizgiIkon("dis", 18.dp, R2.turuncuAcik, 1.8f)
                    }
                }
            }
            if (a.hatlar.value.size > 1) {
                ListeBolum("Ararken")
                Kart9 {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Hap9("Her seferinde sor", Depo.varsayilanHat == "sor") { Depo.varsayilanHat = "sor" }
                        a.hatlar.value.forEach { h -> Hap9(h.baslik, Depo.varsayilanHat == "${h.sira}") { Depo.varsayilanHat = "${h.sira}" } }
                    }
                }
            }
            Not9("Telesekreter, kayıt ve engelleme hat hat kendi sayfalarında. SIM'i tamamen kapatmak yalnızca telefon ayarından yapılır.")
        }
    }
}

// ---------------------------------------------------------------- ENGELLEME
@Composable
fun EngelSayfa9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val engellenen = Depo.engellenenler()
    val bas = bugunBasi() - 6 * GUN
    val gunluk = (0..6).map { g -> engellenen.count { it.zaman >= bas + g * GUN && it.zaman < bas + (g + 1) * GUN } }
    val gunAd = listOf("Pz", "Pt", "Sa", "Ça", "Pe", "Cu", "Ct")
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Engelleme")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            Hero9(Renk9.heroMor, Color(0xFF38366A)) {
                Yazi("Son 7 günde ${gunluk.sum()} arama engellendi", 15.5.sp, R2.yazi, FontWeight.SemiBold)
                Yazi("Çalmadı, geçmişe düşmedi", 12.sp, Renk9.morYazi)
                Spacer(Modifier.height(14.dp))
                val enCok = (gunluk.maxOrNull() ?: 0).coerceAtLeast(1)
                Row(Modifier.fillMaxWidth().height(70.dp), verticalAlignment = Alignment.Bottom) {
                    gunluk.forEachIndexed { g, v ->
                        val gunNo = Calendar.getInstance().apply { timeInMillis = bas + g * GUN }.get(Calendar.DAY_OF_WEEK) - 1
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.width(20.dp).height((6 + 44f * v / enCok).dp).clip(RoundedCornerShape(6.dp)).background(if (v > 0) Renk9.mor else Brush.linearGradient(listOf(Color(0xFF3A3A55), Color(0xFF3A3A55)))))
                            Spacer(Modifier.height(5.dp))
                            Yazi(gunAd[gunNo], 11.sp, Renk9.morYazi)
                        }
                    }
                }
            }
            ListeBolum("Kendiliğinden · iki hatta")
            Kart9 {
                Satir9(Renk9.mor, "kilit", "Gizli numaralar", "Numarasını gizleyenler", false, anahtar = Depo.engelGizli, degis = { Depo.engelGizli = it }) {}
                Satir9(Renk9.mavi, "dis", "Yurt dışı numaralar", "Rehberde olmayanlar", false, anahtar = Depo.engelYurtdisi, degis = { Depo.engelYurtdisi = it }) {}
                Satir9(Renk9.turuncu, "duyuru", "Reklam hatları", "444, 0850 · rehberdekiler hariç", false, anahtar = Depo.engelReklam, degis = { Depo.engelReklam = it }) {}
                Satir9(Renk9.kirmizi, "liste", "Engel listem", "Listedeki numaralar engellensin", true, anahtar = Depo.engelSpam, degis = { Depo.engelSpam = it }) {}
            }
            ListeBolum("Benim listem")
            Kart9 {
                Satir9(Renk9.kirmizi, "liste", "Engel listesi", "Her numara için hat seçilebilir", false, deger = "${Depo.spamListe().size}") { a.git("a_liste") }
                Satir9(Renk9.mor, "kalkan", "Numara engelle", "Tek tek ya da toplu", true) { a.git("toplu") }
            }
            Spacer(Modifier.height(12.dp))
            Kart9 { Satir9(Renk9.gri, "yasak", "Engellenen aramalar", "Tarih, saat, hat ve neden", true, deger = "${engellenen.size}") { a.git("a_engellenen") } }
            Not9("Rehberinde kayıtlı 0850 ve 444 numaraları hiçbir zaman engellenmez.")
        }
    }
}

@Composable
fun EngelListesi9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val kurallar = Depo.engelKurallari()
    val hatlar = a.hatlar.value
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Engel listesi", "Engelleme > Engel listesi")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            if (kurallar.isEmpty()) Not9("Liste boş. Numara engelle'den tek tek ya da toplu ekleyebilirsin.")
            else Kart9 {
                kurallar.entries.forEachIndexed { i, (n, hl) ->
                    Column {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RenkKutu(Renk9.kirmizi, "yasak", 30.dp); Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Yazi(Numara.guzel("0$n"), 15.sp, R2.yazi, FontWeight.Medium)
                                Yazi(hatlarYazisi(hl, hatlar), 12.sp, R2.alt)
                            }
                            Yazi("Çıkar", 13.5.sp, R2.turuncuAcik, FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { Depo.spamCikar(n) }.padding(8.dp))
                        }
                        if (i < kurallar.size - 1) Box(Modifier.fillMaxWidth().padding(start = 58.dp, end = 14.dp).height(1.dp).background(R2.cizgi))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(R2.kart).clickable { a.git("toplu") },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CizgiIkon("arti", 22.dp, R2.turuncuAcik, 1.8f); Spacer(Modifier.width(10.dp)); Yazi("Numara ekle", 15.sp, R2.turuncuAcik, FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun EngellenenSayfa9(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val l = Depo.engellenenler()
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Engellenen aramalar", "Engelleme > Engellenen aramalar")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            if (l.isEmpty()) Not9("Henüz engellenen arama yok.")
            l.take(150).groupBy { Zaman.gunAdi(it.zaman) }.forEach { (gun, g) ->
                ListeBolum(gun)
                Kart9 {
                    g.forEachIndexed { i, e ->
                        Column {
                            Row(Modifier.fillMaxWidth().clickable(enabled = e.numara.isNotBlank()) { a.git("bilgi:" + e.numara) }.padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                RenkKutu(Renk9.gri, "yasak", 30.dp); Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Yazi(if (e.numara.isBlank()) "Gizli numara" else Numara.guzel(e.numara), 15.sp, R2.yazi, FontWeight.Medium)
                                    Yazi(e.neden, 12.sp, R2.alt)
                                }
                                Yazi(Zaman.saat(e.zaman), 13.sp, R2.alt)
                            }
                            if (i < g.size - 1) Box(Modifier.fillMaxWidth().padding(start = 58.dp, end = 14.dp).height(1.dp).background(R2.cizgi))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- ANA SAYFA: AÇIK / KAPALI DURUMU
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RowScope.DurumCip(firca: Brush, ikon: String, ad: String, durum: String, on: Boolean, tik: () -> Unit, uzun: () -> Unit) {
    Row(
        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(19.dp)).background(R2.kart)
            .border(1.dp, if (on) Color(0xFF2F5A3B) else Color(0xFF2C2C2E), RoundedCornerShape(19.dp))
            .semantics { contentDescription = "$ad $durum" }
            .combinedClickable(onClick = tik, onLongClick = uzun).padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(if (on) firca else Brush.linearGradient(listOf(Color(0xFF3A3A3C), Color(0xFF3A3A3C)))), contentAlignment = Alignment.Center) {
            CizgiIkon(ikon, 13.dp, Color.White, 2f)
        }
        Spacer(Modifier.width(7.dp))
        Column {
            Yazi(ad, 11.5.sp, R2.yazi, FontWeight.SemiBold)
            Yazi(durum, 10.sp, if (on) R2.turuncuAcik else R2.alt, FontWeight.Medium)
        }
    }
}

/** Telefon sekmesinin üstünde: telesekreter, kayıt ve engelleme açık mı; dokununca aç/kapat, basılı tutunca ayar sayfası. */
@Composable
fun AnaDurumSeridi(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val acikHatlar = hatListesi(a).filter { Depo.hat(it.first).acik }.map { it.second }
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val sek = acikHatlar.isNotEmpty()
        DurumCip(Renk9.yesil, "bant", "Sekreter", if (sek) "Açık · " + acikHatlar.joinToString(", ") else "Kapalı", sek, { Hizli9.sekreter(a, !sek) }, { a.git("a_telesekreter") })
        val ky = Hizli9.kayitAcik()
        DurumCip(Renk9.kirmizi, "mik", "Kayıt", if (ky) "Açık" else "Kapalı", ky, { Hizli9.kayit(!ky) }, { a.git("a_kayit") })
        val en = Hizli9.engelAcik()
        DurumCip(Renk9.mor, "kalkan", "Engel", if (en) "Açık" else "Kapalı", en, { Hizli9.engel(!en) }, { a.git("a_engel") })
    }
}
