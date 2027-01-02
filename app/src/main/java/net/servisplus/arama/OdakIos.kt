package net.servisplus.arama

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * 1.22: iPhone'daki Odak ekranlarının düzeni (İbrahim'in onayladığı taslak odak-v3/).
 * Ayarlar > Odak listesi, odak sayfası, Kişiler, Aramalara İzin Ver, Zamanlama, Otomatik yanıt
 * ve kontrol panelindeki düğmeye dokununca açılan odak listesi.
 */
private object Gr {
    private val k get() = Mod.koyu
    val arka get() = if (k) Color(0xFF000000) else Color(0xFFF2F2F7)
    val hucre get() = if (k) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val ayrac get() = if (k) Color(0xFF38383A) else Color(0xFFC6C6C8)
    val gri get() = if (k) Color(0xFF8E8E93) else Color(0xFF6D6D72)
    val ok get() = if (k) Color(0xFF5A5A5F) else Color(0xFFC4C4C7)
    val sonuk get() = if (k) Color(0xFF636366) else Color(0xFFB0B0B5)
    val bolme get() = if (k) Color(0xFF2C2C2E) else Color(0xFFE3E3E8)
    val bolmeSecili get() = if (k) Color(0xFF636366) else Color(0xFFFFFFFF)
}

// ---------------------------------------------------------------- ortak parçalar
@Composable
private fun Ust(geri: String?, baslik: String, geriTik: () -> Unit, baslikGorunur: Boolean = true, sag: @Composable RowScope.() -> Unit = {}) {
    Box(Modifier.fillMaxWidth().background(Gr.arka).statusBarsPadding().height(48.dp)) {
        if (geri != null) Row(
            Modifier.align(Alignment.CenterStart).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { geriTik() }
                .semantics { contentDescription = "Geri" }.padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CizgiIkon("geri", 24.dp, Ik.mavi, 2.6f)
            Yazi(geri, 17.sp, Ik.mavi, modifier = Modifier.widthIn(max = 110.dp))
        }
        androidx.compose.animation.AnimatedVisibility(baslikGorunur, Modifier.align(Alignment.Center), enter = androidx.compose.animation.fadeIn(tween(180)), exit = androidx.compose.animation.fadeOut(tween(150))) {
            Yazi(baslik, 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.widthIn(max = 200.dp))
        }
        Row(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) { sag() }
    }
}

@Composable
private fun Bolum(t: String) = Yazi(t.uppercase(Veri.tr), 13.sp, Gr.gri, modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 26.dp, bottom = 7.dp))

@Composable
private fun Dip(t: String) = Yazi(t, 13.sp, Gr.gri, satir = 6, modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 7.dp))

@Composable
private fun GGrup(modifier: Modifier = Modifier, icerik: @Composable ColumnScope.() -> Unit) {
    Column(modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Gr.hucre).animateContentSize(tween(220)), content = icerik)
}

@Composable
private fun GAyrac(sol: Dp = 16.dp) = Box(Modifier.fillMaxWidth().padding(start = sol).height(0.6.dp).background(Gr.ayrac))

@Composable
private fun Karo(renk: Color, ikon: String, boy: Dp = 29.dp) {
    Box(Modifier.size(boy).clip(RoundedCornerShape(boy * 0.24f)).background(renk), contentAlignment = Alignment.Center) { CizgiIkon(ikon, boy * 0.62f, Color.White, 2.1f) }
}

@Composable
private fun Satir(
    t: String, detay: String? = null, renk: Color = Ik.yazi, ok: Boolean = true, alt: String? = null, detayRenk: Color = Gr.gri,
    sol: (@Composable () -> Unit)? = null, sag: (@Composable () -> Unit)? = null, tik: (() -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).then(if (tik != null) Modifier.clickable { tik() } else Modifier).padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (sol != null) { sol(); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Yazi(t, 17.sp, renk)
            if (alt != null) Yazi(alt, 13.sp, if (renk == Gr.sonuk) Gr.sonuk else Gr.gri)
        }
        if (detay != null) { Spacer(Modifier.width(8.dp)); Yazi(detay, 17.sp, detayRenk, modifier = Modifier.widthIn(max = 190.dp)) }
        if (sag != null) { Spacer(Modifier.width(8.dp)); sag() }
        if (ok) { Spacer(Modifier.width(6.dp)); CizgiIkon("ileri", 15.dp, Gr.ok, 2.4f) }
    }
}

@Composable
private fun Tik() = CizgiIkon("tik", 20.dp, Ik.mavi, 2.6f)

@Composable
private fun OrtaDugme(t: String, renk: Color, tik: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(44.dp).clickable { tik() }, contentAlignment = Alignment.Center) { Yazi(t, 17.sp, renk) }
}

@Composable
private fun Sayfa(icerik: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Gr.arka), content = icerik)
}

@Composable
private fun devamEdince(is_: () -> Unit) {
    val sahip = LocalLifecycleOwner.current
    DisposableEffect(sahip) {
        val g = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) is_() }
        sahip.lifecycle.addObserver(g)
        onDispose { sahip.lifecycle.removeObserver(g) }
    }
}

