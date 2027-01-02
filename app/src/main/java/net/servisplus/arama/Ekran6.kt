package net.servisplus.arama

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date

/** Alışılmış telefon düzeni (31 Ara, İbrahim'in onayladığı taslak): Telefon / Kişiler / Favoriler / Telesekreter. */
object TelDurum {
    val tusAcik = mutableStateOf(false)
    val filtre = mutableStateOf(0)
}

private val KISA_TARIH = SimpleDateFormat("dd.MM", Veri.tr)
private fun listeZamani(z: Long): String = when (Zaman.gunAdi(z)) { "Bugün" -> Zaman.saat(z); "Dün" -> "Dün"; else -> KISA_TARIH.format(Date(z)) }

/** Ana gövde: sekmeler ve alt sayfalar. */
@Composable
fun YeniIcerik(a: AnaEkran) {
    val sayfa by a.sayfa
    val sekme by a.sekme
    // Dışarıdan gelen eski sekme adlarını yeni düzene çevir (tel: bağlantısı, kısayollar)
    LaunchedEffect(sekme) {
        when (sekme) {
            "gecmis" -> a.sekme.value = "telefon"
            "rehber" -> a.sekme.value = "kisiler"
            "seslerim", "telesekreter" -> a.sekme.value = "telefon"  // 1.16: telesekreter kaldırıldı
            "ayarlar" -> { a.sekme.value = "telefon"; a.git("ayarlar") }
        }
    }
    // 1.23: sayfadan geri dönünce listeler kaldığı yerden devam etsin (kaydırma yeri korunur)
    val tutucu = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    // 1.21: sayfalar sağdan kayarak açılır, geri kayarak kapanır
    androidx.compose.animation.AnimatedContent(
        targetState = sayfa,
        transitionSpec = {
            val ileri = a.ileri
            // 1.26: iPhone gibi yaylı geçiş: yeni sayfa sağdan kayar, arkadaki hafifçe geri çekilip kararır
            val yay = androidx.compose.animation.core.spring(dampingRatio = 0.92f, stiffness = 420f, visibilityThreshold = androidx.compose.ui.unit.IntOffset.VisibilityThreshold)
            val sol = androidx.compose.animation.core.spring<Float>(dampingRatio = 1f, stiffness = 420f)
            (if (ileri)
                androidx.compose.animation.slideInHorizontally(yay) { it } togetherWith
                    (androidx.compose.animation.slideOutHorizontally(yay) { -it / 3 } + androidx.compose.animation.fadeOut(sol, 0.35f))
            else
                (androidx.compose.animation.slideInHorizontally(yay) { -it / 3 } + androidx.compose.animation.fadeIn(sol, 0.35f)) togetherWith
                    androidx.compose.animation.slideOutHorizontally(yay) { it }
            ).apply { targetContentZIndex = if (ileri) 1f else -1f }
        },
        label = "sayfa"
    ) { s ->
      tutucu.SaveableStateProvider(s ?: "kok") {
      Box(Modifier.fillMaxSize().background(Ik.zemin)) {
            when {
                s == "menu" -> MenuEkrani(a)
                s == "yazidan" -> YaziylaOlustur(a)
                s == "hatlar" -> TelesekreterSayfa9(a, sekmede = false)
                s == "kayitlar" -> KayitlarEkrani(a)
                s == "a_telesekreter" -> TelesekreterSayfa9(a, sekmede = false)
                s != null && s.startsWith("a_hat:") -> HatSayfa9(a, s.removePrefix("a_hat:"))
                s == "a_mesai" -> MesaiSayfa9(a)
                s == "a_bekle" -> BekleSayfa9(a)
                s == "a_sesler" -> SeslerSayfa9(a)
                s == "a_kayit" -> KayitSayfa9(a)
                s == "a_yontem" -> YontemSayfa9(a)
                s == "a_hatlar" -> HatlarSayfa9(a)
                s == "a_engel" -> EngelSayfa9(a)
                s == "a_liste" -> EngelListesi9(a)
                s == "a_engellenen" -> EngellenenSayfa9(a)
                s == "kurulum" -> KurulumEkrani(a)
                s == "toplu" -> TopluEngelEkrani(a)
                s == "seslerim" -> SeslerimEkrani(a)
                s == "ayarlar" -> AyarlarIos(a)
                s == "kayitlar" -> IosKayitlar(a, true)
                s == "a_yinelenen" -> YinelenenIos(a)
                s == "a_hizli" -> HizliAramaIos(a)
                s == "a_eski" -> AyarlarSade(a)
                s == "a_gelismis" -> GelismisSayfa(a)
                s == "a_plan" -> PlanSayfa(a)
                s == "a_kapsul" -> KapsulSayfa(a)
                s == "a_mesajlar" -> IosMesajlar(a)
                s == "a_engellenenler" -> IosEngellenenler(a)
                s == "a_odak" -> OdakListeIos(a)
                s == "odak_ozet" -> OdakOzet(a)
                s != null && s.startsWith("odak_yeni") -> YeniOdak(a, s)
                s != null && s.startsWith("odak_kisi:") -> OdakKisiSec(a, s.removePrefix("odak_kisi:"))
                s != null && s.startsWith("odak_kisiler:") -> OdakKisilerIos(a, s.removePrefix("odak_kisiler:"))
                s != null && s.startsWith("odak_uyg_ekle:") -> OdakUygEkleIos(a, s.removePrefix("odak_uyg_ekle:"))
                s != null && s.startsWith("odak_uyg:") -> OdakUygulamalarIos(a, s.removePrefix("odak_uyg:"))
                s != null && s.startsWith("odak_sec:") -> OdakSecimIos(a, s.removePrefix("odak_sec:"))
                s != null && s.startsWith("odak_zaman:") -> OdakZamanIos(a, s.removePrefix("odak_zaman:"))
                s != null && s.startsWith("odak_mesaj:") -> OdakMesajIos(a, s.removePrefix("odak_mesaj:"))
                s != null && s.startsWith("odak:") -> OdakDetayIos(a, s.removePrefix("odak:"))
                s != null && (s.startsWith("bilgi:") || s.startsWith("kisi:")) -> IosKisiDetay(a, s)
                s != null && (s.startsWith("kisi_yeni:") || s.startsWith("kisi_duzen:")) -> IosKisiFormu(a, s)
                s != null && (s == "favori_sec" || s.startsWith("kisi_sec:")) -> IosKisiSecici(a, s)
                else -> IosKok(a)
            }
      }
      }
    }
}

