package net.servisplus.arama

import android.content.Intent
import android.provider.ContactsContract
import android.telecom.Call
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/*
 * Honor arama ekranı düzeninde gelen arama ve görüşme ekranları (yeni görünüm).
 * Ölçüler Honor'un kendi düzeninden alındı: 110 dp fotoğraf, 30 sp isim, 14 sp numara ve süre,
 * üçerli iki sıra düğme (48 dp), en altta ortada kırmızı kapatma. Simgeler bizim çizimimiz.
 */

private val Arka = Brush.radialGradient(
    0f to Color(0xFF3A3E45), 0.55f to Color(0xFF16181B), 1f to Color(0xFF050506),
    center = androidx.compose.ui.geometry.Offset(540f, 500f), radius = 2100f
)
private val Soluk = Color(0xFFD1D1D6)
private val Soluk2 = Color(0xFFAEAEB2)
private val Kirmizi = Brush.verticalGradient(listOf(Color(0xFFFF6B63), Color(0xFFE9433B)))
private val Yesil = Brush.verticalGradient(listOf(Color(0xFF52D96A), Color(0xFF34B84E)))
private val YesilRenk = Color(0xFF3DC75A)

@Composable
private fun Baslik(ad: String?, numara: String?, ustBilgi: String, altSatir: String, kucuk: Boolean, kayit: Boolean = false) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(14.dp))
        Yazi(ustBilgi, 12.5.sp, Color(0xFFC7C7CC), FontWeight.Medium)
        Spacer(Modifier.height(if (kucuk) 14.dp else 22.dp))
        Avatar(ad, if (kucuk) 80.dp else 110.dp)
        Spacer(Modifier.height(if (kucuk) 14.dp else 20.dp))
        Yazi(ad ?: Numara.guzel(numara), 30.sp, Color.White, FontWeight.Medium, modifier = Modifier.numaraKopyala(numara))
        Spacer(Modifier.height(4.dp))
        // 1.26: "Rehberde" yazısı kaldırıldı
        if (ad != null) Yazi(Numara.guzel(numara), 14.sp, Soluk, modifier = Modifier.numaraKopyala(numara))
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (kayit) { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFF5A52))); Spacer(Modifier.width(6.dp)); Yazi("Kayıt  ·  ", 14.sp, Color(0xFFFF8A84)) }
            Yazi(altSatir, 14.sp, Soluk)
        }
    }
}

@Composable
private fun Daire(boy: Dp, firca: Brush, aci: Float, aciklama: String, tik: () -> Unit) {
    Box(
        Modifier.size(boy).clip(CircleShape).background(firca).semantics { contentDescription = aciklama }.clickable { tik() },
        contentAlignment = Alignment.Center
    ) { Box(Modifier.rotate(aci)) { CizgiIkon("tel", 28.dp, Color.White, 2.2f) } }
}