private fun gunYazi(g: Int) = when (g) { 0b1111111 -> "Her gün"; 0b0011111 -> "Hafta içi"; 0b1100000 -> "Hafta sonu"; 0 -> "Hiçbir gün"
    else -> listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").filterIndexed { i, _ -> (g shr i) and 1 == 1 }.joinToString(", ") }

fun izinAdi(o: Odak) = when (o.izin) { "herkes" -> "Herkes"; "favori" -> "Favoriler"; "rehber" -> "Tüm Kişiler"; else -> "İzin Verilen Kişiler" }

/** "Rahatsız Etme ile Eşle" açma: erişim yoksa telefonun sayfasına götürür (izni kullanıcı verir). */
@Composable
private fun ZenIzinPenceresi(goster: Boolean, kapat: () -> Unit) {
    val c = LocalContext.current
    if (!goster) return
    AlertDialog(
        onDismissRequest = kapat, containerColor = Ik.kutu,
        title = { Yazi("Rahatsız etmeyin erişimi", 17.sp, Ik.yazi, FontWeight.SemiBold) },
        text = { Yazi("iPhone'daki gibi odak açıkken mesajlar, WhatsApp ve diğer uygulamaların bildirimleri de sussun diye açılan sayfada “Telefon”u bulup izni aç, sonra geri dön. Bu izni bir kez verirsin.", 14.sp, Ik.alt, satir = 7) },
        confirmButton = { TextButton(onClick = { OdakDepo.zenIstendi = true; kapat(); OdakZen.erisimSayfasi(c) }) { Yazi("Ayarlara git", 16.sp, Ik.mavi, FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = kapat) { Yazi("Vazgeç", 16.sp, Ik.mavi) } }
    )
}

// ================================================================ AYARLAR > ODAK
@Composable
fun OdakListeIos(a: AnaEkran) {
    val c = LocalContext.current
    val surum = OdakDepo.surum.collectAsState().value
    var yenile by remember { mutableStateOf(0) }
    devamEdince {
        if (OdakDepo.zenIstendi && OdakZen.erisimVar(c)) { OdakDepo.zenIstendi = false; OdakDepo.zenEsle = true; OdakYonet.guncelle(c) }
        if (OdakDepo.waIstendi && OdakWhatsApp.erisimVar(c)) { OdakDepo.waIstendi = false; OdakDepo.waAcik = true }
        yenile++
    }
    val acik = remember(surum, yenile) { OdakYonet.acik(c) }
    val odaklar = remember(surum) { OdakDepo.odaklar() }
    val zenAcik = remember(surum, yenile) { OdakZen.acik(c) }
    val waAcik = remember(surum, yenile) { OdakWhatsApp.acik(c) }
    var izinSor by remember { mutableStateOf(false) }
    var waSor by remember { mutableStateOf(false) }
    val kaydir = rememberScrollState()
    Sayfa {
        Ust("Ayarlar", "Odak", { a.geri() }, baslikGorunur = kaydir.value > 90) {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { a.git("odak_yeni") }.semantics { contentDescription = "Yeni odak" }, contentAlignment = Alignment.Center) { CizgiIkon("arti", 24.dp, Ik.mavi, 2.2f) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(kaydir).navigationBarsPadding().padding(bottom = 40.dp)) {
            Yazi("Odak", 34.sp, Ik.yazi, FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 12.dp))
            GGrup {
                odaklar.forEachIndexed { i, o ->
                    val z = o.zamanlar.firstOrNull { it.acik }
                    val detay = when {
                        acik?.odak?.id == o.id -> "Açık"
                        z != null -> if (z.gunler == 0b1111111 && z.bas > z.bit) "Her gün" else "${dk(z.bas)}–${dk(z.bit)}"
                        else -> null
                    }
                    Satir(o.ad, detay, sol = { Karo(odakAna(o.renk), o.simge) }) { a.git("odak:" + o.id) }
                    if (i < odaklar.size - 1) GAyrac(59.dp)
                }
            }
            Spacer(Modifier.height(35.dp))
            var sustur by remember { mutableStateOf(OdakDepo.bildirimSustur) }
            GGrup {
                val susturDegis = { on: Boolean -> sustur = on; OdakDepo.bildirimSustur = on; OdakYonet.guncelle(c) }
                Satir("Bildirimleri Sustur", ok = false, tik = { susturDegis(!sustur) }, sag = { IosAnahtar(sustur) { susturDegis(it) } })
            }
            Dip(if (sustur) "Odak açıkken izin vermediğin kişilerin ve uygulamaların bildirimleri sessiz gelir, izin verdiklerin sesle gelir. Telefonun Rahatsız etmeyin modu açılmaz, üstte ay simgesi çıkmaz. Aramalar ve alarmlar etkilenmez."
                else "Açarsan odak açıkken izin vermediğin kişilerin ve uygulamaların bildirimleri sessiz gelir.")
            Spacer(Modifier.height(26.dp))
            GGrup {
                Satir("Rahatsız Etme ile Eşle", ok = false, tik = { if (zenAcik) { OdakDepo.zenEsle = false; OdakYonet.guncelle(c) } else if (OdakZen.erisimVar(c)) { OdakDepo.zenEsle = true; OdakYonet.guncelle(c) } else izinSor = true }, sag = {
                    IosAnahtar(zenAcik) { on -> if (!on) { OdakDepo.zenEsle = false; OdakYonet.guncelle(c) } else if (OdakZen.erisimVar(c)) { OdakDepo.zenEsle = true; OdakYonet.guncelle(c) } else izinSor = true }
                })
            }
            Dip(if (zenAcik) "Odak açılınca telefonun Rahatsız etmeyin modu da açılır (üstte ay simgesi). Bildirimleri Sustur yerine bu kullanılır. Odaklar telefonun Ayarlar > Rahatsız etmeyin bölümünde görünür."
                else if (OdakDepo.zenEsle) "Rahatsız etmeyin erişimi verilmedi, bu yüzden odak açılınca yalnız aramalar süzülüyor; bildirimler susmuyor. Açmak için dokun."
                else "İstersen susturmayı telefonun Rahatsız etmeyin moduyla yaptırabilirsin; o zaman üstte ay simgesi çıkar ve odaklar telefonun Ayarlar'ında görünür.")
            Spacer(Modifier.height(26.dp))
            GGrup {
                val waDegis = { on: Boolean -> if (!on) OdakDepo.waAcik = false else if (OdakWhatsApp.erisimVar(c)) OdakDepo.waAcik = true else waSor = true }
                Satir("WhatsApp Aramaları", ok = false, sol = { Karo(Color(0xFF25D366), "tel") }, tik = { waDegis(!waAcik) }, sag = { IosAnahtar(waAcik) { waDegis(it) } })
            }
            Dip(if (waAcik) "Odak açıkken izin verilmeyen biri WhatsApp'tan ararsa arama reddedilir. Kişiler, WhatsApp'ta görünen adla ya da numarayla eşleşir."
                else "Açarsan odak açıkken izin verilmeyen biri WhatsApp'tan arayınca arama reddedilir. Bunun için telefonun ayarında bir kez Bildirim erişimi vermen gerekir.")
            Spacer(Modifier.height(26.dp))
            GGrup {
                Satir("Denetim Merkezi Düğmesi", if (OdakDepo.kutucukEkli) "Eklendi" else "Ekle", detayRenk = if (OdakDepo.kutucukEkli) Gr.gri else Ik.mavi) {
                    OdakYonet.kutucukEkleSor(a) { ok -> if (!ok && !OdakDepo.kutucukEkli) android.widget.Toast.makeText(a, "Kontrol panelini aşağı çek, kalem simgesine dokun ve Odak düğmesini sürükleyip ekle.", android.widget.Toast.LENGTH_LONG).show() }
                }
            }
            Dip("Kontrol panelindeki Odak düğmesine dokun ya da basılı tut: odak listesi açılır.")
            Spacer(Modifier.height(26.dp))
            GGrup {
                Satir("Odak Bitince Özet", ok = false, tik = { OdakDepo.ozetGoster = !OdakDepo.ozetGoster }, sag = { IosAnahtar(OdakDepo.ozetGoster) { OdakDepo.ozetGoster = it } })
                if (OdakDepo.sonOzet() != null) { GAyrac(); Satir("Son Odak Özeti") { a.git("odak_ozet") } }
            }
            Dip("Odak kapanınca o sırada reddedilen aramaları gösteren bir bildirim gelir.")
        }
    }
    ZenIzinPenceresi(izinSor) { izinSor = false }
    if (waSor) AlertDialog(
        onDismissRequest = { waSor = false }, containerColor = Ik.kutu,
        title = { Yazi("Bildirim erişimi", 17.sp, Ik.yazi, FontWeight.SemiBold) },
        text = { Yazi("WhatsApp aramasını görüp reddedebilmek için açılan sayfada “Telefon · Odak”u bulup izni aç, sonra geri dön. Uygulama yalnız WhatsApp'ın gelen arama bildirimine bakar.", 14.sp, Ik.alt, satir = 7) },
        confirmButton = { TextButton(onClick = { OdakDepo.waIstendi = true; waSor = false; OdakWhatsApp.erisimSayfasi(c) }) { Yazi("Ayarlara git", 16.sp, Ik.mavi, FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = { waSor = false }) { Yazi("Vazgeç", 16.sp, Ik.mavi) } }
    )
}

// ================================================================ ODAK SAYFASI
@Composable
fun OdakDetayIos(a: AnaEkran, id: String) {
    val c = LocalContext.current
    val surum = OdakDepo.surum.collectAsState().value
    val o = remember(surum) { OdakDepo.odak(id) }
    if (o == null) { LaunchedEffect(Unit) { a.geri() }; return }
    var yenile by remember { mutableStateOf(0) }
    devamEdince { if (OdakDepo.zenIstendi && OdakZen.erisimVar(c)) { OdakDepo.zenIstendi = false; OdakDepo.zenEsle = true; OdakYonet.guncelle(c) }; yenile++ }
    val acik = remember(surum, yenile) { OdakYonet.acik(c) }
    val buAcik = acik?.odak?.id == o.id
    val zenAcik = remember(surum, yenile) { OdakZen.acik(c) }
    var silSor by remember { mutableStateOf(false) }
    var izinSor by remember { mutableStateOf(false) }
    fun yaz(y: Odak) { OdakDepo.kaydet(y); OdakYonet.guncelle(c) }
    val kaydir = rememberScrollState()
    Sayfa {
        Ust("Odak", o.ad, { a.geri() }, baslikGorunur = kaydir.value > 170)
        Column(Modifier.fillMaxSize().verticalScroll(kaydir).navigationBarsPadding().padding(bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.size(80.dp).clip(RoundedCornerShape(19.dp)).background(odakAna(o.renk)).clickable { a.git("odak_yeni:" + o.id) }.semantics { contentDescription = "Adı ve simgeyi düzenle" }, contentAlignment = Alignment.Center) {
                CizgiIkon(o.simge, 44.dp, Color.White, 2.4f)
            }
            Spacer(Modifier.height(12.dp))
            Yazi(o.ad, 22.sp, Ik.yazi, FontWeight.Bold)
            if (buAcik && acik != null) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Yazi("Açık · " + OdakYonet.bitisYazi(acik), 14.sp, Gr.gri)
                Yazi("  Kapat", 14.sp, Ik.mavi, FontWeight.Medium, modifier = Modifier.clickable { OdakYonet.kapat(c) })
            }
            Column(Modifier.fillMaxWidth()) {
                Bolum("Bildirimlere izin ver")
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f).height(104.dp).clip(RoundedCornerShape(12.dp)).background(Gr.hucre).clickable { a.git("odak_kisiler:" + o.id) }.padding(16.dp)) {
                        Yazi("Kişiler", 17.sp, Ik.yazi, FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        if (o.kisiler.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                            o.kisiler.take(4).forEach { k -> Box(Modifier.size(28.dp).clip(CircleShape).background(Gr.hucre), contentAlignment = Alignment.Center) { IosAvatar(k.ad, 25.dp) } }
                        } else CizgiIkon("kisiler", 24.dp, Gr.gri, 2f)
                        Spacer(Modifier.height(6.dp))
                        Yazi(kisiKisa(o), 13.sp, Gr.gri)
                    }
                    Column(Modifier.weight(1f).height(104.dp).clip(RoundedCornerShape(12.dp)).background(Gr.hucre).clickable { a.git("odak_uyg:" + o.id) }.padding(16.dp)) {
                        Yazi("Uygulamalar", 17.sp, Ik.yazi, FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        if (o.uygulamalar.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { o.uygulamalar.take(4).forEach { p -> UygSimge(p, 24.dp) } }
                        else CizgiIkon("liste", 24.dp, Gr.gri, 2f)
                        Spacer(Modifier.height(6.dp))
                        Yazi(uygKisa(o), 13.sp, Gr.gri)
                    }
                }
                Bolum("Ekranları özelleştir")
                GGrup { Satir("Kilitli ekran ve ana ekran", renk = Gr.sonuk, ok = false, alt = "Android'de uygulamalar bunu değiştiremez") }
                Bolum("Zamanlama ayarla")
                GGrup {
                    o.zamanlar.forEachIndexed { i, z ->
                        Satir("${dk(z.bas)}–${dk(z.bit)}", if (z.acik) "Açık" else "Kapalı", renk = if (z.acik) Ik.yazi else Gr.sonuk, alt = gunYazi(z.gunler),
                            sol = { Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Gr.bolme), contentAlignment = Alignment.Center) { CizgiIkon("saat", 20.dp, odakAna(o.renk), 2f) } }) { a.git("odak_zaman:${o.id}:$i") }
                        GAyrac(if (i < o.zamanlar.size - 1) 62.dp else 0.dp)
                    }
                    Row(Modifier.fillMaxWidth().height(44.dp).clickable {
                        yaz(o.copy(zamanlar = o.zamanlar + OdakZaman(9 * 60, 18 * 60, 0b0011111, true))); a.git("odak_zaman:${o.id}:${o.zamanlar.size}")
                    }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { Yazi("Zamanlama Ekle", 17.sp, Ik.mavi) }
                }
                Dip("Odak bu saatlerde kendiliğinden açılır ve kapanır.")
                Bolum("Otomatik yanıt")
                GGrup {
                    Satir("Kime", if (o.mesaj) "İzin verilmeyenler" else "Kimse") { a.git("odak_sec:${o.id}:kime") }
                    GAyrac()
                    Satir("Mesaj", o.mesajYazi) { a.git("odak_mesaj:" + o.id) }
                }
                Dip(if (o.mesaj && o.davranis == "sessiz") "Mesaj yalnız aramalar reddedilirken gider. Kişiler > İzin Verilmeyen Aramalar bölümünden Reddet'i seç."
                    else "Reddedilen arayan bu mesajı kısa mesaj olarak alır.")
                val hatlar = a.hatlar.value
                if (hatlar.size > 1) {
                    Bolum("Hatlar")
                    GGrup {
                        hatlar.forEachIndexed { j, h ->
                            val on = o.hatlar.isEmpty() || h.sira in o.hatlar
                            Satir(h.baslik, h.ad, ok = false, sag = { Box(Modifier.size(20.dp)) { if (on) Tik() } }, tik = {
                                val simdiki = if (o.hatlar.isEmpty()) hatlar.map { it.sira }.toSet() else o.hatlar
                                val yeni = if (h.sira in simdiki) simdiki - h.sira else simdiki + h.sira
                                if (yeni.isNotEmpty()) yaz(o.copy(hatlar = if (yeni.size == hatlar.size) emptySet() else yeni))
                            })
                            if (j < hatlar.size - 1) GAyrac()
                        }
                    }
                    Dip("Odak yalnız işaretli hattan gelen aramalara uygulanır.")
                }
                Spacer(Modifier.height(35.dp))
                GGrup { OrtaDugme("Odağı Sil", Ik.kirmizi) { silSor = true } }
            }
        }
    }
    ZenIzinPenceresi(izinSor) { izinSor = false }
    if (silSor) OnayPenceresi("${o.ad} odağı silinsin mi?", "Bu odağın ayarları ve zamanlamaları silinecek.", "Sil", { silSor = false }) {
        silSor = false; if (buAcik) OdakYonet.kapat(c); OdakDepo.sil(o.id); OdakYonet.guncelle(c); a.geri()
    }
}

