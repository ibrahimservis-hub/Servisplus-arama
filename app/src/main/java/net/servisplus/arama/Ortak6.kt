package net.servisplus.arama

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/*
 * Tek düzen kuralı (yeni görünüm): başlık 30 sp; bölüm adı 13 sp gri; gruplu kart (#1C1C1E, 16 dp köşe);
 * satır 64 dp: kişi satırında 40 dp avatar, ayar satırında 24 dp simge; ad 16 sp, alt satır 13 sp gri.
 */

@Composable
fun ListeBolum(t: String, modifier: Modifier = Modifier) =
    Yazi(t, 13.sp, R2.alt, FontWeight.Medium, modifier = modifier.padding(start = 26.dp, end = 26.dp, top = 16.dp, bottom = 8.dp))

/** Gruplu kartın içindeki bir satırın şekli: ilk ve son satır yuvarlak köşeli. */
private fun satirSekli(ilk: Boolean, son: Boolean): Shape = RoundedCornerShape(
    topStart = if (ilk) 16.dp else 0.dp, topEnd = if (ilk) 16.dp else 0.dp,
    bottomStart = if (son) 16.dp else 0.dp, bottomEnd = if (son) 16.dp else 0.dp
)

@Composable
fun GrupKart(icerik: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(R2.kart), content = icerik)
}

@Composable
private fun Ayirici(sol: Int) = Box(Modifier.fillMaxWidth().padding(start = sol.dp, end = 16.dp).height(1.dp).background(R2.cizgi))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KisiSatir6(ad: String?, numara: String, son: Boolean, tik: () -> Unit, uzun: (() -> Unit)? = null, ara: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().height(64.dp).combinedClickable(onClick = tik, onLongClick = uzun).padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(ad, 40.dp); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Yazi(ad ?: Numara.guzel(numara), 16.sp, R2.yazi, FontWeight.Medium)
                Yazi(if (ad != null) Numara.guzel(numara) else "Rehberde yok", 13.sp, R2.alt)
            }
            Box(Modifier.size(44.dp).clip(CircleShape).semantics { contentDescription = "Ara" }.clickable { ara() }, contentAlignment = Alignment.Center) {
                CizgiIkon("tel", 22.dp, R2.turuncuAcik, 1.8f)
            }
        }
        if (!son) Ayirici(70)
    }
}

/** sag: null ise ok; true/false ise anahtar. */
@Composable
fun AyarSatir6(ikon: String, baslik: String, alt: String, son: Boolean, anahtar: Boolean? = null, degis: (Boolean) -> Unit = {}, tik: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable { tik() }.padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CizgiIkon(ikon, 24.dp, R2.yazi, 1.7f); Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Yazi(baslik, 16.sp, R2.yazi, FontWeight.Medium)
                if (alt.isNotEmpty()) Yazi(alt, 13.sp, R2.alt, satir = 2)
            }
            Spacer(Modifier.width(10.dp))
            if (anahtar != null) Anahtar(anahtar, degis) else CizgiIkon("ok", 20.dp, Color(0xFF636366), 2f)
        }
        if (!son) Ayirici(56)
    }
}

// ---------------------------------------------------------------- KİŞİLER
fun LazyListScope.kisiGrubu(a: AnaEkran, l: List<Kisi>) {
    itemsIndexed(l, key = { _, k -> "k" + k.id }) { i, k ->
        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(satirSekli(i == 0, i == l.size - 1)).background(R2.kart)) {
            KisiSatir6(k.ad, k.numara, son = i == l.size - 1, tik = { a.git("bilgi:" + k.numara )}, ara = { a.ara(k.numara) })
        }
    }
}

