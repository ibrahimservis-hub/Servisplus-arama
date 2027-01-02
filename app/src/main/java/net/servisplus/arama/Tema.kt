package net.servisplus.arama

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin

/** İki görünüm: klasik (açık) ve yeni (koyu lacivert). Hangisi olduğu derlemede seçilir. */
object Gorunum { val yeni: Boolean = BuildConfig.YENI }

/** 1.16: telefon açık moddaysa açık, koyu moddaysa koyu görünüm (UygulamaTemasi her çizimde günceller). */
object Mod {
    private val durum = androidx.compose.runtime.mutableStateOf(true)
    var koyu: Boolean
        get() = durum.value
        set(v) { durum.value = v }
}

object R2 {
    private val k get() = Mod.koyu
    val lacivert get() = if (k) Color(0xFF000000) else Color(0xFFF2F2F7)
    val lacivert2 get() = if (k) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val mavi get() = if (k) Color(0xFF0A84FF) else Color(0xFF007AFF)
    /** Vurgu rengi: koyu görünümde Honor yeşili. */
    val turuncu get() = if (k) Color(0xFF3DC75A) else Color(0xFF34C759)
    val turuncuKoyu get() = if (k) Color(0xFF6BE07F) else Color(0xFF248A3D)
    val turuncuAcik get() = if (k) Color(0xFF4CD964) else Color(0xFF248A3D)
    val turuncuZemin get() = if (k) Color(0xFF15361C) else Color(0xFFE8F8EC)
    val zemin get() = if (k) Color(0xFF000000) else Color(0xFFF2F2F7)
    val kart get() = if (k) Color(0xFF1C1C1E) else Color.White
    val kartCizgi get() = if (k) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val yazi get() = if (k) Color(0xFFFFFFFF) else Color(0xFF000000)
    val alt get() = if (k) Color(0xFF8E8E93) else Color(0xFF8A8A8E)
    val cizgi get() = if (k) Color(0xFF2C2C2E) else Color(0xFFD8D8DC)
    val yesil get() = if (k) Color(0xFF7FE0B4) else Color(0xFF248A3D)
    val yesilZemin get() = if (k) Color(0xFF0F3A2B) else Color(0xFFE8F8EC)
    val yesilParlak = Color(0xFF3BD99A)
    val kirmizi get() = if (k) Color(0xFFFF8A84) else Color(0xFFFF3B30)
    val kirmiziZemin get() = if (k) Color(0xFF3A1A1C) else Color(0xFFFDE8E7)
    val ton get() = if (k) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    /** Yüzey üstündeki koyu/açık yazı ve ikon rengi. */
    val murekkep get() = if (k) Color(0xFFFFFFFF) else Color(0xFF000000)
    /** Oynat/durdur gibi yuvarlak düğmelerin zemini. */
    val dugmeZemin get() = if (k) Color(0xFF3DC75A) else Color(0xFF34C759)
    val sisli get() = if (k) Color(0xFFAEAEB2) else Color(0xFF8A8A8E)
    val sisli2 get() = if (k) Color(0xFFC7C7CC) else Color(0xFFAEAEB2)
    val sisli3 get() = if (k) Color(0xFF8E8E93) else Color(0xFF8A8A8E)
    val gri get() = if (k) Color(0xFF3A3A3C) else Color(0xFFE5E5EA)
    val kum get() = if (k) Color(0xFF2C2C2E) else Color(0xFFEFEFF4)
    val kumCizgi get() = if (k) Color(0xFF3A3A3C) else Color(0xFFD1D1D6)
    val numaraGri get() = if (k) Color(0xFF48484A) else Color(0xFFD1D1D6)