private fun kisiKisa(o: Odak): String = when {
    o.kisiMod == "sustur" -> if (o.kisiler.isEmpty()) "Herkes arayabilir" else "${o.kisiler.size} kişi sessizde"
    o.izin == "herkes" -> "Herkes arayabilir"
    o.izin == "favori" -> if (o.kisiler.isEmpty()) "Favoriler arayabilir" else "Favoriler ve ${o.kisiler.size} kişi"
    o.izin == "rehber" -> "Tüm kişiler arayabilir"
    o.kisiler.isEmpty() -> "Kimse arayamaz"
    else -> "${o.kisiler.size} kişi arayabilir"
}

// ================================================================ KİŞİLER
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OdakKisilerIos(a: AnaEkran, id: String) {
    val c = LocalContext.current
    val surum = OdakDepo.surum.collectAsState().value
    val o = remember(surum) { OdakDepo.odak(id) }
    if (o == null) { LaunchedEffect(Unit) { a.geri() }; return }
    fun yaz(y: Odak) { OdakDepo.kaydet(y); OdakYonet.guncelle(c) }
    val sustur = o.kisiMod == "sustur"
    Sayfa {
        Ust(o.ad, "Kişiler", { a.geri() }) {
            Yazi("Bitti", 17.sp, Ik.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { a.geri() }.padding(8.dp))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.size(58.dp).clip(CircleShape).background(odakAna(o.renk)), contentAlignment = Alignment.Center) { CizgiIkon("kisi", 30.dp, Color.White, 2.4f) }
            Spacer(Modifier.height(12.dp))
            Yazi("Kişilerden Gelen Aramalar", 22.sp, Ik.yazi, FontWeight.Bold)
            Yazi(if (sustur) "${o.ad} açıkken aramaları sessize alınacak kişileri seç." else "${o.ad} açıkken kimlerin arayabileceğini seç.", 15.sp, Gr.gri, satir = 2,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp))
            // İzin Ver / Sessize Al
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth().height(34.dp).clip(RoundedCornerShape(9.dp)).background(Gr.bolme).padding(2.dp)) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val x by androidx.compose.animation.core.animateDpAsState(if (sustur) maxWidth / 2 else 0.dp, spring(dampingRatio = 0.85f, stiffness = 500f), label = "bolme")
                    Box(Modifier.offset(x = x).width(maxWidth / 2).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(Gr.bolmeSecili))
                    Row(Modifier.fillMaxSize()) {
                        listOf("izin" to "İzin Ver", "sustur" to "Sessize Al").forEach { (k, t) ->
                            Box(Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (o.kisiMod != k) yaz(o.copy(kisiMod = k)) }, contentAlignment = Alignment.Center) {
                                Yazi(t, 14.sp, Ik.yazi, if (o.kisiMod == k) FontWeight.SemiBold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            GGrup {
                FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    o.kisiler.forEach { k ->
                        Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(60.dp)) {
                                Box(Modifier.align(Alignment.Center)) { IosAvatar(k.ad, 54.dp) }
                                Box(Modifier.align(Alignment.TopStart).size(22.dp).clip(CircleShape).background(Gr.hucre).padding(2.dp).clip(CircleShape).background(Color(0xFF8E8E93))
                                    .semantics { contentDescription = k.ad + " çıkar" }
                                    .clickable { yaz(o.copy(kisiler = o.kisiler.filter { it != k })) }, contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(9.dp, 2.dp).background(Color.White))
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Yazi(k.ad.split(" ").first(), 13.sp, Ik.yazi)
                        }
                    }
                    Column(Modifier.width(76.dp).clickable { a.git("odak_kisi:" + o.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(54.dp).clip(CircleShape).background(Gr.bolme), contentAlignment = Alignment.Center) { CizgiIkon("arti", 26.dp, Ik.mavi, 2.4f) }
                        }
                        Spacer(Modifier.height(5.dp))
                        Yazi("Ekle", 13.sp, Ik.mavi)
                    }
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Bolum("Aramalar")
                GGrup {
                    if (!sustur) { Satir("Aramalara İzin Ver", izinAdi(o)) { a.git("odak_sec:${o.id}:izin") }; GAyrac() }
                    Satir("Tekrarlanan Aramalara İzin Ver", ok = false, tik = { yaz(o.copy(tekrar = !o.tekrar)) }, sag = { IosAnahtar(o.tekrar) { yaz(o.copy(tekrar = it)) } })
                }
                Dip("Bir kişi üç dakika içinde ikinci kez ararsa arama sessize alınmaz.")
                Bolum("Mesajlar ve bildirimler")
                GGrup {
                    Satir(if (sustur) "Bu kişilerin bildirimleri sessiz" else "Bu kişilerin bildirimleri sesle gelir", ok = false, alt = "WhatsApp, Mesajlar ve diğer uygulamalar")
                    GAyrac()
                    Satir("Sesli uyarıyı dene", renk = Ik.mavi, ok = false, tik = { OdakUygulama.dene(c) })
                }
                BildirimSaglik()
                Bolum(if (sustur) "Sessize alınan kişiler arayınca" else "İzin verilmeyen aramalar")
                GGrup {
                    Satir("Reddet", ok = false, sag = { Box(Modifier.size(20.dp)) { if (o.davranis == "reddet") Tik() } }, tik = { yaz(o.copy(davranis = "reddet")) })
                    GAyrac()
                    Satir("Sessize Al", ok = false, sag = { Box(Modifier.size(20.dp)) { if (o.davranis == "sessiz") Tik() } }, tik = { yaz(o.copy(davranis = "sessiz")) })
                }
                Dip("Reddedilen arama hemen kapanır ve cevapsız olarak görünür. Sessize alınan arama çalmaz ve ekrana gelmez, arayan çalıyor sanır.")
            }
        }
    }
}