@Composable
fun KisilerEkrani6(a: AnaEkran) {
    val kisiler by a.kisiler
    var ara by remember { mutableStateOf("") }
    val sik = remember(kisiler) { (kisiler.filter { it.yildiz } + kisiler.filter { !it.yildiz }.sortedByDescending { it.kez }).take(5) }
    val liste = remember(kisiler, ara) {
        val q = ara.trim().lowercase(Veri.tr); val qs = Numara.sade(ara)
        kisiler.filter { k -> q.isEmpty() || k.ad.lowercase(Veri.tr).contains(q) || (qs.length >= 3 && Numara.sade(k.numara).contains(qs)) }
    }
    val gruplar = remember(liste) { liste.groupBy { Veri.basHarf(it.ad) } }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        TelefonBasligi("Kişiler") { kapat -> UcNoktaMenusu(a, kapat) }
        Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).background(R2.kart).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            CizgiIkon("ara", 22.dp, R2.alt); Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (ara.isEmpty()) Yazi("İsim ya da numara ara", 15.sp, R2.alt)
                BasicTextField(ara, { ara = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 15.sp, color = R2.yazi), modifier = Modifier.fillMaxWidth())
            }
            Box(Modifier.size(36.dp).clip(CircleShape).semantics { contentDescription = "Kişi ekle" }.clickable { a.rehbereEkle("") }, contentAlignment = Alignment.Center) { CizgiIkon("arti", 22.dp, R2.yazi, 1.8f) }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            if (ara.isEmpty() && sik.isNotEmpty()) {
                item(key = "sikb") { ListeBolum("Sık arananlar") }
                item(key = "sik") {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        sik.forEach { k ->
                            Column(Modifier.weight(1f).clickable { a.ara(k.numara) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Avatar(k.ad, 44.dp); Spacer(Modifier.height(6.dp))
                                Yazi(k.ad.split(" ").first(), 12.5.sp, R2.sisli2)
                            }
                        }
                        repeat(5 - sik.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (liste.isEmpty()) item { Yazi(if (kisiler.isEmpty()) "Rehber izni verilince kişiler burada görünür" else "Sonuç yok", 14.sp, R2.alt, modifier = Modifier.padding(26.dp)) }
            gruplar.forEach { (harf, l) ->
                item(key = "h$harf") { ListeBolum(harf) }
                kisiGrubu(a, l)
            }
        }
    }
}

// ---------------------------------------------------------------- AYARLAR (⋮ menüsünden)
@Composable
fun AyarlarEkrani6(a: AnaEkran) {
    Depo.surum.collectAsState().value
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, top = 6.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).semantics { contentDescription = "Geri" }.clickable { a.geri() }, contentAlignment = Alignment.Center) { CizgiIkon("geri", 24.dp, R2.yazi, 2f) }
            Yazi("Ayarlar", 30.sp, R2.yazi, FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 4.dp))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
            ListeBolum("Arama ve engelleme")
            GrupKart {
                val n = Depo.spamListe().size
                AyarSatir6("kalkan", "Numara engelleme", if (n > 0) "$n numara engelli · gizli ve istenmeyenler" else "Gizli, istenmeyen ve seçtiğin numaralar", son = false) { a.git("toplu") }
                AyarSatir6("tel", "Hatlar", "Kendisi açsın, hattı aramalara kapat", son = true) { a.git("hatlar") }
            }
            ListeBolum("Görüşme kaydı")
            GrupKart {
                AyarSatir6("mik", "Görüşme kayıtları", when (Depo.kayitModu) { "hepsi" -> "Her görüşmeyi kaydeder"; "secili" -> "Seçtiğin kişileri kaydeder"; "kapali" -> "Kapalı"; else -> "Ben başlatınca kaydeder" }, son = true) { a.git("kayitlar") }
            }
            ListeBolum("Ses karşıya giderken")
            GrupKart {
                AyarSatir6("hop", "Hoparlörü aç", "Ses mikrofon üzerinden karşıya gider", son = false, anahtar = Depo.hoparlorAc, degis = { Depo.hoparlorAc = it }) { Depo.hoparlorAc = !Depo.hoparlorAc }
                AyarSatir6("hop", "Sesi en yükseğe al", "Bitince eski seviyeye döner", son = false, anahtar = Depo.sesiYukselt, degis = { Depo.sesiYukselt = it }) { Depo.sesiYukselt = !Depo.sesiYukselt }
                AyarSatir6("dalga", "Ses yolu", Depo.sesYoluAdi() + " · karşı taraf duymazsa değiştir", son = true) {
                    val l = Depo.sesYollari; Depo.sesYolu = l[(l.indexOf(Depo.sesYolu) + 1).mod(l.size)]
                }
            }
            ListeBolum("Uygulama")
            GrupKart {
                AyarSatir6("ayar", "İzinler ve kurulum", if (a.kurulumTam.value) "Hepsi tamam · varsayılan uygulama, izinler" else "Eksik izin var, dokunup tamamla", son = true) { a.git("kurulum") }
            }
        }
    }
}

// ---------------------------------------------------------------- ARAMA BİTİNCE ÖZET
/** Son görüşmenin özeti: görüşme ekranı sürerken doldurulur, arama bitince gösterilir. */
object SonGorusme {
    var numara by mutableStateOf<String?>(null)
    var ad by mutableStateOf<String?>(null)
    var hat by mutableStateOf("")
    var gelen by mutableStateOf(true)
    var sureSn by mutableStateOf(0L)
    var karsilama by mutableStateOf<String?>(null)
    var secilen by mutableStateOf<String?>(null)
    var devralSn by mutableStateOf<Long?>(null)
    var kayit by mutableStateOf(false)
    var cagri: Any? = null