@Composable
fun TelefonAltBar(secili: String, sec: (String) -> Unit) {
    val ogeler = listOf("telefon" to ("tel" to "Telefon"), "kisiler" to ("kisiler" to "Kişiler"), "favoriler" to ("yildiz" to "Favoriler"), "kayitlar" to ("mik" to "Kayıtlar"))
    val sec2 = when (secili) { "tuslar", "gecmis" -> "telefon"; "rehber" -> "kisiler"; else -> secili }
    Column(Modifier.fillMaxWidth().background(Color(0xFF000000))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(R2.kartCizgi))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 6.dp)) {
            ogeler.forEach { (anahtar, v) ->
                val on = anahtar == sec2
                Column(Modifier.weight(1f).clickable { sec(anahtar) }.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CizgiIkon(v.first, 25.dp, if (on) R2.turuncuAcik else R2.alt, if (on) 2.1f else 1.7f)
                    Spacer(Modifier.height(4.dp))
                    Yazi(v.second, 11.5.sp, if (on) R2.turuncuAcik else R2.alt, if (on) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun TelefonBasligi(baslik: String, menu: (@Composable (kapat: () -> Unit) -> Unit)? = null) {
    var acik by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().background(R2.ust).statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(top = 14.dp)) {
            Yazi(baslik, 30.sp, Color.White, FontWeight.SemiBold)
        }
        if (menu != null) Box {
            Box(Modifier.size(44.dp).clip(CircleShape).semantics { contentDescription = "Diğer seçenekler" }.clickable { acik = true }, contentAlignment = Alignment.Center) { CizgiIkon("nokta", 26.dp, Color.White, 2.8f) }
            DropdownMenu(expanded = acik, onDismissRequest = { acik = false }) { menu { acik = false } }
        }
    }
}

@Composable
private fun MenuSatiri(ikon: String, t: String, alt: String, renk: Color = R2.turuncuAcik, firca: Brush? = null, tik: () -> Unit) {
    DropdownMenuItem(
        text = {
            Column(Modifier.padding(vertical = 2.dp)) {
                Yazi(t, 14.5.sp, R2.yazi, FontWeight.SemiBold)
                if (alt.isNotEmpty()) Yazi(alt, 11.sp, R2.alt)
            }
        },
        leadingIcon = { if (firca != null) RenkKutu(firca, ikon, 28.dp) else CizgiIkon(ikon, 22.dp, renk, 1.8f) },
        onClick = tik
    )
}

@Composable
fun UcNoktaMenusu(a: AnaEkran, kapat: () -> Unit) {
    fun git(s: String) { kapat(); a.git(s) }
    MenuSatiri("mik", "Kayıtlar", "Kaydedilen görüşmeler", R2.yazi, Renk9.kirmizi) { kapat(); a.sifirla(); a.sekme.value = "kayitlar" }
    MenuSatiri("ayar", "Ayarlar", "Görüşme kaydı, arama kapsülü, hatlar", R2.yazi, Renk9.gri) { git("ayarlar") }
}

/** Telesekreter açık mı: başlığın altında ince şerit. */
@Composable
private fun TelesekreterSeridi(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val hatlar = a.hatlar.value
    val acik = if (hatlar.isEmpty()) (if (Depo.hat("tek").acik) listOf("Hat") else emptyList()) else hatlar.filter { Depo.hat(it.anahtar).acik }.map { it.baslik }
    val plan = hatlar.firstOrNull { Depo.hat(it.anahtar).acik }?.let { Depo.hat(it.anahtar).plan }
    val planYazi = when (plan) { "her" -> "her aramada"; "mesai" -> "mesai dışında"; "elle" -> "ben başlatınca"; else -> "" }
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(R2.kart).border(1.dp, R2.kartCizgi, RoundedCornerShape(12.dp))
            .clickable { a.sekme.value = "telesekreter" }.padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(if (acik.isEmpty()) R2.sisli3 else R2.turuncu))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Yazi("Telesekreter", 10.5.sp, R2.alt, FontWeight.Medium)
            Yazi(if (acik.isEmpty()) "Kapalı" else "Açık · " + acik.joinToString(", ") + if (planYazi.isNotEmpty()) " · $planYazi" else "", 13.sp, R2.yazi, FontWeight.SemiBold)
        }
        Yazi("Ayarla ›", 12.5.sp, R2.turuncuAcik, FontWeight.SemiBold)
    }
}