// ================================================================ SEÇİM (Aramalara İzin Ver, Kime)
@Composable
fun OdakSecimIos(a: AnaEkran, hedef: String) {
    val c = LocalContext.current
    val id = hedef.substringBefore(":"); val alan = hedef.substringAfter(":")
    val surum = OdakDepo.surum.collectAsState().value
    val o = remember(surum) { OdakDepo.odak(id) }
    if (o == null) { LaunchedEffect(Unit) { a.geri() }; return }
    fun yaz(y: Odak) { OdakDepo.kaydet(y); OdakYonet.guncelle(c) }
    val izin = alan == "izin"
    val secenekler = if (izin) listOf("herkes" to "Herkes", "secili" to "İzin Verilen Kişiler", "favori" to "Favoriler", "rehber" to "Tüm Kişiler")
        else listOf("kimse" to "Kimse", "red" to "İzin verilmeyenler")
    val secili = if (izin) (if (o.izin == "kimse") "secili" else o.izin) else if (o.mesaj) "red" else "kimse"
    Sayfa {
        Ust(if (izin) "Kişiler" else o.ad, if (izin) "Aramalara İzin Ver" else "Kime", { a.geri() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 18.dp, bottom = 40.dp)) {
            GGrup {
                secenekler.forEachIndexed { i, (k, t) ->
                    Satir(t, ok = false, sag = { Box(Modifier.size(20.dp)) { if (k == secili) Tik() } }, tik = {
                        if (izin) yaz(o.copy(izin = k)) else yaz(o.copy(mesaj = k == "red"))
                    })
                    if (i < secenekler.size - 1) GAyrac()
                }
            }
            Dip(if (izin) when (secili) {
                "herkes" -> "${o.ad} açıkken herkes arayabilir."
                "favori" -> "${o.ad} açıkken favorilerin ve listedeki kişiler arayabilir."
                "rehber" -> "${o.ad} açıkken rehberindeki herkes arayabilir, tanımadığın numaralar arayamaz."
                else -> "${o.ad} açıkken yalnız izin verilen kişiler arayabilir."
            } + (if (o.tekrar) " Tekrarlanan Aramalar açık olduğundan aynı kişinin üç dakika içindeki ikinci araması da çalar." else "")
            else if (o.mesaj) "İzin verilmeyen biri arayınca arama reddedilir ve ona kısa mesaj gider." else "Kimseye mesaj gitmez.")
        }
    }
}

// ================================================================ ZAMANLAMA
@Composable
fun OdakZamanIos(a: AnaEkran, hedef: String) {
    val c = LocalContext.current
    val id = hedef.substringBefore(":"); val i = hedef.substringAfter(":").toIntOrNull() ?: -1
    val surum = OdakDepo.surum.collectAsState().value
    val o = remember(surum) { OdakDepo.odak(id) }
    val z = o?.zamanlar?.getOrNull(i)
    if (o == null || z == null) { LaunchedEffect(Unit) { a.geri() }; return }
    fun zYaz(y: OdakZaman) { OdakDepo.kaydet(o.copy(zamanlar = o.zamanlar.toMutableList().also { it[i] = y })); OdakYonet.guncelle(c) }
    Sayfa {
        Ust(o.ad, "Zaman", { a.geri() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 18.dp, bottom = 40.dp)) {
            GGrup { Satir("Zamanlama", ok = false, tik = { zYaz(z.copy(acik = !z.acik)) }, sag = { IosAnahtar(z.acik) { zYaz(z.copy(acik = it)) } }) }
            Spacer(Modifier.height(35.dp))
            GGrup {
                listOf("Başlangıç" to z.bas, "Bitiş" to z.bit).forEachIndexed { j, (t, d) ->
                    Satir(t, ok = false, sag = {
                        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Gr.bolme).clickable {
                            android.app.TimePickerDialog(c, { _, h, m -> zYaz(if (j == 0) z.copy(bas = h * 60 + m) else z.copy(bit = h * 60 + m)) }, d / 60, d % 60, true).show()
                        }.padding(horizontal = 12.dp, vertical = 6.dp)) { Yazi(dk(d), 17.sp, Ik.yazi) }
                    })
                    if (j == 0) GAyrac()
                }
            }
            Bolum("Tekrarla")
            GGrup {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("P", "S", "Ç", "P", "C", "C", "P").forEachIndexed { g, h ->
                        val on = z.gunVar(g)
                        val renk by androidx.compose.animation.animateColorAsState(if (on) Ik.mavi else Gr.bolme, tween(180), label = "gun")
                        Box(Modifier.size(36.dp).clip(CircleShape).background(renk).clickable { zYaz(z.copy(gunler = z.gunler xor (1 shl g))) }
                            .semantics { contentDescription = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")[g] }, contentAlignment = Alignment.Center) {
                            Yazi(h, 15.sp, if (on) Color.White else Ik.yazi, FontWeight.SemiBold)
                        }
                    }
                }
            }
            Dip(gunYazi(z.gunler) + (if (z.bas > z.bit) ", gece yarısını geçer." else "."))
            Spacer(Modifier.height(35.dp))
            GGrup { OrtaDugme("Zamanlamayı Sil", Ik.kirmizi) { OdakDepo.kaydet(o.copy(zamanlar = o.zamanlar.filterIndexed { j, _ -> j != i })); OdakYonet.guncelle(c); a.geri() } }
            Dip("Bu saatlerde odak kendiliğinden açılır ve kapanır. Elle kapatırsan o gün yeniden açılmaz.")
        }
    }
}

