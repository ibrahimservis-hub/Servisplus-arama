package net.servisplus.arama

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 1.18: rehber, kişi kartı, kişi formu, favori seçici, seçim çubuğu ve basılı tutma menüleri.
 * İbrahim: "rehberde ekle sil toplu silme yok ... düzgünce yap". Hepsi telefonun rehberine yazar.
 */
object Alt18 {
    private val d = mutableStateOf(false)
    /** Seçim modunda alttaki sekme çubuğu gizlenir, yerine listenin kendi işlem çubuğu çıkar. */
    var gizle: Boolean get() = d.value; set(v) { if (d.value != v) d.value = v }
}

@Composable
fun SecimModu(secim: Boolean) {
    LaunchedEffect(secim) { Alt18.gizle = secim }
    DisposableEffect(Unit) { onDispose { Alt18.gizle = false } }
}

@Composable
fun SecimDairesi(secili: Boolean) {
    Box(
        Modifier.size(24.dp).clip(CircleShape).background(if (secili) Ik.mavi else Color.Transparent)
            .border(1.6.dp, if (secili) Ik.mavi else Ik.ipucu, CircleShape),
        contentAlignment = Alignment.Center
    ) { if (secili) CizgiIkon("tik", 15.dp, Color.White, 2.6f) }
}

/** Seçim modunda listenin altındaki işlem çubuğu. */
@Composable
fun SecimCubugu(vararg ogeler: Triple<String, Boolean, () -> Unit>) {
    Column(Modifier.fillMaxWidth().background(Ik.zemin)) {
        Box(Modifier.fillMaxWidth().height(0.7.dp).background(Ik.cizgi))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(54.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ogeler.forEachIndexed { i, (t, etkin, tik) ->
                val kirmizi = t.startsWith("Sil")
                Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled = etkin) { tik() }, contentAlignment = when (i) { 0 -> Alignment.CenterStart; ogeler.size - 1 -> Alignment.CenterEnd; else -> Alignment.Center }) {
                    Yazi(t, 16.sp, if (!etkin) Ik.ipucu else if (kirmizi) Ik.kirmizi else Ik.mavi, FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp))
                }
            }
        }
    }
}

data class MenuOgesi(val t: String, val ikon: String, val tik: () -> Unit)

/**
 * 1.26: basılı tutma menüsü. Telefon hafifçe titrer, satır öne çıkar, arka taraf bulanıklaşır,
 * menü yaylanarak açılıp kapanır (İbrahim: geçişler sert olmasın).
 */
@Composable
fun IosMenu(acik: Boolean, kapat: () -> Unit, ogeler: List<MenuOgesi>, baslik: String? = null, alt: String? = null) {
    var gorunur by remember { mutableStateOf(false) }
    var secilen by remember { mutableStateOf<MenuOgesi?>(null) }
    val p = remember { androidx.compose.animation.core.Animatable(0f) }
    val titret = androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(acik) {
        if (acik) {
            gorunur = true; secilen = null
            titret.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            p.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 520f))
        } else if (gorunur) {
            p.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 900f))
            gorunur = false
            secilen?.let { secilen = null; it.tik() }
        }
    }
    if (!gorunur) return
    androidx.compose.ui.window.Dialog(onDismissRequest = kapat, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val pencere = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        LaunchedEffect(pencere) {
            pencere?.let { w ->
                w.setDimAmount(0f)
                if (android.os.Build.VERSION.SDK_INT >= 31) try { w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND); w.attributes = w.attributes.apply { blurBehindRadius = 48 } } catch (_: Exception) {}
            }
        }
        LaunchedEffect(acik) { if (!acik && android.os.Build.VERSION.SDK_INT >= 31) pencere?.let { w -> try { w.attributes = w.attributes.apply { blurBehindRadius = 0 } } catch (_: Exception) {} } }
        val v = p.value
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f * v.coerceIn(0f, 1f)))
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { kapat() }
            .statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                if (baslik != null) Row(
                    Modifier.fillMaxWidth().graphicsLayer { scaleX = 0.94f + 0.06f * v; scaleY = 0.94f + 0.06f * v; alpha = v.coerceIn(0f, 1f) }
                        .clip(RoundedCornerShape(16.dp)).background(Ik.kutu).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    IosAvatar(baslik, 46.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Yazi(baslik, 17.sp, Ik.yazi, FontWeight.SemiBold)
                        if (alt != null) Yazi(alt, 14.sp, Ik.alt)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier.widthIn(max = 260.dp).fillMaxWidth(0.72f)
                        .graphicsLayer { transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f); scaleX = 0.6f + 0.4f * v; scaleY = 0.6f + 0.4f * v; alpha = v.coerceIn(0f, 1f) }
                        .clip(RoundedCornerShape(14.dp)).background(Ik.kutu)
                ) {
                    ogeler.forEachIndexed { i, o ->
                        val kirmizi = o.t.startsWith("Sil") || o.t.startsWith("Kişiyi Sil") || o.t.contains("Engelle")
                        Row(Modifier.fillMaxWidth().clickable { secilen = o; kapat() }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Yazi(o.t, 16.sp, if (kirmizi) Ik.kirmizi else Ik.yazi, modifier = Modifier.weight(1f))
                            CizgiIkon(o.ikon, 20.dp, if (kirmizi) Ik.kirmizi else Ik.yazi, 1.8f)
                        }
                        if (i < ogeler.size - 1) Box(Modifier.fillMaxWidth().height(if (kirmizi.not() && ogeler.getOrNull(i + 1)?.let { n -> n.t.startsWith("Sil") || n.t.contains("Engelle") } == true) 6.dp else 0.6.dp).background(if (ogeler.getOrNull(i + 1)?.let { n -> n.t.startsWith("Sil") || n.t.contains("Engelle") } == true && !kirmizi) Ik.zemin else Ik.cizgi))
                    }
                }
            }
        }
    }
}

