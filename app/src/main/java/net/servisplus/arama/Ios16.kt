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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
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
    // 1.21: seçili zemin kayarak geçer
    val yog = androidx.compose.ui.platform.LocalDensity.current
    val yerler = remember(secenekler) { mutableStateListOf<Pair<Float, Float>>().apply { repeat(secenekler.size) { add(0f to 0f) } } }
    val hedef = yerler.getOrNull(secili) ?: (0f to 0f)
    val x by androidx.compose.animation.core.animateFloatAsState(hedef.first, androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 500f), label = "bx")
    val w by androidx.compose.animation.core.animateFloatAsState(hedef.second, androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 500f), label = "bw")
    Box(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(Ik.kutu).border(0.8.dp, Ik.kutuCizgi, RoundedCornerShape(20.dp)).padding(4.dp)) {
        if (w > 0f) Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(x.toInt(), 0) }.width(with(yog) { w.toDp() }).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(Ik.zemin))
        Row(Modifier.fillMaxHeight()) {
            secenekler.forEachIndexed { i, s ->
                Box(Modifier.fillMaxHeight().onGloballyPositioned { k -> if (i < yerler.size) yerler[i] = k.positionInParent().x to k.size.width.toFloat() }
                    .clip(RoundedCornerShape(16.dp)).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { sec(i) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Yazi(s, 14.5.sp, Ik.yazi, if (i == secili) FontWeight.SemiBold else FontWeight.Medium)
                }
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
    // 1.23: sekmeler arasında gidip gelince de listeler kaldığı yerden devam etsin
    val sekmeTutucu = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize().background(Ik.zemin)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // 1.21: sekmeler arası yumuşak geçiş
            androidx.compose.animation.Crossfade(targetState = if (sekme == "rehber") "kisiler" else sekme, animationSpec = androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "sekme") { sk ->
                sekmeTutucu.SaveableStateProvider(sk) {
                Box(Modifier.fillMaxSize().background(Ik.zemin)) {
                    when (sk) {
                        "favoriler" -> IosFavoriler(a)
                        "kisiler" -> IosKisiler(a)
                        "tuslar" -> IosTuslar(a)
                        "kayitlar" -> { LaunchedEffect(Unit) { a.sekme.value = "telefon"; a.git("kayitlar") } }
                        else -> IosSonAramalar(a)
                    }
                }
                }
            }
            // Çubuğun arkasında liste kaynaşarak kaybolsun (İbrahim: çubuk havada duruyordu, altından satırlar görünüyordu)
            if (!Alt18.gizle) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Ik.zemin.copy(alpha = 0f), Ik.zemin.copy(alpha = 0.92f), Ik.zemin), startY = 0f, endY = 140f)).navigationBarsPadding().height(96.dp))
            AsagidanGorunur(!Alt18.gizle, Modifier.align(Alignment.BottomCenter)) {
                IosSekmeCubugu(if (sekme == "rehber") "kisiler" else sekme, Modifier) { a.sekme.value = it }
            }
        }
    }
}

@Composable
fun IosSekmeCubugu(secili: String, modifier: Modifier, sec: (String) -> Unit) {
    val ogeler = listOf("favoriler" to ("yildiz" to "Favoriler"), "telefon" to ("saat" to "Son Aramalar"), "kisiler" to ("kisi" to "Kişiler"), "tuslar" to ("tus" to "Tuş Takımı"))
    val sira = ogeler.indexOfFirst { it.first == secili }.let { if (it < 0) 1 else it }
    val titret = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(
        modifier.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 2.dp).fillMaxWidth().height(62.dp)
            .clip(RoundedCornerShape(31.dp)).background(Ik.cubuk).border(0.6.dp, Ik.kutuCizgi, RoundedCornerShape(31.dp)).padding(3.dp)
    ) {
        // 1.26: seçili sekmenin zemini yaylanarak kayar
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val gen = maxWidth / ogeler.size
            val x by androidx.compose.animation.core.animateDpAsState(gen * sira, androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 480f), label = "sekmeZemin")
            Box(Modifier.offset(x = x).width(gen).fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(Ik.seciliSekme))
        }
        Row(Modifier.fillMaxSize()) {
            ogeler.forEachIndexed { i, (k, v) ->
                val on = i == sira
                val renk by androidx.compose.animation.animateColorAsState(if (on) Ik.mavi else Ik.yazi, androidx.compose.animation.core.tween(220), label = "sekmeRenk")
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(28.dp)).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                        if (!on) titret.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); sec(k)
                    }.semantics { contentDescription = v.second },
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
                    Yazi(v.second, (10.5f * olcek.coerceAtMost(1.2f) / olcek).sp, renk, FontWeight.Medium, satir = 1)
                }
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

/** 1.23: WhatsApp kayıtları numarasız; ada göre gruplanır */
private fun grupAnahtari(k: AramaKaydi) = if (k.hesap == "whatsapp") "wa:" + k.ad else Numara.sade(k.numara)
val AramaKaydi.whatsapp get() = hesap == "whatsapp"

private fun grupla16(l: List<AramaKaydi>): List<Grup16> {
    // 1.26: "Kişiye göre": aynı gün aynı kişiden gelenler (arada başka arama olsa da) tek satır
    if (Depo.aramaGrupla == "kisi") {
        val gun = LinkedHashMap<String, MutableList<AramaKaydi>>()
        for (k in l) gun.getOrPut(Zaman.gunAdi(k.zaman) + "|" + grupAnahtari(k) + "|" + k.cevapsiz) { mutableListOf() }.add(k)
        return gun.values.map { Grup16(it.first(), it.size, it) }
    }
    val out = mutableListOf<Grup16>()
    for (k in l) {
        val son = out.lastOrNull()
        if (son != null && grupAnahtari(son.k) == grupAnahtari(k) && son.k.cevapsiz == k.cevapsiz && Zaman.gunAdi(son.k.zaman) == Zaman.gunAdi(k.zaman))
            out[out.size - 1] = son.copy(adet = son.adet + 1, hepsi = son.hepsi + k)
        else out.add(Grup16(k, 1, listOf(k)))
    }
    return out
}

private fun Grup16.anahtar() = k.zaman.toString() + k.numara

