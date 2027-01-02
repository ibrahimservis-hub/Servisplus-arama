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
            GGrup {
                Satir("Rahatsız Etme ile Eşle", ok = false, tik = { if (zenAcik) { OdakDepo.zenEsle = false; OdakYonet.guncelle(c) } else if (OdakZen.erisimVar(c)) { OdakDepo.zenEsle = true; OdakYonet.guncelle(c) } else izinSor = true }, sag = {
                    IosAnahtar(zenAcik) { on -> if (!on) { OdakDepo.zenEsle = false; OdakYonet.guncelle(c) } else if (OdakZen.erisimVar(c)) { OdakDepo.zenEsle = true; OdakYonet.guncelle(c) } else izinSor = true }
                })
            }
            Dip(if (zenAcik) "Odak açılınca telefonun Rahatsız etmeyin modu da açılır: mesajlar, WhatsApp ve diğer uygulamaların bildirimleri susar. İzin verdiğin uygulamaları odağın Uygulamalar bölümünden seçebilirsin. Odaklar telefonun Ayarlar > Rahatsız etmeyin bölümünde görünür."
                else if (OdakDepo.zenEsle) "Rahatsız etmeyin erişimi verilmedi, bu yüzden odak açılınca yalnız aramalar süzülüyor; bildirimler susmuyor. Açmak için dokun."
                else "Açarsan odak açılınca mesajlar, WhatsApp ve diğer uygulamaların bildirimleri de susar; odaklar telefonun Ayarlar'ında görünür.")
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