    fun baslat(call: Any, numara: String?, ad: String?, hat: String, gelen: Boolean) {
        if (cagri === call) return
        cagri = call; this.numara = numara; this.ad = ad; this.hat = hat; this.gelen = gelen
        sureSn = 0; karsilama = null; secilen = null; devralSn = null; kayit = false
    }
    fun temizle() { cagri = null; numara = null }
}

@Composable
fun BittiOzet(act: ComponentActivity) {
    val c = LocalContext.current
    val numara = SonGorusme.numara
    var bekle by remember { mutableStateOf(true) }
    // İbrahim: özet süreyi göstersin, 1 saniye sonra kapansın; "kapanır" yazısı olmasın.
    // Saat ile sayılır (telefonda animasyonlar kapalıysa da 2 saniye sürsün).
    var kalan by remember { mutableStateOf(1f) }
    LaunchedEffect(bekle) {
        if (!bekle) return@LaunchedEffect
        // İbrahim (1.16): telefonda özet hiç görünmeden kapanıyordu. Ekran kararmışken (kulak sensörü) ya da
        // arama ekranı öne gelmeden sayılmasın: önce ekranın açık ve görünür olmasını bekle, sonra 1,5 sn göster.
        val pm = c.getSystemService(android.os.PowerManager::class.java)
        var bekleme = 0
        while (bekleme < 100 && (!act.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) || pm?.isInteractive == false)) { delay(50); bekleme++ }
        val bas = System.currentTimeMillis()
        while (true) {
            val gecen = System.currentTimeMillis() - bas
            kalan = (1f - gecen / 1500f).coerceAtLeast(0f)
            if (gecen >= 1500) break
            delay(30)
        }
        act.finish()
    }
    DisposableEffect(Unit) { onDispose { SonGorusme.temizle() } }
    fun ss(s: Long) = "%02d:%02d".format(s / 60, s % 60)
    Column(
        Modifier.fillMaxSize().background(Brush.radialGradient(0f to Color(0xFF3A3E45), 0.55f to Color(0xFF16181B), 1f to Color(0xFF050506),
            center = androidx.compose.ui.geometry.Offset(540f, 500f), radius = 2100f))
            .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { bekle = false }
            .statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))
        Yazi(SonGorusme.hat, 12.5.sp, Color(0xFFC7C7CC), FontWeight.Medium)
        Spacer(Modifier.height(22.dp))
        Avatar(SonGorusme.ad, 110.dp)
        Spacer(Modifier.height(20.dp))
        val gizli = numara.isNullOrBlank()
        Yazi(SonGorusme.ad ?: if (gizli) "Gizli numara" else Numara.guzel(numara), 30.sp, Color.White, FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Yazi(if (SonGorusme.ad != null) "${Numara.guzel(numara)}  ·  Rehberde" else if (gizli) "Numara görünmüyor" else "Rehberde yok", 14.sp, Color(0xFFD1D1D6))
        Spacer(Modifier.height(26.dp))
        Yazi("Görüşme süresi", 13.sp, Color(0xFFC7C7CC), FontWeight.Medium)
        Yazi(ss(SonGorusme.sureSn), 46.sp, Color.White, FontWeight.SemiBold)
        Yazi((if (SonGorusme.gelen) "Gelen" else "Giden") + " arama · bitti", 13.sp, Color(0xFFFF6B63), FontWeight.Medium)
        Spacer(Modifier.height(20.dp))
        Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.08f)).padding(16.dp)) {
            val tele = listOfNotNull(SonGorusme.karsilama, SonGorusme.secilen?.let { "$it seçildi" }).joinToString(", ")
            if (tele.isNotEmpty()) OzetSatiri("bant", "Telesekreter", tele)
            SonGorusme.devralSn?.let { OzetSatiri("tel", "Devraldın", "${ss(it)}'de konuşmaya geçtin") }
            OzetSatiri("mik", "Kayıt", if (SonGorusme.kayit) "Kaydedildi · Görüşme kayıtları" else "Kaydedilmedi")
        }
        // Ekrana dokunulursa kapanmaz; düğmeler o zaman görünür.
        if (!bekle) {
        Spacer(Modifier.height(30.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            listOf(
                Triple("tel", "Tekrar ara") { numara?.let { runCatching { c.startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$it"))) } }; act.finish() },
                Triple("mesaj", "Mesaj") { numara?.let { runCatching { c.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$it")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }; act.finish() },
                Triple("kalkan", "Engelle") { numara?.let { Depo.spamEkle(it) }; bekle = false }
            ).forEach { (ik, et, tik) ->
                val engelli = et == "Engelle" && numara != null && Depo.spamListe().contains(Numara.sade(numara))
                Column(Modifier.weight(1f).clickable { tik() }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) { CizgiIkon(ik, 24.dp, Color.White, 1.8f) }
                    Spacer(Modifier.height(8.dp))
                    Yazi(if (engelli) "Engellendi" else et, 12.5.sp, Color.White)
                }
            }
        }
        }
        Spacer(Modifier.weight(1f))
        if (!bekle) Box(Modifier.size(140.dp, 42.dp).clip(RoundedCornerShape(21.dp)).background(Color.White.copy(alpha = 0.12f)).clickable { act.finish() }, contentAlignment = Alignment.Center) {
            Yazi("Kapat", 14.5.sp, Color.White, FontWeight.SemiBold)
        }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun OzetSatiri(ikon: String, ad: String, deger: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CizgiIkon(ikon, 20.dp, Color(0xFFC7C7CC), 1.7f); Spacer(Modifier.width(10.dp))
        Yazi(ad, 13.sp, Color(0xFFC7C7CC), FontWeight.Medium, modifier = Modifier.width(96.dp))
        Yazi(deger, 13.sp, Color.White, modifier = Modifier.weight(1f), satir = 2)
    }
}

// ---------------------------------------------------------------- KAYITLAR SEKMESİ
@Composable
fun KayitSatir6(a: AnaEkran, g: Gorusme, baslik: String, avatarAd: String?, son: Boolean, silinecek: (Gorusme) -> Unit) {
    val onizle by Onizleme.durum.collectAsState()
    val caliyor = onizle?.anahtar == g.dosya
    val f = java.io.File(Depo.kayitKlasor, g.dosya)
    val saat = java.text.SimpleDateFormat("HH:mm", Veri.tr).format(java.util.Date(g.zaman))
    val alt = listOfNotNull(if (g.hat >= 0) "Hat ${g.hat + 1}" else null, if (g.giden) "giden" else "gelen",
        "%02d:%02d".format(g.sureMs / 60000, (g.sureMs / 1000) % 60), saat).joinToString(" · ")
    Column {
        KayitSatirIc(f, g, baslik, avatarAd, alt, caliyor, onizle, silinecek)
        if (!son) Box(Modifier.fillMaxWidth().padding(start = 70.dp, end = 16.dp).height(1.dp).background(R2.cizgi))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KayitSatirIc(f: java.io.File, g: Gorusme, baslik: String, avatarAd: String?, alt: String, caliyor: Boolean, onizle: Onizleme.Durum?, silinecek: (Gorusme) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).combinedClickable(onClick = { Onizleme.cal(f, g.dosya) }, onLongClick = { silinecek(g) })
            .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(avatarAd, 40.dp); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Yazi(baslik, 16.sp, R2.yazi, FontWeight.Medium)
            Yazi(alt, 12.5.sp, R2.alt)
            if (caliyor && onizle != null) {
                Spacer(Modifier.height(6.dp))
                val oran = (onizle.pozMs.toFloat() / maxOf(1L, onizle.sureMs)).coerceIn(0f, 1f)
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF3A3A3C))) {
                    Box(Modifier.fillMaxWidth(oran).fillMaxHeight().background(R2.turuncu))
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.size(36.dp).clip(CircleShape).background(if (caliyor) R2.turuncu else Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
            CizgiIkon(if (caliyor) "dur" else "oynat", 16.dp, if (caliyor) Color.Black else Color.White)
        }
    }
}

@Composable
fun KayitlarSekmesi(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val c = LocalContext.current
    val kayitlar = remember(Depo.surum.collectAsState().value) { Depo.gorusmeler() }
    var silinecek by remember { mutableStateOf<Gorusme?>(null) }
    val hatlar by a.hatlar
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        TelefonBasligi("Kayıtlar") { kapat -> UcNoktaMenusu(a, kapat) }
        val mod = Depo.kayitModu
        val kapali = Depo.kayitKapaliHatlar()
        val acikHatlar = hatlar.filter { it.anahtar !in kapali }.map { it.baslik }
        val baslik = when (mod) {
            "hepsi" -> if (hatlar.isNotEmpty() && acikHatlar.isEmpty()) "Otomatik kayıt kapalı" else "Bütün aramalar kaydediliyor"
            "secili" -> "Seçtiğin kişiler kaydediliyor"
            "kapali" -> "Kayıt kapalı"
            else -> "Görüşmede Kayıt'a basınca kaydeder"
        }
        val yontem = when (Depo.kayitYontemi) { "honor" -> "Honor kayıt servisi"; "arama" -> "Arama sesi"; "iletisim" -> "İletişim sesi"; "tanima" -> "Mikrofon"; "hoparlor" -> "Hoparlör açık"; else -> "Otomatik dene" }
        val alt = listOfNotNull(if (mod == "hepsi" && hatlar.isNotEmpty()) acikHatlar.joinToString(" ve ") .ifEmpty { null } else null, yontem).joinToString(" · ")
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(R2.kart).clickable { Onizleme.durdur(); a.git("a_kayit") }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CizgiIkon("mik", 24.dp, R2.turuncuAcik, 1.7f); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Yazi(baslik, 15.sp, R2.yazi, FontWeight.SemiBold); Yazi(alt, 12.5.sp, R2.alt) }
            CizgiIkon("ok", 20.dp, Color(0xFF636366), 2f)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            if (kayitlar.isEmpty()) item { Yazi("Henüz kayıt yok. Aramalar kaydedildikçe burada gün gün listelenir.", 13.5.sp, R2.alt, modifier = Modifier.padding(26.dp), satir = 3) }
            kayitlar.groupBy { Zaman.gunAdi(it.zaman) }.forEach { (gun, l) ->
                item(key = "g$gun") { ListeBolum(gun) }
                itemsIndexed(l, key = { _, g -> g.dosya }) { i, g ->
                    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(satirSekli(i == 0, i == l.size - 1)).background(R2.kart)) {
                        val ad = g.ad ?: remember(g.numara) { Veri.adBul(c, g.numara) }
                        KayitSatir6(a, g, ad ?: Numara.guzel(g.numara), ad, son = i == l.size - 1) { silinecek = it }
                    }
                }
            }
            if (kayitlar.isNotEmpty()) item { Yazi("Dinlemek için dokun, silmek için uzun bas.", 12.5.sp, R2.alt, modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 16.dp)) }
        }
    }
    silinecek?.let { g ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { silinecek = null },
            title = { Yazi("Kayıt silinsin mi?", 17.sp, R2.yazi, FontWeight.SemiBold) },
            text = { Yazi((g.ad ?: Numara.guzel(g.numara)) + " ile görüşme kaydı silinecek. Geri alınamaz.", 14.sp, R2.alt, satir = 3) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { Onizleme.durdur(); Depo.gorusmeSil(g.dosya); silinecek = null }) { Yazi("Sil", 14.sp, R2.kirmizi, FontWeight.SemiBold) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { silinecek = null }) { Yazi("Vazgeç", 14.sp, R2.mavi, FontWeight.SemiBold) } }
        )
    }
}