@OptIn(ExperimentalFoundationApi::class)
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
    var temizleSor by remember { mutableStateOf(false) }
    var silSor by remember { mutableStateOf(false) }
    val secili = remember { mutableStateListOf<String>() }
    val kayitlar = remember(Depo.surum.collectAsState().value) { Depo.gorusmeler() }
    val odakIzleri = remember(OdakDepo.surum.collectAsState().value) { OdakDepo.izler() }
    // 1.23: WhatsApp aramaları da listede (bildirimlerden tutulan kayıtlar)
    val waSurum = WaGecmis.surum.collectAsState().value
    val wa = remember(waSurum) { WaGecmis.hepsi(c).map { WaGecmis.aramaKaydi(it) } }
    BackHandler(enabled = duzenle) { duzenle = false; secili.clear() }
    SecimModu(duzenle)
    LaunchedEffect(gecmis) { CevapsizAlici.okundu(c) }
    // 1.28: arama geçmişinde ad kayıtlı olmasa da rehberdeki adla bulunsun
    val adlar = remember(a.kisiler.value) { a.kisiler.value.associate { Numara.sade(it.numara).takeLast(10) to it.ad.lowercase(Veri.tr) } }
    val liste = remember(gecmis, wa, filtre, hatFiltre, ara, Depo.aramaGrupla, adlar) {
        val s = ara.trim().lowercase(Veri.tr)
        grupla16((if (wa.isEmpty()) gecmis else (gecmis + wa).sortedByDescending { it.zaman }).filter { k ->
            (filtre == 0 || (k.cevapsiz && !k.engellendi)) && (hatFiltre < 0 || Veri.hatSirasi(c, k.hesap) == hatFiltre) &&
                (s.isEmpty() || (k.ad ?: "").lowercase(Veri.tr).contains(s) || (adlar[Numara.sade(k.numara).takeLast(10)]?.contains(s) == true) || Numara.sade(k.numara).contains(Numara.sade(s).ifEmpty { "\u0000" }))
        })
    }
    fun sil(gruplar: List<Grup16>) {
        val hepsi = gruplar.flatMap { it.hepsi }
        val (waK, tel) = hepsi.partition { it.whatsapp }
        if (tel.isNotEmpty()) Rehber.gecmisSil(c, tel)
        if (waK.isNotEmpty()) WaGecmis.sil(c, waK.map { it.numara.removePrefix("wa:") }.toSet())
        secili.clear(); a.yenile()
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HapDugme(if (duzenle) "Bitti" else "Düzenle") { duzenle = !duzenle; secili.clear() }
            Spacer(Modifier.weight(1f))
            Bolmeli(listOf("Tümü", "Cevapsız"), filtre) { filtre = it }
            Spacer(Modifier.weight(1f))
            if (duzenle) Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Ik.kutu).clickable(enabled = gecmis.isNotEmpty()) { temizleSor = true }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Yazi("Temizle", 15.sp, if (gecmis.isNotEmpty()) Ik.kirmizi else Ik.ipucu, FontWeight.SemiBold)
            } else Box {
                YuvarlakDugme("filtre", "Süz ve ayarlar") { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = Modifier.background(Ik.kutu)) {
                    DropdownMenuItem(text = { Yazi((if (hatFiltre < 0) "✓  " else "     ") + "Bütün hatlar", 15.sp, Ik.yazi) }, onClick = { hatFiltre = -1; menu = false })
                    hatlar.forEach { h ->
                        DropdownMenuItem(text = { Yazi((if (hatFiltre == h.sira) "✓  " else "     ") + "${h.baslik} · ${h.ad}", 15.sp, Ik.yazi) }, onClick = { hatFiltre = h.sira; menu = false })
                    }
                    DropdownMenuItem(text = { Yazi("     Ayarlar", 15.sp, Ik.yazi) }, onClick = { menu = false; a.git("ayarlar") })
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BuyukBaslik("Son Aramalar")
            Spacer(Modifier.weight(1f))
        }
        if (!a.kurulumTam.value) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ik.kirmizi.copy(alpha = 0.14f)).clickable { a.git("kurulum") }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Yazi(if (a.rolReddedildi.value) "Telefon izni kilitledi. Nasıl açılacağını göster" else if (!a.varsayilanMi()) "Varsayılan telefon uygulaması yap" else "Rehber ve arama izinlerini aç", 14.sp, Ik.kirmizi, FontWeight.Medium, modifier = Modifier.weight(1f), satir = 2)
                Yazi("Ayarla", 14.sp, Ik.mavi, FontWeight.SemiBold)
            }
        }
        if (a.kurulumTam.value && !duzenle) TelBaglantisiUyarisi(a)
        LaunchedEffect(SonAramaTest.ara.value) { SonAramaTest.ara.value?.let { ara = it; SonAramaTest.ara.value = null } }
        if (!duzenle) AramaKutusu(ara) { ara = it }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // 1.28: son aramalarda sonuç yoksa rehberde eşleşen kişiler gösterilir
            val rehberSonuc = remember(ara, a.kisiler.value, liste.isEmpty()) {
                val q = ara.trim().lowercase(Veri.tr); val qs = Numara.sade(q)
                if (q.isEmpty() || liste.isNotEmpty()) emptyList()
                else a.kisiler.value.filter { it.ad.lowercase(Veri.tr).contains(q) || (qs.length >= 3 && Numara.sade(it.numara).contains(qs)) }
                    .distinctBy { it.id to Numara.sade(it.numara) }.sortedBy { it.ad.lowercase(Veri.tr) }.take(40)
            }
            val aranabilir = remember(ara) { Numara.sade(ara).let { d -> if (d.length >= 3 && ara.trim().all { it.isDigit() || it in "+ ()-" }) ara.trim() else null } }
            if (liste.isEmpty() && rehberSonuc.isEmpty() && aranabilir == null) Yazi(if (ara.isNotBlank()) "Sonuç yok" else if (filtre == 1) "Cevapsız arama yok" else "Son arama yok", 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = if (duzenle) 20.dp else 120.dp)) {
                if (liste.isEmpty() && (rehberSonuc.isNotEmpty() || aranabilir != null)) {
                    item(key = "rb_baslik") {
                        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
                            Yazi("Son aramalarda yok", 13.5.sp, Ik.alt)
                            Spacer(Modifier.height(10.dp))
                            if (rehberSonuc.isNotEmpty()) Yazi("Rehberde bulunanlar", 15.sp, Ik.alt, FontWeight.SemiBold)
                        }
                        Cizgi(16)
                    }
                    items(rehberSonuc, key = { "rb" + it.id + it.numara }) { k ->
                        Column(Modifier.fillMaxWidth().animateItemPlacement()) {
                            Row(Modifier.fillMaxWidth().clickable { a.git("kisi:" + k.id) }.padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                IosAvatar(k.ad, 44.dp); Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Yazi(k.ad, 16.5.sp, Ik.yazi, FontWeight.Medium)
                                    Yazi(Numara.guzel(k.numara), 13.5.sp, Ik.alt, modifier = Modifier.numaraKopyala(k.numara))
                                }
                                Box(Modifier.size(38.dp).clip(CircleShape).background(Ik.kutu).semantics { contentDescription = k.ad + " ara" }.clickable { a.ara(k.numara) }, contentAlignment = Alignment.Center) {
                                    CizgiIkon("tel_dolu", 18.dp, Ik.mavi)
                                }
                            }
                            Cizgi(72)
                        }
                    }
                    if (aranabilir != null && rehberSonuc.isEmpty()) item(key = "rb_ara") {
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().clickable { a.ara(aranabilir) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(44.dp).clip(CircleShape).background(Ik.yesil), contentAlignment = Alignment.Center) { CizgiIkon("tel_dolu", 20.dp, Color.White) }
                                Spacer(Modifier.width(12.dp)); Yazi(Numara.guzel(aranabilir) + " numarasını ara", 16.5.sp, Ik.mavi, FontWeight.Medium)
                            }
                            Cizgi(72)
                            Row(Modifier.fillMaxWidth().clickable { a.git("kisi_yeni:" + aranabilir) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(44.dp).clip(CircleShape).background(Ik.kutu), contentAlignment = Alignment.Center) { CizgiIkon("kisiekle", 20.dp, Ik.mavi, 2f) }
                                Spacer(Modifier.width(12.dp)); Yazi("Rehbere kaydet", 16.5.sp, Ik.mavi, FontWeight.Medium)
                            }
                        }
                    }
                }
                items(liste, key = { it.anahtar() }) { g ->
                    val an = g.anahtar()
                    val iz = remember(odakIzleri, g.k) { val sd = Numara.sade(g.k.numara); odakIzleri.filter { Numara.sade(it.numara) == sd && kotlin.math.abs(it.zaman - g.k.zaman) < 120_000 }.minByOrNull { kotlin.math.abs(it.zaman - g.k.zaman) } }
                    Box(Modifier.animateItemPlacement(androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow))) {
                        SonAramaSatiri(a, g, kayitlar, duzenle, an in secili, { if (an in secili) secili.remove(an) else secili.add(an) }, iz) { sil(listOf(g)) }
                    }
                }
            }
        }
        if (duzenle) SecimCubugu(
            Triple(if (secili.size == liste.size && liste.isNotEmpty()) "Seçimi Kaldır" else "Tümünü Seç", liste.isNotEmpty()) { if (secili.size == liste.size) secili.clear() else { secili.clear(); secili.addAll(liste.map { it.anahtar() }) } },
            Triple(if (secili.isEmpty()) "Sil" else "Sil (${secili.size})", secili.isNotEmpty()) { silSor = true }
        )
    }
    if (silSor) OnayPenceresi("Aramalar silinsin mi?", "Seçilen ${secili.size} satır arama geçmişinden silinecek.", "Sil", { silSor = false }) {
        silSor = false; sil(liste.filter { it.anahtar() in secili })
    }
    if (temizleSor) OnayPenceresi("Tüm Son Aramalar temizlensin mi?", "Bütün arama geçmişi silinecek. Görüşme kayıtları silinmez.", "Tümünü Temizle", { temizleSor = false }) {
        temizleSor = false; Rehber.gecmisTemizle(c); WaGecmis.temizle(c); secili.clear(); duzenle = false; a.yenile()
    }
}