// ---------------------------------------------------------------- GELEN ARAMA
@Composable
fun GelenEkraniH(call: Call) {
    val numara = Cagri.numara(call)
    val c = LocalContext.current
    val ad = remember(numara) { Veri.adBul(c, numara) }
    val bilgi = remember(numara) {
        val s = Numara.sade(numara)
        val log = if (s.isEmpty()) emptyList() else Veri.gecmis(c, 500).filter { Numara.sade(it.numara) == s }
        val son = log.firstOrNull { it.sure > 0 }?.let { "son görüşme ${Zaman.gunAdi(it.zaman).lowercase(Veri.tr)}, ${Zaman.sure(it.sure)}" }
        val kez = log.count { !it.giden }
        listOfNotNull(if (kez > 0) "${kez + 1}. kez arıyor" else "İlk kez arıyor", son).joinToString("  ·  ")
    }
    val hat = remember(call) { val s = Cagri.hatSirasi(c, call); Veri.hatlar(c).getOrNull(s)?.let { it.baslik } ?: "" }
    val ha = remember(call) { Depo.hat(Telesekreter.hatAnahtari(call)) }
    val karsilamaAd: String? = null // 1.16: telesekreter kaldırıldı
    var cevaplayincaCal by remember { mutableStateOf(ha.acik) }
    var mesajlar by remember { mutableStateOf(false) }
    LaunchedEffect(call) { SonGorusme.temizle() }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().background(Arka).statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Baslik(ad, numara, hat, "Gelen arama", kucuk = false)
        Spacer(Modifier.height(18.dp))
        Yazi(bilgi, 12.5.sp, Soluk2)
        Spacer(Modifier.weight(1f))
        if (karsilamaAd != null) Row(
            Modifier.padding(horizontal = 24.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CizgiIkon("bant", 24.dp, Color.White); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Yazi("Cevaplayınca telesekreter çal", 14.sp, Color.White, FontWeight.SemiBold)
                Yazi(karsilamaAd, 11.5.sp, Soluk2)
            }
            Spacer(Modifier.width(8.dp))
            Anahtar(cevaplayincaCal) { cevaplayincaCal = it }
        }
        Spacer(Modifier.height(24.dp))
        // 1.18: iPhone gibi: üstte Sessiz ve Mesaj; ekran kilitliyken kaydırarak cevapla, açıkken Reddet / Cevapla
        val kilitli by produceState(initialValue = kilitliMi(c), call) { while (true) { value = kilitliMi(c); delay(700) } }
        var sessizde by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 40.dp)) {
            KucukDugme(if (sessizde) "zil_kapali" else "zil_kapali", if (sessizde) "Sessizde" else "Sessiz", Modifier.weight(1f)) {
                try { c.getSystemService(android.telecom.TelecomManager::class.java).silenceRinger() } catch (_: Exception) {}
                sessizde = true
            }
            KucukDugme("mesaj", "Mesaj", Modifier.weight(1f)) { mesajlar = true }
        }
        Spacer(Modifier.height(22.dp))
        if (kilitli) {
            KaydirCevapla { Cagri.cevapla(call) }
            Spacer(Modifier.height(44.dp))
        } else {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Cagri.reddet(call) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Daire(74.dp, Kirmizi, 135f, "Reddet") { Cagri.reddet(call) }
                    Spacer(Modifier.height(10.dp)); Yazi("Reddet", 13.sp, Soluk)
                }
                Column(Modifier.weight(1f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Cagri.cevapla(call) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Daire(74.dp, Yesil, 0f, "Cevapla") { Cagri.cevapla(call) }
                    Spacer(Modifier.height(10.dp)); Yazi("Cevapla", 13.sp, Soluk)
                }
            }
            Spacer(Modifier.height(36.dp))
        }
    }
    if (mesajlar) MesajSayfasi(kapat = { mesajlar = false }) { m -> mesajlar = false; Cagri.mesajlaReddet(call, m) }
    }
}

private fun kilitliMi(c: android.content.Context): Boolean =
    try { c.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked } catch (_: Exception) { false }

@Composable
private fun KaydirCevapla(cevapla: () -> Unit) {
    val yog = androidx.compose.ui.platform.LocalDensity.current
    BoxWithConstraints(
        Modifier.padding(horizontal = 26.dp).fillMaxWidth().height(80.dp).clip(RoundedCornerShape(40.dp)).background(Color.White.copy(alpha = 0.16f))
    ) {
        val top = with(yog) { 68.dp.toPx() }
        val bosluk = with(yog) { 6.dp.toPx() }
        val enFazla = constraints.maxWidth - top - bosluk * 2
        var x by remember { mutableStateOf(0f) }
        var bitti by remember { mutableStateOf(false) }
        val parilti = androidx.compose.animation.core.rememberInfiniteTransition(label = "p")
        val kay by parilti.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2200)), label = "k")
        Box(Modifier.fillMaxSize().padding(start = 70.dp), contentAlignment = Alignment.Center) {
            val alfa = (1f - x / maxOf(1f, enFazla) * 1.6f).coerceIn(0f, 1f)
            Yazi("kaydırarak cevapla", 20.sp, Color.White.copy(alpha = alfa * (0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin(kay * Math.PI.toFloat())))), FontWeight.Normal)
        }
        Box(
            Modifier.padding(6.dp).offset { androidx.compose.ui.unit.IntOffset(x.toInt(), 0) }.size(68.dp).clip(CircleShape).background(Color.White)
                .semantics { contentDescription = "Kaydırarak cevapla" }
                .pointerInput(enFazla) {
                    detectHorizontalDragGestures(
                        onDragEnd = { if (x > enFazla * 0.75f && !bitti) { bitti = true; x = enFazla; cevapla() } else x = 0f },
                        onDragCancel = { x = 0f }
                    ) { _, d -> x = (x + d).coerceIn(0f, enFazla) }
                },
            contentAlignment = Alignment.Center
        ) { CizgiIkon("tel_dolu", 32.dp, YesilRenk) }
    }
}