@Composable
private fun Filtre(secili: Int, etiketler: List<String>, sec: (Int) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(42.dp).clip(RoundedCornerShape(21.dp)).background(R2.kart).padding(4.dp)) {
        etiketler.forEachIndexed { i, e ->
            val on = i == secili
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(17.dp)).background(if (on) Color(0xFF3A3A3C) else Color.Transparent).clickable { sec(i) },
                contentAlignment = Alignment.Center
            ) { Yazi(e, 14.sp, if (on) R2.yazi else R2.alt, if (on) FontWeight.SemiBold else FontWeight.Medium) }
        }
    }
}

/** Arka arkaya aynı numaradan gelen kayıtlar tek satır, yanında sayı. */
private data class Grup(val k: AramaKaydi, val adet: Int)
private fun grupla(l: List<AramaKaydi>): List<Grup> {
    val out = mutableListOf<Grup>()
    for (k in l) {
        val son = out.lastOrNull()
        if (son != null && Numara.sade(son.k.numara) == Numara.sade(k.numara) && son.k.cevapsiz == k.cevapsiz && Zaman.gunAdi(son.k.zaman) == Zaman.gunAdi(k.zaman))
            out[out.size - 1] = son.copy(adet = son.adet + 1)
        else out.add(Grup(k, 1))
    }
    return out
}