/**
 * 1.18: internetteki tel: bağlantısını kim açıyor? Honor 400'de "Kişiler" (telefon+rehber tek sistem uygulaması)
 * kendini öncelikli tanımlıyor; varsayılanları temizlemek işe yaramıyor, başka uygulama bunu değiştiremiyor.
 * 1.19: kart en fazla bir kez görünür, "Kapat" ile bir daha çıkmaz; durum Ayarlar > Aramalar'da yazar.
 */
@Composable
private fun TelBaglantisiUyarisi(a: AnaEkran) {
    val c = LocalContext.current
    val tercih = remember { c.getSharedPreferences("ayar18", android.content.Context.MODE_PRIVATE) }
    var kapali by remember { mutableStateOf(tercih.getBoolean("telKartKapali", false)) }
    if (kapali) return
    var sahip by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { sahip = a.telBaglantisiSahibi() }
    val yasam = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(yasam) {
        val g = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) sahip = a.telBaglantisiSahibi() }
        yasam.lifecycle.addObserver(g); onDispose { yasam.lifecycle.removeObserver(g) }
    }
    val s = sahip ?: return
    val eskiAd = remember(s) { telSahibiAdi(c, s) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ik.mavi.copy(alpha = 0.13f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Yazi(if (s == "secim") "İnternette bir numaraya dokununca telefon hangi uygulamayla açacağını sorar. Listeden Telefon'u seçip \"Her zaman\"a bas."
            else "İnternetteki \"Ara\" düğmeleri \"$eskiAd\" uygulamasını açıyor; telefon bunu kendi uygulamasına ayırmış, başka uygulama değiştiremiyor. Yedek yol: numarayı basılı tutup seçince çıkan menüde \"Telefon ile ara\"ya bas ya da kopyala, Tuş Takımı yapıştırmayı önerir.", 13.5.sp, Ik.yazi, satir = 7)
        Yazi("Kapat", 14.sp, Ik.mavi, FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp).clickable { tercih.edit().putBoolean("telKartKapali", true).apply(); kapali = true }.padding(top = 4.dp, bottom = 4.dp, end = 12.dp))
    }
}