@Composable
private fun MesajSayfasi(kapat: () -> Unit, gonder: (String) -> Unit) {
    var ozel by remember { mutableStateOf<String?>(null) }
    val odak = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(ozel != null) { if (ozel != null) { delay(150); runCatching { odak.requestFocus() } } }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { kapat() }, contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Color(0xFF1C1C1E))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}.navigationBarsPadding().imePadding().padding(bottom = 10.dp)
        ) {
            Yazi("Mesajla reddet", 15.sp, Soluk2, FontWeight.SemiBold, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp))
            if (ozel == null) {
                Depo.hazirMesajlar.forEach { m ->
                    Yazi(m, 17.sp, Color.White, modifier = Modifier.fillMaxWidth().clickable { gonder(m) }.padding(horizontal = 20.dp, vertical = 14.dp), satir = 2)
                    Box(Modifier.fillMaxWidth().padding(start = 20.dp).height(0.7.dp).background(Color(0xFF38383A)))
                }
                Yazi("Özel mesaj yaz...", 17.sp, Color(0xFF0A84FF), modifier = Modifier.fillMaxWidth().clickable { ozel = "" }.padding(horizontal = 20.dp, vertical = 14.dp))
            } else {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF2C2C2E)).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        if (ozel!!.isEmpty()) Yazi("Mesaj", 17.sp, Soluk2)
                        androidx.compose.foundation.text.BasicTextField(ozel!!, { ozel = it }, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 17.sp, fontFamily = Plex), cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFF0A84FF)), modifier = Modifier.fillMaxWidth().focusRequester(odak).semantics { contentDescription = "Mesaj" })
                    }
                    Box(Modifier.size(36.dp).clip(CircleShape).background(if (ozel!!.isNotBlank()) Color(0xFF0A84FF) else Color(0xFF48484A)).semantics { contentDescription = "Gönder" }.clickable(enabled = ozel!!.isNotBlank()) { gonder(ozel!!.trim()) }, contentAlignment = Alignment.Center) {
                        CizgiIkon("yukari", 18.dp, Color.White, 2.6f)
                    }
                }
            }
            Yazi("Vazgeç", 17.sp, Color(0xFF0A84FF), FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().clickable { kapat() }.padding(vertical = 14.dp).wrapContentWidth())
        }
    }
}

@Composable
private fun KucukDugme(ikon: String, ad: String, modifier: Modifier, tik: () -> Unit) {
    Column(modifier.clickable { tik() }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CizgiIkon(ikon, 26.dp, Color.White, 1.7f)
        Spacer(Modifier.height(8.dp))
        Yazi(ad, 12.5.sp, Color.White)
    }
}

