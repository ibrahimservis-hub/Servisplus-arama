package net.servisplus.arama

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.io.File

/*
 * 1.11 sade düzen (İbrahim onayladı, 31 Ara): Ayarlar üç kart + Gelişmiş;
 * Telesekreter sekmesi "Arayan bunu duyar" + Yazıyla oluştur / Sesimle kaydet + tuş listesi + hatlar;
 * Yazıyla oluştur: yaz, fon, okuyan ses, dinle, kaydet.
 */

private fun hatlar11(a: AnaEkran): List<Triple<String, String, String>> =
    a.hatlar.value.let { l -> if (l.isEmpty()) listOf(Triple("tek", "Hat", "")) else l.map { Triple(it.anahtar, it.baslik, it.ad) } }

private fun hatAdi11(b: String, ad: String) = if (ad.isNotBlank() && ad != b) "$b · $ad" else b

private fun hatAlt11(h: HatAyar): String = when {
    h.kapali -> "Aramalara kapalı"
    !h.acik -> "Kapalı · normal çalar"
    h.otoAcSn == 0 -> "Açık · sen açınca başlar"
    h.otoAcSn == 1 -> "Açık · hemen kendisi açar"
    else -> "Açık · ${h.otoAcSn} sn sonra kendisi açar"
}

@Composable
private fun KartBaslik11(firca: androidx.compose.ui.graphics.Brush, ikon: String, t: String) {
    Row(Modifier.padding(start = 14.dp, top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RenkKutu(firca, ikon, 28.dp); Spacer(Modifier.width(12.dp)); Yazi(t, 17.sp, R2.yazi, FontWeight.SemiBold)
    }
}

/** Anahtarlı satır: satıra dokununca alt sayfa açılır (tik varsa), anahtar aç/kapatır. */
@Composable
private fun AnahtarSatir11(t: String, alt: String, acik: Boolean, son: Boolean, degis: (Boolean) -> Unit, tik: (() -> Unit)? = null) {
    Column {
        Row(Modifier.fillMaxWidth().clickable { if (tik != null) tik() else degis(!acik) }.padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Yazi(t, 15.5.sp, R2.yazi, FontWeight.Medium)
                if (alt.isNotEmpty()) Yazi(alt, 12.5.sp, if (acik) R2.turuncuAcik else R2.alt, satir = 2)
            }
            Spacer(Modifier.width(10.dp)); Anahtar(acik, degis)
        }
        if (!son) Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp).height(1.dp).background(R2.cizgi))
    }
}

@Composable
private fun OkSatir11(t: String, deger: String, son: Boolean, alt: String = "", tik: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable { tik() }.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Yazi(t, 15.5.sp, R2.yazi, FontWeight.Medium)
                if (alt.isNotEmpty()) Yazi(alt, 12.5.sp, R2.alt, satir = 2)
            }
            if (deger.isNotEmpty()) { Spacer(Modifier.width(8.dp)); Yazi(deger, 14.sp, R2.alt) }
            Spacer(Modifier.width(6.dp)); CizgiIkon("ok", 18.dp, Color(0xFF636366), 2f)
        }
        if (!son) Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp).height(1.dp).background(R2.cizgi))
    }
}