    val ust get() = if (k) Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFF000000))) else Brush.linearGradient(listOf(Color(0xFFF2F2F7), Color(0xFFF2F2F7)))
    val kartDegrade get() = if (k) Brush.linearGradient(listOf(Color(0xFF2C2C2E), Color(0xFF1C1C1E))) else Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF7F7F9)))
    val turuncuDegrade get() = Brush.horizontalGradient(listOf(Color(0xFF34B84E), Color(0xFF52D96A)))
    /** Seçili düğme zemini: koyu görünümde lacivert üstünde lacivert kaybolmasın diye turuncu. */
    val seciliDegrade get() = if (k) turuncuDegrade else kartDegrade
    val turuncuCapraz get() = Brush.linearGradient(listOf(Color(0xFF52D96A), Color(0xFF34B84E)))
    val yesilDegrade get() = Brush.verticalGradient(listOf(Color(0xFF52D96A), Color(0xFF34B84E)))
    val kirmiziDegrade = Brush.verticalGradient(listOf(Color(0xFFE5524D), Color(0xFFB3241F)))
    private val honorAvatar = Brush.verticalGradient(listOf(Color(0xFFB9C2D3), Color(0xFF8590A6)))
    val avatarlar get() = if (k || Gorunum.yeni) listOf(honorAvatar, honorAvatar, honorAvatar) else listOf(
        Brush.linearGradient(listOf(Color(0xFFF59A4A), Color(0xFFC25508))),
        Brush.linearGradient(listOf(Color(0xFF2C4F92), Color(0xFF0A1F44))),
        Brush.linearGradient(listOf(Color(0xFF4C8BF0), Color(0xFF1155CC))),
        Brush.linearGradient(listOf(Color(0xFF2FB585), Color(0xFF0B6A48))),
        Brush.linearGradient(listOf(Color(0xFF7C8AA6), Color(0xFF44546F)))
    )
}

/** Koyu (Honor) görünümde telefonun kendi yazı tipi kullanılır; Honor'da HONOR Sans görünür. */
/** 1.16: iPhone görünümü için serbest lisanslı (SIL OFL) Inter yazı tipi. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal), Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold), Font(R.font.inter_bold, FontWeight.Bold)
)
/** 1.26: yazılar telefonun yazı tipini izler (Honor'da tema yazı tipi); Ayarlar'dan Inter seçilebilir */
val Plex: FontFamily get() = if (Gorunum.yeni) (if (Depo.telefonYazisi) FontFamily.Default else Inter) else PlexEski
private val PlexEski = FontFamily(
    Font(R.font.plex_regular, FontWeight.Normal), Font(R.font.plex_medium, FontWeight.Medium),
    Font(R.font.plex_semibold, FontWeight.SemiBold), Font(R.font.plex_bold, FontWeight.Bold)
)
val Dar = if (Gorunum.yeni) Inter else FontFamily(Font(R.font.dar_medium, FontWeight.Medium), Font(R.font.dar_semibold, FontWeight.SemiBold))
val Mono = if (Gorunum.yeni) Inter else FontFamily(Font(R.font.mono_regular, FontWeight.Normal), Font(R.font.mono_medium, FontWeight.Medium))

@Composable
fun Yazi(
    t: String, boy: TextUnit = 14.sp, renk: Color = R2.yazi, kalin: FontWeight = FontWeight.Normal,
    aile: FontFamily = Plex, modifier: Modifier = Modifier, aralik: TextUnit = TextUnit.Unspecified, satir: Int = 1,
    hiza: androidx.compose.ui.text.style.TextAlign = androidx.compose.ui.text.style.TextAlign.Unspecified
) = Text(
    t, modifier, style = TextStyle(fontFamily = aile, fontSize = boy, fontWeight = kalin, color = renk, letterSpacing = aralik, textAlign = hiza),
    maxLines = satir, overflow = TextOverflow.Ellipsis
)

@Composable
fun Etiket(t: String, renk: Color = R2.alt, modifier: Modifier = Modifier) =
    Yazi(t.uppercase(Veri.tr), 10.5.sp, renk, FontWeight.Medium, Mono, modifier, 1.3.sp)

fun avatarRengi(ad: String): Brush = R2.avatarlar[abs(ad.hashCode()) % R2.avatarlar.size]