// ---------------------------------------------------------------- GÖRÜŞME
@Composable
fun GorusmeEkraniH(call: Call) {
    val c = LocalContext.current
    val numara = Cagri.numara(call)
    val ad = remember(numara) { Veri.adBul(c, numara) }
    val calan by Calici.calan.collectAsState()
    val menu by Telesekreter.durum.collectAsState()
    val kayit by Kayit.kaydediyor.collectAsState()
    Cagri.sesDurumu.collectAsState().value // Hoparlör ve Sessiz düğmeleri anında değişsin
    var sure by remember { mutableStateOf(0L) }
    var tusTakimi by remember { mutableStateOf(false) }
    var sesSayfasi by remember { mutableStateOf(false) }
    Depo.surum.collectAsState().value
    LaunchedEffect(call) { while (true) { sure = Cagri.baslangic[call]?.let { (System.currentTimeMillis() - it) / 1000 } ?: 0; delay(500) } }
    val d = Cagri.durum(call)
    val hat = remember(call) { val s = Cagri.hatSirasi(c, call); Veri.hatlar(c).getOrNull(s)?.let { it.baslik } ?: "" }
    val sureYazi = "%02d:%02d".format(sure / 60, sure % 60)
    val karsiCaliyor = KarsiCalma.caliyor.collectAsState().value
    val alt = when (d) {
        Call.STATE_HOLDING -> "Beklemede"
        Call.STATE_DIALING, Call.STATE_CONNECTING -> if (karsiCaliyor) "Çalıyor" else "Aranıyor"
        Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED -> "Görüşme bitiyor"
        Call.STATE_ACTIVE -> if (menu != null) "$sureYazi  ·  Telesekreter karşılıyor" else sureYazi
        else -> "Bağlanıyor"
    }
    // Arama bitince gösterilecek özet için bilgileri topla
    LaunchedEffect(call) { SonGorusme.baslat(call, numara, ad, hat, call.details.callDirection != Call.Details.DIRECTION_OUTGOING) }
    LaunchedEffect(sure) { if (d == Call.STATE_ACTIVE || d == Call.STATE_HOLDING) SonGorusme.sureSn = sure }
    LaunchedEffect(kayit) { if (kayit) SonGorusme.kayit = true }
    var menuVardi by remember { mutableStateOf(false) }
    LaunchedEffect(menu) {
        val m = menu
        if (m != null) {
            menuVardi = true
            m.karsilamaAd?.let { SonGorusme.karsilama = "$it çalındı" }
            m.basilan?.let { b -> SonGorusme.secilen = Depo.menu().tuslar.firstOrNull { it.no == b }?.let { "${it.no} ${it.ad}" } ?: b }
        } else if (menuVardi && SonGorusme.devralSn == null && Cagri.aramalar.value.isNotEmpty()) {
            SonGorusme.devralSn = sure
        }
    }
    BackHandler(sesSayfasi || tusTakimi) { if (sesSayfasi) sesSayfasi = false else tusTakimi = false }

    // 1.30: onaylı taslak v130-gorusme: koyu lacivert zemin, SIM çipi, kayıt çipi, halkalı daire, buzlu düğme paneli
    val kayitBas = remember(kayit) { if (kayit) System.currentTimeMillis() else 0L }
    var kayitSn by remember { mutableStateOf(0L) }
    LaunchedEffect(kayit) { while (kayit) { kayitSn = (System.currentTimeMillis() - kayitBas) / 1000; delay(500) } }
    val araniyor = d == Call.STATE_DIALING || d == Call.STATE_CONNECTING
    val sonGorusme = remember(numara) {
        val sd = Numara.sade(numara)
        if (sd.isEmpty()) null else try { Veri.gecmis(c, 500).firstOrNull { Numara.sade(it.numara) == sd && it.sure > 0 } } catch (_: Exception) { null }
            ?.let { "Son görüşme: ${Zaman.gunAdi(it.zaman).lowercase(Veri.tr)} ${Zaman.saat(it.zaman)} · ${Zaman.sure(it.sure)}" }
    }
    Box(Modifier.fillMaxSize().background(Zemin130)) {
        if (!tusTakimi) Box(Modifier.align(Alignment.TopCenter).padding(top = 60.dp).size(380.dp).background(Parilti130))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tusTakimi) {
                Spacer(Modifier.height(18.dp))
                Yazi(ad ?: Numara.guzel(numara), 19.sp, Color.White, FontWeight.SemiBold)
                Yazi(alt, 15.sp, Gri130, FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                TuslarH(call)
                Spacer(Modifier.weight(1f))
                Box(Modifier.fillMaxWidth().padding(bottom = 30.dp), contentAlignment = Alignment.Center) {
                    BitirDugmesi { Telesekreter.durdur(c); Cagri.kapat(call) }
                    Column(Modifier.align(Alignment.CenterEnd).padding(end = 44.dp).semantics { contentDescription = "Tuş takımını gizle" }
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tusTakimi = false },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        CizgiIkon("asagi", 24.dp, Etiket130, 2f); Spacer(Modifier.height(6.dp)); Yazi("Gizle", 13.sp, Etiket130, FontWeight.Medium)
                    }
                }
                return@Column
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hat.isNotEmpty()) SimCipi(hat, Cagri.hatSirasi(c, call))
                if (kayit) { if (hat.isNotEmpty()) Spacer(Modifier.width(8.dp)); KayitCipi("%02d:%02d".format(kayitSn / 60, kayitSn % 60)) }
            }
            val kucuk = menu != null || calan != null
            Spacer(Modifier.height(if (kucuk) 14.dp else 26.dp))
            HalkaliDaire(ad, if (kucuk) 88.dp else 132.dp, araniyor && !kucuk)
            Spacer(Modifier.height(if (kucuk) 12.dp else 18.dp))
            Yazi(ad ?: Numara.guzel(numara), 31.sp, Color.White, FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp).numaraKopyala(numara), satir = 1)
            if (ad != null) { Spacer(Modifier.height(2.dp)); Yazi(Numara.guzel(numara), 16.5.sp, Gri130, modifier = Modifier.numaraKopyala(numara), aralik = 0.3.sp) }
            Spacer(Modifier.height(10.dp))
            if (araniyor) AraniyorYazi(alt) else Yazi(alt, if (d == Call.STATE_ACTIVE && menu == null) 19.sp else 16.sp, Color.White, FontWeight.Medium, aralik = if (d == Call.STATE_ACTIVE) 1.sp else 0.sp)
            val hop = Cagri.hoparlorMu
            val bilgi = when { araniyor -> sonGorusme; hop -> "Hoparlör"; else -> null }
            if (bilgi != null && !kucuk) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.clip(RoundedCornerShape(15.dp)).background(Color.White.copy(alpha = 0.06f)).padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    CizgiIkon(if (araniyor) "saat" else "hop", 15.dp, Color(0xFF8D96A5), 1.8f); Spacer(Modifier.width(7.dp))
                    Yazi(bilgi, 12.5.sp, Color(0xFF9AA3B2), if (araniyor) FontWeight.Normal else FontWeight.Medium)
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(12.dp))
                when {
                    menu != null -> TelesekreterKarti(call, menu!!, calan)
                    calan != null -> CalanKarti(calan!!)
                }
            }
            val satir1 = listOf<Pair<Triple<String, String, Boolean>, () -> Unit>>(
                Triple("hop", "Hoparlör", hop) to { Cagri.hoparlor(!hop) },
                Triple("kayit", if (kayit) "Kaydediliyor" else "Kayıt", kayit) to { if (kayit) Kayit.durdur(c) else Kayit.basla(c, call) },
                Triple("sessiz", "Sessiz", Cagri.sessizMi) to { Cagri.sessiz(!Cagri.sessizMi) }
            )
            val satir2 = listOf<Pair<Triple<String, String, Boolean>, () -> Unit>>(
                Triple("kisiler", "Kişiler", false) to {
                    runCatching { c.startActivity(Intent(c, AnaEkran::class.java).putExtra("sekme", "kisiler").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    Unit
                },
                Triple("beklet", "Beklet", d == Call.STATE_HOLDING) to { Cagri.beklet(call, d != Call.STATE_HOLDING) },
                Triple("tus", "Tuş takımı", false) to { tusTakimi = true }
            )
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)).background(Panel130)
                    .border(0.8.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                    .padding(top = 18.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                listOf(satir1, satir2).forEach { satir ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 30.dp, vertical = 2.dp)) {
                        satir.forEach { (b, tik) -> GorusmeDugmesi(b.first, b.second, b.third, Modifier.weight(1f), tik) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                BitirDugmesi { Telesekreter.durdur(c); Cagri.kapat(call) }
            }
        }
    }
}