// ---------------------------------------------------------------- AYARLAR (SADE)
@Composable
fun AyarlarSade(a: AnaEkran) {
    Depo.surum.collectAsState().value
    var karsilamaSec by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Ayarlar")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp)) {
            // 1.21: Odak
            Kart9 {
                KartBaslik11(Renk9.mor, "ay", "Odak")
                OdakDepo.surum.collectAsState().value
                val odakAcik = remember(OdakDepo.surum.value) { OdakYonet.acik(a) }
                OkSatir11("Odak", if (odakAcik != null) odakAcik.odak.ad + " açık · " + OdakYonet.bitisYazi(odakAcik) else "Kapalı", true, "Seçtiğin kişiler dışındaki aramalar reddedilir") { a.git("a_odak") }
            }
            Spacer(Modifier.height(14.dp))
            Kart9 {
                KartBaslik11(Renk9.kirmizi, "mik", "Görüşme kaydı")
                val ky = Depo.kayitModu != "kapali"
                AnahtarSatir11("Bütün aramaları kaydet", if (ky) "Açık · " + hatlar11(a).filter { it.first !in Depo.kayitKapaliHatlar() }.joinToString(" ve ") { it.second } else "Kapalı", ky, false, { Hizli9.kayit(it) })
                OkSatir11("Kayıtları dinle", "${Depo.gorusmeler().size} kayıt", true) { a.sifirla(); a.sekme.value = "kayitlar" }
            }
            Spacer(Modifier.height(14.dp))
            Kart9 {
                KartBaslik11(Renk9.mavi, "tel", "Arama kapsülü")
                val izin = remember(Depo.surum.value) { Kapsul.izinVar(a) }
                AnahtarSatir11("Üstte arama kapsülü", if (!izin) "İzin gerekiyor · dokun" else if (Depo.kapsulAcik) "Başka işteyken arama üstte durur" else "Kapalı", Depo.kapsulAcik && izin, true, { if (!izin) a.git("a_kapsul") else Depo.kapsulAcik = it }) { a.git("a_kapsul") }
            }
            Spacer(Modifier.height(14.dp))
            Kart9 {
                KartBaslik11(Renk9.mavi, "mesaj", "Aramalar")
                OkSatir11("Mesajla yanıtlar", "${Depo.hazirMesajlar.size} yanıt", false) { a.git("a_mesajlar") }
                // 1.20: yeni kişilerin kaydedileceği yer (varsayılan Google hesabı)
                val hesaplar = remember { Rehber.hesaplar(a) }
                var hesapSec by remember { mutableStateOf(false) }
                var secili by remember { mutableStateOf(Rehber.varsayilanHesap(a, hesaplar)) }
                OkSatir11("Yeni kişiler", secili.etiket, false) { if (hesaplar.size > 1) hesapSec = true }
                if (hesapSec) androidx.compose.material3.AlertDialog(
                    onDismissRequest = { hesapSec = false }, containerColor = Ik.kutu,
                    title = { Yazi("Yeni kişiler nereye kaydedilsin?", 17.sp, Ik.yazi, FontWeight.SemiBold) },
                    text = { Column { hesaplar.forEach { h -> Yazi((if (h == secili) "✓  " else "     ") + h.etiket, 16.sp, Ik.yazi, modifier = Modifier.fillMaxWidth().clickable { Rehber.hesapHatirla(a, h); secili = h; hesapSec = false }.padding(vertical = 12.dp)) } } },
                    confirmButton = { androidx.compose.material3.TextButton(onClick = { hesapSec = false }) { Yazi("Kapat", 15.sp, Ik.mavi, FontWeight.SemiBold) } }
                )
                val telSahip = remember(Depo.surum.value) { a.telBaglantisiSahibi() }
                OkSatir11("İnternetteki numaralar", when (telSahip) { null -> "Bu uygulama açıyor"; "secim" -> "Her seferinde soruluyor"; else -> telSahibiAdi(a, telSahip) + " açıyor" }, false) {
                    android.widget.Toast.makeText(a, when (telSahip) {
                        null -> "İnternette dokunduğun numaralar bu uygulamada açılıyor."
                        "secim" -> "İnternette numaraya dokununca çıkan listede Telefon'u seçip Her zaman'a bas."
                        else -> "Telefon internetteki numaraları kendi uygulamasına ayırmış, başka uygulama bunu değiştiremiyor. Orada aramaya basınca görüşme ve kayıt yine bu uygulamada olur."
                    }, android.widget.Toast.LENGTH_LONG).show()
                }
                OkSatir11("Engellenen numaralar", "${remember(Depo.surum.value) { Rehber.engelliler(a).size }} numara", true) { a.git("a_engellenenler") }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().clickable { a.git("a_gelismis") }.padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center) {
                Yazi("Gelişmiş ayarlar  ›", 14.5.sp, R2.alt, FontWeight.Medium)
            }
        }
    }
    if (karsilamaSec) SesSecici("Karşılama sesi", "Hazır karşılama", sec = { id -> Depo.menuYaz(Depo.menu().copy(karsilamaId = id)); karsilamaSec = false }, vazgec = { karsilamaSec = false })
}

