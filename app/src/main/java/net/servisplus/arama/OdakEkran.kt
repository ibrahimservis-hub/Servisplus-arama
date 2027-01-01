package net.servisplus.arama

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar

/** Alttan kayarak görünür/gizlenir (seçim modunda sekme çubuğu). */
@Composable
fun AsagidanGorunur(gorunur: Boolean, modifier: Modifier, icerik: @Composable () -> Unit) {
    AnimatedVisibility(gorunur, modifier, enter = slideInVertically(tween(260)) { it } + fadeIn(), exit = slideOutVertically(tween(220)) { it } + fadeOut()) { icerik() }
}

/** 1.21: Odak ekranları (onaylı taslak odak-v2/). */
object OdakSayfa {
    val acik = mutableStateOf(false)
    val secili = mutableStateOf<String?>(null)
    fun ac(id: String? = null) { secili.value = id; acik.value = true }
}

fun odakRenkleri(r: String): List<Color> = when (r) {
    "ind" -> listOf(Color(0xFF8E8CFF), Color(0xFF4A47D1))
    "teal" -> listOf(Color(0xFF64D2FF), Color(0xFF1479B8))
    "mor" -> listOf(Color(0xFFD98BFF), Color(0xFF8A35CC))
    "tur" -> listOf(Color(0xFFFFC15A), Color(0xFFE06C00))
    "yes" -> listOf(Color(0xFF5EE07A), Color(0xFF1C9A3A))
    "pembe" -> listOf(Color(0xFFFF8FB1), Color(0xFFD6336C))
    "kirmizi" -> listOf(Color(0xFFFF7A6E), Color(0xFFD0302A))
    else -> listOf(Color(0xFFB0B0B6), Color(0xFF6C6C72))
}
fun odakFirca(r: String) = Brush.linearGradient(odakRenkleri(r))
fun odakAna(r: String) = Color(OdakYonet.renk(r))
fun odakAcik(r: String): Color = if (Mod.koyu) when (r) {
    "ind" -> Color(0xFFB3B1FF); "teal" -> Color(0xFF9FDDF7); "mor" -> Color(0xFFE3B3FF); "tur" -> Color(0xFFFFD08A)
    "yes" -> Color(0xFF9AF0AE); "pembe" -> Color(0xFFFFB3C8); "kirmizi" -> Color(0xFFFFB0A8); else -> Color(0xFFC7C7CC)
} else odakRenkleri(r)[1]

private val parlak = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0f)))

@Composable
fun OdakRozet(renk: String, simge: String, boy: Dp, kose: Float = 0.28f) {
    Box(Modifier.size(boy).clip(RoundedCornerShape(boy * kose)).background(odakFirca(renk)), contentAlignment = Alignment.Center) {
        Box(Modifier.matchParentSize().background(parlak))
        CizgiIkon(simge, boy * 0.56f, Color.White, 2.2f)
    }
}

private fun Modifier.kart(r: Dp = 20.dp) = this.clip(RoundedCornerShape(r)).background(Ik.kutu).border(0.6.dp, Ik.kutuCizgi, RoundedCornerShape(r))

@Composable
private fun Yigin(adlar: List<String>, boy: Dp, halka: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(-(boy * 0.32f))) {
        adlar.take(4).forEach { ad -> Box(Modifier.size(boy + 4.dp).clip(CircleShape).background(halka), contentAlignment = Alignment.Center) { IosAvatar(ad, boy) } }
    }
}

@Composable
private fun OdakUst(a: AnaEkran, baslik: String = "", sag: String? = null, sagTik: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp).height(52.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Ik.kutu).semantics { contentDescription = "Geri" }.clickable { a.geri() }, contentAlignment = Alignment.Center) { CizgiIkon("geri", 22.dp, Ik.yazi, 2f) }
        }
        Yazi(baslik, 17.sp, Ik.yazi, FontWeight.SemiBold)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (sag != null) Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Ik.kutu).clickable { sagTik() }.padding(horizontal = 16.dp, vertical = 8.dp)) { Yazi(sag, 16.sp, Ik.mavi, FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun Baslik(t: String, sag: String? = null, sagTik: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Yazi(t, 20.sp, Ik.yazi, FontWeight.Bold, modifier = Modifier.weight(1f))
        if (sag != null) Yazi(sag, 15.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { sagTik() }.padding(4.dp))
    }
}

@Composable
private fun simdiDurumu(): Long {
    var simdi by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(20_000); simdi = System.currentTimeMillis() } }
    return simdi
}

private fun kalanYazi(ms: Long): String {
    val dk = (ms / 60_000).coerceAtLeast(0)
    return if (dk >= 60) "${dk / 60} sa ${dk % 60} dk kaldı" else "$dk dk kaldı"
}

// ================================================================ ODAK LİSTESİ
@Composable
fun OdakListe(a: AnaEkran) {
    val c = LocalContext.current
    OdakDepo.surum.collectAsState().value
    val simdi = simdiDurumu()
    val acik = remember(OdakDepo.surum.value, simdi) { OdakYonet.acik(c, simdi) }
    val odaklar = remember(OdakDepo.surum.value) { OdakDepo.odaklar() }
    Column(Modifier.fillMaxSize().background(Ik.zemin)) {
        OdakUst(a)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) {
            Yazi("Odak", 34.sp, Ik.yazi, FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            Yazi("Kimin arayabileceğini sen belirle", 14.sp, Ik.alt, modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 16.dp))
            if (acik != null) AcikKahraman(acik, simdi, { OdakYonet.kapat(c) }) { a.git("odak:" + acik.odak.id) }
            else KapaliKahraman { OdakSayfa.ac() }
            Baslik("Odaklarım")
            val satirlar = odaklar.chunked(2)
            satirlar.forEach { ikili ->
                Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ikili.forEach { o -> OdakKarti(o, acik?.odak?.id == o.id, Modifier.weight(1f)) { a.git("odak:" + o.id) } }
                    if (ikili.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            // Yeni odak
            val cz = Ik.cizgi
            Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(58.dp).clip(RoundedCornerShape(18.dp))
                    .drawBehind { drawRoundRect(cz, style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())) }
                    .clickable { a.git("odak_yeni") }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(Ik.mavi), contentAlignment = Alignment.Center) { CizgiIkon("arti", 16.dp, Color.White, 2.6f) }
                Spacer(Modifier.width(12.dp))
                Yazi("Yeni Odak oluştur", 16.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Yazi("Okul, Spor, Namaz…", 12.5.sp, Ik.alt)
            }
            Baslik("Bugünün planı")
            GunPlani(odaklar, acik, simdi)
            Yazi("AYARLAR", 12.5.sp, Ik.alt, FontWeight.Medium, modifier = Modifier.padding(start = 32.dp, top = 24.dp, bottom = 8.dp))
            Column(Modifier.padding(horizontal = 16.dp).kart(14.dp)) {
                AyarSatiri("canta", Color(0xFF32ADE6), "Kontrol paneli düğmesi") {
                    Yazi(if (OdakDepo.kutucukEkli) "Eklendi" else "Ekle", 15.sp, if (OdakDepo.kutucukEkli) Ik.yesil else Ik.mavi, FontWeight.Medium)
                    Spacer(Modifier.width(4.dp)); CizgiIkon("ileri", 16.dp, Ik.ipucu, 2.2f)
                }
                Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(0.7.dp).background(Ik.kutuCizgi))
                AyarSatiri("mesaj", Color(0xFF30D158), "Odak bitince özet göster", tik = { OdakDepo.ozetGoster = !OdakDepo.ozetGoster }) {
                    IosAnahtar(OdakDepo.ozetGoster) { OdakDepo.ozetGoster = it }
                }
            }
            Yazi(
                if (OdakDepo.kutucukEkli) "Kontrol panelinde Odak düğmesine dokun: aç/kapat. Basılı tut: odak ve süre seç."
                else "Düğmeyi eklersen odağı telefonun kontrol panelinden açıp kapatabilirsin.",
                12.5.sp, Ik.alt, satir = 3, modifier = Modifier.padding(start = 32.dp, end = 24.dp, top = 8.dp)
            )
        }
    }
}