@Composable
private fun HatEtiketi(sira: Int) {
    if (sira < 0) return
    Box(Modifier.clip(RoundedCornerShape(3.dp)).background(Color(0xFF3A3A3C)).padding(horizontal = 5.dp, vertical = 1.dp)) {
        Yazi("SIM ${sira + 1}", 9.5.sp, R2.sisli, FontWeight.Bold)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TelefonEkrani(a: AnaEkran) {
    val gecmis by a.gecmis
    var tusAcik by TelDurum.tusAcik
    var filtre by TelDurum.filtre
    Depo.surum.collectAsState().value
    BackHandler(enabled = tusAcik) { tusAcik = false }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        TelefonBasligi("Telefon") { kapat -> UcNoktaMenusu(a, kapat) }
        if (!a.kurulumTam.value) {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF3A1A1C)).clickable { a.git("kurulum") }.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Yazi("!", 18.sp, R2.kirmizi, FontWeight.Bold); Spacer(Modifier.width(12.dp))
                Yazi(if (a.rolReddedildi.value) "Telefon izni kilitledi. Nasıl açılacağını göster" else "ServisPlus Arama varsayılan arama uygulaması değil", 13.sp, R2.kirmizi, FontWeight.Medium, modifier = Modifier.weight(1f), satir = 2)
                Yazi("Ayarla ›", 13.sp, R2.yazi, FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(10.dp))
        Filtre(filtre.coerceAtMost(1), listOf("Tümü", "Cevapsız")) { filtre = it }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (filtre == 2) {
                val l = Depo.engellenenler()
                if (l.isEmpty()) Yazi("Engellenen arama yok", 14.sp, R2.alt, modifier = Modifier.align(Alignment.Center))
                LazyColumn(Modifier.fillMaxSize()) {
                    items(l) { e ->
                        Row(Modifier.fillMaxWidth().clickable { a.git("bilgi:" + e.numara )}.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(46.dp).clip(CircleShape).background(R2.kirmiziZemin), contentAlignment = Alignment.Center) { CizgiIkon("kalkan", 24.dp, R2.kirmizi) }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Yazi(Veri.adBul(a, e.numara) ?: Numara.guzel(e.numara), 16.sp, R2.yazi, FontWeight.Medium)
                                Yazi(e.neden.ifBlank { "Engellendi" }, 12.5.sp, R2.alt)
                            }
                            Yazi(listeZamani(e.zaman), 13.sp, R2.alt)
                            Spacer(Modifier.width(6.dp))
                        }
                    }
                }
            } else {
                val gruplar = remember(gecmis, filtre) { grupla(if (filtre == 1) gecmis.filter { it.cevapsiz } else gecmis) }
                if (gruplar.isEmpty()) Yazi(if (filtre == 1) "Cevapsız arama yok" else "Henüz arama yok", 14.sp, R2.alt, modifier = Modifier.align(Alignment.Center))
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 90.dp)) {
                    items(gruplar) { g -> AramaSatiri(a, g) }
                }
            }
            if (!tusAcik) Box(
                Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 18.dp).size(60.dp).shadow(10.dp, CircleShape).clip(CircleShape)
                    .background(R2.yesilDegrade).clickable { tusAcik = true },
                contentAlignment = Alignment.Center
            ) { CizgiIkon("tus", 26.dp, Color.White, 3.2f) }
        }
        if (tusAcik) TusTakimiPaneli(a)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AramaSatiri(a: AnaEkran, g: Grup) {
    val k = g.k
    val ad = k.ad?.ifBlank { null } ?: remember(k.numara) { Veri.adBul(a, k.numara) }
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = { a.ara(k.numara) }, onLongClick = { a.git("bilgi:" + k.numara )})
            .padding(start = 16.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(ad, 46.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Yazi(ad ?: Numara.guzel(k.numara), 16.5.sp, if (k.cevapsiz) R2.kirmizi else R2.yazi, FontWeight.Medium, modifier = Modifier.weight(1f, fill = false))
                if (g.adet > 1) Yazi("  (${g.adet})", 16.sp, if (k.cevapsiz) R2.kirmizi else R2.yazi, FontWeight.Medium)
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                YonOku(k.tur); Spacer(Modifier.width(4.dp))
                HatEtiketi(Veri.hatSirasi(a, k.hesap)); Spacer(Modifier.width(6.dp))
                Yazi(if (ad != null) Numara.guzel(k.numara) else "Rehberde yok", 12.5.sp, R2.alt, aile = if (ad != null) Mono else Plex)
            }
        }
        Yazi(listeZamani(k.zaman), 13.sp, R2.alt)
        Box(Modifier.size(44.dp).clip(CircleShape).clickable { a.git("bilgi:" + k.numara )}, contentAlignment = Alignment.Center) {
            CizgiIkon("bilgi", 24.dp, R2.yazi, 1.5f)
        }
    }
}