// ---------------------------------------------------------------- GELİŞMİŞ
@Composable
fun GelismisSayfa(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val m = Depo.menu()
    val ilk = hatlar11(a).firstOrNull()
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Gelişmiş ayarlar", "Çoğu zaman değiştirmen gerekmez")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            ListeBolum("Görüşme kaydı")
            Kart9 {
                val yontem = when (Depo.kayitYontemi) { "honor" -> "Honor servisi"; "arama" -> "Arama sesi"; "iletisim" -> "İletişim sesi"; "tanima" -> "Mikrofon"; "hoparlor" -> "Hoparlör"; else -> "Otomatik" }
                OkSatir11("Kayıtta karşı tarafın sesi", yontem, false) { a.git("a_yontem") }
                OkSatir11("Ne kaydedilsin", "", false, "Hepsi, seçtiklerim ya da hatlara göre") { a.git("a_kayit") }
                AnahtarSatir11("Başta kayıt duyurusu", "\"Bu görüşme kaydedilmektedir\"", Depo.kayitBilgilendir, true, { Depo.kayitBilgilendir = it })
            }
            ListeBolum("Telefon")
            Kart9 {
                OkSatir11("Hatlar ve SIM", "${a.hatlar.value.size.coerceAtLeast(1)} hat", false) { a.git("a_hatlar") }
                OkSatir11("İzinler ve kurulum", if (a.kurulumTam.value) "Tamam" else "Eksik", true) { a.git("kurulum") }
            }
        }
    }
}

@Composable
fun PlanSayfa(a: AnaEkran) {
    Depo.surum.collectAsState().value
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Ne zaman çalışsın", "Gelişmiş > Ne zaman çalışsın")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 24.dp)) {
            hatlar11(a).forEach { (k, b, ad) ->
                val h = Depo.hat(k)
                ListeBolum(hatAdi11(b, ad))
                Bolmeli9(listOf("her" to "Her aramada", "mesai" to "Mesai dışında", "elle" to "Ben başlatınca"), h.plan) { Depo.hatYaz(k, h.copy(plan = it)) }
            }
            val m = Depo.menu()
            Yazi("Mesai saatleri: ${m.mesaiBas}–${m.mesaiBit}" + (if (m.pazarKapali) ", Pazar kapalı." else "."), 12.sp, R2.alt, modifier = Modifier.padding(horizontal = 26.dp, vertical = 14.dp), satir = 2)
        }
    }
}