// ================================================================ OTOMATİK YANIT MESAJI
@Composable
fun OdakMesajIos(a: AnaEkran, id: String) {
    val c = LocalContext.current
    val o = remember { OdakDepo.odak(id) }
    if (o == null) { LaunchedEffect(Unit) { a.geri() }; return }
    var metin by remember { mutableStateOf(o.mesajYazi) }
    fun kaydet() { OdakDepo.odak(id)?.let { OdakDepo.kaydet(it.copy(mesajYazi = metin.trim().ifEmpty { it.mesajYazi })); OdakYonet.guncelle(c) } }
    BackHandler { kaydet(); a.geri() }
    Sayfa {
        Ust(o.ad, "Mesaj", { kaydet(); a.geri() }) { Yazi("Bitti", 17.sp, Ik.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { kaydet(); a.geri() }.padding(8.dp)) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(top = 18.dp, bottom = 40.dp)) {
            GGrup {
                Box(Modifier.fillMaxWidth().heightIn(min = 96.dp).padding(16.dp)) {
                    BasicTextField(metin, { metin = it.take(160) }, textStyle = TextStyle(fontFamily = Plex, fontSize = 17.sp, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth())
                }
            }
            Dip("${metin.length}/160 · ${o.ad} açıkken izin verilmeyen biri arayınca bu mesaj ona kısa mesaj olarak gider.")
        }
    }
}

// ================================================================ KONTROL PANELİ TARZI ODAK LİSTESİ
private data class PanelSure(val t: String, val bitis: Long)

private fun panelSureleri(simdi: Long): List<PanelSure> {
    val cal = Calendar.getInstance().apply { timeInMillis = simdi }
    val aksam = Calendar.getInstance().apply { timeInMillis = simdi; set(Calendar.HOUR_OF_DAY, 19); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    val sabah = Calendar.getInstance().apply { timeInMillis = simdi; add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 8); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    val ikinci = if (cal.get(Calendar.HOUR_OF_DAY) < 18) PanelSure("Bu akşama kadar", aksam) else PanelSure("Yarın sabaha kadar", sabah)
    return listOf(PanelSure("1 saat için", simdi + 3_600_000), ikinci, PanelSure("Kapatana kadar", 0L))
}

/** Denetim Merkezi'ndeki odak listesi gibi. Kontrol panelindeki düğmeden ve Son Aramalar'daki odak düğmesinden açılır. */
@Composable
fun OdakPanel(kapat: () -> Unit, ayarlar: () -> Unit, karartma: Float = 0.62f) {
    val c = LocalContext.current
    val his = LocalHapticFeedback.current
    val surum = OdakDepo.surum.collectAsState().value
    LaunchedEffect(Unit) { OdakDepo.baslat(c) }
    val odaklar = remember(surum) { OdakDepo.odaklar() }
    val acik = remember(surum) { OdakYonet.acik(c) }
    val simdi = remember(surum) { System.currentTimeMillis() }
    val sureler = remember(simdi) { panelSureleri(simdi) }
    var genis by remember { mutableStateOf<String?>(null) }
    var secilenSure by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var izinSor by remember { mutableStateOf(false) }
    // Odak açılınca bildirimler de sussun: izin yoksa ilk seferde sor (iPhone'daki gibi)
    fun odakAc(id: String, bitis: Long) {
        OdakYonet.ac(c, id, bitis)
        if (OdakDepo.zenEsle && !OdakZen.erisimVar(c) && !OdakDepo.zenSoruldu) { OdakDepo.zenSoruldu = true; izinSor = true }
    }
    ZenIzinPenceresi(izinSor) { izinSor = false }
    BackHandler { kapat() }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = karartma)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { kapat() }) {
        Column(
            Modifier.fillMaxWidth().align(Alignment.Center).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Yazi("Odak", 28.sp, Color.White, FontWeight.Bold, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp))
            odaklar.forEachIndexed { sira, o ->
                val aktif = acik?.odak?.id == o.id
                val gorun = remember { Animatable(0f) }
                LaunchedEffect(Unit) { delay(sira * 35L); gorun.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
                val zemin by androidx.compose.animation.animateColorAsState(if (aktif) Color(0xF2F2F2F7) else Color(0xE63A3A3C), tween(220), label = "pz")
                Column(
                    Modifier.fillMaxWidth().graphicsLayer { alpha = gorun.value; translationY = (1f - gorun.value) * 40f; scaleX = 0.96f + 0.04f * gorun.value; scaleY = scaleX }
                        .clip(RoundedCornerShape(22.dp)).background(zemin).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 500f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(62.dp).clickable {
                            his.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (aktif) OdakYonet.kapat(c) else { odakAc(o.id, 0L); secilenSure = o.id to 2 }
                        }.semantics { contentDescription = if (aktif) "${o.ad} kapat" else "${o.ad} aç" }.padding(start = 12.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(if (aktif) odakAna(o.renk) else Color(0xFF5A5A5E)), contentAlignment = Alignment.Center) { CizgiIkon(o.simge, 22.dp, Color.White, 2.2f) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Yazi(o.ad, 17.sp, if (aktif) Color.Black else Color.White, FontWeight.SemiBold)
                            if (aktif && acik != null) Yazi(if (acik.zamanla) "Zamanlamayla · " + OdakYonet.bitisYazi(acik) else OdakYonet.bitisYazi(acik), 13.sp, Color(0xFF3C3C43))
                        }
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(if (aktif) Color(0xFFE2E2E7) else Color(0xFF4A4A4E))
                                .semantics { contentDescription = "${o.ad} seçenekleri" }
                                .clickable { genis = if (genis == o.id) null else o.id },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(if (aktif) Color.Black else Color.White)) } }
                        }
                    }
                    if (genis == o.id) Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        sureler.forEachIndexed { j, s ->
                            val isaret = aktif && acik != null && !acik.zamanla && (secilenSure?.let { it.first == o.id && it.second == j } ?: (if (s.bitis == 0L) acik.bitis == 0L else kotlin.math.abs(acik.bitis - s.bitis) < 90_000))
                            Row(
                                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(if (aktif) Color.White else Color(0xFF48484A)).clickable {
                                    his.performHapticFeedback(HapticFeedbackType.LongPress)
                                    odakAc(o.id, s.bitis); secilenSure = o.id to j; genis = null
                                }.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Yazi(s.t, 16.sp, if (aktif) Color.Black else Color.White, if (isaret) FontWeight.SemiBold else FontWeight.Medium, modifier = Modifier.weight(1f))
                                if (isaret) CizgiIkon("tik", 20.dp, Color(0xFF0A84FF), 2.6f)
                            }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xE63A3A3C)).clickable { ayarlar() }, contentAlignment = Alignment.Center) {
                Text0("Ayarlar")
            }
        }
    }
}

@Composable
private fun Text0(t: String) = Yazi(t, 16.sp, Color.White, FontWeight.SemiBold)

// ---------------------------------------------------------------- 1.25: İZİN VERİLEN UYGULAMALAR
@Composable
private fun UygSimge(paket: String, boy: Dp) {
    val c = LocalContext.current
    val s = remember(paket) { OdakUygulama.simge(c, paket) }
    if (s != null) androidx.compose.foundation.Image(s, null, Modifier.size(boy).clip(RoundedCornerShape(boy * 0.23f)))
    else Box(Modifier.size(boy).clip(RoundedCornerShape(boy * 0.23f)).background(Gr.bolme), contentAlignment = Alignment.Center) { CizgiIkon("liste", boy * 0.5f, Gr.gri, 2f) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OdakUygulamalarIos(a: AnaEkran, id: String) {
    val c = LocalContext.current
    val surum = OdakDepo.surum.collectAsState().value
    val o = remember(surum) { OdakDepo.odak(id) }
    if (o == null) { LaunchedEffect(Unit) { a.geri() }; return }
    fun yaz(y: Odak) { OdakDepo.kaydet(y); OdakYonet.guncelle(c) }
    val sustur = o.uygMod == "sustur"
    var yenile by remember { mutableStateOf(0) }
    devamEdince { yenile++ }
    val zenVar = remember(yenile, surum) { OdakZen.acik(c) }
    val dinleyiciVar = remember(yenile) { OdakWhatsApp.erisimVar(c) }
    var izinSor by remember { mutableStateOf(false) }
    Sayfa {
        Ust(o.ad, "Uygulamalar", { a.geri() }) {
            Yazi("Bitti", 17.sp, Ik.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { a.geri() }.padding(8.dp))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(14.dp)).background(odakAna(o.renk)), contentAlignment = Alignment.Center) { CizgiIkon(o.simge, 30.dp, Color.White, 2.4f) }
            Spacer(Modifier.height(12.dp))
            Yazi("Uygulamalardan Gelen Bildirimler", 22.sp, Ik.yazi, FontWeight.Bold, hiza = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp))
            Yazi(if (sustur) "${o.ad} açıkken hangi uygulamaların bildirimlerinin susacağını seç." else "${o.ad} açıkken hangi uygulamaların bildirim gönderebileceğini seç.", 15.sp, Gr.gri, satir = 3,
                hiza = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp))
            if (!zenVar || !dinleyiciVar) {
                Spacer(Modifier.height(14.dp))
                GGrup {
                    if (!zenVar) Satir("Rahatsız etmeyin erişimini ver", alt = "Odak açılınca diğer bildirimlerin susması için gerekli", renk = Ik.mavi, ok = true, tik = {
                        if (OdakZen.erisimVar(c)) { OdakDepo.zenEsle = true; OdakYonet.guncelle(c); yenile++ } else izinSor = true
                    })
                    if (!zenVar && !dinleyiciVar) GAyrac()
                    if (!dinleyiciVar) Satir("Bildirim erişimini ver", alt = "İzin verdiğin uygulamaların sesle uyarması için gerekli", renk = Ik.mavi, ok = true, tik = { OdakWhatsApp.erisimSayfasi(c) })
                }
            }
            // İzin Ver / Sessize Al
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth().height(34.dp).clip(RoundedCornerShape(9.dp)).background(Gr.bolme).padding(2.dp)) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val x by androidx.compose.animation.core.animateDpAsState(if (sustur) maxWidth / 2 else 0.dp, spring(dampingRatio = 0.85f, stiffness = 500f), label = "bolme")
                    Box(Modifier.offset(x = x).width(maxWidth / 2).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(Gr.bolmeSecili))
                    Row(Modifier.fillMaxSize()) {
                        listOf("izin" to "İzin Ver", "sustur" to "Sessize Al").forEach { (k, t) ->
                            Box(Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (o.uygMod != k) yaz(o.copy(uygMod = k)) }, contentAlignment = Alignment.Center) {
                                Yazi(t, 14.sp, Ik.yazi, if (o.uygMod == k) FontWeight.SemiBold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            GGrup {
                FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    o.uygulamalar.forEach { p ->
                        val ad = remember(p) { OdakUygulama.ad(c, p) }
                        Column(Modifier.width(80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(62.dp)) {
                                Box(Modifier.align(Alignment.Center)) { UygSimge(p, 52.dp) }
                                Box(Modifier.align(Alignment.TopStart).size(22.dp).clip(CircleShape).background(Gr.hucre).padding(2.dp).clip(CircleShape).background(Color(0xFF8E8E93))
                                    .semantics { contentDescription = "$ad çıkar" }
                                    .clickable { yaz(o.copy(uygulamalar = o.uygulamalar.filter { it != p })) }, contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(9.dp, 2.dp).background(Color.White))
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Yazi(ad, 13.sp, Ik.yazi, satir = 1, hiza = TextAlign.Center)
                        }
                    }
                    Column(Modifier.width(80.dp).clickable { a.git("odak_uyg_ekle:" + o.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(52.dp).clip(CircleShape).background(Gr.bolme), contentAlignment = Alignment.Center) { CizgiIkon("arti", 26.dp, Ik.mavi, 2.4f) }
                        }
                        Spacer(Modifier.height(5.dp))
                        Yazi("Ekle", 13.sp, Ik.mavi)
                    }
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Bolum("Seçenekler")
                GGrup {
                    Satir("Sesli ve titreşimli uyar", ok = false, tik = { yaz(o.copy(uygSesli = !o.uygSesli)) }, sag = { IosAnahtar(o.uygSesli) { yaz(o.copy(uygSesli = it)) } })
                }
                GGrup { Satir("Sesli uyarıyı dene", renk = Ik.mavi, ok = false, tik = { OdakUygulama.dene(c) }) }
                BildirimSaglik()
                Dip(if (sustur) "Odak açıkken seçtiğin uygulamaların bildirimleri sessizce bildirim perdesinde bekler; diğerleri sesle ve titreşimle gelir."
                    else "Odak açıkken yalnız seçtiğin uygulamaların bildirimleri sesle ve titreşimle gelir; diğerleri sessizce bildirim perdesinde bekler.")
                Dip("Arama izinleri Kişiler bölümünden ayrı seçilir. Uyarı sesi telefonun bildirim sesi seviyesine göre çalar; telefon sessizdeyse çalmaz.")
            }
        }
    }
    ZenIzinPenceresi(izinSor) { izinSor = false }
}

@Composable
fun OdakUygEkleIos(a: AnaEkran, id: String) {
    val c = LocalContext.current
    val o = remember { OdakDepo.odak(id) }
    if (o == null) { LaunchedEffect(Unit) { a.geri() }; return }
    var secili by remember { mutableStateOf(o.uygulamalar.toSet()) }
    var hepsi by remember { mutableStateOf<List<OdakUygulama.Uyg>?>(null) }
    LaunchedEffect(Unit) { hepsi = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { OdakUygulama.liste(c) } }
    var ara by remember { mutableStateOf("") }
    val liste = hepsi
    val oneri = remember(liste) { liste?.let { OdakUygulama.oneriler(c, it) } ?: emptyList() }
    val suzulmus = remember(liste, ara) { liste?.filter { ara.isBlank() || it.ad.lowercase(Veri.tr).contains(ara.trim().lowercase(Veri.tr)) } ?: emptyList() }
    fun degis(p: String) { secili = if (p in secili) secili - p else secili + p }
    Sayfa {
        Box(Modifier.fillMaxWidth().background(Gr.arka).statusBarsPadding().height(48.dp)) {
            Yazi("Vazgeç", 17.sp, Ik.mavi, modifier = Modifier.align(Alignment.CenterStart).clickable { a.geri() }.padding(horizontal = 16.dp, vertical = 8.dp))
            Yazi("Uygulama Ekle", 17.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            Yazi("Bitti", 17.sp, Ik.mavi, FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterEnd).clickable {
                OdakDepo.odak(id)?.let { g -> OdakDepo.kaydet(g.copy(uygulamalar = (g.uygulamalar.filter { it in secili } + secili.filter { it !in g.uygulamalar }))); OdakYonet.guncelle(c) }
                a.geri()
            }.padding(horizontal = 16.dp, vertical = 8.dp))
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(11.dp)).background(Gr.bolme).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CizgiIkon("ara", 20.dp, Gr.gri, 2f); Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (ara.isEmpty()) Yazi("Ara", 17.sp, Gr.gri)
                BasicTextField(ara, { ara = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 17.sp, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth())
            }
            if (ara.isNotEmpty()) Box(Modifier.size(20.dp).clip(CircleShape).background(Gr.gri).clickable { ara = "" }, contentAlignment = Alignment.Center) { CizgiIkon("kapat", 12.dp, Gr.bolme, 2.4f) }
        }
        if (liste == null) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { Yazi("Uygulamalar yükleniyor…", 15.sp, Gr.gri) }
            return@Sayfa
        }
        @Composable fun SatirUyg(u: OdakUygulama.Uyg, son: Boolean) {
            Row(Modifier.fillMaxWidth().clickable { degis(u.paket) }.padding(start = 16.dp, end = 16.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                UygSimge(u.paket, 36.dp)
                Spacer(Modifier.width(14.dp))
                Yazi(u.ad, 17.sp, Ik.yazi, satir = 1, modifier = Modifier.weight(1f))
                if (u.paket in secili) Box(Modifier.size(26.dp).clip(CircleShape).background(Ik.mavi).semantics { contentDescription = u.ad + " seçili" }, contentAlignment = Alignment.Center) { CizgiIkon("tik", 15.dp, Color.White, 2.8f) }
                else Box(Modifier.size(26.dp).clip(CircleShape).background(Gr.gri.copy(alpha = 0.55f)).padding(1.5.dp).clip(CircleShape).background(Gr.hucre).semantics { contentDescription = u.ad + " seçili değil" })
            }
            if (!son) Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(0.6.dp).background(Gr.bolme))
        }
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            if (ara.isBlank() && oneri.isNotEmpty()) {
                item { Bolum("Öneriler") }
                item { GGrup { oneri.forEachIndexed { i, u -> SatirUyg(u, i == oneri.lastIndex) } } }
            }
            item { Bolum(if (ara.isBlank()) "Tüm Uygulamalar" else "Sonuçlar") }
            if (suzulmus.isEmpty()) item { Dip("Bu adla bir uygulama yok.") }
            else item { GGrup { suzulmus.forEachIndexed { i, u -> SatirUyg(u, i == suzulmus.lastIndex) } } }
        }
    }
}

