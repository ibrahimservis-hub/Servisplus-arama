package net.servisplus.arama

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.CallLog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.Collator
import java.text.SimpleDateFormat
import java.util.Date

/**
 * 1.16: İbrahim iPhone'un telefon uygulaması düzenini istedi (onaylı taslak iphone-duzeni/).
 * Alt tarafta yüzen sekme çubuğu: Favoriler, Son Aramalar, Kişiler, Tuş Takımı, Kayıtlar.
 * Açık/koyu görünüm telefonun ayarına göre (Mod.koyu). Apple'ın dosyası, simgesi ya da yazı tipi kullanılmadı;
 * simgeler kendi çizimimiz, yazı tipi serbest lisanslı Inter.
 */
object Ik {
    private val k get() = Mod.koyu
    val zemin get() = if (k) Color(0xFF000000) else Color(0xFFFFFFFF)
    val kutu get() = if (k) Color(0xFF1C1C1E) else Color(0xFFEFEFF4)
    val kutu2 get() = if (k) Color(0xFF2C2C2E) else Color(0xFFE3E3E8)
    val kutuCizgi get() = if (k) Color(0xFF2E2E31) else Color(0xFFDADADF)
    val yazi get() = if (k) Color.White else Color.Black
    val alt get() = if (k) Color(0xFF98989F) else Color(0xFF8A8A8E)
    val ipucu get() = if (k) Color(0xFF7C7C82) else Color(0xFF9B9BA0)
    val cizgi get() = if (k) Color(0xFF2C2C2E) else Color(0xFFD8D8DC)
    val mavi get() = if (k) Color(0xFF0A84FF) else Color(0xFF007AFF)
    val kirmizi get() = if (k) Color(0xFFFF453A) else Color(0xFFFF3B30)
    val yesil get() = if (k) Color(0xFF30D158) else Color(0xFF34C759)
    val tus get() = if (k) Color(0xFF2A2A2D) else Color(0xFFE5E5EA)
    val tusCizgi get() = if (k) Color(0xFF3A3A3E) else Color(0xFFD5D5DA)
    val seciliSekme get() = if (k) Color(0xFF111113) else Color(0xFFE6E6EB)
    val cubuk get() = if (k) Brush.verticalGradient(listOf(Color(0xFF2A2A2D), Color(0xFF1E1E20))) else Brush.verticalGradient(listOf(Color(0xFFFBFBFD), Color(0xFFF1F1F4)))
    val avatar get() = if (k) Brush.verticalGradient(listOf(Color(0xFF5C5A73), Color(0xFF3A384D))) else Brush.verticalGradient(listOf(Color(0xFFA7A6B8), Color(0xFF7F7E94)))
    val araGecis = Brush.verticalGradient(listOf(Color(0xFF34C759), Color(0xFF1E8E3E)))
}

private val KISA = SimpleDateFormat("dd.MM.yy", Veri.tr)
private fun zamanYazi(z: Long): String {
    val g = Zaman.gunAdi(z)
    val fark = System.currentTimeMillis() - z
    return when {
        g == "Bugün" -> Zaman.saat(z)
        g == "Dün" -> "Dün"
        fark < 6L * 86_400_000 -> SimpleDateFormat("EEEE", Veri.tr).format(Date(z)).replaceFirstChar { it.uppercase(Veri.tr) }
        else -> KISA.format(Date(z))
    }
}

fun basHarfler(ad: String?): String {
    if (ad.isNullOrBlank()) return ""
    return ad.trim().split(" ").filter { it.firstOrNull()?.isLetter() == true }.take(2).joinToString("") { it.first().uppercase(Veri.tr) }
}

@Composable
fun IosAvatar(ad: String?, boy: androidx.compose.ui.unit.Dp) {
    val h = basHarfler(ad)
    Box(Modifier.size(boy).clip(CircleShape).background(Ik.avatar), contentAlignment = Alignment.Center) {
        if (h.isEmpty()) CizgiIkon("kisi", boy * 0.56f, Color.White, 2.2f)
        else Yazi(h, (boy.value * 0.42f).sp, Color.White, FontWeight.SemiBold)
    }
}