fun telSahibiAdi(c: android.content.Context, s: String): String =
    try { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(s, 0)).toString() } catch (_: Exception) { "telefonun kendi uygulaması" }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SonAramaSatiri(a: AnaEkran, g: Grup16, kayitlar: List<Gorusme>, duzenle: Boolean, secili: Boolean, sec: () -> Unit, iz: OdakIz?, sil: () -> Unit) {
    val k = g.k
    val c = LocalContext.current
    val ad = k.ad?.ifBlank { null } ?: remember(k.numara) { if (k.whatsapp) null else Veri.adBul(a, k.numara) }
    val hatlar by a.hatlar
    // 1.23: WhatsApp satırı: kişinin rehberdeki numarası (dokununca kişi kartı)
    val waNumara = if (k.whatsapp) remember(k.ad, a.kisiler.value) { a.kisiler.value.firstOrNull { it.ad.equals(k.ad, true) }?.numara } else null
    fun waAc() { if (waNumara != null) a.git("bilgi:$waNumara") else try { a.startActivity(a.packageManager.getLaunchIntentForPackage("com.whatsapp")) } catch (_: Exception) {} }
    val sira = remember(k.hesap) { Veri.hatSirasi(a, k.hesap) }
    val kayitVar = remember(kayitlar, k) { val s = Numara.sade(k.numara); kayitlar.any { Numara.sade(it.numara) == s && kotlin.math.abs(it.zaman - k.zaman) < 3 * 60_000 } }
    var menu by remember { mutableStateOf(false) }
    var engelli by remember(k.numara) { mutableStateOf(k.numara.isNotBlank() && Rehber.engelliMi(c, k.numara)) }
    Box {
        KaydirSatir(if (engelli) "Engeli kaldır" else "Engelle", if (k.numara.isBlank() || k.whatsapp) null else ({
            if (Rehber.engelle(c, k.numara, !engelli)) { engelli = !engelli; android.widget.Toast.makeText(c, if (engelli) "Engellendi. Bu numara artık aramaz ve mesaj atamaz." else "Engel kaldırıldı", android.widget.Toast.LENGTH_SHORT).show() }
        }), sil, etkin = !duzenle) { acik, kapat ->
        Column(Modifier.background(Ik.zemin)) {
            Row(
                Modifier.fillMaxWidth().combinedClickable(onClick = { if (acik) kapat() else if (duzenle) sec() else if (k.whatsapp) waAc() else a.ara(k.numara) }, onLongClick = { if (duzenle) sec() else menu = true })
                    .padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (duzenle) { SecimDairesi(secili); Spacer(Modifier.width(12.dp)) }
                IosAvatar(ad, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Yazi((ad ?: Numara.guzel(k.numara).let { if (it == "Gizli numara") "Gizli numara" else it }) + if (g.adet > 1) " (${g.adet})" else "", 16.5.sp, if (k.engellendi) Ik.alt else if (k.cevapsiz) Ik.kirmizi else Ik.yazi, FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val izOdak = iz?.let { OdakDepo.odak(it.odak) }
                        if (k.whatsapp) {
                            Box(Modifier.size(15.dp).clip(RoundedCornerShape(4.5.dp)).background(Color(0xFF25D366)), contentAlignment = Alignment.Center) { CizgiIkon("tel_dolu", 10.dp, Color.White) }
                            Spacer(Modifier.width(5.dp))
                            Yazi(when (k.tur) {
                                android.provider.CallLog.Calls.REJECTED_TYPE -> "WhatsApp · odakta reddedildi"
                                android.provider.CallLog.Calls.MISSED_TYPE -> "WhatsApp · cevapsız"
                                android.provider.CallLog.Calls.OUTGOING_TYPE -> "WhatsApp · giden"
                                else -> "WhatsApp · gelen"
                            } + if (k.sure > 0) " · " + (if (k.sure >= 60) "${k.sure / 60} dk ${k.sure % 60} sn" else "${k.sure} sn") else "", 13.sp, Color(0xFF25D366), FontWeight.Medium)
                        } else if (iz != null && iz.tur == "red" && !k.giden) {
                            // 1.21: odak açıkken reddedildi
                            OdakRozet(izOdak?.renk ?: "teal", izOdak?.simge ?: "ay", 15.dp, 0.3f)
                            Spacer(Modifier.width(5.dp))
                            Yazi("Odakta reddedildi · " + (if (iz.mesaj) "mesaj gitti" else if (sira >= 0) "SIM ${sira + 1}" else "cep"), 13.sp, odakAcik(izOdak?.renk ?: "teal"), FontWeight.Medium)
                        } else if (iz != null && iz.tur == "tekrar" && !k.giden) {
                            Box(Modifier.size(15.dp).clip(RoundedCornerShape(4.5.dp)).background(Color(0xFFFF9F0A)), contentAlignment = Alignment.Center) { CizgiIkon("tekrar", 11.dp, Color.White, 2.2f) }
                            Spacer(Modifier.width(5.dp))
                            Yazi("Tekrar aradı, geçti" + if (sira >= 0) " · SIM ${sira + 1}" else "", 13.sp, Color(0xFFFF9F0A), FontWeight.Medium)
                        } else {
                        CizgiIkon(if (k.engellendi) "yasak" else if (k.giden) "yon_cikis" else "yon_giris", 13.dp, Ik.alt, 1.8f)
                        Spacer(Modifier.width(4.dp))
                        if (sira >= 0 && hatlar.size > 1) { Spacer(Modifier.width(2.dp)); SimRozet(sira, 14.dp); Spacer(Modifier.width(5.dp)) }
                        Yazi((if (k.engellendi) "Engellendi · " else "") + (if (ad != null) "cep" else if (k.numara.isBlank()) "Gizli numara" else "Türkiye"), 13.5.sp, Ik.alt)
                        }
                        if (kayitVar) {
                            Spacer(Modifier.width(8.dp)); Box(Modifier.size(6.dp).clip(CircleShape).background(Ik.kirmizi)); Spacer(Modifier.width(4.dp))
                            Yazi("Kayıt", 12.5.sp, Ik.kirmizi, FontWeight.Medium)
                        }
                    }
                }
                Yazi(zamanYazi(k.zaman), 14.sp, Ik.alt)
                if (!duzenle) {
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Ik.kutu).semantics { contentDescription = "Bilgi" }.clickable { if (k.whatsapp) waAc() else a.git("bilgi:" + k.numara) }, contentAlignment = Alignment.Center) {
                        Yazi("i", 18.sp, Ik.mavi, FontWeight.SemiBold)
                    }
                }
            }
            Cizgi(if (duzenle) 108 else 72)
        }
        }
        if (k.whatsapp) IosMenu(menu, { menu = false }, listOfNotNull(
            if (waNumara != null) MenuOgesi("Telefonla Ara", "tel") { a.ara(waNumara) } else null,
            MenuOgesi("Kişi Bilgisi", "bilgi") { waAc() },
            MenuOgesi("Sil", "cop") { sil() }
        )) else IosMenu(menu, { menu = false }, listOfNotNull(
            MenuOgesi("Ara", "tel") { a.ara(k.numara) },
            MenuOgesi("Mesaj Gönder", "mesaj") { Rehber.mesaj(c, k.numara) },
            MenuOgesi("Kişi Bilgisi", "bilgi") { a.git("bilgi:" + k.numara) },
            if (ad == null && k.numara.isNotBlank()) MenuOgesi("Rehbere Kaydet", "kisiekle") { a.git("kisi_yeni:" + k.numara) } else null,
            MenuOgesi("Numarayı Kopyala", "dosya") { kopyala(c, k.numara) },
            if (k.numara.isNotBlank()) (if (Rehber.engelliMi(c, k.numara)) MenuOgesi("Engeli Kaldır", "yasak") { Rehber.engelle(c, k.numara, false); android.widget.Toast.makeText(c, "Engel kaldırıldı", android.widget.Toast.LENGTH_SHORT).show() }
                else MenuOgesi("Bu Arayanı Engelle", "yasak") { if (Rehber.engelle(c, k.numara, true)) android.widget.Toast.makeText(c, "Engellendi. Bu numara artık aramaz ve mesaj atamaz.", android.widget.Toast.LENGTH_LONG).show() }) else null,
            MenuOgesi("Sil", "cop") { sil() }
        ), ad ?: Numara.guzel(k.numara), if (ad != null) Numara.guzel(k.numara) else null)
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
    val titret16 = androidx.compose.ui.platform.LocalHapticFeedback.current
    DisposableEffect(Unit) { onDispose { ton?.release() } }
    // 1.19: internetten kopyalanan numara tuş takımında önerilsin (Honor tel: bağlantılarını kendi uygulamasına veriyor)
    var panodaki by remember { mutableStateOf<String?>(null) }
    val yasamT = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(yasamT) {
        fun bak() { panodaki = try { a.getSystemService(android.content.ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(a)?.toString()?.let { a.numaraBul(it) } } catch (_: Exception) { null } }
        val g = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) bak() }
        bak(); yasamT.lifecycle.addObserver(g); onDispose { yasamT.lifecycle.removeObserver(g) }
    }
    val eslesen = remember(numara, kisiler) { val s = Numara.sade(numara); if (s.length < 3) null else kisiler.firstOrNull { Numara.sade(it.numara).endsWith(s) || Numara.sade(it.numara) == s } }
    // 1.23: arama düğmesi alt çubuğa yapışmasın (telefonun alt çubuk boşluğu da hesaba katılır); tuşlar ekranda dengeli dursun
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = 90.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            Yazi(if (numara.isEmpty()) "" else Numara.guzel(numara).let { if (it == "Gizli numara") numara else it }, if (numara.length > 13) 26.sp else 32.sp, Ik.yazi, FontWeight.Normal, modifier = Modifier.numaraKopyala(numara))
        }
        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
            if (eslesen != null) Yazi(eslesen.ad, 14.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { numara = eslesen.numara })
            else if (Numara.sade(numara).length >= 7) Yazi("Numara Ekle", 14.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { a.rehbereEkle(numara) })
            else if (numara.isEmpty() && panodaki != null) Yazi("Kopyalanan numarayı yapıştır: " + Numara.guzel(panodaki!!), 14.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { numara = panodaki!! })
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
                            .combinedClickable(onClick = { numara += n; ton?.startTone(ton16(n), 120); GizliKod.kontrol(a, numara) { numara = "" } }, onLongClick = { titret16.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                if (n == "0") numara += "+" else if (n == "1" && numara.isEmpty()) GizliKod.sesliMesaj(a)
                                else if (numara.isEmpty() && n in "23456789") { val h = Depo.hizliArama(n); if (h != null) a.ara(h) else { android.widget.Toast.makeText(a, "$n tuşuna kişi atanmadı. Ayarlar › Hızlı arama", android.widget.Toast.LENGTH_SHORT).show(); a.git("a_hizli") } } }),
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
        Spacer(Modifier.weight(0.35f))
    }
}