private val Zemin130 = Brush.verticalGradient(0f to Color(0xFF1D2738), 0.45f to Color(0xFF10141C), 1f to Color(0xFF06070A))
private val Parilti130 = Brush.radialGradient(listOf(Color(0x614C6FE0), Color(0x004C6FE0)))
private val Panel130 = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.03f)))
private val Daire130 = Brush.linearGradient(listOf(Color(0xFF6F8CF7), Color(0xFF3147B5)))
private val Gri130 = Color(0xFFA9B2C0)
private val Etiket130 = Color(0xFFDDE2EA)

@Composable
private fun SimCipi(ad: String, sira: Int) {
    Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.10f)).border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
        .padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)).background(if (sira == 1) Color(0xFF30B0C7) else Color(0xFFFF9F0A)), contentAlignment = Alignment.Center) {
            Yazi("${(sira.coerceAtLeast(0)) + 1}", 10.sp, Color(0xFF1A1A1A), FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(7.dp)); Yazi(ad, 13.5.sp, Color(0xFFE8ECF2), FontWeight.SemiBold)
    }
}

@Composable
private fun KayitCipi(sure: String) {
    val nabiz = androidx.compose.animation.core.rememberInfiniteTransition(label = "kn")
    val a by nabiz.animateFloat(1f, 0.35f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(800), androidx.compose.animation.core.RepeatMode.Reverse), label = "ka")
    Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x29FF453A)).border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
        .padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFFF453A).copy(alpha = a)))
        Spacer(Modifier.width(7.dp)); Yazi("KAYIT $sure", 12.5.sp, Color(0xFFFFD9D6), FontWeight.Bold, aralik = 0.6.sp)
    }
}

