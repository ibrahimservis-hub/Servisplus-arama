package net.servisplus.arama

import android.content.Intent
import android.provider.ContactsContract
import android.telecom.Call
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
        Yazi(ad ?: Numara.guzel(numara), 30.sp, Color.White, FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Yazi(if (ad != null) "${Numara.guzel(numara)}  ·  Rehberde" else "Rehberde yok", 14.sp, Soluk)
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
    val hat = remember(call) { val s = Cagri.hatSirasi(c, call); Veri.hatlar(c).getOrNull(s)?.let { "${it.baslik} · ${it.ad}" } ?: "" }
    val ha = remember(call) { Depo.hat(Telesekreter.hatAnahtari(call)) }
    val karsilamaAd = remember(call) {
        if (ha.acik && ha.karsilama == "menu") "Arayana tuşlu menü dinletilir"
        else Depo.ses(if (ha.acik && ha.karsilama != "yok") ha.karsilama else Depo.cevaplayincaId)?.let { "${it.ad} · ${SesAraclari.sureYazi(it.sureMs)}" }
    }
    var cevaplayincaCal by remember { mutableStateOf(ha.acik) }
    var mesajlar by remember { mutableStateOf(false) }
    LaunchedEffect(call) { SonGorusme.temizle() }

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
        Spacer(Modifier.height(30.dp))
        Row(Modifier.fillMaxWidth()) {
            KucukDugme("mesaj", "Mesaj", Modifier.weight(1f)) { mesajlar = true }
            if (karsilamaAd != null) KucukDugme("bant", "Telesekreterle aç", Modifier.weight(1f)) { Telesekreter.cevaplaVeCal(call) }
            else Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Daire(66.dp, Kirmizi, 135f, "Reddet") { Cagri.reddet(call) }
                Spacer(Modifier.height(10.dp)); Yazi("Reddet", 12.5.sp, Soluk)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Daire(66.dp, Yesil, 0f, "Cevapla") { if (cevaplayincaCal && karsilamaAd != null) Telesekreter.cevaplaVeCal(call) else Cagri.cevapla(call) }
                Spacer(Modifier.height(10.dp)); Yazi("Cevapla", 12.5.sp, Soluk)
            }
        }
        Spacer(Modifier.height(36.dp))
    }
    if (mesajlar) AlertDialog(
        onDismissRequest = { mesajlar = false },
        title = { Yazi("Mesajla reddet", 17.sp, R2.yazi, FontWeight.SemiBold) },
        text = { Column { Depo.hazirMesajlar.forEach { m -> Secenek(m) { mesajlar = false; Cagri.mesajlaReddet(call, m) }; Ayrac() } } },
        confirmButton = { TextButton(onClick = { mesajlar = false }) { Yazi("Vazgeç", 14.sp, R2.mavi, FontWeight.SemiBold) } }
    )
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
    var sure by remember { mutableStateOf(0L) }
    var tusTakimi by remember { mutableStateOf(false) }
    var sesSayfasi by remember { mutableStateOf(false) }
    Depo.surum.collectAsState().value
    LaunchedEffect(call) { while (true) { sure = Cagri.baslangic[call]?.let { (System.currentTimeMillis() - it) / 1000 } ?: 0; delay(500) } }
    val d = Cagri.durum(call)
    val hat = remember(call) { val s = Cagri.hatSirasi(c, call); Veri.hatlar(c).getOrNull(s)?.let { "${it.baslik} · ${it.ad}" } ?: "" }
    val sureYazi = "%02d:%02d".format(sure / 60, sure % 60)
    val alt = when (d) {
        Call.STATE_HOLDING -> "Beklemede"
        Call.STATE_DIALING, Call.STATE_CONNECTING -> "Aranıyor"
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

    Box(Modifier.fillMaxSize().background(Arka)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Baslik(ad, numara, hat, alt, kucuk = menu != null || tusTakimi || calan != null, kayit = kayit)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(16.dp))
                when {
                    tusTakimi -> TuslarH(call)
                    menu != null -> TelesekreterKarti(call, menu!!, calan)
                    calan != null -> CalanKarti(calan!!)
                }
            }
            val satir1 = listOf(
                Triple("kayit", "Kayıt", kayit) to { if (kayit) Kayit.durdur(c) else Kayit.basla(c, call) },
                Triple("beklet", "Beklet", d == Call.STATE_HOLDING) to { Cagri.beklet(call, d != Call.STATE_HOLDING) },
                Triple("duyuru", "Karşıya ses", sesSayfasi || calan != null) to { tusTakimi = false; sesSayfasi = true }
            )
            val satir2 = listOf(
                Triple("bant", "Telesekreter", menu != null) to { if (menu != null) Telesekreter.durdur(c) else { tusTakimi = false; Telesekreter.basla(c, call) } },
                Triple("sessiz", "Sessiz", Cagri.sessizMi) to { Cagri.sessiz(!Cagri.sessizMi) },
                Triple("kisiler", "Kişiler", false) to {
                    runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    Unit
                }
            )
            listOf(satir1, satir2).forEach { satir ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    satir.forEach { (b, tik) -> GorusmeDugmesi(b.first, b.second, b.third, Modifier.weight(1f), tik) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(if (tusTakimi) Color.White else Color.Transparent)
                            .semantics { contentDescription = "Tuş takımı" }.clickable { sesSayfasi = false; tusTakimi = !tusTakimi },
                        contentAlignment = Alignment.Center
                    ) { CizgiIkon("tus", 26.dp, if (tusTakimi) Color(0xFF111111) else Color.White, 2.6f) }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Daire(66.dp, Kirmizi, 135f, "Görüşmeyi bitir") { Telesekreter.durdur(c); Cagri.kapat(call) }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val hop = Cagri.hoparlorMu
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(if (hop) Color.White else Color.Transparent)
                            .semantics { contentDescription = "Hoparlör" }.clickable { Cagri.hoparlor(!hop) },
                        contentAlignment = Alignment.Center
                    ) { CizgiIkon("hop", 26.dp, if (hop) Color(0xFF111111) else Color.White, 1.8f) }
                }
            }
            Spacer(Modifier.height(34.dp))
        }
        if (sesSayfasi) SesSayfasi(call, calan, menu != null) { sesSayfasi = false }
    }
}

@Composable
private fun GorusmeDugmesi(ikon: String, ad: String, acik: Boolean, modifier: Modifier, tik: () -> Unit) {
    Column(modifier.clickable { tik() }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(if (acik) Color.White else Color.White.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
            if (ikon == "kayit") Box(Modifier.size(14.dp).clip(CircleShape).background(Color(0xFFFF4D45)))
            else CizgiIkon(ikon, 24.dp, if (acik) Color(0xFF111111) else Color.White, 1.8f)
        }
        Spacer(Modifier.height(8.dp))
        Yazi(ad, 12.5.sp, Color.White)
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
    Yazi(yazilan.ifEmpty { " " }, 28.sp, Color.White, FontWeight.Normal, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), aralik = 2.sp)
    val harf = mapOf("2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "0" to "+")
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#").chunked(3).forEach { satir ->
        Row(Modifier.fillMaxWidth()) {
            satir.forEach { n ->
                Column(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(27.dp)).clickable { yazilan += n; Cagri.tusSesi(call, n[0]) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Yazi(n, 26.sp, Color.White)
                    harf[n]?.let { Yazi(it, 9.sp, Soluk2, aralik = 1.sp) }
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