// ---------------------------------------------------------------- TELESEKRETER SEKMESİ (SADE)
@Composable
fun TelesekreterSade(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val c = LocalContext.current
    val durum by Onizleme.durum.collectAsState()
    val m = Depo.menu()
    val karsilama = Depo.ses(m.karsilamaId)
    var karsilamaSec by remember { mutableStateOf(false) }
    var tusSec by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        TelefonBasligi("Telesekreter") { kapat -> UcNoktaMenusu(a, kapat) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 20.dp)) {
            Hero9(Renk9.heroYesil, Color(0xFF2F5A3B)) {
                Yazi("ARAYAN BUNU DUYAR", 11.sp, Renk9.yesilYazi, FontWeight.SemiBold, aralik = 1.sp)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val anahtar = "k11" + (karsilama?.id ?: "hazir")
                    val calan = durum?.anahtar == anahtar
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Renk9.yesil).semantics { contentDescription = "Karşılamayı dinle" }.clickable {
                        when {
                            calan -> Onizleme.durdur()
                            karsilama != null -> Onizleme.cal(Depo.sesDosyasi(karsilama.dosya), anahtar)
                            else -> Telesekreter.hazirDinle(c) { f -> Onizleme.cal(f, anahtar) }
                        }
                    }, contentAlignment = Alignment.Center) { CizgiIkon(if (calan) "duraklat" else "oynat", 19.dp, Color.Black) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).clickable { karsilamaSec = true }) {
                        Yazi(karsilama?.ad ?: "Hazır karşılama", 16.5.sp, R2.yazi, FontWeight.SemiBold)
                        Yazi(if (karsilama != null) SesAraclari.sureYazi(karsilama.sureMs) + (if (karsilama.muzik != "yok") " · fon müziği" else "") + " · değiştir" else "Telefon okur · değiştirmek için dokun", 12.sp, Renk9.yesilYazi)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp)).background(Renk9.yesil).clickable { Onizleme.durdur(); a.git("yazidan") }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CizgiIkon("yazi", 24.dp, Color.Black, 2f); Spacer(Modifier.width(10.dp))
                        Column { Yazi("Yazıyla", 14.5.sp, Color.Black, FontWeight.Bold); Yazi("oluştur", 12.sp, Color(0xFF0B3A17), FontWeight.SemiBold) }
                    }
                    Row(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.10f)).clickable { Onizleme.durdur(); a.git("seslerim") }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CizgiIkon("mik", 24.dp, Color.White, 1.9f); Spacer(Modifier.width(10.dp))
                        Column { Yazi("Sesimle", 14.5.sp, Color.White, FontWeight.Bold); Yazi("kaydet", 12.sp, Renk9.yesilYazi, FontWeight.SemiBold) }
                    }
                }
            }
            hatlar11(a).forEach { (k, b, _) -> val h = Depo.hat(k); if (h.acik) TelesekreterUyari(a, k, b, h) }
            if (hatlar11(a).none { Depo.hat(it.first).acik }) {
                val ilk = hatlar11(a).first()
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF3A1A1C)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Yazi("Telesekreter kapalı", 15.sp, Color.White, FontWeight.SemiBold)
                        Yazi("Hiçbir hatta açık değil, aramalar normal çalar.", 12.5.sp, Color(0xFFFFB3AE), satir = 2)
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Renk9.yesil).clickable { Telesekreter.hatAcKapat(ilk.first, true) }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                        Yazi("${ilk.second}'de aç", 13.5.sp, Color.Black, FontWeight.Bold)
                    }
                }
            }
            ListeBolum("Tuşa basınca ne çalsın")
            Kart9 {
                m.tuslar.forEach { t ->
                    Column {
                        Row(Modifier.fillMaxWidth().clickable { tusSec = t.no }.padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Yazi(t.no, 15.sp, Color.Black, FontWeight.Bold) }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Yazi(t.ad, 15.5.sp, R2.yazi, FontWeight.Medium)
                                Yazi(Depo.ses(t.sesId)?.ad ?: "Ses seçilmedi · dokun", 12.5.sp, if (t.sesId == null) R2.kirmizi else R2.alt)
                            }
                            CizgiIkon("ok", 18.dp, Color(0xFF636366), 2f)
                        }
                        Box(Modifier.fillMaxWidth().padding(start = 58.dp, end = 14.dp).height(1.dp).background(R2.cizgi))
                    }
                }
                Row(Modifier.fillMaxWidth().clickable { a.git("menu") }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    CizgiIkon("arti", 20.dp, R2.turuncuAcik, 2f); Spacer(Modifier.width(12.dp)); Yazi("Tuş ekle ya da düzenle", 15.sp, R2.turuncuAcik, FontWeight.SemiBold)
                }
            }
            ListeBolum("Hatlar")
            Kart9 {
                val hatlar = hatlar11(a)
                hatlar.forEachIndexed { i, (k, b, ad) ->
                    val h = Depo.hat(k)
                    AnahtarSatir11(hatAdi11(b, ad), hatAlt11(h), h.acik, i == hatlar.size - 1, { Telesekreter.hatAcKapat(k, it) }) { a.git("a_hat:$k") }
                }
            }
            Spacer(Modifier.height(10.dp))
            SonOlayKarti()
        }
    }
    if (karsilamaSec) SesSecici("Karşılama sesi", "Hazır karşılama", sec = { id -> Depo.menuYaz(Depo.menu().copy(karsilamaId = id)); karsilamaSec = false }, vazgec = { karsilamaSec = false })
    tusSec?.let { no ->
        SesSecici("$no tuşunda çalacak ses", "Ses yok", sec = { id ->
            val mm = Depo.menu(); Depo.menuYaz(mm.copy(tuslar = mm.tuslar.map { if (it.no == no) it.copy(sesId = id) else it })); tusSec = null
        }, vazgec = { tusSec = null })
    }
}