@Composable
fun Avatar(ad: String?, boy: Dp, modifier: Modifier = Modifier) {
    if (ad == null) {
        Box(modifier.size(boy).clip(CircleShape).background(R2.gri), contentAlignment = Alignment.Center) {
            CizgiIkon("kisi", boy * 0.55f, Color(0xFF8090AA))
        }
        return
    }
    Box(modifier.size(boy).clip(CircleShape).background(avatarRengi(ad)), contentAlignment = Alignment.Center) {
        Text(Veri.basHarfler(ad), style = TextStyle(fontFamily = Dar, fontWeight = FontWeight.SemiBold, color = Color.White, fontSize = (boy.value * 0.46f).sp))
    }
}

@Composable
fun Kart(modifier: Modifier = Modifier, koyu: Boolean = false, yaricap: Dp = 18.dp, icerik: @Composable ColumnScope.() -> Unit) {
    val sekil = RoundedCornerShape(yaricap)
    Column(
        modifier.shadow(if (Gorunum.yeni) 0.dp else 6.dp, sekil, ambientColor = Color(0x220A1F44), spotColor = Color(0x220A1F44)).clip(sekil)
            .then(if (koyu) Modifier.background(R2.kartDegrade) else Modifier.background(R2.kart).border(1.dp, R2.kartCizgi, sekil)),
        content = icerik
    )
}

@Composable
fun Anahtar(acik: Boolean, degis: (Boolean) -> Unit) {
    Box(
        Modifier.size(44.dp, 26.dp).clip(RoundedCornerShape(13.dp))
            .then(if (acik) Modifier.background(R2.turuncuDegrade) else Modifier.background(R2.kumCizgi))
            .clickable { degis(!acik) }.padding(3.dp),
        contentAlignment = if (acik) Alignment.CenterEnd else Alignment.CenterStart
    ) { Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White)) }
}

@Composable
fun Cip(t: String, secili: Boolean, koyuZemin: Boolean = false, modifier: Modifier = Modifier, tik: () -> Unit) {
    val zemin = when {
        secili -> Color.White
        koyuZemin -> Color.White.copy(alpha = 0.08f)
        else -> R2.kart
    }
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(zemin)
            .then(if (!secili && !koyuZemin) Modifier.border(1.dp, R2.kumCizgi, RoundedCornerShape(14.dp)) else Modifier)
            .clickable { tik() }.padding(horizontal = 14.dp, vertical = 6.dp)
    ) { Yazi(t, 12.5.sp, if (secili) R2.lacivert else if (koyuZemin) Color.White else R2.murekkep, FontWeight.SemiBold) }
}

@Composable
fun Marka(renk: Color = Color.White, boy: TextUnit = 13.sp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Yazi("Servis", boy, renk, FontWeight.Bold)
        Yazi("Plus", boy, R2.turuncuAcik, FontWeight.Bold)
        Yazi(" Arama", boy, renk.copy(alpha = 0.75f), FontWeight.Medium)
    }
}