/** Kişi sayfasında o numaranın görüşme kayıtları. */
@Composable
fun KisininKayitlari(a: AnaEkran, numara: String) {
    Depo.surum.collectAsState().value
    val sade = Numara.sade(numara)
    val l = Depo.gorusmeler().filter { Numara.sade(it.numara) == sade }
    if (l.isEmpty()) return
    var silinecek by remember { mutableStateOf<Gorusme?>(null) }
    ListeBolum("Görüşme kayıtları")
    GrupKart {
        l.take(20).forEachIndexed { i, g ->
            val baslik = "${Zaman.gunAdi(g.zaman)} " + java.text.SimpleDateFormat("HH:mm", Veri.tr).format(java.util.Date(g.zaman))
            KayitSatir6(a, g, baslik, g.ad, son = i == minOf(l.size, 20) - 1) { silinecek = it }
        }
    }
    silinecek?.let { g ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { silinecek = null },
            title = { Yazi("Kayıt silinsin mi?", 17.sp, R2.yazi, FontWeight.SemiBold) },
            text = { Yazi("Bu görüşme kaydı silinecek. Geri alınamaz.", 14.sp, R2.alt, satir = 2) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { Onizleme.durdur(); Depo.gorusmeSil(g.dosya); silinecek = null }) { Yazi("Sil", 14.sp, R2.kirmizi, FontWeight.SemiBold) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { silinecek = null }) { Yazi("Vazgeç", 14.sp, R2.mavi, FontWeight.SemiBold) } }
        )
    }
}