@Composable
private fun AyarSatiri(ikon: String, renk: Color, t: String, tik: (() -> Unit)? = null, sag: @Composable RowScope.() -> Unit) {
    val a = LocalContext.current as? AnaEkran
    Row(
        Modifier.fillMaxWidth().clickable {
            if (tik != null) tik() else if (a != null) OdakYonet.kutucukEkleSor(a) { ok -> if (!ok && !OdakDepo.kutucukEkli) android.widget.Toast.makeText(a, "Kontrol panelini aşağı çek, kalem simgesine dokun ve Odak düğmesini sürükleyip ekle.", android.widget.Toast.LENGTH_LONG).show() }
        }.padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Ik.kutu2), contentAlignment = Alignment.Center) { CizgiIkon(ikon, 19.dp, renk, 2f) }
        Spacer(Modifier.width(14.dp))
        Yazi(t, 15.5.sp, Ik.yazi, modifier = Modifier.weight(1f))
        sag()
    }
}

@Composable
private fun AcikKahraman(acik: OdakYonet.Acik, simdi: Long, kapat: () -> Unit, tik: () -> Unit) {
    val o = acik.odak
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(odakFirca(o.renk)).clickable { tik() }) {
        Box(Modifier.matchParentSize().background(parlak))
        Box(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 10.dp)) { CizgiIkon(o.simge, 104.dp, Color.White.copy(alpha = 0.16f), 3f) }
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.clip(RoundedCornerShape(11.dp)).background(Color.Black.copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF7CFFA0))); Spacer(Modifier.width(6.dp))
                Yazi("ŞU AN AÇIK", 10.5.sp, Color.White, FontWeight.Bold, aralik = 0.8.sp)
            }
            Spacer(Modifier.height(12.dp))
            Yazi(o.ad, 34.sp, Color.White, FontWeight.Bold)
            val bas = OdakDepo.oturumBas
            Yazi(OdakYonet.bitisYazi(acik) + if (acik.bitis > 0) " · " + kalanYazi(acik.bitis - simdi) else "", 14.sp, Color.White.copy(alpha = 0.92f), FontWeight.Medium)
            if (acik.bitis > 0 && bas in 1 until acik.bitis) {
                val oran = ((simdi - bas).toFloat() / (acik.bitis - bas)).coerceIn(0.02f, 1f)
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.Black.copy(alpha = 0.22f))) {
                    Box(Modifier.fillMaxWidth(oran).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Color.White))
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (o.kisiler.isNotEmpty()) { Yigin(o.kisiler.map { it.ad }, 26.dp, odakRenkleri(o.renk)[1]); Spacer(Modifier.width(8.dp)) }
                Yazi(OdakYonet.izinYazi(o), 13.sp, Color.White, FontWeight.SemiBold, modifier = Modifier.weight(1f), satir = 2)
                Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.25f)).clickable { kapat() }.padding(horizontal = 18.dp, vertical = 8.dp)) { Yazi("Kapat", 14.sp, Color.White, FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun KapaliKahraman(ac: () -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(24.dp).clickable { ac() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Ik.kutu2), contentAlignment = Alignment.Center) { CizgiIkon("ay", 26.dp, Ik.alt) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Yazi("Odak kapalı", 18.sp, Ik.yazi, FontWeight.Bold)
            Yazi("Bütün aramalar normal çalıyor", 13.sp, Ik.alt)
        }
        Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Ik.mavi).padding(horizontal = 16.dp, vertical = 9.dp)) { Yazi("Odak aç", 14.sp, Color.White, FontWeight.SemiBold) }
    }
}

private fun zamanYazisi(o: Odak): String? {
    val z = o.zamanlar.firstOrNull { it.acik } ?: return null
    val gun = when (z.gunler) { 0b1111111 -> "Her gün"; 0b0011111 -> "Hafta içi"; 0b1100000 -> "Hafta sonu"; else -> "Seçili günler" }
    return "$gun ${dk(z.bas)}"
}
fun dk(d: Int) = "%02d:%02d".format(d / 60, d % 60)

@Composable
private fun OdakKarti(o: Odak, acik: Boolean, modifier: Modifier, tik: () -> Unit) {
    Box(modifier.height(136.dp).kart(20.dp).then(if (acik) Modifier.border(2.dp, odakAna(o.renk), RoundedCornerShape(20.dp)) else Modifier).clickable { tik() }) {
        Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(odakRenkleri(o.renk)[0].copy(alpha = 0.22f), Color.Transparent))))
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                OdakRozet(o.renk, o.simge, 40.dp)
                Spacer(Modifier.weight(1f))
                if (o.kisiler.isNotEmpty()) Yigin(o.kisiler.map { it.ad }.take(3), 20.dp, Ik.kutu)
            }
            Spacer(Modifier.weight(1f))
            Yazi(o.ad, 16.5.sp, Ik.yazi, FontWeight.Bold)
            Yazi(if (acik) "Açık" else zamanYazisi(o) ?: "Kapalı", 12.5.sp, odakAcik(o.renk), FontWeight.SemiBold)
            Yazi(OdakYonet.izinYazi(o), 12.sp, Ik.alt)
        }
    }
}