@Composable
private fun YuvarlakDugme(ikon: String, aciklama: String, tik: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).background(Ik.kutu).border(0.8.dp, Ik.kutuCizgi, CircleShape).semantics { contentDescription = aciklama }.clickable { tik() }, contentAlignment = Alignment.Center) {
        CizgiIkon(ikon, 22.dp, Ik.yazi, 2f)
    }
}

@Composable
private fun HapDugme(t: String, tik: () -> Unit) {
    Box(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(Ik.kutu).border(0.8.dp, Ik.kutuCizgi, RoundedCornerShape(20.dp)).clickable { tik() }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        Yazi(t, 15.sp, if (t == "Bitti") Ik.mavi else Ik.yazi, FontWeight.Medium)
    }
}

@Composable
private fun Bolmeli(secenekler: List<String>, secili: Int, sec: (Int) -> Unit) {
    Row(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(Ik.kutu).border(0.8.dp, Ik.kutuCizgi, RoundedCornerShape(20.dp)).padding(4.dp)) {
        secenekler.forEachIndexed { i, s ->
            Box(Modifier.fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(if (i == secili) Ik.zemin else Color.Transparent).clickable { sec(i) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Yazi(s, 14.5.sp, Ik.yazi, if (i == secili) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun AramaKutusu(metin: String, degis: (String) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(20.dp)).background(Ik.kutu).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        CizgiIkon("ara", 20.dp, Ik.alt, 2f); Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (metin.isEmpty()) Yazi("Arayın", 16.sp, Ik.ipucu)
            BasicTextField(metin, degis, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 16.sp, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth())
        }
        if (metin.isNotEmpty()) Box(Modifier.size(20.dp).clip(CircleShape).background(Ik.alt).clickable { degis("") }, contentAlignment = Alignment.Center) { CizgiIkon("kapat", 12.dp, Ik.kutu, 2.4f) }
    }
}

@Composable
private fun BuyukBaslik(t: String) = Yazi(t, 32.sp, Ik.yazi, FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp))

@Composable
private fun Cizgi(sol: Int = 76) = Box(Modifier.fillMaxWidth().padding(start = sol.dp).height(0.7.dp).background(Ik.cizgi))

// ---------------------------------------------------------------- KÖK
@Composable
fun IosKok(a: AnaEkran) {
    val sekme by a.sekme
    Column(Modifier.fillMaxSize().background(Ik.zemin)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (sekme) {
                "favoriler" -> IosFavoriler(a)
                "kisiler", "rehber" -> IosKisiler(a)
                "tuslar" -> IosTuslar(a)
                "kayitlar" -> IosKayitlar(a)
                else -> IosSonAramalar(a)
            }
            // Çubuğun arkasında liste kaynaşarak kaybolsun (İbrahim: çubuk havada duruyordu, altından satırlar görünüyordu)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Ik.zemin.copy(alpha = 0f), Ik.zemin.copy(alpha = 0.92f), Ik.zemin), startY = 0f, endY = 140f)).navigationBarsPadding().height(96.dp))
            IosSekmeCubugu(if (sekme == "rehber") "kisiler" else sekme, Modifier.align(Alignment.BottomCenter)) { a.sekme.value = it }
        }
    }
}

@Composable
fun IosSekmeCubugu(secili: String, modifier: Modifier, sec: (String) -> Unit) {
    val ogeler = listOf("favoriler" to ("yildiz" to "Favoriler"), "telefon" to ("saat" to "Son Aramalar"), "kisiler" to ("kisi" to "Kişiler"), "tuslar" to ("tus" to "Tuş Takımı"), "kayitlar" to ("mik" to "Kayıtlar"))
    Row(
        modifier.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 2.dp).fillMaxWidth().height(62.dp)
            .clip(RoundedCornerShape(31.dp)).background(Ik.cubuk).border(0.6.dp, Ik.kutuCizgi, RoundedCornerShape(31.dp)).padding(3.dp)
    ) {
        ogeler.forEach { (k, v) ->
            val on = secili == k || (k == "telefon" && secili !in ogeler.map { it.first })
            val renk = if (on) Ik.mavi else Ik.yazi
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(if (on) Ik.seciliSekme else Color.Transparent).clickable { sec(k) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                when (v.first) {
                    "tus" -> Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { Nokta9(renk) }
                    "yildiz" -> CizgiIkon("yildiz_dolu", 24.dp, renk)
                    else -> CizgiIkon(v.first, 24.dp, renk, 2.1f)
                }
                Spacer(Modifier.height(3.dp))
                // Telefonun yazı büyüklüğü ayarı sekme adlarını kesmesin
                val olcek = androidx.compose.ui.platform.LocalDensity.current.fontScale
                Yazi(v.second, (9.6f / olcek).sp, renk, FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun Nokta9(renk: Color, boy: androidx.compose.ui.unit.Dp = 5.dp) {
    Column(verticalArrangement = Arrangement.spacedBy(boy * 0.45f)) {
        repeat(3) { Row(horizontalArrangement = Arrangement.spacedBy(boy * 0.45f)) { repeat(3) { Box(Modifier.size(boy).clip(CircleShape).background(renk)) } } }
    }
}

// ---------------------------------------------------------------- SON ARAMALAR
private data class Grup16(val k: AramaKaydi, val adet: Int, val hepsi: List<AramaKaydi>)

private fun grupla16(l: List<AramaKaydi>): List<Grup16> {
    val out = mutableListOf<Grup16>()
    for (k in l) {
        val son = out.lastOrNull()
        if (son != null && Numara.sade(son.k.numara) == Numara.sade(k.numara) && son.k.cevapsiz == k.cevapsiz && Zaman.gunAdi(son.k.zaman) == Zaman.gunAdi(k.zaman))
            out[out.size - 1] = son.copy(adet = son.adet + 1, hepsi = son.hepsi + k)
        else out.add(Grup16(k, 1, listOf(k)))
    }
    return out
}

@Composable
fun IosSonAramalar(a: AnaEkran) {
    val c = LocalContext.current
    val gecmis by a.gecmis
    val hatlar by a.hatlar
    Depo.surum.collectAsState().value
    var filtre by remember { mutableStateOf(0) }
    var hatFiltre by remember { mutableStateOf(-1) }
    var ara by remember { mutableStateOf("") }
    var duzenle by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val kayitlar = remember(Depo.surum.collectAsState().value) { Depo.gorusmeler() }
    BackHandler(enabled = duzenle) { duzenle = false }
    val liste = remember(gecmis, filtre, hatFiltre, ara) {
        val s = ara.trim().lowercase(Veri.tr)
        grupla16(gecmis.filter { k ->
            (filtre == 0 || k.cevapsiz) && (hatFiltre < 0 || Veri.hatSirasi(c, k.hesap) == hatFiltre) &&
                (s.isEmpty() || (k.ad ?: "").lowercase(Veri.tr).contains(s) || Numara.sade(k.numara).contains(Numara.sade(s).ifEmpty { "\u0000" }))
        })
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HapDugme(if (duzenle) "Bitti" else "Düzenle") { duzenle = !duzenle }
            Spacer(Modifier.weight(1f))
            Bolmeli(listOf("Tümü", "Cevapsız"), filtre) { filtre = it }
            Spacer(Modifier.weight(1f))
            Box {
                YuvarlakDugme("filtre", "Süz ve ayarlar") { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Yazi((if (hatFiltre < 0) "✓  " else "     ") + "Bütün hatlar", 15.sp, R2.yazi) }, onClick = { hatFiltre = -1; menu = false })
                    hatlar.forEach { h ->
                        DropdownMenuItem(text = { Yazi((if (hatFiltre == h.sira) "✓  " else "     ") + "${h.baslik} · ${h.ad}", 15.sp, R2.yazi) }, onClick = { hatFiltre = h.sira; menu = false })
                    }
                    DropdownMenuItem(text = { Yazi("     Ayarlar", 15.sp, R2.yazi) }, onClick = { menu = false; a.git("ayarlar") })
                }
            }
        }
        BuyukBaslik("Son Aramalar")
        if (!a.kurulumTam.value) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ik.kirmizi.copy(alpha = 0.14f)).clickable { a.git("kurulum") }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Yazi(if (a.rolReddedildi.value) "Telefon izni kilitledi. Nasıl açılacağını göster" else "Varsayılan telefon uygulaması yap", 14.sp, Ik.kirmizi, FontWeight.Medium, modifier = Modifier.weight(1f), satir = 2)
                Yazi("Ayarla", 14.sp, Ik.mavi, FontWeight.SemiBold)
            }
        }
        AramaKutusu(ara) { ara = it }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (liste.isEmpty()) Yazi(if (ara.isNotBlank()) "Sonuç yok" else if (filtre == 1) "Cevapsız arama yok" else "Son arama yok", 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
                items(liste, key = { it.k.zaman.toString() + it.k.numara }) { g ->
                    SonAramaSatiri(a, g, kayitlar, duzenle) {
                        try {
                            g.hepsi.forEach { k -> c.contentResolver.delete(CallLog.Calls.CONTENT_URI, "${CallLog.Calls.DATE}=? AND ${CallLog.Calls.NUMBER}=?", arrayOf(k.zaman.toString(), k.numara)) }
                        } catch (_: Exception) {}
                        a.yenile()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SonAramaSatiri(a: AnaEkran, g: Grup16, kayitlar: List<Gorusme>, duzenle: Boolean, sil: () -> Unit) {
    val k = g.k
    val ad = k.ad?.ifBlank { null } ?: remember(k.numara) { Veri.adBul(a, k.numara) }
    val sira = remember(k.hesap) { Veri.hatSirasi(a, k.hesap) }
    val kayitVar = remember(kayitlar, k) { val s = Numara.sade(k.numara); kayitlar.any { Numara.sade(it.numara) == s && kotlin.math.abs(it.zaman - k.zaman) < 3 * 60_000 } }
    Column {
        Row(
            Modifier.fillMaxWidth().combinedClickable(onClick = { if (!duzenle) a.ara(k.numara) }, onLongClick = { a.git("bilgi:" + k.numara) })
                .padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (duzenle) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(Ik.kirmizi).semantics { contentDescription = "Sil" }.clickable { sil() }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(11.dp, 2.dp).background(Color.White))
                }
                Spacer(Modifier.width(12.dp))
            }
            IosAvatar(ad, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Yazi((ad ?: Numara.guzel(k.numara).let { if (it == "Gizli numara") "Gizli numara" else it }) + if (g.adet > 1) " (${g.adet})" else "", 16.5.sp, if (k.cevapsiz) Ik.kirmizi else Ik.yazi, FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CizgiIkon(if (k.giden) "yon_cikis" else "yon_giris", 13.dp, Ik.alt, 1.8f)
                    Spacer(Modifier.width(4.dp))
                    Yazi(if (sira >= 0) "Hat ${sira + 1}" else if (ad != null) "cep" else "Rehberde yok", 13.5.sp, Ik.alt)
                    if (kayitVar) {
                        Spacer(Modifier.width(8.dp)); Box(Modifier.size(6.dp).clip(CircleShape).background(Ik.kirmizi)); Spacer(Modifier.width(4.dp))
                        Yazi("Kayıt", 12.5.sp, Ik.kirmizi, FontWeight.Medium)
                    }
                }
            }
            Yazi(zamanYazi(k.zaman), 14.sp, Ik.alt)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(34.dp).clip(CircleShape).background(Ik.kutu).semantics { contentDescription = "Bilgi" }.clickable { a.git("bilgi:" + k.numara) }, contentAlignment = Alignment.Center) {
                Yazi("i", 18.sp, Ik.mavi, FontWeight.SemiBold)
            }
        }
        Cizgi(if (duzenle) 108 else 72)
    }
}