private fun uygKisa(o: Odak): String {
    val n = o.uygulamalar.size
    return if (o.uygMod == "sustur") (if (n == 0) "Hepsine izin verildi" else "$n uygulama sessiz")
    else (if (n == 0) "Hiçbiri" else "$n uygulamaya izin verildi")
}

// ---------------------------------------------------------------- 1.26: AYARLAR (Honor düzeninde, onaylı taslak v126-ayarlar)
@Composable
private fun SecimPenceresi(baslik: String, secenekler: List<Pair<String, String>>, secili: String, kapat: () -> Unit, sec: (String) -> Unit) {
    AlertDialog(onDismissRequest = kapat, containerColor = Ik.kutu,
        title = { Yazi(baslik, 17.sp, Ik.yazi, FontWeight.SemiBold) },
        text = { Column { secenekler.forEach { (k, t) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { sec(k); kapat() }.padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Yazi(t, 16.sp, Ik.yazi, modifier = Modifier.weight(1f)); if (k == secili) Tik()
            }
        } } },
        confirmButton = { TextButton(onClick = kapat) { Yazi("Kapat", 15.sp, Ik.mavi, FontWeight.SemiBold) } })
}

@Composable
fun AyarlarIos(a: AnaEkran) {
    val c = LocalContext.current
    val surum = Depo.surum.collectAsState().value
    val hatlar by a.hatlar
    var yenile by remember { mutableStateOf(0) }
    devamEdince { yenile++ }
    var pencere by remember { mutableStateOf<String?>(null) }
    var simDuzen by remember { mutableStateOf<Hat?>(null) }
    var yineSayi by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(yenile) { yineSayi = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Yinelenen.bul(c).size } }
    val klasorSec = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) KayitKlasoru.secildi(c, r.data?.data)
    }
    val zilSesleri = remember(yenile, hatlar) { zilSesleriYazi(c, hatlar.size) }
    fun tost(t: String) = android.widget.Toast.makeText(c, t, android.widget.Toast.LENGTH_LONG).show()
    Sayfa {
        Ust("Telefon", "Ayarlar", { a.geri() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 40.dp)) {
            Bolum("Genel")
            GGrup {
                Satir("Son aramaları grupla", if (Depo.aramaGrupla == "kisi") "Kişiye göre" else "Zamana göre", tik = { pencere = "grupla" })
                GAyrac()
                Satir("Gelen arama görünümü", if (Depo.gelenKapsul && Depo.kapsulAcik) "Kapsül" else "Tam ekran", tik = { pencere = "gelen" })
                GAyrac()
                Row(Modifier.fillMaxWidth().clickable { if (!TelAyarAc.ses(c)) tost("Telefonun ses ayarı açılamadı") }.padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Yazi("Zil sesi", 17.sp, Ik.yazi, modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) { zilSesleri.forEach { Yazi(it, 15.sp, Gr.gri, modifier = Modifier.widthIn(max = 210.dp)) } }
                    Spacer(Modifier.width(6.dp)); CizgiIkon("ileri", 15.dp, Gr.ok, 2.4f)
                }
                GAyrac()
                Satir("Yükselen zil sesi", ok = false, alt = "Kısıktan başlar, yavaşça yükselir",
                    tik = { Depo.yukselenZil = !Depo.yukselenZil }, sag = { IosAnahtar(Depo.yukselenZil) { Depo.yukselenZil = it } })
                if (hatlar.size > 1) {
                    GAyrac()
                    val v = Depo.varsayilanHat.toIntOrNull()
                    Satir("Varsayılan arama SIM'i", hatlar.getOrNull(v ?: -1)?.baslik ?: "Sor", tik = { pencere = "simvars" })
                }
                GAyrac()
                Satir("Yazı tipi", if (Depo.telefonYazisi) "Telefonunki" else "Inter", tik = { pencere = "yazi" })
            }
            Dip("Yazılar telefonun yazı tipini ve yazı boyutunu izler; telefondan değiştirince burada da değişir.")
            hatlar.forEach { h ->
                Row(Modifier.padding(start = 32.dp, end = 32.dp, top = 26.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    SimRozet(h.sira, 15.dp); Spacer(Modifier.width(8.dp))
                    Yazi((h.baslik + " · " + h.ad).uppercase(Veri.tr), 13.sp, Gr.gri)
                }
                GGrup {
                    Satir("SIM adı", h.ad, tik = { simDuzen = h })
                    GAyrac()
                    Satir("Arama yönlendirme", tik = { if (!TelAyar.aramaAyarlari(c, h)) tost("Bu telefonda arama yönlendirme sayfası açılamadı") })
                    GAyrac()
                    Satir("Wi-Fi araması", tik = { if (!TelAyar.wifiArama(c, h)) tost("Bu telefonda Wi-Fi araması sayfası açılamadı") })
                    GAyrac()
                    Satir("Bekleyen arama ve diğerleri", tik = { if (!TelAyar.aramaAyarlari(c, h)) tost("Bu telefonda arama ayarları açılamadı") })
                }
            }
            if (hatlar.isNotEmpty()) Dip("Yönlendirme, Wi-Fi araması ve bekleyen arama operatörün ayarıdır; dokununca telefonun kendi sayfası açılır.")
            Bolum("Görüşme kaydı")
            GGrup {
                Satir("Kayıtlar", "${Depo.gorusmeler().size} kayıt", sol = { Karo(Color(0xFFFF453A), "mik") }, tik = { a.git("kayitlar") })
                GAyrac(59.dp)
                val ky = Depo.kayitModu != "kapali"
                Satir("Bütün aramaları kaydet", ok = false, sol = { Karo(Color(0xFFFF9F0A), "kayit") }, tik = { Hizli9.kayit(!ky) }, sag = { IosAnahtar(ky) { Hizli9.kayit(it) } })
                GAyrac(59.dp)
                Satir("Kayıt klasörü", alt = KayitKlasoru.yazi(), sol = { Karo(Color(0xFF0A84FF), "dosya") }, tik = { if (Depo.kayitKlasoru == null) klasorSec.launch(KayitKlasoru.sec()) else pencere = "klasor" })
                GAyrac(59.dp)
                val yontem = when (Depo.kayitYontemi) { "honor" -> "Honor servisi"; "arama" -> "Arama sesi"; "iletisim" -> "İletişim sesi"; "tanima" -> "Mikrofon"; "hoparlor" -> "Hoparlör"; else -> "Otomatik" }
                Satir("Kayıtta karşı tarafın sesi", yontem, sol = { Karo(Color(0xFF8E8E93), "hop") }, tik = { a.git("a_yontem") })
                GAyrac(59.dp)
                Satir("Ne kaydedilsin", sol = { Karo(Color(0xFF30B0C7), "liste") }, tik = { a.git("a_kayit") })
                GAyrac(59.dp)
                Satir("Başta kayıt duyurusu", ok = false, sol = { Karo(Color(0xFF5E5CE6), "duyuru") }, tik = { Depo.kayitBilgilendir = !Depo.kayitBilgilendir }, sag = { IosAnahtar(Depo.kayitBilgilendir) { Depo.kayitBilgilendir = it } })
            }
            Dip("Yeni kayıtlar seçtiğin klasöre de kaydedilir. Klasörü değiştirince eski kayıtlar yerinde kalır.")
            Bolum("Kişiler")
            GGrup {
                Satir("Yinelenen kişileri birleştir", yineSayi?.let { if (it == 0) "Yok" else "$it" } ?: "…", sol = { Karo(Color(0xFF34C759), "kisiler") }, tik = { a.git("a_yinelenen") })
                GAyrac(59.dp)
                val hesaplar = remember { Rehber.hesaplar(a) }
                var secili by remember { mutableStateOf(Rehber.varsayilanHesap(a, hesaplar)) }
                Satir("Yeni kişiler", secili.etiket, sol = { Karo(Color(0xFF5E5CE6), "kisiekle") }, tik = { if (hesaplar.size > 1) pencere = "hesap" })
                if (pencere == "hesap") SecimPenceresi("Yeni kişiler nereye kaydedilsin?", hesaplar.mapIndexed { i, h -> i.toString() to h.etiket }, hesaplar.indexOf(secili).toString(), { pencere = null }) { k ->
                    hesaplar.getOrNull(k.toInt())?.let { Rehber.hesapHatirla(a, it); secili = it }
                }
            }
            Bolum("Diğer")
            GGrup {
                Satir("Hızlı yanıtlar", "${Depo.hazirMesajlar.size}", sol = { Karo(Color(0xFF30B0C7), "mesaj") }, tik = { a.git("a_mesajlar") })
                GAyrac(59.dp)
                Satir("Hızlı arama", (2..9).count { Depo.hizliArama(it.toString()) != null }.let { if (it == 0) "Kapalı" else "$it kişi" }, sol = { Karo(Color(0xFFFF9F0A), "tel") }, tik = { a.git("a_hizli") })
                GAyrac(59.dp)
                Satir("Engellenen numaralar", "${remember(surum) { Rehber.engelliler(a).size }}", sol = { Karo(Color(0xFFFF453A), "yasak") }, tik = { a.git("a_engellenenler") })
                GAyrac(59.dp)
                OdakDepo.surum.collectAsState().value
                val odakAcik = remember(OdakDepo.surum.value) { OdakYonet.acik(a) }
                Satir("Odak", odakAcik?.odak?.ad ?: "Kapalı", sol = { Karo(Color(0xFF5E5CE6), "ay") }, tik = { a.git("a_odak") })
                GAyrac(59.dp)
                Satir("Arama kapsülü", if (Depo.kapsulAcik && Kapsul.izinVar(a)) "Açık" else "Kapalı", sol = { Karo(Color(0xFF34C759), "tel") }, tik = { a.git("a_kapsul") })
                GAyrac(59.dp)
                val telSahip = remember(surum) { a.telBaglantisiSahibi() }
                Satir("İnternetteki numaralar", when (telSahip) { null -> "Bu uygulama"; "secim" -> "Soruluyor"; else -> telSahibiAdi(a, telSahip) }, sol = { Karo(Color(0xFF0A84FF), "dis") }, tik = {
                    tost(when (telSahip) {
                        null -> "İnternette dokunduğun numaralar bu uygulamada açılıyor."
                        "secim" -> "İnternette numaraya dokununca çıkan listede Telefon'u seçip Her zaman'a bas."
                        else -> "Telefon internetteki numaraları kendi uygulamasına ayırmış, başka uygulama bunu değiştiremiyor. Orada aramaya basınca görüşme ve kayıt yine bu uygulamada olur."
                    })
                })
                GAyrac(59.dp)
                Satir("Güç düğmesi aramayı bitirir", sol = { Karo(Color(0xFF8E8E93), "kilit") }, tik = { if (!TelAyar.erisilebilirlik(c)) tost("Telefonun erişilebilirlik ayarı açılamadı") })
                GAyrac(59.dp)
                Satir("İzinler ve kurulum", if (a.kurulumTam.value) "Tamam" else "Eksik", sol = { Karo(Color(0xFF636366), "ayar") }, tik = { a.git("kurulum") })
            }
            Dip("Güç düğmesinin aramayı bitirmesi telefonun Erişilebilirlik ayarından açılır; dokununca o sayfa açılır.")
        }
    }
    when (pencere) {
        "grupla" -> SecimPenceresi("Son aramaları grupla", listOf("zaman" to "Zamana göre (arka arkaya olanlar)", "kisi" to "Kişiye göre (aynı gün aynı kişi)"), Depo.aramaGrupla, { pencere = null }) { Depo.aramaGrupla = it }
        "gelen" -> SecimPenceresi("Ekran açıkken gelen arama", listOf("kapsul" to "Üstte kapsül", "tam" to "Tam ekran"), if (Depo.gelenKapsul && Depo.kapsulAcik) "kapsul" else "tam", { pencere = null }) {
            Depo.gelenKapsul = it == "kapsul"
            if (it == "kapsul") { Depo.kapsulAcik = true; if (!Kapsul.izinVar(a)) a.git("a_kapsul") }
        }
        "simvars" -> SecimPenceresi("Varsayılan arama SIM'i", listOf("sor" to "Her seferinde sor") + hatlar.map { it.sira.toString() to "${it.baslik} · ${it.ad}" }, Depo.varsayilanHat, { pencere = null }) { Depo.varsayilanHat = it }
        "yazi" -> SecimPenceresi("Yazı tipi", listOf("tel" to "Telefonun yazı tipi", "inter" to "Inter (uygulamanın)"), if (Depo.telefonYazisi) "tel" else "inter", { pencere = null }) {
            val yeni = it == "tel"
            if (yeni != Depo.telefonYazisi) { Depo.telefonYazisi = yeni; a.recreate() }
        }
        "klasor" -> SecimPenceresi("Kayıt klasörü", listOf("sec" to "Başka klasör seç", "kaldir" to "Yalnız uygulamanın içinde tut"), "", { pencere = null }) {
            if (it == "sec") klasorSec.launch(KayitKlasoru.sec()) else KayitKlasoru.kaldir(c)
        }
    }
    simDuzen?.let { h ->
        var ad by remember(h) { mutableStateOf(Depo.simAdi(h.anahtar) ?: h.telefonAdi) }
        AlertDialog(onDismissRequest = { simDuzen = null }, containerColor = Ik.kutu,
            title = { Yazi("${h.baslik} adı", 17.sp, Ik.yazi, FontWeight.SemiBold) },
            text = { Column {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Gr.bolme).padding(horizontal = 12.dp, vertical = 12.dp)) {
                    BasicTextField(ad, { ad = it.take(24) }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 17.sp, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth().semantics { contentDescription = "SIM adı" })
                }
                Spacer(Modifier.height(8.dp))
                Yazi("Boş bırakırsan telefonun verdiği ad (${h.telefonAdi}) kullanılır.", 13.sp, Gr.gri, satir = 3)
            } },
            dismissButton = { TextButton(onClick = { simDuzen = null }) { Yazi("Vazgeç", 15.sp, Ik.mavi) } },
            confirmButton = { TextButton(onClick = { Depo.simAdiYaz(h.anahtar, if (ad.trim() == h.telefonAdi) "" else ad); a.hatlar.value = Veri.hatlar(a); simDuzen = null }) { Yazi("Kaydet", 15.sp, Ik.mavi, FontWeight.SemiBold) } })
    }
}