@Composable
private fun GunPlani(odaklar: List<Odak>, acik: OdakYonet.Acik?, simdi: Long) {
    val cal = Calendar.getInstance().apply { timeInMillis = simdi }
    val bugun = OdakYonet.gun(cal); val dun = (bugun + 6) % 7
    data class Par(val renk: String, val bas: Int, val bit: Int)
    val parcalar = mutableListOf<Par>(); val etiketler = mutableListOf<Pair<Odak, OdakZaman>>()
    odaklar.forEach { o -> o.zamanlar.filter { it.acik }.forEach { z ->
        if (z.bas < z.bit) { if (z.gunVar(bugun)) { parcalar.add(Par(o.renk, z.bas, z.bit)); etiketler.add(o to z) } }
        else if (z.bas > z.bit) {
            if (z.gunVar(dun)) parcalar.add(Par(o.renk, 0, z.bit))
            if (z.gunVar(bugun)) { parcalar.add(Par(o.renk, z.bas, 1440)); etiketler.add(o to z) }
        }
    } }
    if (acik != null && !acik.zamanla) {
        val bas = OdakDepo.oturumBas.takeIf { it > 0 }?.let { Calendar.getInstance().apply { timeInMillis = it }.let { k -> OdakYonet.simdikiDakika(k) } } ?: OdakYonet.simdikiDakika(cal)
        val bit = if (acik.bitis == 0L) 1440 else Calendar.getInstance().apply { timeInMillis = acik.bitis }.let { OdakYonet.simdikiDakika(it) }.let { if (it < bas) 1440 else it }
        parcalar.add(Par(acik.odak.renk, bas, maxOf(bit, bas + 10)))
    }
    val simdiDk = OdakYonet.simdikiDakika(cal)
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(20.dp).padding(16.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(44.dp)) {
            val w = maxWidth
            Box(Modifier.align(Alignment.BottomStart).padding(bottom = 4.dp).fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(Ik.kutu2))
            parcalar.forEach { p ->
                Box(Modifier.align(Alignment.BottomStart).padding(bottom = 4.dp).offset(x = w * (p.bas / 1440f)).width(w * ((p.bit - p.bas) / 1440f)).height(14.dp).clip(RoundedCornerShape(7.dp)).background(odakFirca(p.renk)))
            }
            val x = w * (simdiDk / 1440f)
            Box(Modifier.offset(x = x - 18.dp).width(36.dp), contentAlignment = Alignment.Center) { Yazi("şimdi", 11.sp, Ik.yazi, FontWeight.SemiBold) }
            Box(Modifier.align(Alignment.BottomStart).offset(x = x - 1.dp).width(2.dp).height(28.dp).background(Ik.yazi))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            listOf("00", "06", "12", "18", "24").forEachIndexed { i, t ->
                Yazi(t, 10.5.sp, Ik.alt, FontWeight.Medium)
                if (i < 4) Spacer(Modifier.weight(1f))
            }
        }
        if (etiketler.isEmpty()) Yazi("Bugün kendiliğinden açılacak odak yok. Odağın sayfasından saat ekleyebilirsin.", 12.5.sp, Ik.alt, satir = 2, modifier = Modifier.padding(top = 10.dp))
        else Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            etiketler.forEach { (o, z) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OdakRozet(o.renk, o.simge, 20.dp, 0.3f); Spacer(Modifier.width(6.dp))
                    Yazi("${o.ad} ${dk(z.bas)}–${dk(z.bit)}", 12.5.sp, Ik.yazi, FontWeight.Medium)
                }
            }
        }
    }
}