// ---------------------------------------------------------------- KİŞİLER
private val TR_HARF = "ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ".map { it.toString() } + "#"
private fun harfi(ad: String): String {
    val h = ad.trim().firstOrNull()?.uppercase(Veri.tr) ?: return "#"
    return if (h in TR_HARF) h else "#"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosKisiler(a: AnaEkran) {
    val c = LocalContext.current
    val kisiler by a.kisiler
    var ara by remember { mutableStateOf("") }
    var secim by remember { mutableStateOf(false) }
    var silSor by remember { mutableStateOf(false) }
    val secili = remember { mutableStateListOf<Long>() }
    val coll = remember { Collator.getInstance(Veri.tr) }
    BackHandler(enabled = secim) { secim = false; secili.clear() }
    SecimModu(secim)
    val tekil = remember(kisiler) { kisiler.distinctBy { it.id } }
    val gruplar = remember(tekil, ara) {
        val s = ara.trim().lowercase(Veri.tr)
        tekil.filter { s.isEmpty() || it.ad.lowercase(Veri.tr).contains(s) || Numara.sade(it.numara).contains(Numara.sade(s).ifEmpty { "\u0000" }) }
            .sortedWith { x, y -> coll.compare(x.ad, y.ad) }.groupBy { harfi(it.ad) }.toSortedMap(compareBy { TR_HARF.indexOf(it) })
    }
    val gorunen = remember(gruplar) { gruplar.values.flatten().map { it.id } }
    val durum = rememberLazyListState()
    val alan = rememberCoroutineScope()
    val basIndeks = remember(gruplar) { var i = 1; gruplar.map { (h, l) -> val b = i; i += l.size + 1; h to b }.toMap() }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HapDugme(if (secim) "Vazgeç" else "Seç") { secim = !secim; secili.clear() }
            Yazi(if (secim) (if (secili.isEmpty()) "Kişi seç" else "${secili.size} seçildi") else "Kişiler", 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.weight(1f).wrapContentWidth())
            if (!secim) YuvarlakDugme("arti", "Yeni kişi") { a.git("kisi_yeni:") } else Spacer(Modifier.size(40.dp))
        }
        Spacer(Modifier.height(12.dp))
        AramaKutusu(ara) { ara = it }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (gruplar.isEmpty()) Yazi(if (ara.isNotBlank()) "Sonuç yok" else "Rehberde kişi yok", 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            LazyColumn(Modifier.fillMaxSize().padding(end = 18.dp), state = durum, contentPadding = PaddingValues(bottom = if (secim) 20.dp else 120.dp)) {
                item(key = "ust") {
                    if (!secim && ara.isBlank() && tekil.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Yazi("${tekil.size} kişi", 13.5.sp, Ik.alt, modifier = Modifier.weight(1f))
                    }
                }
                gruplar.forEach { (h, l) ->
                    item(key = "h$h") {
                        Column(Modifier.fillMaxWidth().background(Ik.zemin)) {
                            Yazi(h, 15.sp, Ik.alt, FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp))
                            Cizgi(16)
                        }
                    }
                    items(l, key = { "k" + it.id }) { k ->
                        var menu by remember { mutableStateOf(false) }
                        val on = k.id in secili
                        Box(Modifier.animateItemPlacement(androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow))) {
                            KaydirSatir(if (remember(k.numara, a.kisiler.value) { Rehber.engelliMi(c, k.numara) }) "Engeli kaldır" else "Engelle", if (k.numara.isBlank()) null else ({
                                val e = Rehber.engelliMi(c, k.numara)
                                if (Rehber.engelle(c, k.numara, !e)) { android.widget.Toast.makeText(c, if (!e) "${k.ad} engellendi" else "${k.ad} için engel kaldırıldı", android.widget.Toast.LENGTH_SHORT).show(); a.yenile() }
                            }), { secili.clear(); secili.add(k.id); silSor = true }, etkin = !secim, silHemen = false) { acik, kapat ->
                            Column(Modifier.fillMaxWidth().background(Ik.zemin).combinedClickable(
                                onClick = { if (acik) kapat() else if (secim) { if (on) secili.remove(k.id) else secili.add(k.id) } else a.git("kisi:" + k.id) },
                                onLongClick = { if (secim) { if (on) secili.remove(k.id) else secili.add(k.id) } else menu = true }
                            )) {
                                Row(Modifier.padding(start = 16.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (secim) { SecimDairesi(on); Spacer(Modifier.width(12.dp)) }
                                    IosAvatar(k.ad, 42.dp); Spacer(Modifier.width(14.dp))
                                    Yazi(k.ad, 17.sp, Ik.yazi, FontWeight.Normal, modifier = Modifier.weight(1f))
                                    if (k.yildiz) { CizgiIkon("yildiz_dolu", 15.dp, Ik.alt); Spacer(Modifier.width(12.dp)) }
                                }
                                Cizgi(if (secim) 108 else 72)
                            }
                            }
                            IosMenu(menu, { menu = false }, listOf(
                                MenuOgesi("Ara", "tel") { a.ara(k.numara) },
                                MenuOgesi("Mesaj Gönder", "mesaj") { Rehber.mesaj(c, k.numara) },
                                MenuOgesi(if (k.yildiz) "Favorilerden Çıkar" else "Favorilere Ekle", "yildiz") { Rehber.yildiz(c, k.id, !k.yildiz); a.yenile() },
                                MenuOgesi("Düzenle", "kalem") { a.git("kisi_duzen:" + k.id) },
                                MenuOgesi("Kişiyi Paylaş", "paylas") { Rehber.paylas(c, k.id) },
                                MenuOgesi("Sil", "cop") { secili.clear(); secili.add(k.id); silSor = true }
                            ), k.ad, Numara.guzel(k.numara))
                        }
                    }
                }
            }
            if (!secim && ara.isBlank() && gruplar.size > 3) {
                // 1.26: harf çubuğu ekran boyunca uzun; parmağı gezdirince yanda büyük harf çıkar, her harfte hafif titreşim
                var yuk by remember { mutableStateOf(1) }
                var tutulan by remember { mutableStateOf<String?>(null) }
                var tutulanY by remember { mutableStateOf(0f) }
                val titret = androidx.compose.ui.platform.LocalHapticFeedback.current
                fun git(y: Float) {
                    val i = ((y / yuk) * TR_HARF.size).toInt().coerceIn(0, TR_HARF.size - 1)
                    val h = TR_HARF.drop(i).firstOrNull { it in basIndeks } ?: TR_HARF.take(i).lastOrNull { it in basIndeks } ?: return
                    tutulanY = y.coerceIn(0f, yuk.toFloat())
                    if (h != tutulan) { tutulan = h; titret.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); alan.launch { durum.scrollToItem(basIndeks[h] ?: 0) } }
                }
                Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(top = 4.dp, bottom = 96.dp)) {
                    val buyukluk by androidx.compose.animation.core.animateFloatAsState(if (tutulan != null) 1f else 0f, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 600f), label = "harf")
                    Column(
                        Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(22.dp).clip(RoundedCornerShape(11.dp))
                            .background(if (tutulan != null) Ik.kutu.copy(alpha = 0.8f) else Color.Transparent)
                            .onSizeChanged { yuk = it.height }
                            .semantics { contentDescription = "Harf çubuğu" }
                            .pointerInput(gruplar) {
                                awaitEachGesture {
                                    val d = awaitFirstDown(); git(d.position.y)
                                    do { val e = awaitPointerEvent(); e.changes.firstOrNull()?.let { ch -> if (ch.pressed) { git(ch.position.y); ch.consume() } } } while (e.changes.any { it.pressed })
                                    tutulan = null
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TR_HARF.forEach { h ->
                            val on = h == tutulan
                            Yazi(h, if (on) 12.5.sp else 10.5.sp, if (on) Ik.yazi else if (h in basIndeks) Ik.mavi else Ik.ipucu, if (on) FontWeight.Bold else FontWeight.SemiBold)
                        }
                    }
                    if (buyukluk > 0.01f) {
                        val y = with(androidx.compose.ui.platform.LocalDensity.current) { tutulanY.toDp() }
                        Row(Modifier.align(Alignment.TopEnd).offset(x = (-30).dp, y = y - 32.dp).graphicsLayer { scaleX = buyukluk; scaleY = buyukluk; alpha = buyukluk.coerceIn(0f, 1f); transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f) }, verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(64.dp).clip(CircleShape).background(Ik.mavi), contentAlignment = Alignment.Center) { Yazi(tutulan ?: "", 32.sp, Color.White, FontWeight.Bold) }
                        }
                    }
                }
            }
        }
        if (secim) SecimCubugu(
            Triple(if (secili.size == gorunen.size && gorunen.isNotEmpty()) "Seçimi Kaldır" else "Tümünü Seç", gorunen.isNotEmpty()) { if (secili.size == gorunen.size) secili.clear() else { secili.clear(); secili.addAll(gorunen) } },
            Triple("Paylaş", secili.size == 1) { secili.firstOrNull()?.let { Rehber.paylas(c, it) } },
            Triple(if (secili.isEmpty()) "Sil" else "Sil (${secili.size})", secili.isNotEmpty()) { silSor = true }
        )
    }
    if (silSor) OnayPenceresi(if (secili.size == 1) "Kişi silinsin mi?" else "${secili.size} kişi silinsin mi?", "Seçilen kişiler telefonun rehberinden de silinecek. Geri alınamaz.", "Sil", { silSor = false; if (!secim) secili.clear() }) {
        silSor = false
        val n = Rehber.sil(c, secili.toList())
        android.widget.Toast.makeText(c, if (n == secili.size) "$n kişi silindi" else "$n kişi silindi, ${secili.size - n} kişi silinemedi", android.widget.Toast.LENGTH_SHORT).show()
        secili.clear(); secim = false; a.yenile()
    }
}