/** Açık bir hat şu an kendisi açmayacaksa kısa uyarı. */
@Composable
private fun TelesekreterUyari(a: AnaEkran, k: String, b: String, h: HatAyar) {
    val m = Depo.menu()
    val neden = when {
        h.otoAcSn == 0 -> "\"Kendisi açsın\" kapalı, telefon kendisi açmaz."
        h.plan == "mesai" && !Telesekreter.mesaiDisi(m) -> "Şu an mesai saati, menü ${m.mesaiBit}'den sonra devreye girer."
        h.plan == "elle" -> "\"Ben başlatınca\" seçili, telefon kendisi açmaz."
        else -> null
    } ?: return
    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF3A2A12)).clickable { a.git("a_hat:$k") }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        CizgiIkon("bilgi", 18.dp, Color(0xFFFFB443), 1.8f); Spacer(Modifier.width(10.dp))
        Yazi("$b: $neden Değiştirmek için dokun.", 12.5.sp, Color(0xFFFFD79A), satir = 3, modifier = Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------- YAZIYLA OLUŞTUR
/** Google'ın Türkçe ses kodlarından bilinenlerin kadın/erkek adı; bilinmeyen "Ses N". */
private fun sesEtiketi(ad: String, sira: Int): String {
    val n = ad.lowercase()
    return when {
        "cfs" in n -> "Kadın 1"
        "efu" in n -> "Kadın 2"
        "mfm" in n -> "Erkek 1"
        "tmc" in n -> "Erkek 2"
        "ama" in n -> "Erkek 3"
        else -> "Ses ${sira + 1}"
    }
}

@Composable
fun YaziylaOlustur(a: AnaEkran) {
    val c = LocalContext.current
    val alan = rememberCoroutineScope()
    var metin by remember { mutableStateOf(Telesekreter.hazirMetinYazisi()) }
    var hiz by remember { mutableStateOf(1f) }
    var muzik by remember { mutableStateOf("piyano") }
    var seviye by remember { mutableStateOf(0.25f) }
    var mesgul by remember { mutableStateOf(false) }
    var kaydet by remember { mutableStateOf(false) }
    var sesler by remember { mutableStateOf<List<android.speech.tts.Voice>>(emptyList()) }
    var secili by remember { mutableStateOf(Depo.ttsSes) }
    val onizle by Onizleme.durum.collectAsState()
    val onDosya = remember { File(c.cacheDir, "onizleme.wav") }
    LaunchedEffect(Unit) { sesler = Tts.turkceSesler(c) }
    fun uret(hedef: File, ad: String, sonra: (Long) -> Unit) {
        mesgul = true
        Depo.ttsSes = secili
        alan.launch {
            val ms = Tts.olustur(c, metin.replace("{ad}", ad), hiz, muzik, null, seviye, hedef)
            mesgul = false
            if (ms == null) Toast.makeText(c, Tts.sonHata ?: "Ses oluşturulamadı. Telefonda Türkçe okuma sesi gerekli.", Toast.LENGTH_LONG).show() else sonra(ms)
        }
    }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Yazıyla oluştur", "Yaz, fon seç, dinle, kaydet")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 12.dp)) {
            ListeBolum("1. Metni yaz")
            Kart9 {
                BasicTextField(metin, { if (it.length <= 600) metin = it },
                    textStyle = TextStyle(fontFamily = Plex, fontSize = 15.sp, color = R2.yazi, lineHeight = 22.sp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp).padding(start = 16.dp, end = 16.dp, top = 14.dp))
                Yazi("${metin.length} / 600 · {ad} yazan yere arayanın adı okunur", 11.sp, R2.alt, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp))
            }
            ListeBolum("2. Fon müziği")
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("piyano" to "Kurumsal piyano", "akustik" to "Sakin akustik", "yok" to "Müziksiz").forEach { (k, t) ->
                    val on = muzik == k
                    Column(Modifier.weight(1f).height(62.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Renk9.yesil else androidx.compose.ui.graphics.Brush.linearGradient(listOf(R2.kart, R2.kart))).clickable { muzik = k }.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                        if (k != "yok") Dalga(Modifier.fillMaxWidth().height(16.dp), k.hashCode(), 0f, Color(0xFF0B3A17), if (on) Color(0xFF0B3A17) else Color(0xFF636366), 14) else Spacer(Modifier.height(16.dp))
                        Yazi(t, 11.5.sp, if (on) Color.Black else R2.yazi, FontWeight.SemiBold)
                    }
                }
            }
            if (muzik != "yok") {
                Row(Modifier.padding(start = 26.dp, end = 26.dp, top = 12.dp)) { Yazi("Müzik sesi", 13.sp, R2.alt, FontWeight.Medium, modifier = Modifier.weight(1f)); Yazi("%${(seviye * 100).toInt()}", 13.sp, R2.alt) }
                Slider(seviye, { seviye = it }, valueRange = 0.05f..0.6f, modifier = Modifier.padding(horizontal = 18.dp),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = R2.turuncu, inactiveTrackColor = Color(0xFF3A3A3C)))
            }
            ListeBolum("3. Okuyan ses · telefonun kendi sesleri, internetsiz")
            val liste = listOf<Pair<String?, String>>(null to "Varsayılan") + sesler.mapIndexed { i, v -> v.name to sesEtiketi(v.name, i) }
            androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(liste.size) { i ->
                    val (ad, t) = liste[i]
                    Hap9(t, secili == ad) { secili = ad }
                }
            }
            Row(Modifier.padding(start = 16.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Yazi("Hız", 13.sp, R2.alt, FontWeight.Medium, modifier = Modifier.padding(start = 10.dp, end = 4.dp))
                listOf(0.85f to "Yavaş", 1f to "Normal", 1.15f to "Hızlı").forEach { (v, t) -> Hap9(t, hiz == v) { hiz = v } }
            }
            if (sesler.isEmpty()) Yazi("Telefonda tek Türkçe ses var ya da hiç yok. Ayarlar > İzinler ve kurulum'dan Türkçe okuma sesini yükleyebilirsin.", 11.5.sp, R2.alt, modifier = Modifier.padding(horizontal = 26.dp, vertical = 6.dp), satir = 3)
            ListeBolum("4. Dinle")
            val calan = onizle?.anahtar == "on11"
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Renk9.heroYesil).border(1.dp, Color(0xFF2F5A3B), RoundedCornerShape(18.dp))
                .clickable(enabled = !mesgul) { if (calan) Onizleme.durdur() else uret(onDosya, "Ahmet") { Onizleme.cal(onDosya, "on11") } }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Renk9.yesil), contentAlignment = Alignment.Center) {
                    if (mesgul) CircularProgressIndicator(Modifier.size(22.dp), color = Color.Black, strokeWidth = 2.dp) else CizgiIkon(if (calan) "dur" else "oynat", 22.dp, Color.Black)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Yazi(if (mesgul) "Hazırlanıyor…" else if (calan) "Çalıyor · durdurmak için dokun" else "Kaydetmeden önce dinle", 15.sp, R2.yazi, FontWeight.SemiBold)
                    Yazi("Ses ve fon müziği birlikte", 12.sp, Renk9.yesilYazi)
                    Spacer(Modifier.height(6.dp))
                    val oran = if (calan) onizle!!.pozMs / maxOf(1f, onizle!!.sureMs.toFloat()) else 0f
                    Dalga(Modifier.fillMaxWidth().height(16.dp), 41, oran, R2.turuncuAcik, Color(0xFF4CD964).copy(alpha = 0.5f), 40)
                }
            }
        }
        Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp).navigationBarsPadding()) {
            BuyukDugme(if (mesgul) "Hazırlanıyor…" else "Kaydet ve karşılama yap", firca = Renk9.yesil) { if (!mesgul && metin.isNotBlank()) kaydet = true }
        }
    }
    if (kaydet) AdDialog("Sese ad ver", metin.take(28).trim(), tamam = { ad ->
        kaydet = false
        val f = Depo.yeniSesDosyasi("wav")
        uret(f, "değerli müşterimiz") { ms ->
            val s = Ses(Depo.yeniId(), ad, f.name, ms, "yazi", 0, metin, hiz, muzik, null, seviye)
            Depo.sesEkle(s)
            Depo.menuYaz(Depo.menu().copy(karsilamaId = s.id))
            Onizleme.durdur()
            val kapali = hatlar11(a).none { Depo.hat(it.first).acik }
            Toast.makeText(c, if (kapali) "Kaydedildi. Telesekreter kapalı, Telesekreter sayfasından hatta aç." else "Kaydedildi, karşılama olarak seçildi", Toast.LENGTH_LONG).show()
            a.geri()
        }
    }, vazgec = { kaydet = false })
}