// ================================================================ ODAK AYARI
@Composable
fun OdakDetay(a: AnaEkran, id: String) {
    val c = LocalContext.current
    OdakDepo.surum.collectAsState().value
    val o = remember(OdakDepo.surum.value) { OdakDepo.odak(id) }
    if (o == null) { LaunchedEffect(Unit) { a.geri() }; return }
    val simdi = simdiDurumu()
    val acik = remember(OdakDepo.surum.value, simdi) { OdakYonet.acik(c, simdi) }
    val buAcik = acik?.odak?.id == o.id
    var silSor by remember { mutableStateOf(false) }
    var mesajDuzen by remember { mutableStateOf(false) }
    var mesajMetni by remember(o.mesajYazi) { mutableStateOf(o.mesajYazi) }
    fun yaz(y: Odak) { OdakDepo.kaydet(y); OdakYonet.guncelle(c) }
    val kaydirma = rememberScrollState()
    Box(Modifier.fillMaxSize().background(Ik.zemin)) {
    Column(Modifier.fillMaxSize().verticalScroll(kaydirma)) {
        // Başlık
        Box(Modifier.fillMaxWidth().background(odakFirca(o.renk))) {
            Box(Modifier.matchParentSize().background(parlak))
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(70.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Ik.zemin))))
            Column(Modifier.fillMaxWidth().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.3f)).semantics { contentDescription = "Geri" }.clickable { a.geri() }, contentAlignment = Alignment.Center) { CizgiIkon("geri", 22.dp, Color.White, 2.2f) }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(alpha = 0.3f)).clickable { a.git("odak_yeni:" + o.id) }.padding(horizontal = 14.dp, vertical = 8.dp)) { Yazi("Düzenle", 14.sp, Color.White, FontWeight.SemiBold) }
                }
                Box(Modifier.size(96.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) { CizgiIkon(o.simge, 52.dp, Color.White, 2.4f) }
                Spacer(Modifier.height(12.dp))
                Yazi(o.ad, 32.sp, Color.White, FontWeight.Bold)
                if (o.aciklama.isNotBlank()) Yazi(o.aciklama, 14.sp, Color.White.copy(alpha = 0.9f), FontWeight.Medium, satir = 2, modifier = Modifier.padding(horizontal = 24.dp))
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(alpha = 0.32f))
                        .semantics { contentDescription = if (buAcik) "Odağı kapat" else "Odağı aç" }
                        .clickable { if (buAcik) OdakYonet.kapat(c) else OdakSayfa.ac(o.id) }.padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(if (buAcik) Color(0xFF7CFFA0) else Color.White.copy(alpha = 0.5f)))
                    Spacer(Modifier.width(8.dp))
                    Yazi(if (buAcik && acik != null) "Açık · " + OdakYonet.bitisYazi(acik) else "Kapalı · Açmak için dokun", 14.sp, Color.White, FontWeight.SemiBold)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        // Sayılar
        val gunSay = o.zamanlar.filter { it.acik }.fold(0) { acc, z -> acc or z.gunler }.let { Integer.bitCount(it) }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                (if (o.izin == "secili") "${o.kisiler.size}" else when (o.izin) { "favori" -> "★"; "rehber" -> "Rehber"; "herkes" -> "Herkes"; else -> "0" }) to (if (o.izin == "secili") "kişi izinli" else "arayabilir"),
                "${OdakYonet.bugunReddedilen(o.id)}" to "bugün reddedildi",
                (if (gunSay == 0) "—" else "$gunSay") to (if (gunSay == 0) "plan yok" else "gün otomatik")
            ).forEach { (n, t) ->
                Column(Modifier.weight(1f).height(82.dp).kart(18.dp).padding(horizontal = 12.dp, vertical = 12.dp)) { Yazi(n, 22.sp, Ik.yazi, FontWeight.Bold); Yazi(t, 12.sp, Ik.alt, FontWeight.Medium, satir = 2) }
            }
        }
        // Kişiler
        Baslik("Arayabilecek kişiler", "Tümü") { a.git("odak_kisi:" + o.id) }
        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(20.dp).padding(vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                o.kisiler.forEach { k ->
                    Column(Modifier.width(66.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            IosAvatar(k.ad, 52.dp)
                            Box(Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(Ik.kutu2).semantics { contentDescription = k.ad + " çıkar" }
                                .clickable { yaz(o.copy(kisiler = o.kisiler.filter { it.id != k.id || it.ad != k.ad })) }, contentAlignment = Alignment.Center) {
                                Box(Modifier.size(9.dp, 2.dp).background(Ik.yazi))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Yazi(k.ad.split(" ").first(), 13.sp, Ik.yazi, FontWeight.SemiBold)
                    }
                }
                Column(Modifier.width(66.dp).clickable { a.git("odak_kisi:" + o.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Ik.kutu2), contentAlignment = Alignment.Center) { CizgiIkon("arti", 24.dp, Ik.mavi, 2.4f) }
                    Spacer(Modifier.height(6.dp))
                    Yazi("Ekle", 13.sp, Ik.mavi, FontWeight.SemiBold)
                }
            }
            Box(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 10.dp).fillMaxWidth().height(0.7.dp).background(Ik.kutuCizgi))
            Yazi("Aramalara izin ver", 13.5.sp, Ik.alt, FontWeight.Medium, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("secili" to "Seçtiklerim", "favori" to "Favoriler", "rehber" to "Rehber", "herkes" to "Herkes").forEach { (k, t) ->
                    val on = o.izin == k
                    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) odakAna(o.renk) else Ik.kutu2).clickable { yaz(o.copy(izin = k)) }.padding(horizontal = 14.dp, vertical = 7.dp)) {
                        Yazi(t, 13.sp, if (on) Color.White else Ik.yazi, FontWeight.SemiBold)
                    }
                }
            }
            Yazi(when (o.izin) {
                "secili" -> if (o.kisiler.isEmpty()) "Şu an kimse arayamaz. Ekle'ye dokunup kişi seç." else "Yalnız yukarıdaki kişiler arayabilir."
                "favori" -> "Favorilerin ve yukarıdaki kişiler arayabilir."
                "rehber" -> "Rehberindeki herkes arayabilir, tanımadığın numaralar reddedilir."
                else -> "Herkes arayabilir, odak yalnız görünür."
            }, 12.5.sp, Ik.alt, satir = 2, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp))
        }
        // Tekrar eden
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().kart(20.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x33FF9F0A)), contentAlignment = Alignment.Center) { CizgiIkon("tekrar", 20.dp, Color(0xFFFF9F0A), 2f) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Yazi("Tekrar eden aramalar", 15.5.sp, Ik.yazi, FontWeight.SemiBold)
                Yazi("3 dk içinde ikinci kez ararsa çalar", 12.5.sp, Ik.alt)
            }
            IosAnahtar(o.tekrar) { yaz(o.copy(tekrar = it)) }
        }
        // Diğer arayanlar
        Baslik("Diğer arayanlar")
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple("reddet", "Reddet", "Hemen kapanır, cevapsız görünür"), Triple("sessiz", "Sessize al", "Çalmaz ve ekrana gelmez, arayan bekler")).forEach { (k, t, alt) ->
                val on = o.davranis == k
                Column(Modifier.weight(1f).height(124.dp).kart(20.dp).then(if (on) Modifier.border(2.dp, odakAna(o.renk), RoundedCornerShape(20.dp)) else Modifier).clickable { yaz(o.copy(davranis = k)) }.padding(14.dp)) {
                    Row {
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(if (on) odakAna(o.renk) else Ik.kutu2), contentAlignment = Alignment.Center) { CizgiIkon(if (k == "reddet") "yasak" else "zil_kapali", 20.dp, if (on) Color.White else Ik.yazi, 2f) }
                        Spacer(Modifier.weight(1f))
                        SecimDairesi(on)
                    }
                    Spacer(Modifier.weight(1f))
                    Yazi(t, 16.sp, Ik.yazi, FontWeight.Bold)
                    Yazi(alt, 12.sp, Ik.alt, satir = 2)
                }
            }
        }
        // Otomatik mesaj
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().kart(20.dp).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Yazi("Otomatik mesaj", 15.5.sp, Ik.yazi, FontWeight.SemiBold)
                    Yazi(if (o.davranis == "reddet") "Reddedilen arayan bunu kısa mesajla alır" else "Yalnız Reddet seçiliyken gider", 12.5.sp, Ik.alt)
                }
                IosAnahtar(o.mesaj) { yaz(o.copy(mesaj = it)) }
            }
            if (o.mesaj) {
                Spacer(Modifier.height(12.dp))
                if (mesajDuzen) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ik.kutu2).padding(14.dp)) {
                        BasicTextField(mesajMetni, { mesajMetni = it.take(160) }, textStyle = TextStyle(fontFamily = Plex, fontSize = 15.sp, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth())
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                        Yazi("Kaydet", 14.sp, Ik.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { yaz(o.copy(mesajYazi = mesajMetni.trim().ifEmpty { o.mesajYazi })); mesajDuzen = false }.padding(6.dp))
                    }
                } else {
                    Box(Modifier.fillMaxWidth(0.86f).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp)).background(Ik.kutu2).padding(horizontal = 14.dp, vertical = 11.dp)) {
                        Yazi(o.mesajYazi, 14.5.sp, Ik.yazi, satir = 4)
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                        Yazi("Düzenle", 13.sp, Ik.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { mesajDuzen = true }.padding(6.dp))
                    }
                }
            }
        }
        // Hatlar
        val hatlar = a.hatlar.value
        if (hatlar.size > 1) {
            Baslik("Hangi hatta")
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                hatlar.forEach { h ->
                    val on = o.hatlar.isEmpty() || h.sira in o.hatlar
                    Row(Modifier.weight(1f).kart(18.dp).then(if (on) Modifier.border(1.6.dp, odakAna(o.renk), RoundedCornerShape(18.dp)) else Modifier)
                        .clickable {
                            val simdiki = if (o.hatlar.isEmpty()) hatlar.map { it.sira }.toSet() else o.hatlar
                            val yeni = if (h.sira in simdiki) simdiki - h.sira else simdiki + h.sira
                            if (yeni.isNotEmpty()) yaz(o.copy(hatlar = if (yeni.size == hatlar.size) emptySet() else yeni))
                        }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp, 30.dp).clip(RoundedCornerShape(6.dp)).background(if (h.sira == 0) Color(0xFF2A6FD6) else Color(0xFFE2B33A)), contentAlignment = Alignment.Center) { Yazi("${h.sira + 1}", 13.sp, Color.White, FontWeight.Bold) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Yazi(h.baslik, 15.sp, Ik.yazi, FontWeight.SemiBold); Yazi(h.ad, 12.sp, Ik.alt) }
                        SecimDairesi(on)
                    }
                }
            }
        }
        // Zamanlama
        Baslik("Kendiliğinden açılsın")
        o.zamanlar.forEachIndexed { i, z ->
            fun zYaz(y: OdakZaman) { yaz(o.copy(zamanlar = o.zamanlar.toMutableList().also { it[i] = y })) }
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp).fillMaxWidth().kart(20.dp).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Yazi(dk(z.bas), 30.sp, if (z.acik) Ik.yazi else Ik.alt, FontWeight.Bold, modifier = Modifier.clickable {
                        android.app.TimePickerDialog(c, { _, h, m -> zYaz(z.copy(bas = h * 60 + m)) }, z.bas / 60, z.bas % 60, true).show()
                    })
                    CizgiIkon("ileri", 20.dp, Ik.alt, 2.2f)
                    Yazi(dk(z.bit), 30.sp, if (z.acik) Ik.yazi else Ik.alt, FontWeight.Bold, modifier = Modifier.clickable {
                        android.app.TimePickerDialog(c, { _, h, m -> zYaz(z.copy(bit = h * 60 + m)) }, z.bit / 60, z.bit % 60, true).show()
                    })
                    Spacer(Modifier.weight(1f))
                    IosAnahtar(z.acik) { zYaz(z.copy(acik = it)) }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("P", "S", "Ç", "P", "C", "C", "P").forEachIndexed { g, h ->
                        val on = z.gunVar(g)
                        Box(Modifier.size(34.dp).clip(CircleShape).background(if (on) odakAna(o.renk) else Ik.kutu2).clickable { zYaz(z.copy(gunler = z.gunler xor (1 shl g))) }, contentAlignment = Alignment.Center) {
                            Yazi(h, 13.sp, if (on) Color.White else Ik.alt, FontWeight.Bold)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Yazi(if (z.acik) "Her seçili gün ${dk(z.bas)}'da açılır, ${dk(z.bit)}'da kapanır" else "Kapalı", 12.5.sp, Ik.alt, modifier = Modifier.weight(1f))
                    Yazi("Sil", 13.sp, Ik.kirmizi, FontWeight.SemiBold, modifier = Modifier.clickable { yaz(o.copy(zamanlar = o.zamanlar.filterIndexed { j, _ -> j != i })) }.padding(6.dp))
                }
            }
        }
        Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(18.dp).clickable { yaz(o.copy(zamanlar = o.zamanlar + OdakZaman(9 * 60, 18 * 60, 0b0011111, true))) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CizgiIkon("arti", 20.dp, Ik.mavi, 2.4f); Spacer(Modifier.width(10.dp)); Yazi("Zamanlama ekle", 15.sp, Ik.mavi, FontWeight.SemiBold)
        }
        Spacer(Modifier.height(26.dp))
        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(14.dp).clickable { silSor = true }.padding(15.dp), contentAlignment = Alignment.Center) { Yazi("Odağı Sil", 16.sp, Ik.kirmizi, FontWeight.Medium) }
        Spacer(Modifier.height(40.dp).navigationBarsPadding())
    }
    // Kaydırınca içerik saatin altına girmesin
    val perde = (kaydirma.value / 400f).coerceIn(0f, 1f)
    if (perde > 0f) Box(Modifier.fillMaxWidth().background(Ik.zemin.copy(alpha = 0.94f * perde)).statusBarsPadding())
    }
    if (silSor) OnayPenceresi("${o.ad} odağı silinsin mi?", "Bu odağın ayarları ve zamanlamaları silinecek.", "Sil", { silSor = false }) {
        silSor = false; if (buAcik) OdakYonet.kapat(c); OdakDepo.sil(o.id); OdakYonet.guncelle(c); a.geri()
    }
}