fun kopyala(c: android.content.Context, t: String) {
    try {
        c.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("numara", t))
        Toast.makeText(c, "Kopyalandı", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {}
}

@Composable
private fun UstCubuk(sol: String, solTik: () -> Unit, baslik: String = "", sag: String? = null, sagEtkin: Boolean = true, sagTik: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp).height(52.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (sol == "<") Box(Modifier.size(40.dp).clip(CircleShape).background(Ik.kutu).semantics { contentDescription = "Geri" }.clickable { solTik() }, contentAlignment = Alignment.Center) { CizgiIkon("geri", 22.dp, Ik.yazi, 2f) }
            else Yazi(sol, 17.sp, Ik.mavi, modifier = Modifier.clickable { solTik() }.padding(horizontal = 8.dp, vertical = 6.dp))
        }
        Yazi(baslik, 17.sp, Ik.yazi, FontWeight.SemiBold)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (sag != null) Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Ik.kutu).clickable(enabled = sagEtkin) { sagTik() }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Yazi(sag, 16.sp, if (sagEtkin) Ik.mavi else Ik.ipucu, FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Grup(modifier: Modifier = Modifier, icerik: @Composable ColumnScope.() -> Unit) {
    Column(modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ik.kutu), content = icerik)
}

@Composable
private fun GrupCizgi(sol: Dp = 16.dp) = Box(Modifier.fillMaxWidth().padding(start = sol).height(0.7.dp).background(Ik.kutuCizgi))

@Composable
private fun EylemSatiri(t: String, renk: Color = Ik.mavi, tik: () -> Unit) {
    Yazi(t, 17.sp, renk, modifier = Modifier.fillMaxWidth().clickable { tik() }.padding(horizontal = 16.dp, vertical = 13.dp))
}

@Composable
private fun KareEylem(ikon: String, t: String, modifier: Modifier, etkin: Boolean = true, tik: () -> Unit) {
    Column(
        modifier.height(62.dp).clip(RoundedCornerShape(12.dp)).background(Ik.kutu).semantics { contentDescription = t }.clickable(enabled = etkin) { tik() },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        if (ikon == "tel_dolu" || ikon == "yildiz_dolu") CizgiIkon(ikon, 22.dp, if (etkin) Ik.mavi else Ik.ipucu) else CizgiIkon(ikon, 22.dp, if (etkin) Ik.mavi else Ik.ipucu, 1.9f)
        Spacer(Modifier.height(4.dp))
        Yazi(t, 12.sp, if (etkin) Ik.mavi else Ik.ipucu, FontWeight.Medium)
    }
}