@Composable
fun YinelenenIos(a: AnaEkran) {
    val c = LocalContext.current
    var gruplar by remember { mutableStateOf<List<Yinelenen.Grup>?>(null) }
    var yenile by remember { mutableStateOf(0) }
    val alan = rememberCoroutineScope()
    LaunchedEffect(yenile) { gruplar = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Yinelenen.bul(c) } }
    fun birlestir(l: List<Yinelenen.Grup>) {
        alan.launch {
            val n = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { l.count { Yinelenen.birlestir(c, it) } }
            android.widget.Toast.makeText(c, if (n == l.size) "$n kişi birleştirildi" else "$n kişi birleştirildi, ${l.size - n} kişi birleştirilemedi", android.widget.Toast.LENGTH_SHORT).show()
            a.yenile(); yenile++
        }
    }
    Sayfa {
        Ust("Ayarlar", "Yinelenenler", { a.geri() })
        val l = gruplar
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.size(58.dp).clip(CircleShape).background(Color(0xFF34C759)), contentAlignment = Alignment.Center) { CizgiIkon("kisiler", 30.dp, Color.White, 2.4f) }
            Spacer(Modifier.height(12.dp))
            Yazi(when { l == null -> "Rehber taranıyor…"; l.isEmpty() -> "Yinelenen kişi yok"; else -> "${l.size} kişi birden fazla kayıtlı" }, 21.sp, Ik.yazi, FontWeight.Bold)
            Yazi("Aynı numarayı ya da aynı adı taşıyan kartlar tek kişide birleşir; numaralar, e-postalar ve notlar kaybolmaz.", 14.sp, Gr.gri, satir = 3, hiza = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp, vertical = 6.dp))
            Spacer(Modifier.height(10.dp))
            l?.forEach { g ->
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Gr.hucre)) {
                    Row(Modifier.padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IosAvatar(g.ad, 38.dp); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Yazi(g.ad, 17.sp, Ik.yazi, FontWeight.SemiBold); Yazi(Numara.guzel(g.numara), 13.5.sp, Gr.gri) }
                        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Ik.mavi.copy(alpha = 0.18f)).clickable { birlestir(listOf(g)) }.padding(horizontal = 14.dp, vertical = 7.dp)) { Yazi("Birleştir", 14.sp, Ik.mavi, FontWeight.SemiBold) }
                    }
                    GAyrac()
                    Column(Modifier.padding(start = 30.dp, top = 8.dp, bottom = 10.dp)) { g.kisiler.forEach { (_, ad) -> Yazi("•  $ad", 14.sp, Gr.gri) } }
                }
            }
            if (!l.isNullOrEmpty()) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(12.dp)).background(Ik.mavi).clickable { birlestir(l) }, contentAlignment = Alignment.Center) {
                    Yazi("Tümünü Birleştir", 17.sp, Color.White, FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun HizliAramaIos(a: AnaEkran) {
    val kisiler by a.kisiler
    Depo.surum.collectAsState().value
    var sec by remember { mutableStateOf<String?>(null) }
    Sayfa {
        Ust("Ayarlar", "Hızlı arama", { a.geri() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 40.dp)) {
            Dip("Tuş takımında bir rakama basılı tutunca o kişi aranır. 1 tuşu sesli mesaja ayrılmıştır.")
            Spacer(Modifier.height(10.dp))
            GGrup {
                (2..9).forEachIndexed { i, n ->
                    val t = n.toString(); val no = Depo.hizliArama(t)
                    val ad = no?.let { nn -> kisiler.firstOrNull { Numara.sade(it.numara) == Numara.sade(nn) }?.ad ?: Numara.guzel(nn) }
                    Satir(t, ad ?: "Ekle", detayRenk = if (ad == null) Ik.mavi else Gr.gri, sol = { Box(Modifier.size(30.dp).clip(CircleShape).background(Gr.bolme), contentAlignment = Alignment.Center) { Yazi(t, 16.sp, Ik.yazi, FontWeight.SemiBold) } },
                        sag = if (no != null) ({ Yazi("Kaldır", 15.sp, Ik.kirmizi, modifier = Modifier.clickable { Depo.hizliAramaYaz(t, null) }.padding(4.dp)) }) else null, ok = no == null, tik = { sec = t })
                    if (i < 7) GAyrac(60.dp)
                }
            }
        }
    }
    sec?.let { t ->
        var ara by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { sec = null }, containerColor = Ik.kutu,
            title = { Yazi("$t tuşuna kişi seç", 17.sp, Ik.yazi, FontWeight.SemiBold) },
            text = { Column {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Gr.bolme).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Box { if (ara.isEmpty()) Yazi("Ara", 16.sp, Gr.gri); BasicTextField(ara, { ara = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 16.sp, color = Ik.yazi), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth()) }
                }
                Spacer(Modifier.height(6.dp))
                Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                    kisiler.distinctBy { it.id }.filter { ara.isBlank() || it.ad.lowercase(Veri.tr).contains(ara.trim().lowercase(Veri.tr)) }.sortedBy { it.ad.lowercase(Veri.tr) }.take(60).forEach { k ->
                        Row(Modifier.fillMaxWidth().clickable { Depo.hizliAramaYaz(t, k.numara); sec = null }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            IosAvatar(k.ad, 30.dp); Spacer(Modifier.width(10.dp)); Column { Yazi(k.ad, 15.5.sp, Ik.yazi); Yazi(Numara.guzel(k.numara), 12.5.sp, Gr.gri) }
                        }
                    }
                }
            } },
            confirmButton = { TextButton(onClick = { sec = null }) { Yazi("Vazgeç", 15.sp, Ik.mavi) } })
    }
}