// ================================================================ İZİNLİ KİŞİLER
@Composable
fun OdakKisiSec(a: AnaEkran, id: String) {
    val c = LocalContext.current
    val o = remember { OdakDepo.odak(id) } ?: run { LaunchedEffect(Unit) { a.geri() }; return }
    val secili = remember { mutableStateListOf<OdakKisi>().apply { addAll(o.kisiler) } }
    var ara by remember { mutableStateOf("") }
    val kisiler = a.kisiler.value
    val gecmis = a.gecmis.value
    fun kisiDen(k: Kisi) = OdakKisi(k.id, k.ad, listOf(k.numara))
    fun seciliMi(k: Kisi) = secili.any { it.id == k.id && k.id != 0L || Numara.sade(it.numaralar.firstOrNull()) == Numara.sade(k.numara) }
    fun degistir(k: Kisi) { if (seciliMi(k)) secili.removeAll { it.id == k.id && k.id != 0L || Numara.sade(it.numaralar.firstOrNull()) == Numara.sade(k.numara) } else secili.add(kisiDen(k)) }
    val sikliklar = remember(gecmis) {
        val sinir = System.currentTimeMillis() - 7L * 86_400_000
        gecmis.filter { it.zaman >= sinir }.groupingBy { Numara.sade(it.numara) }.eachCount()
    }
    val oneriler = remember(kisiler, sikliklar) { kisiler.filter { (sikliklar[Numara.sade(it.numara)] ?: 0) > 0 }.sortedByDescending { sikliklar[Numara.sade(it.numara)] ?: 0 }.take(4) }
    val sonArayanlar = remember(gecmis, kisiler) { gecmis.mapNotNull { g -> kisiler.firstOrNull { Numara.sade(it.numara) == Numara.sade(g.numara) } }.distinctBy { it.id }.take(5) }
    val liste = remember(kisiler, ara) { val s = ara.trim().lowercase(Veri.tr); kisiler.filter { s.isEmpty() || it.ad.lowercase(Veri.tr).contains(s) || Numara.sade(it.numara).contains(Numara.sade(s).ifEmpty { "\u0000" }) }.distinctBy { it.id } }
    BackHandler { a.geri() }
    Column(Modifier.fillMaxSize().background(Ik.zemin)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp).height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            Yazi("İptal", 17.sp, Ik.mavi, modifier = Modifier.clickable { a.geri() }.padding(8.dp))
            Spacer(Modifier.weight(1f)); Yazi("İzinli kişiler", 17.sp, Ik.yazi, FontWeight.SemiBold); Spacer(Modifier.weight(1f))
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Ik.kutu).clickable {
                OdakDepo.kaydet(o.copy(kisiler = secili.toList(), izin = if (o.izin == "herkes" && secili.isNotEmpty()) "secili" else o.izin)); OdakYonet.guncelle(c); a.geri()
            }.padding(horizontal = 16.dp, vertical = 8.dp)) { Yazi("Bitti", 16.sp, Ik.mavi, FontWeight.Bold) }
        }
        if (secili.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            secili.toList().forEach { k ->
                Column(Modifier.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        IosAvatar(k.ad, 50.dp)
                        Box(Modifier.align(Alignment.TopEnd).size(19.dp).clip(CircleShape).background(Ik.kutu2).clickable { secili.remove(k) }, contentAlignment = Alignment.Center) { CizgiIkon("carpi", 11.dp, Ik.yazi, 2.6f) }
                    }
                    Spacer(Modifier.height(4.dp)); Yazi(k.ad.split(" ").first(), 12.5.sp, Ik.yazi, FontWeight.Medium)
                }
            }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(20.dp)).background(Ik.kutu).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CizgiIkon("ara", 20.dp, Ik.alt, 2f); Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (ara.isEmpty()) Yazi("Arayın", 16.sp, Ik.ipucu)
                BasicTextField(ara, { ara = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 16.sp, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth())
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            if (ara.isBlank()) {
                item {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val favoriler = kisiler.filter { it.yildiz }.distinctBy { it.id }
                        KisayolKarti("Favoriler", "${favoriler.size} kişi", "ind", "yildiz_dolu", Modifier.weight(1f)) { favoriler.forEach { if (!seciliMi(it)) secili.add(kisiDen(it)) } }
                        KisayolKarti("En çok", "bu hafta", "teal", "tekrar", Modifier.weight(1f)) { oneriler.forEach { if (!seciliMi(it)) secili.add(kisiDen(it)) } }
                        KisayolKarti("Son arayanlar", "${sonArayanlar.size} kişi", "mor", "saat", Modifier.weight(1f)) { sonArayanlar.forEach { if (!seciliMi(it)) secili.add(kisiDen(it)) } }
                    }
                }
                if (oneriler.isNotEmpty()) {
                    item { Yazi("ÖNERİLENLER", 12.5.sp, Ik.alt, FontWeight.Medium, modifier = Modifier.padding(start = 32.dp, top = 18.dp, bottom = 8.dp)) }
                    item {
                        Column(Modifier.padding(horizontal = 16.dp).kart(14.dp)) {
                            oneriler.forEachIndexed { i, k -> KisiSatiri(k, "Bu hafta ${sikliklar[Numara.sade(k.numara)] ?: 0} arama", seciliMi(k), i < oneriler.size - 1) { degistir(k) } }
                        }
                    }
                }
                item { Yazi("TÜM KİŞİLER", 12.5.sp, Ik.alt, FontWeight.Medium, modifier = Modifier.padding(start = 32.dp, top = 18.dp, bottom = 8.dp)) }
            }
            if (liste.isEmpty()) item { Yazi(if (kisiler.isEmpty()) "Rehberde kişi yok" else "Sonuç yok", 16.sp, Ik.alt, modifier = Modifier.padding(32.dp)) }
            items(liste, key = { "k" + it.id + it.numara }) { k ->
                Column(Modifier.padding(horizontal = 16.dp).background(Ik.kutu)) { KisiSatiri(k, Numara.guzel(k.numara), seciliMi(k), true) { degistir(k) } }
            }
        }
    }
}