// ---------------------------------------------------------------- KİŞİ KARTI
/** hedef: "bilgi:<numara>" ya da "kisi:<id>" */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun IosKisiDetay(a: AnaEkran, hedef: String) {
    val c = LocalContext.current
    val kisiler by a.kisiler
    var yenile by remember { mutableStateOf(0) }
    val ilkNumara = if (hedef.startsWith("bilgi:")) hedef.removePrefix("bilgi:") else null
    val id = remember(hedef, kisiler, yenile) { if (hedef.startsWith("kisi:")) hedef.removePrefix("kisi:").toLongOrNull() else Rehber.idBul(c, ilkNumara) }
    val d = remember(id, kisiler, yenile) { id?.let { Rehber.detay(c, it) } }
    val numaralar = d?.telefonlar?.map { it.numara }?.ifEmpty { null } ?: listOfNotNull(ilkNumara)
    val sadeler = numaralar.map { Numara.sade(it) }.filter { it.isNotEmpty() }.toSet()
    val gecmis = a.gecmis.value.filter { Numara.sade(it.numara) in sadeler }
    val surum = Depo.surum.collectAsState().value
    val kayitlar = remember(surum, sadeler) { Depo.gorusmeler().filter { Numara.sade(it.numara) in sadeler } }
    val onizle by Onizleme.durum.collectAsState()
    val hatlar by a.hatlar
    var silSor by remember { mutableStateOf(false) }
    var gecmisSor by remember { mutableStateOf(false) }
    var tasiSor by remember { mutableStateOf(false) }
    val yerler = remember(id, yenile, kisiler) { id?.let { Rehber.kisiHesaplari(c, it) } ?: emptyList() }
    val googleHesap = remember { Rehber.hesaplar(c).firstOrNull { it.tur == "com.google" } }
    val ad = d?.gorunen ?: ilkNumara?.let { Veri.adBul(c, it) }
    val ana = numaralar.firstOrNull() ?: ""

    Column(Modifier.fillMaxSize().background(Ik.zemin)) {
        UstCubuk("<", { Onizleme.durdur(); a.geri() }, sag = if (d != null) "Düzenle" else null) { a.git("kisi_duzen:${d!!.id}") }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 30.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                IosAvatar(ad, 96.dp)
                Spacer(Modifier.height(12.dp))
                Yazi(ad ?: Numara.guzel(ana), 28.sp, Ik.yazi, FontWeight.SemiBold, modifier = Modifier.numaraKopyala(ana).padding(horizontal = 20.dp))
                if (!d?.sirket.isNullOrBlank()) Yazi(d!!.sirket, 14.sp, Ik.alt)
                if (d == null) Yazi("Rehberde kayıtlı değil", 14.sp, Ik.alt)
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KareEylem("mesaj", "Mesaj", Modifier.weight(1f), ana.isNotBlank()) { Rehber.mesaj(c, ana) }
                KareEylem("tel_dolu", "Ara", Modifier.weight(1f), ana.isNotBlank()) { a.ara(ana) }
                if (d != null) {
                    KareEylem(if (d.yildiz) "yildiz_dolu" else "yildiz", if (d.yildiz) "Favori" else "Favorile", Modifier.weight(1f)) { Rehber.yildiz(c, d.id, !d.yildiz); yenile++; a.yenile() }
                    KareEylem("paylas", "Paylaş", Modifier.weight(1f)) { Rehber.paylas(c, d.id) }
                } else KareEylem("kisiekle", "Kaydet", Modifier.weight(1f)) { a.git("kisi_yeni:$ana") }
            }
            Spacer(Modifier.height(18.dp))
            if (numaralar.isNotEmpty()) Grup {
                val tipler = d?.telefonlar
                numaralar.forEachIndexed { i, n ->
                    var menu by remember(n) { mutableStateOf(false) }
                    Box {
                        val titret = androidx.compose.ui.platform.LocalHapticFeedback.current
                        Row(Modifier.fillMaxWidth().combinedClickable(onClick = { a.ara(n) }, onLongClick = { titret.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); numaraPanoya(c, n) }, onLongClickLabel = "Numarayı kopyala").padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Yazi(tipler?.getOrNull(i)?.let { Rehber.turAdi(it.tur) } ?: "telefon", 13.sp, Ik.yazi)
                                Yazi(Numara.guzel(n).let { if (it == "Gizli numara") n else it }, 17.sp, Ik.mavi)
                            }
                            if (hatlar.size > 1) hatlar.forEach { h ->
                                Box(Modifier.padding(start = 6.dp).clip(RoundedCornerShape(14.dp)).background(Ik.kutu2).clickable { a.ara(n, h.sira) }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Yazi(h.baslik, 12.sp, Ik.mavi, FontWeight.SemiBold)
                                }
                            }
                            Box(Modifier.padding(start = 6.dp).size(34.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) { CizgiIkon("nokta", 18.dp, Ik.alt, 2f) }
                        }
                        IosMenu(menu, { menu = false }, listOf(
                            MenuOgesi("Ara", "tel") { a.ara(n) },
                            MenuOgesi("Mesaj", "mesaj") { Rehber.mesaj(c, n) },
                            MenuOgesi("Numarayı Kopyala", "dosya") { kopyala(c, n) }
                        ))
                    }
                    if (i < numaralar.size - 1) GrupCizgi()
                }
            }
            if (!d?.epostalar.isNullOrEmpty()) {
                Spacer(Modifier.height(14.dp))
                Grup {
                    d!!.epostalar.forEachIndexed { i, e ->
                        Column(Modifier.fillMaxWidth().clickable {
                            try { c.startActivity(android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:$e"))) } catch (_: Exception) {}
                        }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Yazi("e-posta", 13.sp, Ik.yazi); Yazi(e, 17.sp, Ik.mavi)
                        }
                        if (i < d.epostalar.size - 1) GrupCizgi()
                    }
                }
            }
            if (kayitlar.isNotEmpty()) {
                Yazi("GÖRÜŞME KAYITLARI", 12.5.sp, Ik.alt, FontWeight.SemiBold, aralik = 0.6.sp, modifier = Modifier.padding(start = 32.dp, top = 20.dp, bottom = 6.dp))
                Grup {
                    kayitlar.take(20).forEachIndexed { i, g ->
                        val f = java.io.File(Depo.kayitKlasor, g.dosya)
                        val cal = onizle?.anahtar == g.dosya
                        Row(Modifier.fillMaxWidth().clickable { Onizleme.cal(f, g.dosya) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(32.dp).clip(CircleShape).background(if (cal) Ik.mavi else Ik.kutu2), contentAlignment = Alignment.Center) { CizgiIkon(if (cal) "dur" else "oynat", 14.dp, if (cal) Color.White else Ik.yazi) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Yazi("${Zaman.gunAdi(g.zaman)} ${Zaman.saat(g.zaman)}", 15.sp, Ik.yazi)
                                Yazi(listOfNotNull(if (g.giden) "Giden" else "Gelen", if (g.hat >= 0) "SIM ${g.hat + 1}" else null).joinToString(" · "), 12.5.sp, Ik.alt)
                            }
                            Yazi("%d:%02d".format(g.sureMs / 60000, (g.sureMs / 1000) % 60), 14.sp, Ik.alt)
                            Box(Modifier.padding(start = 8.dp).size(32.dp).clip(CircleShape).clickable { Rehber.kayitPaylas(c, listOf(g.dosya)) }, contentAlignment = Alignment.Center) { CizgiIkon("paylas", 18.dp, Ik.mavi, 1.8f) }
                        }
                        if (i < minOf(20, kayitlar.size) - 1) GrupCizgi(60.dp)
                    }
                }
            }
            if (gecmis.isNotEmpty()) {
                Yazi("SON ARAMALAR", 12.5.sp, Ik.alt, FontWeight.SemiBold, aralik = 0.6.sp, modifier = Modifier.padding(start = 32.dp, top = 20.dp, bottom = 6.dp))
                Grup {
                    gecmis.take(15).forEachIndexed { i, k ->
                        val sira = Veri.hatSirasi(c, k.hesap)
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Yazi("${Zaman.gunAdi(k.zaman)} ${Zaman.saat(k.zaman)}", 15.sp, Ik.yazi)
                                Yazi(listOfNotNull(when { k.giden -> "Giden arama"; k.cevapsiz -> "Cevapsız arama"; else -> "Gelen arama" }, if (sira >= 0) "SIM ${sira + 1}" else null).joinToString(" · "), 12.5.sp, if (k.cevapsiz) Ik.kirmizi else Ik.alt)
                            }
                            if (k.sure > 0) Yazi(Zaman.sure(k.sure), 14.sp, Ik.alt)
                        }
                        if (i < minOf(15, gecmis.size) - 1) GrupCizgi()
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Grup {
                if (d != null) {
                    EylemSatiri("Kişiyi Paylaş") { Rehber.paylas(c, d.id) }
                    GrupCizgi()
                    EylemSatiri(if (d.yildiz) "Favorilerden Çıkar" else "Favorilere Ekle") { Rehber.yildiz(c, d.id, !d.yildiz); yenile++; a.yenile() }
                } else {
                    EylemSatiri("Yeni Kişi Oluştur") { a.git("kisi_yeni:$ana") }
                    GrupCizgi()
                    EylemSatiri("Mevcut Kişiye Ekle") { a.git("kisi_sec:$ana") }
                }
                if (ana.isNotBlank()) { GrupCizgi(); EylemSatiri("Numarayı Kopyala") { kopyala(c, ana) } }
            }
            if (d != null && yerler.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Grup {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Yazi("Kayıtlı olduğu yer", 13.sp, Ik.alt)
                        Yazi(yerler.joinToString(", ") { it.etiket }, 16.sp, Ik.yazi)
                    }
                    if (googleHesap != null && yerler.none { it.tur == "com.google" }) {
                        GrupCizgi()
                        EylemSatiri("Gmail Hesabına Taşı") { tasiSor = true }
                    }
                }
            }
            if (ana.isNotBlank()) {
                var engelli by remember(ana, yenile) { mutableStateOf(Rehber.engelliMi(c, ana)) }
                Spacer(Modifier.height(20.dp))
                Grup {
                    EylemSatiri(if (engelli) "Engeli Kaldır" else "Bu Arayanı Engelle", Ik.kirmizi) {
                        if (Rehber.engelle(c, ana, !engelli)) { engelli = !engelli; Toast.makeText(c, if (engelli) "Numara engellendi. Bu numaradan gelen aramalar ve mesajlar size ulaşmaz." else "Engel kaldırıldı", Toast.LENGTH_LONG).show() }
                        else Toast.makeText(c, "Engel listesi değiştirilemedi", Toast.LENGTH_SHORT).show()
                    }
                    if (gecmis.isNotEmpty()) { GrupCizgi(); EylemSatiri("Arama Geçmişini Sil", Ik.kirmizi) { gecmisSor = true } }
                }
            }
            if (d != null) {
                Spacer(Modifier.height(20.dp))
                Grup { EylemSatiri("Kişiyi Sil", Ik.kirmizi) { silSor = true } }
            }
        }
    }
    if (silSor && d != null) OnayPenceresi("Kişi silinsin mi?", "${d.gorunen} telefonun rehberinden silinecek.", "Kişiyi Sil", { silSor = false }) {
        silSor = false
        if (Rehber.sil(c, listOf(d.id)) > 0) { Toast.makeText(c, "Kişi silindi", Toast.LENGTH_SHORT).show(); a.yenile(); a.geri() }
        else Toast.makeText(c, "Silinemedi. Bu kişi başka bir hesaptan geliyor olabilir.", Toast.LENGTH_LONG).show()
    }
    if (tasiSor && d != null && googleHesap != null) AlertDialog(
        onDismissRequest = { tasiSor = false }, containerColor = Ik.kutu,
        title = { Yazi("Gmail hesabına taşınsın mı?", 17.sp, Ik.yazi, FontWeight.SemiBold) },
        text = { Yazi("${d.gorunen} ${googleHesap.ad} hesabına kaydedilecek, telefondaki kopyası silinecek. Böylece telefon değişse de kaybolmaz.", 14.sp, Ik.alt, satir = 5) },
        confirmButton = { TextButton(onClick = {
            tasiSor = false
            val yeni = Rehber.hesabaTasi(c, d.id, googleHesap)
            if (yeni != null) { Toast.makeText(c, "Gmail hesabına taşındı", Toast.LENGTH_SHORT).show(); a.yenile(); a.geri(); a.git("kisi:$yeni") }
            else Toast.makeText(c, "Taşınamadı", Toast.LENGTH_SHORT).show()
        }) { Yazi("Taşı", 16.sp, Ik.mavi, FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = { tasiSor = false }) { Yazi("Vazgeç", 16.sp, Ik.mavi, FontWeight.SemiBold) } }
    )
    if (gecmisSor) OnayPenceresi("Arama geçmişi silinsin mi?", "Bu kişiyle ${gecmis.size} arama kaydı geçmişten silinecek.", "Sil", { gecmisSor = false }) {
        gecmisSor = false; Rehber.gecmisSil(c, gecmis); a.yenile()
    }
}