// ---------------------------------------------------------------- FAVORİLER
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosFavoriler(a: AnaEkran) {
    val c = LocalContext.current
    val kisiler by a.kisiler
    var duzenle by remember { mutableStateOf(false) }
    val coll = remember { Collator.getInstance(Veri.tr) }
    val yildizli = remember(kisiler) { kisiler.filter { it.yildiz }.distinctBy { it.id }.sortedWith(compareBy<Kisi> { if (it.sabit > 0) it.sabit else Int.MAX_VALUE }.thenComparator { x, y -> coll.compare(x.ad, y.ad) }) }
    val sira = remember(yildizli) { mutableStateListOf<Kisi>().apply { addAll(yildizli) } }
    val sik = kisiler.filter { it.kez > 0 && !it.yildiz }.sortedByDescending { it.kez }.distinctBy { it.id }.take(8)
    BackHandler(enabled = duzenle) { duzenle = false }
    fun tası(i: Int, j: Int) {
        if (j !in sira.indices) return
        val x = sira.removeAt(i); sira.add(j, x)
        Rehber.sirala(c, sira.map { it.id })
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (yildizli.isNotEmpty() || duzenle) HapDugme(if (duzenle) "Bitti" else "Düzenle") { if (duzenle) a.yenile(); duzenle = !duzenle }
            Spacer(Modifier.weight(1f))
            if (!duzenle) YuvarlakDugme("arti", "Favori ekle") { a.git("favori_sec") }
        }
        BuyukBaslik("Favoriler")
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (sira.isEmpty() && sik.isEmpty()) Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Yazi("Favori yok", 20.sp, Ik.yazi, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Yazi("Sık aradığın kişileri + ile ekle.", 14.sp, Ik.alt)
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
                if (sira.isNotEmpty()) item { Yazi("Favoriler", 15.sp, Ik.alt, FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp)) }
                itemsIndexed(sira, key = { _, k -> "y" + k.id }) { i, k ->
                    Box(Modifier.animateItemPlacement(androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow))) {
                    FavoriSatiri(a, k, duzenle, cikar = { Rehber.yildiz(c, k.id, false); sira.remove(k); a.yenile() },
                        yukari = if (i > 0) ({ tası(i, i - 1) }) else null, asagi = if (i < sira.size - 1) ({ tası(i, i + 1) }) else null)
                    }
                }
                if (sik.isNotEmpty() && !duzenle) item { Yazi("Sık aradıkların", 15.sp, Ik.alt, FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 6.dp)) }
                if (!duzenle) items(sik, key = { "s" + it.id }) { k -> FavoriSatiri(a, k, false, null, null, null) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriSatiri(a: AnaEkran, k: Kisi, duzenle: Boolean, cikar: (() -> Unit)?, yukari: (() -> Unit)?, asagi: (() -> Unit)?) {
    val c = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(Modifier.fillMaxWidth().combinedClickable(onClick = { if (!duzenle) a.ara(k.numara) }, onLongClick = { if (!duzenle) menu = true })) {
            Row(Modifier.padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                if (duzenle && cikar != null) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(Ik.kirmizi).semantics { contentDescription = "Favoriden çıkar" }.clickable { cikar() }, contentAlignment = Alignment.Center) { Box(Modifier.size(11.dp, 2.dp).background(Color.White)) }
                    Spacer(Modifier.width(12.dp))
                }
                IosAvatar(k.ad, 44.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Yazi(k.ad, 16.5.sp, Ik.yazi, FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) { CizgiIkon("tel", 12.dp, Ik.alt, 1.8f); Spacer(Modifier.width(4.dp)); Yazi(Numara.guzel(k.numara), 13.5.sp, Ik.alt) }
                }
                if (duzenle) {
                    Box(Modifier.size(36.dp).clip(CircleShape).semantics { contentDescription = "Yukarı taşı" }.clickable(enabled = yukari != null) { yukari?.invoke() }, contentAlignment = Alignment.Center) { CizgiIkon("yukari", 20.dp, if (yukari != null) Ik.mavi else Ik.kutu2, 2.2f) }
                    Box(Modifier.size(36.dp).clip(CircleShape).semantics { contentDescription = "Aşağı taşı" }.clickable(enabled = asagi != null) { asagi?.invoke() }, contentAlignment = Alignment.Center) { CizgiIkon("asagi", 20.dp, if (asagi != null) Ik.mavi else Ik.kutu2, 2.2f) }
                } else Box(Modifier.size(34.dp).clip(CircleShape).background(Ik.kutu).semantics { contentDescription = "Bilgi" }.clickable { a.git("kisi:" + k.id) }, contentAlignment = Alignment.Center) { Yazi("i", 18.sp, Ik.mavi, FontWeight.SemiBold) }
            }
            Cizgi(72)
        }
        IosMenu(menu, { menu = false }, listOf(
            MenuOgesi("Ara", "tel") { a.ara(k.numara) },
            MenuOgesi("Mesaj Gönder", "mesaj") { Rehber.mesaj(c, k.numara) },
            MenuOgesi("Kişi Bilgisi", "bilgi") { a.git("kisi:" + k.id) },
            MenuOgesi(if (k.yildiz) "Favorilerden Çıkar" else "Favorilere Ekle", "yildiz") { Rehber.yildiz(c, k.id, !k.yildiz); a.yenile() }
        ), k.ad, Numara.guzel(k.numara))
    }
}