@Composable
private fun HalkaliDaire(ad: String?, boy: Dp, halkalar: Boolean) {
    val dalga = androidx.compose.animation.core.rememberInfiniteTransition(label = "hd")
    val f by dalga.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2400, easing = androidx.compose.animation.core.LinearEasing)), label = "hf")
    Box(Modifier.size(if (halkalar) boy + 118.dp else boy), contentAlignment = Alignment.Center) {
        if (halkalar) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val r0 = boy.toPx() / 2
            for (i in 0 until 3) {
                val t = (f + i / 3f) % 1f
                drawCircle(Color(0xFF9DB2FF).copy(alpha = 0.16f * (1f - t)), radius = r0 + 59.dp.toPx() * t, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
            }
        }
        Box(Modifier.size(boy).clip(CircleShape).background(Daire130).border(1.5.dp, Color.White.copy(alpha = 0.22f), CircleShape), contentAlignment = Alignment.Center) {
            if (ad != null) Yazi(Veri.basHarfler(ad), (boy.value * 0.33f).sp, Color.White, FontWeight.SemiBold, aralik = 1.sp)
            else CizgiIkon("kisi", boy * 0.5f, Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
private fun AraniyorYazi(metin: String) {
    val nokta = androidx.compose.animation.core.rememberInfiniteTransition(label = "an")
    val f by nokta.animateFloat(0f, 3f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1200, easing = androidx.compose.animation.core.LinearEasing)), label = "af")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Yazi(metin, 16.sp, Color(0xFFE6EAF0), FontWeight.Medium)
        Spacer(Modifier.width(6.dp))
        for (i in 0 until 3) {
            val on = f.toInt() == i
            Box(Modifier.padding(horizontal = 2.dp).size(4.dp).clip(CircleShape).background(Color(0xFFE6EAF0).copy(alpha = if (on) 0.95f else 0.3f)))
        }
    }
}

@Composable
private fun BitirDugmesi(tik: () -> Unit) {
    Box(Modifier.size(84.dp).clip(CircleShape).background(Color(0x29FF3B30)), contentAlignment = Alignment.Center) {
        Daire(72.dp, Kirmizi, 135f, "Görüşmeyi bitir", tik)
    }
}

@Composable
private fun GorusmeDugmesi(ikon: String, ad: String, acik: Boolean, modifier: Modifier, tik: () -> Unit) {
    Column(modifier.semantics { contentDescription = ad }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tik() }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val kayitta = ikon == "kayit" && acik
        val zemin = when { kayitta -> Color(0x3DFF453A); acik -> Color.White; else -> Color.White.copy(alpha = 0.12f) }
        Box(Modifier.size(70.dp).clip(CircleShape).background(zemin).border(0.8.dp, Color.White.copy(alpha = if (acik && !kayitta) 0f else 0.07f), CircleShape), contentAlignment = Alignment.Center) {
            if (ikon == "kayit") Box(Modifier.size(24.dp).border(2.dp, Color.White, CircleShape).padding(5.dp).clip(CircleShape).background(Color(0xFFFF453A)))
            else CizgiIkon(ikon, 27.dp, if (acik) Color(0xFF10141C) else Color.White, if (ikon == "tus") 2.8f else 1.9f)
        }
        Spacer(Modifier.height(9.dp))
        Yazi(ad, 13.sp, Etiket130, FontWeight.Medium)
    }
}