@Composable
fun OnayPenceresi(baslik: String, metin: String, evet: String, vazgec: () -> Unit, onay: () -> Unit) {
    AlertDialog(
        onDismissRequest = vazgec,
        containerColor = Ik.kutu,
        title = { Yazi(baslik, 17.sp, Ik.yazi, FontWeight.SemiBold) },
        text = { Yazi(metin, 14.sp, Ik.alt, satir = 4) },
        confirmButton = { TextButton(onClick = onay) { Yazi(evet, 16.sp, Ik.kirmizi, FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = vazgec) { Yazi("Vazgeç", 16.sp, Ik.mavi, FontWeight.SemiBold) } }
    )
}

// ---------------------------------------------------------------- KİŞİ FORMU
/** hedef: "kisi_yeni:<numara>" ya da "kisi_duzen:<id>" ya da "kisi_duzen:<id>|<eklenecek numara>" */
@Composable
fun IosKisiFormu(a: AnaEkran, hedef: String) {
    val c = LocalContext.current
    val yeni = hedef.startsWith("kisi_yeni:")
    val arg = hedef.substringAfter(":")
    val id = if (yeni) null else arg.substringBefore("|").toLongOrNull()
    val ekNumara = if (yeni) arg.ifBlank { null } else arg.substringAfter("|", "").ifBlank { null }
    val eski = remember(id) { id?.let { Rehber.detay(c, it) } }
    var ad by remember { mutableStateOf(eski?.ad ?: "") }
    var soyad by remember { mutableStateOf(eski?.soyad ?: "") }
    var sirket by remember { mutableStateOf(eski?.sirket ?: "") }
    val telefonlar = remember { mutableStateListOf<Telefon18>().apply { eski?.telefonlar?.let { addAll(it) }; ekNumara?.let { n -> if (none { Numara.sade(it.numara) == Numara.sade(n) }) add(Telefon18(n, android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)) }; if (isEmpty()) add(Telefon18("", android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)) } }
    val epostalar = remember { mutableStateListOf<String>().apply { eski?.epostalar?.let { addAll(it) } } }
    var silSor by remember { mutableStateOf(false) }
    val hesapListe = remember { Rehber.hesaplar(c) }
    val hesap = remember { Rehber.varsayilanHesap(c, hesapListe) }
    val kayitliYer = remember(id) { id?.let { Rehber.kisiHesaplari(c, it) } ?: emptyList() }
    val dolu = ad.isNotBlank() || soyad.isNotBlank() || sirket.isNotBlank() || telefonlar.any { it.numara.isNotBlank() }
    val kaydet = {
        val sonuc = Rehber.kaydet(c, eski, ad, soyad, sirket, telefonlar.toList(), epostalar.toList(), hesap)
        if (sonuc == null) Toast.makeText(c, "Kaydedilemedi. Rehber izni açık mı?", Toast.LENGTH_LONG).show()
        else { a.yenile(); a.geri(); if (yeni || ekNumara != null) a.git("kisi:$sonuc") }
    }
    Column(Modifier.fillMaxSize().background(Ik.zemin).imePadding()) {
        UstCubuk("Vazgeç", { a.geri() }, if (yeni) "Yeni Kişi" else "", "Bitti", dolu) { kaydet() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) {
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) { IosAvatar(listOf(ad, soyad).joinToString(" ").trim().ifBlank { null }, 96.dp) }
            Spacer(Modifier.height(10.dp))
            Grup {
                FormAlani(ad, "Ad", KeyboardType.Text) { ad = it }; GrupCizgi()
                FormAlani(soyad, "Soyad", KeyboardType.Text) { soyad = it }; GrupCizgi()
                FormAlani(sirket, "Şirket", KeyboardType.Text) { sirket = it }
            }
            // 1.20: İbrahim "normal uygulamada otomatik gidiyor": yeni kişi sormadan varsayılan Google hesabına kaydedilir.
            // Yer yalnız Ayarlar > Aramalar'dan değişir; burada yalnız bilgi olarak yazar.
            Yazi(if (eski == null) (if (hesap.tur == "com.google") "Gmail hesabına kaydedilecek: ${hesap.ad}" else "Telefona kaydedilecek. Telefonda Google hesabı bulunamadı.")
                else "Kayıtlı olduğu yer: " + kayitliYer.joinToString(", ") { it.etiket }.ifBlank { "Telefon" },
                12.5.sp, Ik.alt, modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp), satir = 2)
            Spacer(Modifier.height(22.dp))
            Grup {
                telefonlar.forEachIndexed { i, t ->
                    Row(Modifier.fillMaxWidth().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Ik.kirmizi).semantics { contentDescription = "Numarayı kaldır" }.clickable { telefonlar.removeAt(i) }, contentAlignment = Alignment.Center) { Box(Modifier.size(10.dp, 2.dp).background(Color.White)) }
                        Row(Modifier.width(74.dp).clickable {
                            val sira = Rehber.TURLER.indexOfFirst { it.first == t.tur }
                            telefonlar[i] = t.copy(tur = Rehber.TURLER[(sira + 1) % Rehber.TURLER.size].first)
                        }.padding(start = 12.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Yazi(Rehber.turAdi(t.tur), 15.sp, Ik.mavi); CizgiIkon("ok", 12.dp, Ik.ipucu, 2f)
                        }
                        Box(Modifier.width(0.7.dp).height(26.dp).background(Ik.kutuCizgi))
                        FormAlani(t.numara, "Telefon", KeyboardType.Phone, Modifier.weight(1f)) { telefonlar[i] = t.copy(numara = it) }
                    }
                    GrupCizgi(48.dp)
                }
                Row(Modifier.fillMaxWidth().clickable { telefonlar.add(Telefon18("", android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)) }.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(Ik.yesil), contentAlignment = Alignment.Center) { CizgiIkon("arti", 14.dp, Color.White, 2.6f) }
                    Spacer(Modifier.width(12.dp)); Yazi("telefon ekle", 16.sp, Ik.yazi)
                }
            }
            Spacer(Modifier.height(22.dp))
            Grup {
                epostalar.forEachIndexed { i, e ->
                    Row(Modifier.fillMaxWidth().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Ik.kirmizi).clickable { epostalar.removeAt(i) }, contentAlignment = Alignment.Center) { Box(Modifier.size(10.dp, 2.dp).background(Color.White)) }
                        FormAlani(e, "E-posta", KeyboardType.Email, Modifier.weight(1f)) { epostalar[i] = it }
                    }
                    GrupCizgi(48.dp)
                }
                Row(Modifier.fillMaxWidth().clickable { epostalar.add("") }.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(Ik.yesil), contentAlignment = Alignment.Center) { CizgiIkon("arti", 14.dp, Color.White, 2.6f) }
                    Spacer(Modifier.width(12.dp)); Yazi("e-posta ekle", 16.sp, Ik.yazi)
                }
            }
            if (eski != null) {
                Spacer(Modifier.height(30.dp))
                Grup { EylemSatiri("Kişiyi Sil", Ik.kirmizi) { silSor = true } }
            }
        }
    }
    if (silSor && eski != null) OnayPenceresi("Kişi silinsin mi?", "${eski.gorunen} telefonun rehberinden silinecek.", "Kişiyi Sil", { silSor = false }) {
        silSor = false
        if (Rehber.sil(c, listOf(eski.id)) > 0) { Toast.makeText(c, "Kişi silindi", Toast.LENGTH_SHORT).show(); a.yenile(); a.geri(); a.geri() }
        else Toast.makeText(c, "Silinemedi", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun FormAlani(deger: String, ipucu: String, tur: KeyboardType, modifier: Modifier = Modifier.fillMaxWidth(), degis: (String) -> Unit) {
    Box(modifier.padding(horizontal = 14.dp, vertical = 13.dp)) {
        if (deger.isEmpty()) Yazi(ipucu, 17.sp, Ik.ipucu)
        BasicTextField(
            deger, degis, singleLine = true,
            textStyle = TextStyle(color = Ik.yazi, fontSize = 17.sp, fontFamily = Plex),
            cursorBrush = SolidColor(Ik.mavi),
            keyboardOptions = KeyboardOptions(keyboardType = tur, capitalization = if (tur == KeyboardType.Text) KeyboardCapitalization.Words else KeyboardCapitalization.None),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = ipucu }
        )
    }
}

// ---------------------------------------------------------------- KİŞİ SEÇİCİ
/** hedef: "favori_sec" (seçilen favorilere eklenir) ya da "kisi_sec:<numara>" (numara seçilen kişiye eklenir) */
@Composable
fun IosKisiSecici(a: AnaEkran, hedef: String) {
    val c = LocalContext.current
    val kisiler by a.kisiler
    var ara by remember { mutableStateOf("") }
    val favori = hedef == "favori_sec"
    val liste = remember(kisiler, ara) {
        val s = ara.trim().lowercase(Veri.tr)
        kisiler.distinctBy { it.id }.filter { !(favori && it.yildiz) }
            .filter { s.isEmpty() || it.ad.lowercase(Veri.tr).contains(s) || Numara.sade(it.numara).contains(Numara.sade(s).ifEmpty { "\u0000" }) }
    }
    Column(Modifier.fillMaxSize().background(Ik.zemin)) {
        UstCubuk("Vazgeç", { a.geri() }, if (favori) "Favori Ekle" else "Kişi Seç")
        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(38.dp).clip(RoundedCornerShape(12.dp)).background(Ik.kutu).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (ara.isEmpty()) Yazi("Ara", 17.sp, Ik.ipucu)
            BasicTextField(ara, { ara = it }, singleLine = true, textStyle = TextStyle(color = Ik.yazi, fontSize = 17.sp, fontFamily = Plex), cursorBrush = SolidColor(Ik.mavi), modifier = Modifier.fillMaxWidth())
        }
        if (liste.isEmpty()) Yazi(if (favori) "Eklenecek kişi yok" else "Kişi yok", 17.sp, Ik.alt, modifier = Modifier.fillMaxWidth().padding(40.dp).wrapContentWidth())
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            items(liste, key = { it.id }) { k ->
                Column(Modifier.fillMaxWidth().clickable {
                    if (favori) { Rehber.yildiz(c, k.id, true); a.yenile(); a.geri() }
                    else { a.geri(); a.git("kisi_duzen:${k.id}|${hedef.removePrefix("kisi_sec:")}") }
                }) {
                    Row(Modifier.padding(start = 16.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        IosAvatar(k.ad, 40.dp); Spacer(Modifier.width(14.dp))
                        Column { Yazi(k.ad, 17.sp, Ik.yazi); Yazi(Numara.guzel(k.numara), 13.sp, Ik.alt) }
                    }
                    Box(Modifier.fillMaxWidth().padding(start = 70.dp).height(0.7.dp).background(Ik.cizgi))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- MESAJLA YANITLAR
@Composable
fun IosMesajlar(a: AnaEkran) {
    val mesajlar = remember { mutableStateListOf<String>().apply { addAll(Depo.hazirMesajlar) } }
    DisposableEffect(Unit) { onDispose { Depo.hazirMesajlar = mesajlar.map { it.trim() }.filter { it.isNotEmpty() } } }
    Column(Modifier.fillMaxSize().background(Ik.zemin).imePadding()) {
        UstCubuk("<", { Depo.hazirMesajlar = mesajlar.map { it.trim() }.filter { it.isNotEmpty() }; a.geri() }, "Mesajla yanıtlar")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Yazi("Gelen aramada Mesaj'a basınca bu yanıtlar çıkar. Seçtiğin yanıt arayana kısa mesaj olarak gider.", 13.sp, Ik.alt, modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 10.dp), satir = 3)
            Grup {
                mesajlar.forEachIndexed { i, m ->
                    Row(Modifier.fillMaxWidth().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Ik.kirmizi).clickable { mesajlar.removeAt(i) }, contentAlignment = Alignment.Center) { Box(Modifier.size(10.dp, 2.dp).background(Color.White)) }
                        FormAlani(m, "Yanıt", KeyboardType.Text, Modifier.weight(1f)) { mesajlar[i] = it }
                    }
                    GrupCizgi(48.dp)
                }
                Row(Modifier.fillMaxWidth().clickable { mesajlar.add("") }.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(Ik.yesil), contentAlignment = Alignment.Center) { CizgiIkon("arti", 14.dp, Color.White, 2.6f) }
                    Spacer(Modifier.width(12.dp)); Yazi("yanıt ekle", 16.sp, Ik.yazi)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- ENGELLENEN NUMARALAR
/** 1.18: telefonun ortak engel listesi. Eski telefon uygulamasında engellenenler de burada görünür; buraya eklenen numarayı telefon çaldırmadan reddeder. */
@Composable
fun IosEngellenenler(a: AnaEkran) {
    val c = LocalContext.current
    var yenile by remember { mutableStateOf(0) }
    val liste = remember(yenile) { Rehber.engelliler(c) }
    var yeni by remember { mutableStateOf("") }
    var secim by remember { mutableStateOf(false) }
    var silSor by remember { mutableStateOf(false) }
    val secili = remember { mutableStateListOf<Long>() }
    BackHandler(enabled = secim) { secim = false; secili.clear() }
    Column(Modifier.fillMaxSize().background(Ik.zemin).imePadding()) {
        UstCubuk("<", { a.geri() }, "Engellenenler", if (liste.isEmpty()) null else if (secim) "Bitti" else "Seç") { secim = !secim; secili.clear() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Yazi("Bu listedeki numaralar sizi arayamaz ve mesaj atamaz; telefon aramayı çaldırmadan reddeder. Liste telefonun kendi engel listesidir, eski telefon uygulamasında engellediğiniz numaralar da burada.", 13.sp, Ik.alt, modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 12.dp), satir = 5)
            if (!secim) {
                Grup {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        FormAlani(yeni, "Engellenecek numara", KeyboardType.Phone, Modifier.weight(1f)) { yeni = it }
                        Yazi("Engelle", 16.sp, if (yeni.isNotBlank()) Ik.kirmizi else Ik.ipucu, FontWeight.SemiBold, modifier = Modifier.clickable(enabled = yeni.isNotBlank()) {
                            if (Rehber.engelle(c, yeni.trim(), true)) { yeni = ""; yenile++ } else Toast.makeText(c, "Engellenemedi. Bu uygulama varsayılan telefon uygulaması olmalı.", Toast.LENGTH_LONG).show()
                        }.padding(horizontal = 16.dp, vertical = 12.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            if (liste.isEmpty()) Yazi("Engellenen numara yok", 16.sp, Ik.alt, modifier = Modifier.fillMaxWidth().padding(30.dp).wrapContentWidth())
            else Grup {
                liste.forEachIndexed { i, e ->
                    val ad = remember(e.numara) { Veri.adBul(c, e.numara) }
                    val on = e.id in secili
                    Row(Modifier.fillMaxWidth().clickable { if (secim) { if (on) secili.remove(e.id) else secili.add(e.id) } else a.git("bilgi:" + e.numara) }.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (secim) { SecimDairesi(on); Spacer(Modifier.width(12.dp)) }
                        Column(Modifier.weight(1f)) {
                            Yazi(ad ?: Numara.guzel(e.numara).let { if (it == "Gizli numara") e.numara else it }, 17.sp, Ik.yazi, modifier = Modifier.numaraKopyala(e.numara))
                            if (ad != null) Yazi(Numara.guzel(e.numara), 13.sp, Ik.alt)
                        }
                        if (!secim) Yazi("Kaldır", 15.sp, Ik.mavi, modifier = Modifier.clickable { Rehber.engelKaldir(c, listOf(e.id)); yenile++ }.padding(6.dp))
                    }
                    if (i < liste.size - 1) GrupCizgi()
                }
            }
            Spacer(Modifier.height(30.dp))
        }
        if (secim) SecimCubugu(
            Triple(if (secili.size == liste.size) "Seçimi Kaldır" else "Tümünü Seç", liste.isNotEmpty()) { if (secili.size == liste.size) secili.clear() else { secili.clear(); secili.addAll(liste.map { it.id }) } },
            Triple(if (secili.isEmpty()) "Engeli Kaldır" else "Engeli Kaldır (${secili.size})", secili.isNotEmpty()) { silSor = true }
        )
    }
    if (silSor) OnayPenceresi("Engel kaldırılsın mı?", "${secili.size} numaranın engeli kaldırılacak, bu numaralar yeniden arayabilecek.", "Kaldır", { silSor = false }) {
        silSor = false; Rehber.engelKaldir(c, secili.toList()); secili.clear(); secim = false; yenile++
    }
}

// ---------------------------------------------------------------- KAYDIRMA (1.19)
/**
 * İbrahim: "rehberde ve son aramalarda sağa sola çektiğimde silme ve engelleme olsun".
 * Sola çek: sağda kırmızı Sil. Sağa çek: solda turuncu Engelle. Sonuna kadar çekince doğrudan yapar.
 */
@Composable
fun KaydirSatir(engelYazi: String?, engelle: (() -> Unit)?, sil: (() -> Unit)?, etkin: Boolean = true, silHemen: Boolean = true, icerik: @Composable (acik: Boolean, kapat: () -> Unit) -> Unit) {
    // 1.21: parmağı takip eder, bırakınca yaylanmadan yerine oturur; tam çekince titreşir ve işler; silinen satır kapanır
    val yog = androidx.compose.ui.platform.LocalDensity.current
    val dugme = with(yog) { 88.dp.toPx() }
    val x = remember { androidx.compose.animation.core.Animatable(0f) }
    val kapanma = remember { androidx.compose.animation.core.Animatable(1f) }
    var gen by remember { mutableStateOf(1f) }
    val kapsam = rememberCoroutineScope()
    val titres = androidx.compose.ui.platform.LocalHapticFeedback.current
    val yay = androidx.compose.animation.core.spring<Float>(dampingRatio = 1f, stiffness = 380f)
    var tamEsik by remember { mutableStateOf(false) }
    LaunchedEffect(etkin) { if (!etkin) x.animateTo(0f, yay) }
    fun kapat() { kapsam.launch { x.animateTo(0f, yay) } }
    fun silYap() {
        kapsam.launch {
            if (silHemen) {
                x.animateTo(-gen, androidx.compose.animation.core.tween(180))
                kapanma.animateTo(0f, androidx.compose.animation.core.tween(200))
                sil?.invoke()
                kotlinx.coroutines.delay(400); x.snapTo(0f); kapanma.snapTo(1f)
            } else { x.animateTo(0f, yay); sil?.invoke() }
        }
    }
    fun engelYap() { kapsam.launch { x.animateTo(0f, yay); engelle?.invoke() } }
    Box(
        Modifier.fillMaxWidth()
            .layout { m, k -> val p = m.measure(k); val h = (p.height * kapanma.value).toInt(); layout(p.width, h) { p.place(0, 0) } }
            .clipToBounds()
            .onSizeChanged { gen = it.width.toFloat().coerceAtLeast(1f) }
    ) {
        val xv = x.value
        val acikPx = kotlin.math.abs(xv)
        val tam = acikPx > gen * 0.55f
        if (acikPx > 1f) {
            val sol = xv > 0
            val renk = if (sol) Color(0xFFFF9500) else Ik.kirmizi
            val genDp = with(yog) { (acikPx - 12.dp.toPx()).coerceAtLeast(0f).toDp() }
            val olcek = (acikPx / dugme).coerceIn(0.4f, 1f)
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier.align(if (sol) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(start = if (sol) 6.dp else 0.dp, end = if (sol) 0.dp else 6.dp, top = 5.dp, bottom = 5.dp)
                        .width(genDp).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(renk)
                        .clickable { if (sol) engelYap() else silYap() },
                    contentAlignment = if (tam) (if (sol) Alignment.CenterEnd else Alignment.CenterStart) else Alignment.Center
                ) {
                    Column(
                        Modifier.padding(horizontal = 14.dp).graphicsLayer { scaleX = olcek; scaleY = olcek; alpha = ((olcek - 0.4f) / 0.6f).coerceIn(0f, 1f) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CizgiIkon(if (sol) "yasak" else "cop", 20.dp, Color.White, 2f)
                        Spacer(Modifier.height(3.dp))
                        Yazi(if (sol) (engelYazi ?: "Engelle") else "Sil", 12.5.sp, Color.White, FontWeight.SemiBold)
                    }
                }
            }
        }
        Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset(x.value.toInt(), 0) }.fillMaxWidth().background(Ik.zemin)
                .pointerInput(etkin, engelle != null, sil != null) {
                    if (!etkin) return@pointerInput
                    val hiz = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    var ham = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { hiz.resetTracking(); ham = x.value; tamEsik = false },
                        onDragEnd = {
                            val v = hiz.calculateVelocity().x
                            val simdi = x.value
                            val tahmin = simdi + v * 0.12f
                            when {
                                simdi > gen * 0.55f && engelle != null -> engelYap()
                                simdi < -gen * 0.55f && sil != null -> silYap()
                                tahmin > dugme * 0.5f && engelle != null -> kapsam.launch { x.animateTo(dugme, yay, v) }
                                tahmin < -dugme * 0.5f && sil != null -> kapsam.launch { x.animateTo(-dugme, yay, v) }
                                else -> kapsam.launch { x.animateTo(0f, yay, v) }
                            }
                        },
                        onDragCancel = { kapsam.launch { x.animateTo(0f, yay) } }
                    ) { degisim, d ->
                        hiz.addPosition(degisim.uptimeMillis, degisim.position)
                        ham += d
                        val hedef = when {
                            ham > 0 && engelle == null -> (ham * 0.15f).coerceAtMost(24f)
                            ham < 0 && sil == null -> (ham * 0.15f).coerceAtLeast(-24f)
                            else -> ham.coerceIn(-gen, gen)
                        }
                        val esik = kotlin.math.abs(hedef) > gen * 0.55f
                        if (esik != tamEsik) { tamEsik = esik; if (esik) titres.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) }
                        kapsam.launch { x.snapTo(hedef) }
                    }
                }
        ) {
            // Açıkken satıra dokununca arama yapmasın, yalnız kapansın (iPhone gibi)
            icerik(kotlin.math.abs(x.value) > 1f) { kapat() }
        }
    }
}