// ---------------------------------------------------------------- KAYITLAR
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosKayitlar(a: AnaEkran, geri: Boolean = false) {
    val c = LocalContext.current
    val surum = Depo.surum.collectAsState().value
    val hatlar by a.hatlar
    var filtre by remember { mutableStateOf(-1) }
    var duzenle by remember { mutableStateOf(false) }
    var silSor by remember { mutableStateOf(false) }
    val secili = remember { mutableStateListOf<String>() }
    val onizle by Onizleme.durum.collectAsState()
    var ara by remember { mutableStateOf("") }
    val hepsi = remember(surum) { Depo.gorusmeler() }
    val liste = hepsi.filter { g ->
        (filtre < 0 || g.hat == filtre) && (ara.isBlank() || (g.ad ?: Veri.adBul(c, g.numara) ?: "").lowercase(Veri.tr).contains(ara.trim().lowercase(Veri.tr)) || Numara.sade(g.numara).contains(Numara.sade(ara).ifEmpty { "\u0000" }))
    }
    BackHandler(enabled = duzenle) { duzenle = false; secili.clear() }
    SecimModu(duzenle)
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = if (geri) 4.dp else 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (geri && !duzenle) Row(Modifier.clickable { Onizleme.durdur(); a.geri() }.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CizgiIkon("geri", 22.dp, Ik.mavi, 2.4f); Yazi("Ayarlar", 17.sp, Ik.mavi)
            }
            if (geri && !duzenle) Spacer(Modifier.width(8.dp))
            HapDugme(if (duzenle) "Bitti" else "Seç") { duzenle = !duzenle; secili.clear() }
            Spacer(Modifier.weight(1f))
            if (hatlar.size > 1) Bolmeli(listOf("Tümü") + hatlar.map { it.baslik }, filtre + 1) { filtre = it - 1 }
            Spacer(Modifier.weight(1f))
            YuvarlakDugme("ayar", "Kayıt ayarları") { Onizleme.durdur(); a.git("a_kayit") }
        }
        BuyukBaslik("Kayıtlar")
        if (!duzenle) {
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
            if (hepsi.size > 3) { Spacer(Modifier.height(10.dp)); AramaKutusu(ara) { ara = it } }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (liste.isEmpty()) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Yazi(if (ara.isNotBlank()) "Sonuç yok" else "Kayıt Yok", 20.sp, Ik.yazi, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                if (ara.isBlank()) Yazi("Aramalar kaydedildikçe burada görünür.", 14.sp, Ik.alt)
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = if (duzenle) 20.dp else 120.dp)) {
                liste.groupBy { Zaman.gunAdi(it.zaman) }.forEach { (gun, l) ->
                    item(key = "g$gun") { Yazi(gun.uppercase(Veri.tr), 12.5.sp, Ik.alt, FontWeight.SemiBold, aralik = 0.6.sp, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 6.dp)) }
                    items(l, key = { it.dosya }) { g ->
                        val ad = g.ad ?: remember(g.numara) { Veri.adBul(c, g.numara) }
                        val f = java.io.File(Depo.kayitKlasor, g.dosya)
                        val cal = onizle?.anahtar == g.dosya
                        val on = g.dosya in secili
                        var menu by remember { mutableStateOf(false) }
                        Box {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ik.kutu)
                                .combinedClickable(onClick = { if (duzenle) { if (on) secili.remove(g.dosya) else secili.add(g.dosya) } else Onizleme.cal(f, g.dosya) }, onLongClick = { if (duzenle) { if (on) secili.remove(g.dosya) else secili.add(g.dosya) } else menu = true }).padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (duzenle) { SecimDairesi(on); Spacer(Modifier.width(10.dp)) }
                                    IosAvatar(ad, 38.dp); Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Yazi(ad ?: Numara.guzel(g.numara), 15.5.sp, Ik.yazi, FontWeight.Medium)
                                        Yazi(listOfNotNull(if (g.giden) "Giden" else "Gelen", if (g.hat >= 0) "SIM ${g.hat + 1}" else null, zamanYazi(g.zaman)).joinToString(" · "), 12.5.sp, Ik.alt)
                                    }
                                    Yazi("%d:%02d".format(g.sureMs / 60000, (g.sureMs / 1000) % 60), 13.5.sp, Ik.alt, FontWeight.Medium)
                                    if (!duzenle) {
                                        Spacer(Modifier.width(10.dp))
                                        Box(Modifier.size(32.dp).clip(CircleShape).background(if (cal) Ik.mavi else Ik.kutu2).semantics { contentDescription = if (cal) "Durdur" else "Dinle" }.clickable { Onizleme.cal(f, g.dosya) }, contentAlignment = Alignment.Center) {
                                            CizgiIkon(if (cal) "dur" else "oynat", 15.dp, if (cal) Color.White else Ik.yazi)
                                        }
                                    }
                                }
                                if (cal && onizle != null && !duzenle) {
                                    Spacer(Modifier.height(10.dp))
                                    val oran = (onizle!!.pozMs.toFloat() / maxOf(1L, onizle!!.sureMs)).coerceIn(0f, 1f)
                                    Dalga(Modifier.fillMaxWidth().height(18.dp), g.dosya.hashCode(), oran, Ik.mavi, Ik.kutu2, 48)
                                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Yazi(SesAraclari.sureYazi(onizle!!.pozMs), 11.sp, Ik.alt, modifier = Modifier.weight(1f))
                                        Yazi(SesAraclari.sureYazi(onizle!!.sureMs), 11.sp, Ik.alt)
                                    }
                                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Yazi("Paylaş", 14.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { Rehber.kayitPaylas(c, listOf(g.dosya)) }.padding(4.dp))
                                        Yazi("Kişi", 14.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { Onizleme.durdur(); a.git("bilgi:" + g.numara) }.padding(4.dp))
                                        Yazi("Sil", 14.sp, Ik.kirmizi, FontWeight.Medium, modifier = Modifier.clickable { secili.clear(); secili.add(g.dosya); silSor = true }.padding(4.dp))
                                    }
                                }
                            }
                            IosMenu(menu, { menu = false }, listOf(
                                MenuOgesi(if (cal) "Durdur" else "Dinle", if (cal) "dur" else "oynat") { Onizleme.cal(f, g.dosya) },
                                MenuOgesi("Paylaş", "paylas") { Rehber.kayitPaylas(c, listOf(g.dosya)) },
                                MenuOgesi("Kişi Bilgisi", "bilgi") { Onizleme.durdur(); a.git("bilgi:" + g.numara) },
                                MenuOgesi("Ara", "tel") { a.ara(g.numara) },
                                MenuOgesi("Sil", "cop") { secili.clear(); secili.add(g.dosya); silSor = true }
                            ))
                        }
                    }
                }
            }
        }
        if (duzenle) SecimCubugu(
            Triple(if (secili.size == liste.size && liste.isNotEmpty()) "Seçimi Kaldır" else "Tümünü Seç", liste.isNotEmpty()) { if (secili.size == liste.size) secili.clear() else { secili.clear(); secili.addAll(liste.map { it.dosya }) } },
            Triple("Paylaş", secili.isNotEmpty()) { Rehber.kayitPaylas(c, secili.toList()) },
            Triple(if (secili.isEmpty()) "Sil" else "Sil (${secili.size})", secili.isNotEmpty()) { silSor = true }
        )
    }
    if (silSor) OnayPenceresi(if (secili.size == 1) "Kayıt silinsin mi?" else "${secili.size} kayıt silinsin mi?", "Seçilen görüşme kayıtları silinecek. Geri alınamaz.", "Sil", { silSor = false; if (!duzenle) secili.clear() }) {
        silSor = false; Onizleme.durdur(); secili.toList().forEach { Depo.gorusmeSil(it) }; secili.clear(); duzenle = false
    }
}

@Composable
fun IosAnahtar(acik: Boolean, degis: (Boolean) -> Unit) {
    // 1.21: düğme kayarak, renk yavaşça değişir
    val x by androidx.compose.animation.core.animateDpAsState(if (acik) 20.dp else 0.dp, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 600f), label = "ax")
    val renk by androidx.compose.animation.animateColorAsState(if (acik) Ik.yesil else Ik.kutu2, androidx.compose.animation.core.tween(220), label = "ar")
    Box(
        Modifier.size(51.dp, 31.dp).clip(RoundedCornerShape(16.dp)).background(renk)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { degis(!acik) }.padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) { Box(Modifier.offset(x = x).size(27.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White)) }
}

/** Yalnız emülatör testi için: Son Aramalar arama kutusuna yazı koyar */
object SonAramaTest { val ara = androidx.compose.runtime.mutableStateOf<String?>(null) }