/** Telefonun ses ayarı (Honor'da SIM 1 ve SIM 2 zil sesleri burada) */
object TelAyarAc {
    fun ses(c: android.content.Context): Boolean = try { c.startActivity(android.content.Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)); true } catch (_: Exception) { false }
}

/** 1.28: izinli kişilerin bildirim sesi için gerekenler; eksik olanı açan satır (izni kullanıcı verir) */
@Composable
private fun BildirimSaglik() {
    val c = LocalContext.current
    var yenile by remember { mutableStateOf(0) }
    devamEdince { yenile++ }
    val dinleyici = remember(yenile) { OdakWhatsApp.erisimVar(c) }
    val zen = remember(yenile) { OdakZen.erisimVar(c) || !OdakDepo.zenEsle }
    val pil = remember(yenile) { OdakUygulama.pilKisitliMi(c) }
    if (dinleyici && zen && !pil) return
    Bolum("Sesin gelmesi için")
    GGrup {
        var ilk = true
        if (!dinleyici) { Satir("Bildirim erişimini ver", alt = "Kimin yazdığını görmek için", renk = Ik.mavi, tik = { OdakWhatsApp.erisimSayfasi(c) }); ilk = false }
        if (!zen) { if (!ilk) GAyrac(); Satir("Rahatsız etmeyin erişimini ver", alt = "Diğerlerini susturup izinlileri geçirmek için", renk = Ik.mavi, tik = { OdakZen.erisimSayfasi(c) }); ilk = false }
        if (pil) { if (!ilk) GAyrac(); Satir("Pil kısıtlamasını kaldır", alt = "Telefon uygulamayı arka planda durdurmasın", renk = Ik.mavi, tik = { OdakUygulama.pilIzniSor(c) }) }
    }
    Dip("Honor pil tasarrufu için uygulamayı arka planda durdurabiliyor; o zaman bildirim sesi gelmez. İzni telefonun kendi penceresinde sen verirsin.")
}