// ---------------------------------------------------------------- ARAMA KAPSÜLÜ (1.13)
@Composable
fun KapsulSayfa(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val c = LocalContext.current
    var izin by remember { mutableStateOf(Kapsul.izinVar(c)) }
    LaunchedEffect(Unit) { while (true) { izin = Kapsul.izinVar(c); kotlinx.coroutines.delay(800) } }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        SayfaBasligi9(a, "Arama kapsülü", "Başka uygulamadayken arama üstte durur")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp)) {
            // önizleme
            Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFF4F4F6)).padding(vertical = 16.dp), contentAlignment = Alignment.TopCenter) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.width(240.dp).height(40.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF34C759)), contentAlignment = Alignment.Center) { CizgiIkon("tel", 14.dp, Color.Black, 2.2f) }
                        Spacer(Modifier.width(9.dp))
                        Yazi("Ahmet Y.", 13.sp, Color.White, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Yazi("01:24", 13.sp, Color(0xFF34C759), FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                    }
                    repeat(3) { Spacer(Modifier.height(10.dp)); Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(24.dp).clip(RoundedCornerShape(8.dp)).background(Color.White)) }
                }
            }
            Spacer(Modifier.height(16.dp))
            Kart9 {
                AnahtarSatir11("Üstte arama kapsülü", "Dokununca arama ekranına döner", Depo.kapsulAcik, false, { Depo.kapsulAcik = it })
                AnahtarSatir11("Gelen aramada büyük göster", "Cevapla ve reddet kapsülde", Depo.kapsulBuyuk, false, { Depo.kapsulBuyuk = it })
                AnahtarSatir11("Kapsülü sürükleyerek taşı", "İstediğin yere çek", Depo.kapsulTasi, true, { Depo.kapsulTasi = it })
            }
            Spacer(Modifier.height(16.dp))
            if (!izin) {
                Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF2A1F0E)).padding(14.dp)) {
                    CizgiIkon("bilgi", 22.dp, Color(0xFFF5A623))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Yazi("Bir kez izin gerekiyor", 14.5.sp, Color.White, FontWeight.SemiBold)
                        Yazi("Telefon \"Diğer uygulamaların üzerinde göster\" iznini soracak. ServisPlus Arama'yı aç ve geri dön.", 12.5.sp, Color(0xFFD7C4A1), satir = 3)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Renk9.yesil).clickable { Kapsul.izinAyari(c) }, contentAlignment = Alignment.Center) {
                    Yazi("İzin ver", 16.sp, Color.Black, FontWeight.Bold)
                }
            } else {
                Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF13271A)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    CizgiIkon("tik", 22.dp, Color(0xFF34C759), 2.2f)
                    Spacer(Modifier.width(10.dp))
                    Yazi("İzin verildi. Arama ekranından çıkınca kapsül üstte görünür.", 13.sp, Color(0xFFB8E0C2), satir = 2)
                }
            }
        }
    }
}


/** Telefon sekmesinde: hiçbir hatta telesekreter açık değilse aramalar kendisi açılmaz; tek dokunuşla Hat 1'de aç. */
@Composable
fun TelesekreterKapaliSerit(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val hatlar = hatlar11(a)
    if (hatlar.isEmpty() || hatlar.any { Depo.hat(it.first).acik }) return
    val ilk = hatlar.first()
    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF3A1A1C)).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Yazi("Telesekreter kapalı", 14.sp, Color.White, FontWeight.SemiBold)
            Yazi("Aramalar kendisi açılmaz", 12.sp, Color(0xFFFFB3AE))
        }
        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Renk9.yesil).clickable { Telesekreter.hatAcKapat(ilk.first, true) }.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Yazi("${ilk.second}'de aç", 13.sp, Color.Black, FontWeight.Bold)
        }
    }
}