/** Lacivert üst alan: marka, başlık, sağda küçük bilgi. */
@Composable
fun UstAlan(baslik: String, sag: String = "", geri: (() -> Unit)? = null, altIcerik: @Composable ColumnScope.() -> Unit = {}) {
    Column(Modifier.fillMaxWidth().background(R2.ust).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (geri != null) {
                Box(Modifier.size(30.dp).clip(CircleShape).clickable { geri() }, contentAlignment = Alignment.Center) { CizgiIkon("geri", 22.dp, R2.murekkep) }
                Spacer(Modifier.width(6.dp))
            }
            if (!Gorunum.yeni) Marka()
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Yazi(baslik, 28.sp, R2.murekkep, FontWeight.SemiBold, Dar, Modifier.weight(1f))
            if (sag.isNotEmpty()) Yazi(sag.uppercase(Veri.tr), 12.sp, R2.sisli, FontWeight.Medium, Mono, aralik = 1.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
        altIcerik()
    }
}

// ---------------- İkonlar ----------------
private val yolOnbellek = HashMap<String, Path>()
private fun yol(d: String): Path = yolOnbellek.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/** Katmanlı ikon (32'lik): dolgu, lacivert hat, turuncu ayrıntı. */
private val KAT = mapOf(
    "tel" to Triple(listOf("M9 5h4.5l2 6-3.2 2.2a15 15 0 0 0 6.5 6.5l2.2-3.2 6 2V23a3.5 3.5 0 0 1-3.5 3.5A20.5 20.5 0 0 1 5.5 8.5 3.5 3.5 0 0 1 9 5z"),
        listOf("M9 5h4.5l2 6-3.2 2.2a15 15 0 0 0 6.5 6.5l2.2-3.2 6 2V23a3.5 3.5 0 0 1-3.5 3.5A20.5 20.5 0 0 1 5.5 8.5 3.5 3.5 0 0 1 9 5z"),
        listOf("M19 5.5a8 8 0 0 1 7.5 7.5", "M19 9.5a4 4 0 0 1 3.5 3.5")),
    "mik" to Triple(listOf("M11 5.5a5 5 0 0 1 10 0v9a5 5 0 0 1-10 0z"), listOf("M11 5.5a5 5 0 0 1 10 0v9a5 5 0 0 1-10 0z", "M16 23.5v4.5", "M11.5 28h9"), listOf("M7 13.5a9 9 0 0 0 18 0")),
    "nota" to Triple(listOf("M12 9L26 5.5v16a3.5 3.5 0 1 1-3-3.4V11L15 13v11.5a3.5 3.5 0 1 1-3-3.4z"), listOf("M12 9L26 5.5v16a3.5 3.5 0 1 1-3-3.4V11L15 13v11.5a3.5 3.5 0 1 1-3-3.4z"), listOf("M15 13L26 10")),
    "bant" to Triple(listOf("M4 9.5h24v13H4z"), listOf("M4 9.5h24v13H4z", "M10.5 20h11"), listOf("M10.5 14a3 3 0 1 0 0.01 0z", "M21.5 14a3 3 0 1 0 0.01 0z")),
    "konum" to Triple(listOf("M16 3.5a9 9 0 0 1 9 9c0 6.5-9 16-9 16s-9-9.5-9-16a9 9 0 0 1 9-9z"), listOf("M16 3.5a9 9 0 0 1 9 9c0 6.5-9 16-9 16s-9-9.5-9-16a9 9 0 0 1 9-9z"), listOf("M16 15.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6z")),
    "duyuru" to Triple(listOf("M5 12.5h6L24 6v20l-13-6.5H5z"), listOf("M5 12.5h6L24 6v20l-13-6.5H5z", "M8.5 19.5L10 26h4l-1.5-6"), listOf("M27 13v6")),
    "yazi" to Triple(listOf("M6 4h14l6 6v18H6z"), listOf("M6 4h14l6 6v18H6z", "M20 4v6h6"), listOf("M10 16h12", "M10 21h8")),
    "kalkan" to Triple(listOf("M16 3.5l10 4v8c0 6.5-4.3 11-10 13-5.7-2-10-6.5-10-13v-8z"), listOf("M16 3.5l10 4v8c0 6.5-4.3 11-10 13-5.7-2-10-6.5-10-13v-8z"), listOf("M12 12l8 8", "M20 12l-8 8"))
)

@Composable
fun KatIkon(ad: String, boy: Dp = 30.dp, koyu: Boolean = false) {
    val k = KAT[ad] ?: KAT["bant"]!!
    val murekkep = if (koyu || Gorunum.yeni) Color(0xFFE6ECF8) else R2.lacivert
    val dolgu = if (koyu || Gorunum.yeni) Brush.verticalGradient(listOf(Color(0xFF3A5385), Color(0xFF22355C))) else Brush.verticalGradient(listOf(Color.White, Color(0xFFCFDCF2)))
    val golge = if (koyu || Gorunum.yeni) Color(0x59000000) else Color(0x290A1F44)
    Canvas(Modifier.size(boy)) {
        val o = size.minDimension / 32f
        scale(o, o, Offset.Zero) {
            k.first.forEach { d ->
                translate(1.6f, 2f) { drawPath(yol(d), golge) }
                drawPath(yol(d), dolgu)
            }
            k.third.forEach { d -> drawPath(yol(d), R2.turuncuCapraz, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            k.second.forEach { d -> drawPath(yol(d), murekkep, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}

/** İnce çizgi ikonlar (24'lük). */
private val CIZGI = mapOf(
    "canta" to listOf("M4 8h16v11H4z", "M9 8V5.5h6V8", "M4 13h16"),
    "yatak" to listOf("M3 18V7", "M3 14h18v4", "M21 14v-2a3 3 0 0 0-3-3h-7v5", "M7 11.5h.01"),
    "araba" to listOf("M5 16v-4l2-5h10l2 5v4", "M4 16h16v2H4z", "M7.5 13.5h.01", "M16.5 13.5h.01"),
    "tekrar" to listOf("M4 12a8 8 0 0 1 14-5.3L20 9", "M20 4v5h-5", "M20 12a8 8 0 0 1-14 5.3L4 15", "M4 20v-5h5"),
    "parmak" to listOf("M9 11V5.5a1.5 1.5 0 0 1 3 0V11", "M12 10V9a1.5 1.5 0 0 1 3 0v2", "M15 11a1.5 1.5 0 0 1 3 0v3a6 6 0 0 1-6 6h-1a6 6 0 0 1-5-2.7L4 14.5a1.5 1.5 0 0 1 2.5-1.6L9 15"),
    "kitap" to listOf("M5 4h9a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3z", "M5 17a3 3 0 0 1 3-3h9"),
    "kalp" to listOf("M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"),
    "top" to listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 3v18", "M3 12h18"),
    "ileri" to listOf("M9 6l6 6-6 6"),
    "carpi" to listOf("M6.5 6.5l11 11", "M17.5 6.5l-11 11"),
    "filtre" to listOf("M5 7h14", "M7.5 12h9", "M10 17h4"),
    "yon_cikis" to listOf("M7 17L17 7", "M9 7h8v8"),
    "yon_giris" to listOf("M17 7L7 17", "M15 17H7V9"),
    "sessiz" to listOf("M9 5a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0z", "M6 11a6 6 0 0 0 12 0", "M12 17v3", "M4 3l16 18"),
    "tus" to listOf("M6 5h.01", "M12 5h.01", "M18 5h.01", "M6 11h.01", "M12 11h.01", "M18 11h.01", "M6 17h.01", "M12 17h.01", "M18 17h.01", "M12 22h.01"),
    "hop" to listOf("M4 9h4l6-5v16l-6-5H4z", "M17 8.5a5 5 0 0 1 0 7", "M19.8 5.8a9 9 0 0 1 0 12.4"),
    "beklet" to listOf("M8.5 5v14", "M15.5 5v14"),
    "arti" to listOf("M12 5v14", "M5 12h14"),
    "ara" to listOf("M10.5 17a6.5 6.5 0 1 0 0-13 6.5 6.5 0 0 0 0 13z", "M15.5 15.5L20 20"),
    "tel" to listOf("M6.5 4h3.2l1.5 4.2-2.2 1.5a10.5 10.5 0 0 0 5.3 5.3l1.5-2.2 4.2 1.5v3.2A2.5 2.5 0 0 1 17.5 20 14 14 0 0 1 4 6.5 2.5 2.5 0 0 1 6.5 4z"),
    "mesaj" to listOf("M4 5h16v11H9l-5 4z"),
    "gecmis" to listOf("M4 12a8 8 0 1 0 2.3-5.6", "M4 4v4h4", "M12 8v4l3 2"),
    "kisi" to listOf("M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z", "M4.5 20a7.5 7.5 0 0 1 15 0"),
    "dalga" to listOf("M3 12h2", "M7 8v8", "M11 5v14", "M15 9v6", "M19 7v10"),
    "mik" to listOf("M9 4.5a3 3 0 0 1 6 0v6.5a3 3 0 0 1-6 0z", "M6 11a6 6 0 0 0 12 0", "M12 17v3.5"),
    "dosya" to listOf("M6 3h8l4 4v14H6z", "M14 3v4h4", "M12 11v6", "M9 14l3 3 3-3"),
    "ok" to listOf("M9 6l6 6-6 6"),
    "geri" to listOf("M15 6l-6 6 6 6"),
    "sil" to listOf("M7 3h13a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H7l-6-8z", "M11 8l6 6", "M17 8l-6 6"),
    "kapat" to listOf("M3.5 13.5c4.7-4.7 12.3-4.7 17 0l-2.2 2.6-3.6-1.6v-2.6a10 10 0 0 0-5.4 0v2.6l-3.6 1.6z"),
    "ayar" to listOf("M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z", "M19 12a7 7 0 0 0-.1-1.2l2-1.6-2-3.4-2.4 1a7 7 0 0 0-2-1.2L14 3h-4l-.5 2.6a7 7 0 0 0-2 1.2l-2.4-1-2 3.4 2 1.6a7 7 0 0 0 0 2.4l-2 1.6 2 3.4 2.4-1a7 7 0 0 0 2 1.2L10 21h4l.5-2.6a7 7 0 0 0 2-1.2l2.4 1 2-3.4-2-1.6c.1-.4.1-.8.1-1.2z"),
    "engel" to listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M5.6 18.4L18.4 5.6"),
    "kayit" to listOf("M12 19a7 7 0 1 0 0-14 7 7 0 0 0 0 14z"),
    "yildiz" to listOf("M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8L3.5 9.7l5.9-.8z"),
    "bilgi" to listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 11v5.5", "M12 7.8h.01"),
    "nokta" to listOf("M12 5h.01", "M12 12h.01", "M12 19h.01"),
    "kalkan" to listOf("M12 3l8 3v6c0 5-3.5 8-8 9.5-4.5-1.5-8-4.5-8-9.5V6z", "M9 9.5l6 6", "M15 9.5l-6 6"),
    "bant" to listOf("M3 8h18v9H3z", "M8.5 15h7", "M8 12.5a2 2 0 1 0 0-.01", "M16 12.5a2 2 0 1 0 0-.01"),
    "kisiler" to listOf("M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7z", "M2.5 20a6.5 6.5 0 0 1 13 0", "M16 4.5a3.3 3.3 0 0 1 0 6.3", "M18 14a5.5 5.5 0 0 1 3.5 6"),
    "kisiekle" to listOf("M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7z", "M2.5 20a6.5 6.5 0 0 1 13 0", "M19 8v6", "M16 11h6"),
    "yazi" to listOf("M6 3h9l4 4v14H6z", "M15 3v4h4", "M9 12h7", "M9 16h5"),
    "nota" to listOf("M9 17V5l10-2v12", "M9 17a3 3 0 1 1-3-3 3 3 0 0 1 3 3z", "M19 15a3 3 0 1 1-3-3 3 3 0 0 1 3 3z"),
    "konum" to listOf("M12 21s-6.5-6-6.5-11a6.5 6.5 0 0 1 13 0c0 5-6.5 11-6.5 11z", "M12 12.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5z"),
    "duyuru" to listOf("M4 9h4l9-5v16l-9-5H4z", "M7 15l1 5h3l-1-5"),
    "kalem" to listOf("M4 20h4L19 9l-4-4L4 16z", "M13 7l4 4"),
    "cop" to listOf("M5 7h14", "M9 7V4h6v3", "M7 7l1 13h8l1-13"),
    "saat" to listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 7v5l3 2"),
    "takvim" to listOf("M4 6h16v14H4z", "M4 10h16", "M8 3v4", "M16 3v4"),
    "liste" to listOf("M9 6h11", "M9 12h11", "M9 18h11", "M4.5 6h.01", "M4.5 12h.01", "M4.5 18h.01"),
    "kilit" to listOf("M6 11h12v9H6z", "M9 11V8a3 3 0 0 1 6 0v3"),
    "dis" to listOf("M14 4h6v6", "M20 4l-9 9", "M18 14v6H4V6h6"),
    "sim" to listOf("M7 3h7l4 4v14H7z", "M10 11h5v6h-5z"),
    "yasak" to listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M5.6 5.6l12.8 12.8"),
    "tik" to listOf("M5 12.5l4.5 4.5L19 7.5"),
    "paylas" to listOf("M12 3v12", "M8 7l4-4 4 4", "M7 11H5v10h14V11h-2"),
    "sirala" to listOf("M4 8h16", "M4 12h16", "M4 16h16"),
    "yukari" to listOf("M6 14l6-6 6 6"),
    "asagi" to listOf("M6 10l6 6 6-6"),
    "zil_kapali" to listOf("M6 17h12l-1.5-2V10a4.5 4.5 0 0 0-9 0v5z", "M10 20h4", "M4 4l16 16"),
    "saat_alarm" to listOf("M12 21a8 8 0 1 0 0-16 8 8 0 0 0 0 16z", "M12 9v4l3 2")
)
private val DOLU = mapOf(
    "ay" to "M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z",
    "tel_dolu" to "M6.5 4h3.2l1.5 4.2-2.2 1.5a10.5 10.5 0 0 0 5.3 5.3l1.5-2.2 4.2 1.5v3.2A2.5 2.5 0 0 1 17.5 20 14 14 0 0 1 4 6.5 2.5 2.5 0 0 1 6.5 4z",
    "yildiz_dolu" to "M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.8L12 16.8 6.8 19.6l1-5.8-4.3-4.1 5.9-.8z",
    "oynat" to "M8.5 5.5v13l10-6.5z",
    "dur" to "M7 7h10v10H7z",
    "duraklat" to "M7 5h3.5v14H7zM13.5 5H17v14h-3.5z"
)

@Composable
fun CizgiIkon(ad: String, boy: Dp = 22.dp, renk: Color = R2.yazi, kalinlik: Float = 1.8f) {
    Canvas(Modifier.size(boy)) {
        val o = size.minDimension / 24f
        scale(o, o, Offset.Zero) {
            DOLU[ad]?.let { drawPath(yol(it), renk); return@scale }
            (CIZGI[ad] ?: emptyList()).forEach { d ->
                drawPath(yol(d), renk, style = Stroke(kalinlik, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** Ses dalgası çizimi. oran: soldan çalınan kısım. */
@Composable
fun Dalga(modifier: Modifier, tohum: Int, oran: Float = 0f, renk1: Color = R2.turuncuAcik, renk2: Color = Color(0xFF9DB3D9), adet: Int = 40) {
    val boylar = remember(tohum, adet) {
        val r = java.util.Random(tohum.toLong())
        FloatArray(adet) { i -> (0.25f + 0.75f * abs(sin(i * 0.55f + tohum)) * (0.55f + 0.45f * r.nextFloat())) }
    }
    Canvas(modifier) {
        val ara = size.width / adet
        val g = ara * 0.55f
        for (i in 0 until adet) {
            val h = maxOf(2f, size.height * boylar[i])
            val x = i * ara
            drawRoundRect(
                if (i / adet.toFloat() < oran) renk1 else renk2,
                topLeft = Offset(x, (size.height - h) / 2),
                size = androidx.compose.ui.geometry.Size(g, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(g / 2, g / 2)
            )
        }
    }
}

@Composable
fun Ayrac(sol: Dp = 0.dp) = Box(Modifier.fillMaxWidth().padding(start = sol).height(1.dp).background(R2.cizgi))

@Composable
fun BuyukDugme(t: String, modifier: Modifier = Modifier, firca: Brush = R2.turuncuDegrade, ikon: String? = null, tik: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(54.dp).shadow(8.dp, RoundedCornerShape(27.dp)).clip(RoundedCornerShape(27.dp)).background(firca).clickable { tik() },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        if (ikon != null) { CizgiIkon(ikon, 22.dp, Color.White, 2f); Spacer(Modifier.width(10.dp)) }
        Yazi(t, 16.sp, Color.White, FontWeight.Bold)
    }
}

fun DrawScope.bos() {}
