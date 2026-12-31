package net.servisplus.arama

import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.CallLog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

object Zaman {
    private val saat = SimpleDateFormat("HH:mm", Veri.tr)
    private val gun = SimpleDateFormat("d MMMM", Veri.tr)
    private val tarih = SimpleDateFormat("d MMMM", Veri.tr)
    fun saat(z: Long): String = saat.format(Date(z))
    fun gunAdi(z: Long): String {
        val k = Calendar.getInstance(); val b = Calendar.getInstance().apply { timeInMillis = z }
        val bugun = k.get(Calendar.YEAR) == b.get(Calendar.YEAR) && k.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
        k.add(Calendar.DAY_OF_YEAR, -1)
        val dun = k.get(Calendar.YEAR) == b.get(Calendar.YEAR) && k.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
        return when { bugun -> "Bugün"; dun -> "Dün"; else -> gun.format(Date(z)) }
    }
    fun bugunMu(z: Long) = gunAdi(z) == "Bugün"
    fun bugunTarih(): String = tarih.format(Date())
    fun sure(sn: Long): String = when {
        sn <= 0 -> ""
        sn < 60 -> "$sn sn"
        else -> "${sn / 60} dk ${"%02d".format(sn % 60)} sn"
    }
}

@Composable
fun YonOku(tur: Int) {
    val (renk, giden) = when (tur) {
        CallLog.Calls.OUTGOING_TYPE -> R2.mavi to true
        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> R2.kirmizi to false
        else -> R2.yesil to false
    }
    androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
        val s = size.width / 18f
        val p = androidx.compose.ui.graphics.Path().apply {
            if (giden) { moveTo(5 * s, 13 * s); lineTo(13 * s, 5 * s); moveTo(7 * s, 5 * s); lineTo(13 * s, 5 * s); lineTo(13 * s, 11 * s) }
            else { moveTo(13 * s, 5 * s); lineTo(5 * s, 13 * s); moveTo(5 * s, 7 * s); lineTo(5 * s, 13 * s); lineTo(11 * s, 13 * s) }
        }
        drawPath(p, renk, style = androidx.compose.ui.graphics.drawscope.Stroke(2f * s, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

@Composable
fun HatRozet(sira: Int) {
    if (sira < 0) return
    val renk = if (sira == 0) R2.turuncuAcik else Color(0xFF7FAEFF)
    val yazi = if (sira == 0) R2.turuncuKoyu else R2.mavi
    Box(
        Modifier.size(20.dp, 16.dp).clip(RoundedCornerShape(4.dp)).background(renk.copy(alpha = 0.18f)).border(1.dp, renk, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) { Yazi("${sira + 1}", 10.sp, yazi, FontWeight.Bold) }
}

// ---------------------------------------------------------------- TUŞLAR
private val TUSLAR = listOf("1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TuslarEkrani(a: AnaEkran) {
    var numara by a.numaraGirisi
    val gecmis by a.gecmis
    val kisiler by a.kisiler
    val hatlar by a.hatlar
    var menuAcik by remember { mutableStateOf(false) }
    val ton = remember { try { ToneGenerator(AudioManager.STREAM_DTMF, 60) } catch (_: Exception) { null } }
    DisposableEffect(Unit) { onDispose { ton?.release() } }
    val bugun = gecmis.filter { Zaman.bugunMu(it.zaman) }
    val eslesen = remember(numara, kisiler) {
        val s = Numara.sade(numara)
        if (s.length < 3) null else kisiler.firstOrNull { Numara.sade(it.numara).contains(s) } ?: kisiler.firstOrNull { it.ad.lowercase(Veri.tr).contains(numara.lowercase(Veri.tr)) }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(R2.ust).statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Marka(boy = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Yazi("Bugün ${bugun.size} arama · ${bugun.count { it.cevapsiz }} cevapsız", 11.5.sp, R2.sisli, FontWeight.Medium)
                }
                if (Gorunum.yeni) TelesekreterDurumu(a)
                else Box {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { menuAcik = true }, contentAlignment = Alignment.Center) {
                        Row { repeat(3) { Box(Modifier.padding(1.5.dp).size(3.5.dp).clip(CircleShape).background(Color.White)) } }
                    }
                    DropdownMenu(expanded = menuAcik, onDismissRequest = { menuAcik = false }) {
                        listOf("menu" to "Telesekreter menüsü", "yazidan" to "Yazıdan ses oluştur", "hatlar" to "Hatlar ve engelleme", "kayitlar" to "Görüşme kayıtları", "kurulum" to "İzinler ve kurulum").forEach { (k, t) ->
                            DropdownMenuItem(text = { Yazi(t, 14.sp) }, onClick = { menuAcik = false; a.sayfa.value = k })
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            if (!a.kurulumTam.value) {
                Row(
                    Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(R2.turuncuDegrade)
                        .clickable { a.sayfa.value = "kurulum" }.padding(14.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Yazi("Kurulumu tamamla", 15.sp, Color.White, FontWeight.Bold)
                        Yazi(if (a.rolReddedildi.value) "Telefon izni kilitledi, nasıl açılacağını göster" else "Varsayılan arama uygulaması ve izinler", 12.sp, Color.White.copy(alpha = 0.9f))
                    }
                    CizgiIkon("ok", 22.dp, Color.White, 2f)
                }
                Spacer(Modifier.height(12.dp))
            }
            Kart(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Etiket("Son aramalar", modifier = Modifier.weight(1f))
                    Yazi("Tümü ›", 11.5.sp, R2.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { a.sekme.value = "gecmis" })
                }
                if (gecmis.isEmpty()) Yazi("Henüz arama yok", 13.sp, R2.alt, modifier = Modifier.padding(14.dp))
                gecmis.take(3).forEach { k ->
                    val ad = k.ad?.ifBlank { null }
                    Row(Modifier.fillMaxWidth().clickable { numara = k.numara }.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(ad, 26.dp)
                        Spacer(Modifier.width(10.dp))
                        Yazi(ad ?: Numara.guzel(k.numara), 13.5.sp, if (k.cevapsiz) R2.kirmizi else R2.yazi, FontWeight.SemiBold, if (ad == null) Mono else Plex, Modifier.weight(1f))
                        YonOku(k.tur); Spacer(Modifier.width(8.dp))
                        Yazi(Zaman.saat(k.zaman), 12.sp, R2.alt, FontWeight.Medium, Mono); Spacer(Modifier.width(8.dp))
                        HatRozet(Veri.hatSirasi(a, k.hesap))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(36.dp))
                Yazi(
                    if (numara.isEmpty()) "" else Numara.guzel(numara).let { if (it == "Gizli numara") numara else it },
                    30.sp, R2.yazi, FontWeight.Medium, Mono, Modifier.weight(1f).padding(horizontal = 4.dp), 1.sp
                )
                if (numara.isNotEmpty()) Box(
                    Modifier.size(36.dp).clip(CircleShape).combinedClickable(onClick = { numara = numara.dropLast(1) }, onLongClick = { numara = "" }),
                    contentAlignment = Alignment.Center
                ) { CizgiIkon("sil", 24.dp, R2.alt) }
            }
            Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
                if (eslesen != null) Row(Modifier.clickable { numara = eslesen.numara }, verticalAlignment = Alignment.CenterVertically) {
                    Avatar(eslesen.ad, 18.dp); Spacer(Modifier.width(6.dp))
                    Yazi("${eslesen.ad} · Rehberde", 12.sp, R2.mavi, FontWeight.SemiBold)
                } else if (numara.isNotEmpty() && Numara.sade(numara).length >= 7) Yazi("+ Rehbere ekle", 12.sp, R2.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { a.rehbereEkle(numara) })
            }
            Spacer(Modifier.height(6.dp))
            TUSLAR.chunked(3).forEach { satir ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    satir.forEach { (n, h) ->
                        Column(
                            Modifier.weight(1f).height(52.dp).shadow(4.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(R2.kart)
                                .combinedClickable(
                                    onClick = { numara += n; ton?.startTone(dtmfTon(n), 120) },
                                    onLongClick = { when (n) { "0" -> numara += "+"; "1" -> a.sayfa.value = "menu" } }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                        ) {
                            Yazi(n, if (n == "*" || n == "#") 24.sp else 26.sp, R2.yazi, FontWeight.Medium, Dar)
                            if (n == "1") Yazi("telesekreter", 7.5.sp, R2.turuncuKoyu, FontWeight.SemiBold)
                            else if (h.isNotEmpty()) Yazi(h, 8.5.sp, R2.alt, FontWeight.Medium, Mono, aralik = 1.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val liste = if (hatlar.isEmpty()) listOf<Hat?>(null) else hatlar
                liste.forEach { h ->
                    val kapali = h != null && Depo.hat(h.anahtar).kapali
                    Row(
                        Modifier.weight(1f).height(56.dp).shadow(if (kapali) 0.dp else 6.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp))
                            .then(if (kapali) Modifier.background(R2.kumCizgi) else Modifier.background(R2.yesilDegrade))
                            .clickable { a.ara(numara, h?.sira) }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (liste.size == 1) Arrangement.Center else Arrangement.Start
                    ) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) { CizgiIkon("tel", 18.dp, Color.White, 2f) }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Yazi(h?.baslik ?: "Ara", 15.sp, Color.White, FontWeight.Bold)
                            if (h != null) Yazi(if (kapali) "Aramalara kapalı" else h.ad, 11.5.sp, Color.White.copy(alpha = 0.85f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (hatlar.size > 1) {
                val t = when (val v = Depo.varsayilanHat) { "sor" -> "Her seferinde sor"; else -> hatlar.getOrNull(v.toIntOrNull() ?: 0)?.let { "${it.baslik} · ${it.ad}" } ?: "Her seferinde sor" }
                Yazi("Varsayılan hat: $t", 11.sp, R2.alt, modifier = Modifier.align(Alignment.CenterHorizontally).clickable { a.sayfa.value = "hatlar" })
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun dtmfTon(n: String) = when (n) {
    "1" -> ToneGenerator.TONE_DTMF_1; "2" -> ToneGenerator.TONE_DTMF_2; "3" -> ToneGenerator.TONE_DTMF_3
    "4" -> ToneGenerator.TONE_DTMF_4; "5" -> ToneGenerator.TONE_DTMF_5; "6" -> ToneGenerator.TONE_DTMF_6
    "7" -> ToneGenerator.TONE_DTMF_7; "8" -> ToneGenerator.TONE_DTMF_8; "9" -> ToneGenerator.TONE_DTMF_9
    "0" -> ToneGenerator.TONE_DTMF_0; "*" -> ToneGenerator.TONE_DTMF_S; else -> ToneGenerator.TONE_DTMF_P
}

// ---------------------------------------------------------------- GEÇMİŞ
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GecmisEkrani(a: AnaEkran) {
    val gecmis by a.gecmis
    var filtre by remember { mutableStateOf("tumu") }
    var secili by remember { mutableStateOf<AramaKaydi?>(null) }
    val izler = remember(Depo.surum.collectAsState().value) { Depo.calmaIzleri() }
    fun iz(k: AramaKaydi): String? {
        val s = Numara.sade(k.numara)
        return izler.firstOrNull { it.numara == s && it.zaman >= k.zaman - 5000 && it.zaman <= k.zaman + maxOf(k.sure, 60) * 1000 + 60000 }?.sesAd
    }
    val bugun = gecmis.filter { Zaman.bugunMu(it.zaman) }
    val liste = gecmis.filter {
        when (filtre) {
            "cevapsiz" -> it.cevapsiz
            "gelen" -> it.tur == CallLog.Calls.INCOMING_TYPE
            "giden" -> it.giden
            "ses" -> iz(it) != null
            else -> true
        }
    }
    Column(Modifier.fillMaxSize()) {
        UstAlan(ad("Arama geçmişi", "Son aramalar"), Zaman.bugunTarih()) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(R2.kartDegrade).padding(vertical = 12.dp)) {
                listOf(Triple("${bugun.size}", "arama bugün", Color.White), Triple("${bugun.count { it.cevapsiz }}", "cevapsız", Color(0xFFFF8A84)),
                    Triple("${izler.count { Zaman.bugunMu(it.zaman) }}", "ses çalındı", R2.turuncuAcik)).forEachIndexed { i, (n, t, r) ->
                    if (i > 0) Box(Modifier.width(1.dp).height(46.dp).background(Color.White.copy(alpha = 0.14f)))
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Yazi(n, 30.sp, r, FontWeight.SemiBold, Dar)
                        Yazi(t, 11.5.sp, R2.sisli, FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("tumu" to "Tümü", "cevapsiz" to "Cevapsız", "gelen" to "Gelen", "giden" to "Giden", "ses" to "Ses çalınan").forEach { (k, t) ->
                    Cip(t, filtre == k, koyuZemin = true) { filtre = k }
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
            if (liste.isEmpty()) item { Yazi("Bu listede arama yok", 14.sp, R2.alt, modifier = Modifier.padding(20.dp)) }
            val gruplar = liste.take(300).groupBy { Zaman.gunAdi(it.zaman) }
            gruplar.forEach { (gun, l) ->
                item(key = "g$gun") { Etiket(gun, modifier = Modifier.padding(start = 2.dp, top = 6.dp, bottom = 8.dp)) }
                item(key = "k$gun") {
                    Kart(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        l.forEachIndexed { i, k ->
                            val ad = k.ad?.ifBlank { null }
                            val etiket = iz(k)
                            Row(
                                Modifier.fillMaxWidth().combinedClickable(onClick = { a.ara(k.numara, Veri.hatSirasi(a, k.hesap).takeIf { it >= 0 }) }, onLongClick = { secili = k })
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Avatar(ad, 36.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Yazi(ad ?: Numara.guzel(k.numara), 14.5.sp, if (k.cevapsiz) R2.kirmizi else R2.yazi, FontWeight.SemiBold, if (ad == null) Mono else Plex)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        YonOku(k.tur); Spacer(Modifier.width(4.dp))
                                        Yazi(listOf(Zaman.saat(k.zaman), Zaman.sure(k.sure)).filter { it.isNotEmpty() }.joinToString(" · "), 12.sp, R2.alt, FontWeight.Medium)
                                        Spacer(Modifier.width(6.dp)); HatRozet(Veri.hatSirasi(a, k.hesap))
                                    }
                                    if (etiket != null) Row(
                                        Modifier.padding(top = 4.dp).clip(RoundedCornerShape(9.dp)).background(R2.turuncuZemin).padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) { CizgiIkon("oynat", 11.dp, R2.turuncuKoyu); Spacer(Modifier.width(4.dp)); Yazi("$etiket çalındı", 10.5.sp, R2.turuncuKoyu, FontWeight.SemiBold) }
                                }
                                Box(Modifier.size(30.dp).clip(CircleShape).background(R2.ton), contentAlignment = Alignment.Center) { CizgiIkon("tel", 17.dp, R2.murekkep) }
                            }
                            if (i < l.size - 1) Ayrac(64.dp)
                        }
                    }
                }
            }
        }
    }
    secili?.let { k ->
        val spamda = Numara.sade(k.numara) in Depo.spamListe()
        AlertDialog(
            onDismissRequest = { secili = null },
            title = { Yazi(k.ad ?: Numara.guzel(k.numara), 17.sp, R2.yazi, FontWeight.SemiBold) },
            text = {
                Column {
                    Secenek("Ara") { secili = null; a.ara(k.numara) }
                    if (k.ad == null) Secenek("Rehbere ekle") { secili = null; a.rehbereEkle(k.numara) }
                    if (spamda) Secenek("Engel listesinden çıkar") { Depo.spamCikar(k.numara); secili = null }
                    else {
                        Etiket("Engelle", modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            a.hatlar.value.forEach { h -> Cip(h.baslik, false) { Depo.engelEkle(listOf(k.numara), setOf(h.anahtar)); secili = null } }
                            Cip(if (a.hatlar.value.size > 1) "İki hatta" else "Engelle", false) { Depo.spamEkle(k.numara); secili = null }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { secili = null }) { Yazi("Kapat", 14.sp, R2.mavi, FontWeight.SemiBold) } }
        )
    }
}

@Composable
fun Secenek(t: String, renk: Color = R2.yazi, tik: () -> Unit) {
    Yazi(t, 15.sp, renk, FontWeight.Medium, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { tik() }.padding(vertical = 12.dp, horizontal = 4.dp))
}

// ---------------------------------------------------------------- REHBER
@Composable
fun RehberEkrani(a: AnaEkran) {
    val kisiler by a.kisiler
    var ara by remember { mutableStateOf("") }
    var sekme by remember { mutableStateOf("tumu") }
    val durum = rememberLazyListState()
    val alan = rememberCoroutineScope()
    val sik = remember(kisiler) {
        val y = kisiler.filter { it.yildiz }
        (y + kisiler.filter { !it.yildiz }.sortedByDescending { it.kez }).take(5)
    }
    val liste = remember(kisiler, ara, sekme) {
        val q = ara.trim().lowercase(Veri.tr); val qs = Numara.sade(ara)
        kisiler.filter { k ->
            (sekme == "tumu" || (sekme == "favori" && k.yildiz) || (sekme == "usta" && k.ad.lowercase(Veri.tr).contains("usta"))) &&
                (q.isEmpty() || k.ad.lowercase(Veri.tr).contains(q) || (qs.length >= 3 && Numara.sade(k.numara).contains(qs)))
        }
    }
    val gruplar = remember(liste) { liste.groupBy { Veri.basHarf(it.ad) } }
    val harfKonum = remember(gruplar, sik, ara) {
        val m = HashMap<String, Int>(); var i = if (ara.isEmpty() && sik.isNotEmpty()) 1 else 0
        gruplar.forEach { (h, l) -> m[h] = i; i += 1 + l.size }
        m
    }
    Column(Modifier.fillMaxSize()) {
        UstAlan(ad("Rehber", "Kişiler"), "${kisiler.size} kişi") {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).background(R2.kart).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                CizgiIkon("ara", 22.dp, R2.alt)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (ara.isEmpty()) Yazi("İsim ya da numara ara", 14.sp, Color(0xFF8B93A3), FontWeight.Medium)
                    BasicTextField(ara, { ara = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 14.sp, color = R2.yazi), modifier = Modifier.fillMaxWidth())
                }
                Box(Modifier.size(32.dp).clip(CircleShape).background(R2.ton).clickable { a.rehbereEkle("") }, contentAlignment = Alignment.Center) { CizgiIkon("arti", 22.dp, R2.murekkep, 2f) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("tumu" to "Tümü", "favori" to "Favoriler", "usta" to "Ustalar").forEach { (k, t) -> Cip(t, sekme == k, koyuZemin = true) { sekme = k } }
            }
        }
        Row(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = durum, contentPadding = PaddingValues(start = 20.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)) {
                if (ara.isEmpty() && sik.isNotEmpty()) item(key = "sik") {
                    Kart(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Etiket("Sık arananlar", modifier = Modifier.padding(start = 14.dp, top = 12.dp))
                        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceAround) {
                            sik.forEach { k ->
                                Column(Modifier.width(60.dp).clickable { a.ara(k.numara) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Avatar(k.ad, 44.dp)
                                    Spacer(Modifier.height(4.dp))
                                    Yazi(k.ad.split(" ").first(), 11.5.sp, R2.yazi, FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
                if (liste.isEmpty()) item { Yazi(if (kisiler.isEmpty()) "Rehber izni verilince kişiler burada görünür" else "Sonuç yok", 14.sp, R2.alt, modifier = Modifier.padding(16.dp)) }
                gruplar.forEach { (harf, l) ->
                    item(key = "h$harf") { Yazi(harf, 16.sp, R2.turuncu, FontWeight.SemiBold, Dar, Modifier.padding(start = 14.dp, top = 6.dp, bottom = 2.dp)) }
                    items(l, key = { "k" + it.id }) { k ->
                        Row(
                            Modifier.fillMaxWidth().background(R2.kart).clickable { a.ara(k.numara) }.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(k.ad, 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Yazi(k.ad, 14.5.sp, R2.yazi, FontWeight.SemiBold)
                                Yazi(Numara.guzel(k.numara), 12.sp, R2.alt, FontWeight.Medium, Mono)
                            }
                            Box(Modifier.size(30.dp).clip(CircleShape).background(R2.yesilZemin), contentAlignment = Alignment.Center) { CizgiIkon("tel", 17.dp, R2.yesil) }
                        }
                    }
                }
            }
            Column(Modifier.width(22.dp).fillMaxHeight().padding(vertical = 14.dp), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                Veri.harfler.forEach { h ->
                    val var_ = harfKonum.containsKey(h)
                    Text(h, color = if (var_) R2.murekkep else Color(0xFF9AA2B1), fontSize = 9.sp, fontFamily = Plex, fontWeight = if (var_) FontWeight.SemiBold else FontWeight.Medium, textAlign = TextAlign.Center,
                        modifier = Modifier.clickable { harfKonum[h]?.let { alan.launch { durum.scrollToItem(it) } } })
                }
            }
        }
    }
}

@Composable
private fun Text(t: String, color: Color, fontSize: androidx.compose.ui.unit.TextUnit, fontFamily: androidx.compose.ui.text.font.FontFamily, fontWeight: FontWeight, textAlign: TextAlign, modifier: Modifier) =
    androidx.compose.material3.Text(t, modifier, color = color, fontSize = fontSize, fontFamily = fontFamily, fontWeight = fontWeight, textAlign = textAlign)