@Composable
private fun TelesekreterKarti(call: Call, d: Telesekreter.Durum, calan: Calici.Calan?) {
    val c = LocalContext.current
    val m = Depo.menu()
    val sessiz by Mikrofon.sessiz.collectAsState()
    val baslik = when {
        d.adim == "karsilama" -> "Karşılama: ${d.karsilamaAd ?: "çalıyor"}"
        d.adim == "bekliyor" && d.basilan == null -> "Tuş bekleniyor"
        d.basilan != null && (d.adim == "caliyor" || d.adim == "bekletiliyor") -> "${d.basilan} seçildi: ${d.calanAd ?: "çalıyor"}"
        d.adim == "bekletiliyor" -> "Sen devralana kadar sürüyor"
        d.adim == "bitti" -> "Menü bitti"
        else -> calan?.ad ?: "Telesekreter devrede"
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.08f)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(YesilRenk)); Spacer(Modifier.width(10.dp))
            Yazi(baslik, 13.5.sp, Color.White, FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (calan != null) Yazi("${SesAraclari.sureYazi(calan.pozMs)} / ${SesAraclari.sureYazi(calan.sureMs)}", 12.sp, Soluk2)
        }
        Spacer(Modifier.height(10.dp))
        // Ses kayıtlar arasında kısa süre dursa da dalga yeri sabit kalır; aşağıdaki düğmeler kaymaz.
        if (calan != null) Dalga(Modifier.fillMaxWidth().height(22.dp), calan.ad.hashCode(), calan.pozMs / maxOf(1f, calan.sureMs.toFloat()), YesilRenk, Color(0xFF5A5A5E), 46)
        else Yazi(if (d.adim == "bekliyor" && sessiz) "Mikrofon kapalı, tuş duyulamıyor" else "Arayanın tuşu hoparlörden dinleniyor", 12.sp, Soluk2, modifier = Modifier.height(22.dp))
        Spacer(Modifier.height(10.dp))
        val kapali = (Cagri.sesDurumu.collectAsState().value?.isMuted == true)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f)).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            CizgiIkon(if (kapali) "sessiz" else "mik", 20.dp, if (kapali) Color(0xFFFF8A84) else YesilRenk, 1.9f); Spacer(Modifier.width(10.dp))
            Column {
                Yazi(if (kapali) "Mikrofonun kapalı" else "Mikrofonun açık", 13.sp, Color.White, FontWeight.SemiBold)
                Yazi(when {
                    kapali -> "Ortam sesin gitmez · devralınca açılır"
                    calan != null -> "Ses karşıya hoparlörden mikrofonla gidiyor"
                    else -> "Arayanın tuşu dinleniyor"
                }, 11.sp, Soluk2)
            }
        }
        Spacer(Modifier.height(8.dp))
        Depo.surum.collectAsState().value
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF2A1F0E)).clickable { Calici.yoluDegistir(c) }.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Yazi("Karşı taraf duymuyor mu?", 13.sp, Color.White, FontWeight.SemiBold)
                Yazi("Dokun, başka ses yolunu dene · şu an ${Depo.sesYoluAdi()}", 11.sp, Color(0xFFD7C4A1))
            }
            Yazi("Değiştir", 12.5.sp, Color(0xFFF5A623), FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Yazi("Tuş duyulmazsa sen seç:", 11.5.sp, Soluk2)
        Spacer(Modifier.height(8.dp))
        m.tuslar.chunked(3).forEach { satir ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                satir.forEach { t ->
                    val on = d.basilan == t.no
                    Row(
                        Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) Color.White else Color.White.copy(alpha = 0.12f))
                            .clickable { Telesekreter.tus(c, call, t.no, false) }.padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Yazi(t.no, 12.sp, if (on) Color(0xFF111111) else Color.White, FontWeight.Bold); Spacer(Modifier.width(6.dp))
                        Yazi(t.ad, 12.sp, if (on) Color(0xFF111111) else Color.White, FontWeight.SemiBold)
                    }
                }
                repeat(3 - satir.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(Yesil).clickable { Telesekreter.devral(c) },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) { CizgiIkon("tel", 20.dp, Color.White, 2f); Spacer(Modifier.width(10.dp)); Yazi("Görüşmeyi devral", 15.5.sp, Color.White, FontWeight.SemiBold) }
}

@Composable
private fun CalanKarti(calan: Calici.Calan) {
    val c = LocalContext.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.08f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(YesilRenk)); Spacer(Modifier.width(10.dp))
                Yazi("Arayana çalıyor: ${calan.ad}", 13.5.sp, Color.White, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Yazi("${SesAraclari.sureYazi(calan.pozMs)} / ${SesAraclari.sureYazi(calan.sureMs)}", 12.sp, Soluk2)
            }
            Spacer(Modifier.height(10.dp))
            Dalga(Modifier.fillMaxWidth().height(22.dp), calan.ad.hashCode(), calan.pozMs / maxOf(1f, calan.sureMs.toFloat()), YesilRenk, Color(0xFF5A5A5E), 46)
        }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White).semantics { contentDescription = "Sesi durdur" }.clickable { Calici.durdur(c) }, contentAlignment = Alignment.Center) {
            CizgiIkon("dur", 18.dp, Color(0xFF111111))
        }
    }
}