@Composable
private fun KisayolKarti(t: String, alt: String, renk: String, ikon: String, modifier: Modifier, tik: () -> Unit) {
    Column(modifier.kart(18.dp).clickable { tik() }.padding(12.dp)) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(odakFirca(renk)), contentAlignment = Alignment.Center) { if (ikon == "yildiz_dolu") CizgiIkon(ikon, 18.dp, Color.White) else CizgiIkon(ikon, 18.dp, Color.White, 2.2f) }
        Spacer(Modifier.height(14.dp))
        Yazi(t, 14.sp, Ik.yazi, FontWeight.Bold)
        Yazi(alt, 11.5.sp, Ik.alt)
    }
}

@Composable
private fun KisiSatiri(k: Kisi, alt: String, secili: Boolean, cizgi: Boolean, tik: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { tik() }) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            IosAvatar(k.ad, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Yazi(k.ad, 15.5.sp, Ik.yazi, FontWeight.Medium); Yazi(alt, 12.5.sp, Ik.alt) }
            SecimDairesi(secili)
        }
        if (cizgi) Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(0.7.dp).background(Ik.kutuCizgi))
    }
}

// ================================================================ AÇMA SAYFASI
private data class Sure(val t: String, val alt: String, val bitis: Long)

private fun sureler(simdi: Long): List<Sure> {
    val cal = Calendar.getInstance().apply { timeInMillis = simdi }
    val aksam = Calendar.getInstance().apply { timeInMillis = simdi; set(Calendar.HOUR_OF_DAY, 19); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    val sabah = Calendar.getInstance().apply { timeInMillis = simdi; add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 8); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    val bir = simdi + 3_600_000; val uc = simdi + 3 * 3_600_000
    val ucuncu = if (cal.get(Calendar.HOUR_OF_DAY) < 18) Sure("Akşama kadar", OdakYonet.saatEkli(aksam) + " kadar", aksam) else Sure("Sabaha kadar", "yarın " + OdakYonet.saatEkli(sabah) + " kadar", sabah)
    return listOf(Sure("1 saat", OdakYonet.saatEkli(bir) + " kadar", bir), Sure("3 saat", OdakYonet.saatEkli(uc) + " kadar", uc), ucuncu, Sure("Kapatana kadar", "elle kapatırsın", 0L))
}

@Composable
fun OdakAcmaSayfasi(a: AnaEkran) {
    val c = LocalContext.current
    val acik by OdakSayfa.acik
    BackHandler(enabled = acik) { OdakSayfa.acik.value = false }
    AnimatedVisibility(acik, enter = fadeIn(tween(220)), exit = fadeOut(tween(200))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { OdakSayfa.acik.value = false })
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(acik, enter = slideInVertically(tween(320)) { it }, exit = slideOutVertically(tween(240)) { it }) {
            OdakSayfaIcerik(a) { OdakSayfa.acik.value = false }
        }
    }
    LaunchedEffect(acik) { if (acik) OdakDepo.baslat(c) }
}