private val TUS_HARF = listOf("1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "(P)", "0" to "+", "#" to "(W)")
private fun tonu(n: String) = when (n) {
    "1" -> ToneGenerator.TONE_DTMF_1; "2" -> ToneGenerator.TONE_DTMF_2; "3" -> ToneGenerator.TONE_DTMF_3
    "4" -> ToneGenerator.TONE_DTMF_4; "5" -> ToneGenerator.TONE_DTMF_5; "6" -> ToneGenerator.TONE_DTMF_6
    "7" -> ToneGenerator.TONE_DTMF_7; "8" -> ToneGenerator.TONE_DTMF_8; "9" -> ToneGenerator.TONE_DTMF_9
    "0" -> ToneGenerator.TONE_DTMF_0; "*" -> ToneGenerator.TONE_DTMF_S; else -> ToneGenerator.TONE_DTMF_P
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TusTakimiPaneli(a: AnaEkran) {
    var numara by a.numaraGirisi
    val kisiler by a.kisiler
    val hatlar by a.hatlar
    val ton = remember { try { ToneGenerator(AudioManager.STREAM_DTMF, 60) } catch (_: Exception) { null } }
    DisposableEffect(Unit) { onDispose { ton?.release() } }
    val eslesen = remember(numara, kisiler) {
        val s = Numara.sade(numara)
        if (s.length < 3) null else kisiler.firstOrNull { Numara.sade(it.numara).contains(s) }
    }
    Column(
        Modifier.fillMaxWidth().shadow(16.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Color(0xFF1C1C1E)).padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.padding(top = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF48484A)).clickable { TelDurum.tusAcik.value = false })
        Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
            Yazi(if (numara.isEmpty()) "" else Numara.guzel(numara).let { if (it == "Gizli numara") numara else it }, 30.sp, R2.yazi, FontWeight.Medium, Mono, aralik = 1.sp)
        }
        Box(Modifier.fillMaxWidth().height(22.dp), contentAlignment = Alignment.Center) {
            if (eslesen != null) Yazi("${eslesen.ad} · Rehberde", 12.5.sp, R2.turuncuAcik, FontWeight.SemiBold, modifier = Modifier.clickable { numara = eslesen.numara })
            else if (Numara.sade(numara).length >= 7) Yazi("+ Rehbere ekle", 12.5.sp, R2.turuncuAcik, FontWeight.SemiBold, modifier = Modifier.clickable { a.rehbereEkle(numara) })
        }
        TUS_HARF.chunked(3).forEach { satir ->
            Row(Modifier.fillMaxWidth()) {
                satir.forEach { (n, h) ->
                    Column(
                        Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(30.dp)).combinedClickable(
                            onClick = { numara += n; ton?.startTone(tonu(n), 120) },
                            onLongClick = { when (n) { "0" -> numara += "+"; "1" -> a.git("menu") } }
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Yazi(n, if (n == "*") 32.sp else 30.sp, R2.yazi, FontWeight.Medium)
                        if (n == "1") CizgiIkon("bant", 16.dp, R2.alt, 1.6f)
                        else if (h.isNotEmpty()) Yazi(h, 10.sp, R2.alt, FontWeight.SemiBold, aralik = 2.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).clickable { TelDurum.tusAcik.value = false }, contentAlignment = Alignment.Center) { CizgiIkon("tus", 24.dp, R2.alt, 3f) }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                val liste = if (hatlar.isEmpty()) listOf<Hat?>(null) else hatlar
                liste.forEach { h ->
                    val kapali = h != null && Depo.hat(h.anahtar).kapali
                    Row(
                        Modifier.height(56.dp).widthIn(min = if (liste.size == 1) 64.dp else 112.dp).shadow(if (kapali) 0.dp else 8.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp)).then(if (kapali) Modifier.background(R2.kumCizgi) else Modifier.background(R2.yesilDegrade))
                            .clickable { a.ara(numara, h?.sira) }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        CizgiIkon("tel", 22.dp, Color.White, 2f)
                        if (h != null) {
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Yazi(h.baslik, 14.sp, Color.White, FontWeight.Bold)
                                Yazi(if (kapali) "Kapalı" else h.ad, 10.5.sp, Color.White.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).combinedClickable(onClick = { numara = numara.dropLast(1) }, onLongClick = { numara = "" }),
                contentAlignment = Alignment.Center
            ) { CizgiIkon("sil", 26.dp, R2.alt) }
        }
    }
}

// ---------------------------------------------------------------- NUMARA BİLGİSİ (i)
@Composable
fun NumaraBilgisi(a: AnaEkran, numara: String) {
    Depo.surum.collectAsState().value
    val hatlar by a.hatlar
    val ad = remember(numara) { Veri.adBul(a, numara) }
    val sade = Numara.sade(numara)
    val kayitlar = a.gecmis.value.filter { Numara.sade(it.numara) == sade }
    val kural = Depo.engelKurallari()[sade]
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        Column(Modifier.fillMaxWidth().background(R2.ust).statusBarsPadding().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Ik.kutu).clickable { a.geri() }, contentAlignment = Alignment.Center) { CizgiIkon("geri", 22.dp, Ik.yazi, 2f) }
            }
            IosAvatar(ad, 88.dp)
            Spacer(Modifier.height(12.dp))
            Yazi(ad ?: Numara.guzel(numara), 26.sp, Ik.yazi, FontWeight.SemiBold)
            Yazi(if (ad != null) Numara.guzel(numara) else "Rehberde yok", 14.sp, Ik.alt)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Eylem("tel", "Ara", R2.yesilDegrade) { a.ara(numara) }
                Eylem("mesaj", "Mesaj") {
                    try { a.startActivity(android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:$numara"))) } catch (_: Exception) {}
                }
                Eylem("kisiekle", if (ad == null) "Rehbere ekle" else "Düzenle") { a.rehbereEkle(numara) }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(Modifier.padding(top = 4.dp)) { KisininKayitlari(a, numara) }
            Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(14.dp))
            Etiket("Arama geçmişi", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
            Kart(Modifier.fillMaxWidth()) {
                if (kayitlar.isEmpty()) Yazi("Bu numarayla arama kaydı yok", 13.sp, R2.alt, modifier = Modifier.padding(14.dp))
                val izler = Depo.calmaIzleri()
                kayitlar.take(30).forEachIndexed { i, k ->
                    val sira = Veri.hatSirasi(a, k.hesap)
                    val tur = when { k.giden -> "Giden"; k.cevapsiz -> "Cevapsız"; else -> "Gelen" }
                    val iz = izler.firstOrNull { Numara.sade(it.numara) == sade && kotlin.math.abs(it.zaman - k.zaman) < 15 * 60_000 }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        YonOku(k.tur); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Yazi(tur + if (sira >= 0) " · SIM ${sira + 1}" else "", 14.5.sp, if (k.cevapsiz) R2.kirmizi else R2.yazi, FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Yazi("${Zaman.gunAdi(k.zaman)} ${Zaman.saat(k.zaman)}", 12.sp, R2.alt)
                            if (k.sure > 0) Yazi(Zaman.sure(k.sure), 11.sp, R2.sisli3)
                        }
                    }
                    if (i < kayitlar.take(30).size - 1) Ayrac(44.dp)
                }
            }
            if (false) Kart(Modifier.fillMaxWidth()) {
                if (hatlar.isEmpty()) {
                    AyarSatiri("Engelle", "Bu numara çalmaz, geçmişte görünmez", kural != null) { if (it) Depo.spamEkle(numara) else Depo.engelCikar(listOf(numara)) }
                } else hatlar.forEachIndexed { i, h ->
                    val engelli = Depo.engelliMi(numara, h.anahtar)
                    AyarSatiri("${h.baslik}'de engelle", "${h.ad} hattından gelirse çalmaz", engelli) { evet ->
                        if (evet) Depo.engelEkle(listOf(numara), setOf(h.anahtar)) else Depo.engelHatCikar(numara, h.anahtar, hatlar.map { it.anahtar })
                    }
                    if (i < hatlar.size - 1) Ayrac(14.dp)
                }
            }
            Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Eylem(ikon: String, t: String, firca: androidx.compose.ui.graphics.Brush? = null, renk: Color = Ik.mavi, tik: () -> Unit) {
    Column(Modifier.width(76.dp).clickable { tik() }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).then(if (firca != null) Modifier.background(firca) else Modifier.background(Ik.kutu)),
            contentAlignment = Alignment.Center
        ) { CizgiIkon(ikon, 22.dp, if (firca != null) Color.White else renk, 1.9f) }
        Spacer(Modifier.height(6.dp))
        Yazi(t, 12.sp, Ik.mavi, FontWeight.Medium)
    }
}