@Composable
private fun TuslarH(call: Call) {
    var yazilan by remember { mutableStateOf("") }
    Yazi(yazilan.ifEmpty { " " }, 38.sp, Color.White, FontWeight.Light, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp).wrapContentWidth(), aralik = 2.sp, satir = 1)
    val harf = mapOf("2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "0" to "+")
    val tit = androidx.compose.ui.platform.LocalHapticFeedback.current
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#").chunked(3).forEach { satir ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 44.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            satir.forEach { n ->
                Column(Modifier.size(76.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.11f)).border(0.8.dp, Color.White.copy(alpha = 0.07f), CircleShape)
                    .semantics { contentDescription = n }
                    .clickable { yazilan += n; tit.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); Cagri.tusSesi(call, n[0]) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Yazi(n, 32.sp, Color.White)
                    harf[n]?.let { Yazi(it, 9.5.sp, Gri130, FontWeight.SemiBold, aralik = 2.sp) }
                }
            }
        }
    }
}

@Composable
private fun SesSayfasi(call: Call, calan: Calici.Calan?, menuAcik: Boolean, kapat: () -> Unit) {
    val c = LocalContext.current
    val sesler = Depo.sesler()
    var tum by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(MutableInteractionSource(), null) { kapat() }, contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color(0xFF1C1C1E))
                .clickable(MutableInteractionSource(), null) {}.navigationBarsPadding().padding(horizontal = 20.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp).size(40.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF48484A)))
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Yazi("Karşıya ses çal", 20.sp, Color.White, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Yazi("Menüyü baştan başlat", 12.5.sp, R2.turuncuAcik, FontWeight.SemiBold, modifier = Modifier.clickable { Telesekreter.basla(c, call); kapat() }.padding(4.dp))
            }
            Yazi("Seçtiğin ses hoparlörden çalar, arayan duyar.", 12.sp, R2.alt)
            Spacer(Modifier.height(14.dp))
            if (sesler.isEmpty()) Yazi("Seslerim bölümüne kayıt ekleyince burada görünür.", 13.sp, R2.alt, satir = 2)
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                (if (tum) sesler else sesler.take(4)).chunked(2).forEachIndexed { si, satir ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        satir.forEachIndexed { i, s ->
                            val caliyor = calan?.ad == s.ad
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF2C2C2E))
                                    .clickable { Telesekreter.durdur(c, geriAl = false); Calici.cal(c, s, Cagri.numara(call)) }.padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(30.dp).clip(CircleShape).background(if (caliyor) YesilRenk else Color(0xFF3A3A3C)), contentAlignment = Alignment.Center) {
                                        CizgiIkon(sesIkonu(s), 17.dp, if (caliyor) Color.Black else Color.White)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Yazi("${si * 2 + i + 1}", 18.sp, Color(0xFF636366), FontWeight.SemiBold)
                                }
                                Spacer(Modifier.height(10.dp))
                                Yazi(s.ad, 13.5.sp, Color.White, FontWeight.SemiBold)
                                Yazi((if (caliyor) "Çalıyor · " else "") + SesAraclari.sureYazi(s.sureMs), 11.sp, if (caliyor) R2.turuncuAcik else R2.alt)
                            }
                        }
                        if (satir.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (sesler.size > 4) Yazi(if (tum) "Daha az göster" else "Tüm sesler (${sesler.size})  ›", 13.sp, R2.turuncuAcik, FontWeight.SemiBold, modifier = Modifier.clickable { tum = !tum }.padding(vertical = 6.dp))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).background(Color(0xFF3A3A3C)).clickable { Calici.durdur(c) },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) { CizgiIkon("dur", 18.dp, Color.White); Spacer(Modifier.width(8.dp)); Yazi("Durdur", 14.5.sp, Color.White, FontWeight.SemiBold) }
                Row(
                    Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).background(if (menuAcik) Yesil else Brush.linearGradient(listOf(Color(0xFF3A3A3C), Color(0xFF3A3A3C))))
                        .clickable { if (menuAcik) Telesekreter.devral(c); kapat() },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) { Yazi(if (menuAcik) "Görüşmeyi devral" else "Kapat", 14.5.sp, Color.White, FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