@Composable
private fun OdakSayfaIcerik(a: AnaEkran, kapat: () -> Unit) {
    val c = LocalContext.current
    OdakDepo.surum.collectAsState().value
    val odaklar = remember(OdakDepo.surum.value) { OdakDepo.odaklar() }
    val simdi = remember { System.currentTimeMillis() }
    val acikOdak = remember(OdakDepo.surum.value) { OdakYonet.acik(c) }
    val istenen = OdakSayfa.secili.value
    var secId by remember(istenen) { mutableStateOf(istenen ?: acikOdak?.odak?.id ?: OdakDepo.sonOdak) }
    val o = odaklar.firstOrNull { it.id == secId } ?: odaklar.firstOrNull() ?: return
    val secenekler = remember(simdi) { sureler(simdi) }
    var sure by remember { mutableStateOf(2) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)).background(Ik.kutu)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .navigationBarsPadding().padding(bottom = 12.dp)
    ) {
        Box(Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally).size(40.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(Ik.ipucu.copy(alpha = 0.6f)))
        Row(Modifier.padding(start = 20.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Yazi("Odak aç", 24.sp, Ik.yazi, FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(Modifier.size(30.dp).clip(CircleShape).background(Ik.kutu2).semantics { contentDescription = "Kapat" }.clickable { kapat() }, contentAlignment = Alignment.Center) { CizgiIkon("carpi", 14.dp, Ik.alt, 2.4f) }
        }
        if (acikOdak != null) {
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(odakAna(acikOdak.odak.renk).copy(alpha = 0.18f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OdakRozet(acikOdak.odak.renk, acikOdak.odak.simge, 30.dp)
                Spacer(Modifier.width(10.dp))
                Yazi("${acikOdak.odak.ad} açık · ${OdakYonet.bitisYazi(acikOdak)}", 14.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Ik.kutu2).clickable { OdakYonet.kapat(c); kapat() }.padding(horizontal = 14.dp, vertical = 7.dp)) { Yazi("Odağı kapat", 13.sp, Ik.kirmizi, FontWeight.SemiBold) }
            }
        }
        Row(Modifier.padding(top = 14.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            odaklar.forEach { f ->
                val on = f.id == o.id
                Column(
                    Modifier.size(80.dp, 100.dp).clip(RoundedCornerShape(20.dp)).background(if (on) odakFirca(f.renk) else SolidColor(Ik.kutu2)).clickable { secId = f.id }.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (on) CizgiIkon(f.simge, 30.dp, Color.White, 2.3f) else OdakRozet(f.renk, f.simge, 36.dp)
                    Spacer(Modifier.weight(1f))
                    Yazi(f.ad, 12.5.sp, if (on) Color.White else Ik.yazi, if (on) FontWeight.Bold else FontWeight.Medium, satir = 2, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
        Yazi("Ne kadar?", 15.sp, Ik.alt, FontWeight.SemiBold, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp))
        secenekler.chunked(2).forEachIndexed { r, ikili ->
            Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ikili.forEachIndexed { j, s ->
                    val i = r * 2 + j; val on = i == sure
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (on) odakAna(o.renk).copy(alpha = 0.2f) else Ik.kutu2)
                            .then(if (on) Modifier.border(2.dp, odakAna(o.renk), RoundedCornerShape(16.dp)) else Modifier).clickable { sure = i }.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Yazi(s.t, 15.sp, Ik.yazi, FontWeight.Bold)
                        Yazi(s.alt, 12.sp, if (on) odakAcik(o.renk) else Ik.alt)
                    }
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Ik.kutu2).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (o.kisiler.isNotEmpty()) { Yigin(o.kisiler.map { it.ad }, 24.dp, Ik.kutu2); Spacer(Modifier.width(8.dp)) }
                Yazi(OdakYonet.izinYazi(o), 14.sp, Ik.yazi, FontWeight.SemiBold, satir = 2)
            }
            if (o.tekrar) OzetSatiri("tekrar", Color(0xFFFF9F0A), "3 dk içinde tekrar arayan geçer")
            OzetSatiri(if (o.davranis == "sessiz") "zil_kapali" else "yasak", Ik.kirmizi, if (o.davranis == "sessiz") "Diğerleri sessize alınır" else "Diğerleri reddedilir")
            if (o.mesaj && o.davranis == "reddet") OzetSatiri("mesaj", Ik.yesil, "Reddedilene mesaj gider")
        }
        val s = secenekler[sure]
        Box(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).fillMaxWidth().height(54.dp).clip(RoundedCornerShape(27.dp)).background(odakFirca(o.renk))
                .semantics { contentDescription = "Odağı aç" }
                .clickable {
                    OdakYonet.ac(c, o.id, s.bitis); kapat()
                    if (!OdakDepo.kutucukSoruldu && !OdakDepo.kutucukEkli) OdakYonet.kutucukEkleSor(a)
                },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.matchParentSize().background(parlak))
            Yazi("${o.ad} odağını aç · " + if (s.bitis == 0L) "kapatana kadar" else s.alt, 16.5.sp, Color.White, FontWeight.Bold)
        }
        Yazi("Odak ayarları", 15.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.align(Alignment.CenterHorizontally).clickable { kapat(); a.git("a_odak") }.padding(14.dp))
    }
}

@Composable
private fun OzetSatiri(ikon: String, renk: Color, t: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(renk.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) { CizgiIkon(ikon, 14.dp, renk, 2.2f) }
        Spacer(Modifier.width(10.dp)); Yazi(t, 13.5.sp, Ik.yazi)
    }
}

// ================================================================ SON ARAMALAR DÜĞMESİ
@Composable
fun OdakDugmesi() {
    val c = LocalContext.current
    OdakDepo.surum.collectAsState().value
    val simdi = simdiDurumu()
    val acik = remember(OdakDepo.surum.value, simdi) { OdakYonet.acik(c, simdi) }
    Box(Modifier.size(48.dp).semantics { contentDescription = if (acik != null) "Odak açık: ${acik.odak.ad}" else "Odak" }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { OdakSayfa.ac() }, contentAlignment = Alignment.Center) {
        if (acik != null) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(odakAna(acik.odak.renk).copy(alpha = 0.25f)))
            Box(Modifier.size(40.dp).clip(CircleShape).background(odakFirca(acik.odak.renk)), contentAlignment = Alignment.Center) { CizgiIkon(acik.odak.simge, 21.dp, Color.White, 2.2f) }
        } else Box(Modifier.size(40.dp).clip(CircleShape).background(Ik.kutu).border(0.8.dp, Ik.kutuCizgi, CircleShape), contentAlignment = Alignment.Center) { CizgiIkon("ay", 19.dp, Ik.yazi) }
    }
}