// ---------------------------------------------------------------- FAVORİLER
@Composable
fun FavorilerEkrani(a: AnaEkran) {
    val kisiler by a.kisiler
    val yildizli = kisiler.filter { it.yildiz }
    val sik = kisiler.filter { it.kez > 0 && !it.yildiz }.sortedByDescending { it.kez }.take(8)
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        TelefonBasligi("Favoriler") { kapat -> UcNoktaMenusu(a, kapat) }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            if (yildizli.isNotEmpty()) { item { ListeBolum("Favoriler") }; kisiGrubu(a, yildizli) }
            if (sik.isNotEmpty()) { item { ListeBolum("Sık arananlar") }; kisiGrubu(a, sik) }
            item {
                Yazi(if (yildizli.isEmpty()) "Rehberde yıldızladığın kişiler burada görünür." else "Bir kişiye dokunup yıldızlayarak favorilere ekleyebilirsin.",
                    12.5.sp, R2.alt, modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 18.dp), satir = 2)
            }
        }
    }
}

// ---------------------------------------------------------------- TELESEKRETER SEKMESİ
@Composable
fun TelesekreterEkrani(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val hatlar by a.hatlar
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        TelefonBasligi("Telesekreter") { kapat -> UcNoktaMenusu(a, kapat) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
            val liste: List<Pair<String, String>> = if (hatlar.isEmpty()) listOf("tek" to "Hat") else hatlar.map { it.anahtar to "${it.baslik} · ${it.ad}" }
            ListeBolum("Hatlar")
            GrupKart {
                liste.forEachIndexed { i, (anahtar, baslik) ->
                    val h = Depo.hat(anahtar)
                    val alt = when {
                        h.kapali -> "Aramalara kapalı"
                        !h.acik -> "Kapalı · normal çalar"
                        else -> "Açık · " + (when (h.plan) { "her" -> "her aramada"; "mesai" -> "mesai dışında"; else -> "ben başlatınca" }) +
                            (if (h.otoAcSn > 0) " · ${if (h.otoAcSn == 1) "hemen" else "${h.otoAcSn} sn sonra"} kendisi açar" else "")
                    }
                    AyarSatir6("tel", baslik, alt, son = i == liste.size - 1, anahtar = h.acik, degis = { Depo.hatYaz(anahtar, h.copy(acik = it)) }) { a.git("hatlar") }
                }
            }
            ListeBolum("Arayana ne dinletilsin")
            GrupKart {
                val m = Depo.menu()
                AyarSatir6("bant", "Tuşlu menü", m.tuslar.joinToString(" · ") { "${it.no} ${it.ad}" }.ifBlank { "Karşılama ve tuşlar" }, son = false) { a.git("menu") }
                AyarSatir6("dalga", "Seslerim", "${Depo.sesler().size} kayıt · karşılama, müzik, duyuru", son = false) { a.git("seslerim") }
                AyarSatir6("yazi", "Yazıdan ses", "Metni yaz, Türkçe okunsun, müzik ekle", son = true) { a.git("yazidan") }
            }
            Yazi("Engelleme, hatlar, kayıt ve ses ayarları sağ üstteki menüde.", 12.5.sp, R2.alt, modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 18.dp), satir = 2)
        }
    }
}