// ---------------------------------------------------------------- TUŞ TAKIMI
private val TUSLAR16 = listOf("1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "")
private fun ton16(n: String) = when (n) {
    "1" -> ToneGenerator.TONE_DTMF_1; "2" -> ToneGenerator.TONE_DTMF_2; "3" -> ToneGenerator.TONE_DTMF_3
    "4" -> ToneGenerator.TONE_DTMF_4; "5" -> ToneGenerator.TONE_DTMF_5; "6" -> ToneGenerator.TONE_DTMF_6
    "7" -> ToneGenerator.TONE_DTMF_7; "8" -> ToneGenerator.TONE_DTMF_8; "9" -> ToneGenerator.TONE_DTMF_9
    "0" -> ToneGenerator.TONE_DTMF_0; "*" -> ToneGenerator.TONE_DTMF_S; else -> ToneGenerator.TONE_DTMF_P
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosTuslar(a: AnaEkran) {
    var numara by a.numaraGirisi
    val kisiler by a.kisiler
    val hatlar by a.hatlar
    var hat by remember { mutableStateOf(Depo.varsayilanHat.toIntOrNull() ?: 0) }
    val ton = remember { try { ToneGenerator(AudioManager.STREAM_DTMF, 60) } catch (_: Exception) { null } }
    DisposableEffect(Unit) { onDispose { ton?.release() } }
    val eslesen = remember(numara, kisiler) { val s = Numara.sade(numara); if (s.length < 3) null else kisiler.firstOrNull { Numara.sade(it.numara).endsWith(s) || Numara.sade(it.numara) == s } }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(bottom = 86.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            Yazi(if (numara.isEmpty()) "" else Numara.guzel(numara).let { if (it == "Gizli numara") numara else it }, if (numara.length > 13) 26.sp else 32.sp, Ik.yazi, FontWeight.Normal)
        }
        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
            if (eslesen != null) Yazi(eslesen.ad, 14.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { numara = eslesen.numara })
            else if (Numara.sade(numara).length >= 7) Yazi("Numara Ekle", 14.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { a.rehbereEkle(numara) })
        }
        if (hatlar.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                hatlar.forEach { h ->
                    val on = hat == h.sira
                    Row(
                        Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(if (on) Ik.kutu else Color.Transparent).border(0.8.dp, Ik.kutuCizgi, RoundedCornerShape(15.dp)).clickable { hat = h.sira; Depo.varsayilanHat = h.sira.toString() }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(if (h.sira == 0) Color(0xFF2A6FD6) else Color(0xFFE2B33A)))
                        Spacer(Modifier.width(6.dp))
                        Yazi("${h.baslik} · ${h.ad}", 12.sp, if (on) Ik.yazi else Ik.alt, FontWeight.Medium)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        TUSLAR16.chunked(3).forEach { satir ->
            Row(Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                satir.forEach { (n, h) ->
                    Column(
                        Modifier.size(78.dp).clip(CircleShape).background(Ik.tus).border(0.8.dp, Ik.tusCizgi, CircleShape)
                            .semantics { contentDescription = n }
                            .combinedClickable(onClick = { numara += n; ton?.startTone(ton16(n), 120) }, onLongClick = { if (n == "0") numara += "+" }),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Yazi(n, if (n == "*") 34.sp else 34.sp, Ik.yazi, FontWeight.Normal)
                        if (h.isNotEmpty()) Yazi(h, 9.5.sp, Ik.yazi, FontWeight.Bold, aralik = 1.8.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(78.dp))
            Spacer(Modifier.width(22.dp))
            Box(
                Modifier.size(78.dp).clip(CircleShape).background(Ik.araGecis).semantics { contentDescription = "Ara" }.clickable { if (numara.isNotBlank()) a.ara(numara, if (hatlar.size > 1) hat else null) else a.gecmis.value.firstOrNull { it.giden }?.let { numara = it.numara } },
                contentAlignment = Alignment.Center
            ) { CizgiIkon("tel_dolu", 34.dp, Color.White) }
            Spacer(Modifier.width(22.dp))
            Box(
                Modifier.size(78.dp).clip(CircleShape).combinedClickable(onClick = { numara = numara.dropLast(1) }, onLongClick = { numara = "" }),
                contentAlignment = Alignment.Center
            ) { if (numara.isNotEmpty()) CizgiIkon("sil", 30.dp, Ik.alt, 1.8f) }
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
    }
}

// ---------------------------------------------------------------- KİŞİLER
private val TR_HARF = "ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ".map { it.toString() } + "#"
private fun harfi(ad: String): String {
    val h = ad.trim().firstOrNull()?.uppercase(Veri.tr) ?: return "#"
    return if (h in TR_HARF) h else "#"
}

@Composable
fun IosKisiler(a: AnaEkran) {
    val kisiler by a.kisiler
    var ara by remember { mutableStateOf("") }
    val coll = remember { Collator.getInstance(Veri.tr) }
    val gruplar = remember(kisiler, ara) {
        val s = ara.trim().lowercase(Veri.tr)
        kisiler.distinctBy { it.id }.filter { s.isEmpty() || it.ad.lowercase(Veri.tr).contains(s) || Numara.sade(it.numara).contains(Numara.sade(s).ifEmpty { "\u0000" }) }
            .sortedWith { x, y -> coll.compare(x.ad, y.ad) }.groupBy { harfi(it.ad) }.toSortedMap(compareBy { TR_HARF.indexOf(it) })
    }
    val durum = rememberLazyListState()
    val alan = rememberCoroutineScope()
    val basIndeks = remember(gruplar) { var i = 0; gruplar.map { (h, l) -> val b = i; i += l.size + 1; h to b }.toMap() }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(40.dp))
            Yazi("Kişiler", 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.weight(1f).wrapContentWidth())
            YuvarlakDugme("arti", "Yeni kişi") {
                try { a.startActivity(Intent(Intent.ACTION_INSERT).setType(android.provider.ContactsContract.Contacts.CONTENT_TYPE)) } catch (_: Exception) {}
            }
        }
        Spacer(Modifier.height(12.dp))
        AramaKutusu(ara) { ara = it }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (gruplar.isEmpty()) Yazi(if (ara.isNotBlank()) "Sonuç yok" else "Rehberde kişi yok", 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            LazyColumn(Modifier.fillMaxSize().padding(end = 18.dp), state = durum, contentPadding = PaddingValues(bottom = 120.dp)) {
                gruplar.forEach { (h, l) ->
                    item(key = "h$h") {
                        Column(Modifier.fillMaxWidth().background(Ik.zemin)) {
                            Yazi(h, 15.sp, Ik.alt, FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp))
                            Cizgi(16)
                        }
                    }
                    items(l, key = { "k" + it.id + it.numara }) { k ->
                        Column(Modifier.fillMaxWidth().clickable { a.git("bilgi:" + k.numara) }) {
                            Row(Modifier.padding(start = 16.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                IosAvatar(k.ad, 42.dp); Spacer(Modifier.width(14.dp))
                                Yazi(k.ad, 17.sp, Ik.yazi, FontWeight.Normal, modifier = Modifier.weight(1f))
                                if (k.yildiz) { CizgiIkon("yildiz", 16.dp, Ik.alt, 1.8f); Spacer(Modifier.width(12.dp)) }
                            }
                            Cizgi(72)
                        }
                    }
                }
            }
            if (ara.isBlank() && gruplar.size > 3) {
                var yuk by remember { mutableStateOf(1) }
                Column(
                    Modifier.align(Alignment.CenterEnd).padding(end = 2.dp).onSizeChanged { yuk = it.height }
                        .pointerInput(gruplar) {
                            detectVerticalDragGestures { ch, _ ->
                                val i = ((ch.position.y / yuk) * TR_HARF.size).toInt().coerceIn(0, TR_HARF.size - 1)
                                val h = TR_HARF.drop(i).firstOrNull { it in basIndeks } ?: return@detectVerticalDragGestures
                                alan.launch { durum.scrollToItem(basIndeks[h] ?: 0) }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TR_HARF.forEach { h ->
                        Yazi(h, 10.5.sp, Ik.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { basIndeks[h]?.let { alan.launch { durum.scrollToItem(it) } } }.padding(horizontal = 3.dp, vertical = 0.5.dp))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- FAVORİLER
@Composable
fun IosFavoriler(a: AnaEkran) {
    val kisiler by a.kisiler
    val yildizli = kisiler.filter { it.yildiz }.distinctBy { it.id }
    val sik = kisiler.filter { it.kez > 0 && !it.yildiz }.sortedByDescending { it.kez }.distinctBy { it.id }.take(8)
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            YuvarlakDugme("arti", "Favori ekle") { a.sekme.value = "kisiler" }
        }
        BuyukBaslik("Favoriler")
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (yildizli.isEmpty() && sik.isEmpty()) Yazi("Favori yok", 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
                if (yildizli.isNotEmpty()) item { Yazi("Favoriler", 15.sp, Ik.alt, FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp)) }
                items(yildizli, key = { "y" + it.id }) { k -> FavoriSatiri(a, k) }
                if (sik.isNotEmpty()) item { Yazi("Sık aradıkların", 15.sp, Ik.alt, FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 6.dp)) }
                items(sik, key = { "s" + it.id }) { k -> FavoriSatiri(a, k) }
            }
        }
    }
}

@Composable
private fun FavoriSatiri(a: AnaEkran, k: Kisi) {
    Column(Modifier.fillMaxWidth().clickable { a.ara(k.numara) }) {
        Row(Modifier.padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            IosAvatar(k.ad, 44.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Yazi(k.ad, 16.5.sp, Ik.yazi, FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically) { CizgiIkon("tel", 12.dp, Ik.alt, 1.8f); Spacer(Modifier.width(4.dp)); Yazi(Numara.guzel(k.numara), 13.5.sp, Ik.alt) }
            }
            Box(Modifier.size(34.dp).clip(CircleShape).background(Ik.kutu).clickable { a.git("bilgi:" + k.numara) }, contentAlignment = Alignment.Center) { Yazi("i", 18.sp, Ik.mavi, FontWeight.SemiBold) }
        }
        Cizgi(72)
    }
}

// ---------------------------------------------------------------- KAYITLAR
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosKayitlar(a: AnaEkran) {
    val c = LocalContext.current
    val surum = Depo.surum.collectAsState().value
    val hatlar by a.hatlar
    var filtre by remember { mutableStateOf(-1) }
    var duzenle by remember { mutableStateOf(false) }
    var silinecek by remember { mutableStateOf<Gorusme?>(null) }
    val onizle by Onizleme.durum.collectAsState()
    val hepsi = remember(surum) { Depo.gorusmeler() }
    val liste = hepsi.filter { filtre < 0 || it.hat == filtre }
    BackHandler(enabled = duzenle) { duzenle = false }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HapDugme(if (duzenle) "Bitti" else "Düzenle") { duzenle = !duzenle }
            Spacer(Modifier.weight(1f))
            if (hatlar.size > 1) Bolmeli(listOf("Tümü") + hatlar.map { it.baslik }, filtre + 1) { filtre = it - 1 }
            Spacer(Modifier.weight(1f))
            YuvarlakDugme("ayar", "Kayıt ayarları") { Onizleme.durdur(); a.git("a_kayit") }
        }
        BuyukBaslik("Kayıtlar")
        val acik = Depo.kayitModu != "kapali"
        Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ik.kutu).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Ik.kirmizi), contentAlignment = Alignment.Center) { CizgiIkon("mik", 17.dp, Color.White, 2f) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Yazi("Bütün aramaları kaydet", 15.5.sp, Ik.yazi, FontWeight.Medium)
                val kapaliHat = Depo.kayitKapaliHatlar()
                val hatYazi = hatlar.filter { it.anahtar !in kapaliHat }.joinToString(" ve ") { it.baslik }
                Yazi(if (!acik) "Kapalı · görüşmede Kayıt'a basınca kaydeder" else listOfNotNull(hatYazi.ifBlank { null }, "${hepsi.size} kayıt").joinToString(" · "), 12.5.sp, Ik.alt)
            }
            IosAnahtar(acik) { Hizli9.kayit(it) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (liste.isEmpty()) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Yazi("Kayıt Yok", 20.sp, Ik.yazi, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Yazi("Aramalar kaydedildikçe burada görünür.", 14.sp, Ik.alt)
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = 120.dp)) {
                liste.groupBy { Zaman.gunAdi(it.zaman) }.forEach { (gun, l) ->
                    item(key = "g$gun") { Yazi(gun.uppercase(Veri.tr), 12.5.sp, Ik.alt, FontWeight.SemiBold, aralik = 0.6.sp, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 6.dp)) }
                    items(l, key = { it.dosya }) { g ->
                        val ad = g.ad ?: remember(g.numara) { Veri.adBul(c, g.numara) }
                        val f = java.io.File(Depo.kayitKlasor, g.dosya)
                        val cal = onizle?.anahtar == g.dosya
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ik.kutu)
                            .combinedClickable(onClick = { if (duzenle) silinecek = g else Onizleme.cal(f, g.dosya) }, onLongClick = { silinecek = g }).padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (duzenle) { Box(Modifier.size(24.dp).clip(CircleShape).background(Ik.kirmizi).clickable { silinecek = g }, contentAlignment = Alignment.Center) { Box(Modifier.size(11.dp, 2.dp).background(Color.White)) }; Spacer(Modifier.width(10.dp)) }
                                IosAvatar(ad, 38.dp); Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Yazi(ad ?: Numara.guzel(g.numara), 15.5.sp, Ik.yazi, FontWeight.Medium)
                                    Yazi(listOfNotNull(if (g.giden) "Giden" else "Gelen", if (g.hat >= 0) "Hat ${g.hat + 1}" else null, zamanYazi(g.zaman)).joinToString(" · "), 12.5.sp, Ik.alt)
                                }
                                Yazi("%d:%02d".format(g.sureMs / 60000, (g.sureMs / 1000) % 60), 13.5.sp, Ik.alt, FontWeight.Medium)
                                Spacer(Modifier.width(10.dp))
                                Box(Modifier.size(32.dp).clip(CircleShape).background(if (cal) Ik.mavi else Ik.kutu2).clickable { Onizleme.cal(f, g.dosya) }, contentAlignment = Alignment.Center) {
                                    CizgiIkon(if (cal) "dur" else "oynat", 15.dp, if (cal) Color.White else Ik.yazi)
                                }
                            }
                            if (cal && onizle != null) {
                                Spacer(Modifier.height(10.dp))
                                val oran = (onizle!!.pozMs.toFloat() / maxOf(1L, onizle!!.sureMs)).coerceIn(0f, 1f)
                                Dalga(Modifier.fillMaxWidth().height(18.dp), g.dosya.hashCode(), oran, Ik.mavi, Ik.kutu2, 48)
                                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                    Yazi(SesAraclari.sureYazi(onizle!!.pozMs), 11.sp, Ik.alt, modifier = Modifier.weight(1f))
                                    Yazi(SesAraclari.sureYazi(onizle!!.sureMs), 11.sp, Ik.alt)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    silinecek?.let { g ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { silinecek = null },
            title = { Yazi("Kayıt silinsin mi?", 17.sp, R2.yazi, FontWeight.SemiBold) },
            text = { Yazi((g.ad ?: Numara.guzel(g.numara)) + " ile görüşme kaydı silinecek. Geri alınamaz.", 14.sp, R2.alt, satir = 3) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { Onizleme.durdur(); Depo.gorusmeSil(g.dosya); silinecek = null }) { Yazi("Sil", 15.sp, Ik.kirmizi, FontWeight.SemiBold) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { silinecek = null }) { Yazi("Vazgeç", 15.sp, Ik.mavi, FontWeight.SemiBold) } }
        )
    }
}

@Composable
fun IosAnahtar(acik: Boolean, degis: (Boolean) -> Unit) {
    Box(
        Modifier.size(51.dp, 31.dp).clip(RoundedCornerShape(16.dp)).background(if (acik) Ik.yesil else Ik.kutu2).clickable { degis(!acik) }.padding(2.dp),
        contentAlignment = if (acik) Alignment.CenterEnd else Alignment.CenterStart
    ) { Box(Modifier.size(27.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White)) }
}