// ================================================================ ODAK BİTTİ
@Composable
fun OdakOzet(a: AnaEkran) {
    val ozet = remember { OdakDepo.sonOzet() }
    val o = ozet?.let { OdakDepo.odak(it.first) }
    Column(Modifier.fillMaxSize().background(Ik.zemin)) {
        OdakUst(a)
        if (ozet == null || o == null) { Yazi("Henüz biten bir odak yok", 17.sp, Ik.alt, modifier = Modifier.padding(32.dp)); return }
        val izler = remember { OdakDepo.izler().filter { it.odak == o.id && it.zaman in ozet.second..ozet.third } }
        val red = izler.filter { it.tur == "red" }
        val gruplar = red.groupBy { Numara.sade(it.numara) }.values.map { l -> l.first() to l }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    OdakRozet(o.renk, o.simge, 56.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Yazi("${o.ad} odağı bitti", 24.sp, Ik.yazi, FontWeight.Bold)
                        val sure = (ozet.third - ozet.second) / 60_000
                        Yazi("${Zaman.saat(ozet.second)} – ${Zaman.saat(ozet.third)} · " + (if (sure >= 60) "${sure / 60} sa ${sure % 60} dk" else "$sure dk"), 13.5.sp, Ik.alt)
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Triple("${red.size}", "arama\nreddedildi", Ik.kirmizi), Triple("${red.count { it.mesaj }}", "mesaj\ngönderildi", Ik.yesil), Triple("${izler.count { it.tur == "tekrar" }}", "tekrar eden\ngeçti", Color(0xFFFF9F0A))).forEach { (n, t, r) ->
                        Column(Modifier.weight(1f).kart(18.dp).padding(14.dp)) { Yazi(n, 28.sp, r, FontWeight.Bold); Yazi(t, 12.sp, Ik.alt, FontWeight.Medium, satir = 2) }
                    }
                }
            }
            item { Baslik("Kaçan aramalar") }
            if (gruplar.isEmpty()) item { Yazi("Bu odakta reddedilen arama olmadı", 15.sp, Ik.alt, modifier = Modifier.padding(horizontal = 32.dp)) }
            items(gruplar, key = { it.first.zaman }) { (ilk, l) ->
                Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(Ik.kutu).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IosAvatar(ilk.ad, 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Yazi(ilk.ad ?: Numara.guzel(ilk.numara), 15.5.sp, Ik.yazi, FontWeight.SemiBold)
                        Yazi(Zaman.saat(ilk.zaman) + " · ${l.size} kez" + if (l.any { it.mesaj }) " · mesaj gitti" else "", 12.5.sp, Ik.alt)
                    }
                    Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Ik.yesil.copy(alpha = 0.2f)).clickable { a.ara(ilk.numara) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CizgiIkon("tel_dolu", 15.dp, Ik.yesil); Spacer(Modifier.width(6.dp)); Yazi("Ara", 13.5.sp, Ik.yesil, FontWeight.Bold)
                    }
                }
            }
            izler.filter { it.tur == "tekrar" }.forEach { t ->
                item {
                    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().kart(18.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x33FF9F0A)), contentAlignment = Alignment.Center) { CizgiIkon("tekrar", 19.dp, Color(0xFFFF9F0A), 2f) }
                        Spacer(Modifier.width(12.dp))
                        Column { Yazi("${t.ad ?: Numara.guzel(t.numara)} tekrar aradı, çaldı", 14.5.sp, Ik.yazi, FontWeight.SemiBold); Yazi(Zaman.saat(t.zaman) + " · 3 dk içinde ikinci arama", 12.5.sp, Ik.alt) }
                    }
                }
            }
            item {
                Box(Modifier.padding(16.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(Ik.kutu).clickable { a.geri() }, contentAlignment = Alignment.Center) { Yazi("Tamam", 16.sp, Ik.yazi, FontWeight.SemiBold) }
            }
        }
    }
}

// ================================================================ YENİ ODAK / AD VE SİMGE
@Composable
fun YeniOdak(a: AnaEkran, hedef: String) {
    val c = LocalContext.current
    val eski = remember { hedef.substringAfter(":", "").ifEmpty { null }?.let { OdakDepo.odak(it) } }
    var ad by remember { mutableStateOf(eski?.ad ?: "") }
    var renk by remember { mutableStateOf(eski?.renk ?: "teal") }
    var simge by remember { mutableStateOf(eski?.simge ?: "kitap") }
    var aciklama by remember { mutableStateOf(eski?.aciklama ?: "") }
    Column(Modifier.fillMaxSize().background(Ik.zemin)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp).height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            Yazi("Vazgeç", 17.sp, Ik.mavi, modifier = Modifier.clickable { a.geri() }.padding(8.dp))
            Spacer(Modifier.weight(1f)); Yazi(if (eski == null) "Yeni Odak" else "Düzenle", 17.sp, Ik.yazi, FontWeight.SemiBold); Spacer(Modifier.weight(1f))
            val hazir = ad.isNotBlank()
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Ik.kutu).clickable(enabled = hazir) {
                val o = eski?.copy(ad = ad.trim(), renk = renk, simge = simge, aciklama = aciklama.trim())
                    ?: Odak(OdakDepo.yeniId(), ad.trim(), renk, simge, aciklama.trim(), "secili", emptyList(), true, "reddet", false, "Şu an müsait değilim, sonra dönerim.", emptySet(), emptyList())
                OdakDepo.kaydet(o); OdakYonet.guncelle(c)
                a.geri(); if (eski == null) a.git("odak:" + o.id)
            }.padding(horizontal = 16.dp, vertical = 8.dp)) { Yazi(if (eski == null) "Oluştur" else "Bitti", 16.sp, if (hazir) Ik.mavi else Ik.ipucu, FontWeight.Bold) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(10.dp))
            OdakRozet(renk, simge, 96.dp, 0.3f)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(16.dp).padding(16.dp)) {
                if (ad.isEmpty()) Yazi("Odağın adı", 20.sp, Ik.ipucu, FontWeight.SemiBold)
                BasicTextField(ad, { ad = it.take(20) }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(16.dp).padding(16.dp)) {
                if (aciklama.isEmpty()) Yazi("Kısa açıklama (isteğe bağlı)", 15.sp, Ik.ipucu)
                BasicTextField(aciklama, { aciklama = it.take(60) }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 15.sp, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth())
            }
            if (eski == null) {
                Yazi("HAZIR ÖRNEKLER", 12.5.sp, Ik.alt, FontWeight.Medium, modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 22.dp, bottom = 8.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Triple("Okul", "kitap", "ind"), Triple("Spor", "top", "yes"), Triple("Namaz", "ay", "teal"), Triple("Toplantı", "canta", "tur"), Triple("Aile", "kalp", "pembe")).forEach { (t, s, r) ->
                        Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Ik.kutu).clickable { ad = t; simge = s; renk = r }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OdakRozet(r, s, 22.dp, 0.3f); Spacer(Modifier.width(8.dp)); Yazi(t, 14.sp, Ik.yazi, FontWeight.SemiBold)
                        }
                    }
                }
            }
            Yazi("RENK", 12.5.sp, Ik.alt, FontWeight.Medium, modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 22.dp, bottom = 8.dp))
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(16.dp).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("ind", "teal", "mor", "tur", "yes", "pembe", "kirmizi", "gri").forEach { r ->
                    Box(Modifier.size(32.dp).clip(CircleShape).background(odakFirca(r)).then(if (r == renk) Modifier.border(BorderStroke(3.dp, Ik.yazi), CircleShape) else Modifier).clickable { renk = r })
                }
            }
            Yazi("SİMGE", 12.5.sp, Ik.alt, FontWeight.Medium, modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 22.dp, bottom = 8.dp))
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().kart(16.dp).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("ay", "canta", "kisi", "yatak", "araba", "kitap", "kalp", "top").forEach { s ->
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (s == simge) odakAna(renk) else Ik.kutu2).clickable { simge = s }, contentAlignment = Alignment.Center) {
                        CizgiIkon(s, 18.dp, if (s == simge) Color.White else Ik.yazi, 2f)
                    }
                }
            }
        }
    }
}
