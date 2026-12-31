package net.servisplus.arama

import android.os.Bundle
import android.os.PowerManager
import android.telecom.CallAudioState
import android.telecom.Call
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class AramaEkrani : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = if (Gorunum.yeni) androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { UygulamaTemasi { AramaKok(this) } }
    }

    override fun onResume() {
        super.onResume()
        acik = true
        Cagri.calan()?.let { Bildirim.gelenEkranda(this, it) }
        Kapsul.guncelle(this)
    }

    override fun onStop() {
        super.onStop()
        acik = false
        // Ekrandan çıkıldı ama telefon hâlâ çalıyorsa bildirim yeniden görünür olsun
        if (!isFinishing) Cagri.calan()?.let { Bildirim.gelen(this, it) }
        Kapsul.guncelle(this)
    }

    companion object { @Volatile var acik = false }
}

@Composable
fun AramaKok(act: ComponentActivity) {
    val aramalar by Cagri.aramalar.collectAsState()
    Cagri.tik.collectAsState().value
    val ses = Cagri.sesDurumu.collectAsState().value
    val ozetVar = Gorunum.yeni && SonGorusme.cagri != null
    LaunchedEffect(aramalar.isEmpty()) { if (aramalar.isEmpty() && !ozetVar) { delay(250); act.finish() } }
    val call = Cagri.ekrandaki()
    // Görüşme kulaklıktan (ahizeden) sürerken telefon kulağa yaklaşınca ekran kararsın, yanaklar düğmelere basmasın.
    val dc = call?.let { Cagri.durum(it) }
    val kulakta = call != null && dc != Call.STATE_RINGING && dc != Call.STATE_DISCONNECTED &&
        (ses?.route ?: CallAudioState.ROUTE_EARPIECE) == CallAudioState.ROUTE_EARPIECE
    YakinlikSensoru(act, kulakta)
    Box(Modifier.fillMaxSize().background(R2.lacivert)) {
        when {
            call == null -> if (ozetVar) BittiOzet(act) else Box(Modifier.fillMaxSize().background(Color.Black))
            Cagri.durum(call) == Call.STATE_RINGING -> if (Gorunum.yeni) GelenEkraniH(call) else GelenEkrani(call)
            else -> if (Gorunum.yeni) GorusmeEkraniH(call) else GorusmeEkrani(call)
        }
    }
}

@Composable
private fun YakinlikSensoru(act: ComponentActivity, acik: Boolean) {
    DisposableEffect(acik) {
        val pm = act.getSystemService(PowerManager::class.java)
        val kilit = if (acik && pm?.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK) == true)
            pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "servisplus:kulak").apply {
                setReferenceCounted(false); acquire(4 * 60 * 60 * 1000L)
            } else null
        onDispose { kilit?.let { if (it.isHeld) it.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY) } }
    }
}

@Composable
private fun Bitti() {
    Box(Modifier.fillMaxSize().background(R2.ust), contentAlignment = Alignment.Center) {
        Yazi("Görüşme bitti", 22.sp, Color.White, FontWeight.SemiBold, Dar)
    }
}

private data class KisiBilgi(val ad: String?, val sonGorusme: String?, val kez: Int)

@Composable
private fun kisiBilgisi(call: Call): KisiBilgi {
    val c = LocalContext.current
    val numara = Cagri.numara(call)
    return remember(numara) {
        val ad = Veri.adBul(c, numara)
        val s = Numara.sade(numara)
        val log = if (s.isEmpty()) emptyList() else Veri.gecmis(c, 500).filter { Numara.sade(it.numara) == s }
        val son = log.firstOrNull { it.sure > 0 }?.let { "${Zaman.gunAdi(it.zaman)} · ${Zaman.sure(it.sure)}" }
        KisiBilgi(ad, son, log.count { !it.giden })
    }
}

@Composable
private fun hatYazisi(call: Call): String {
    val c = LocalContext.current
    return remember(call) {
        val s = Cagri.hatSirasi(c, call)
        Veri.hatlar(c).getOrNull(s)?.let { "${it.baslik} · ${it.ad}" } ?: ""
    }
}

// ---------------------------------------------------------------- GELEN ARAMA
@Composable
fun GelenEkrani(call: Call) {
    val c = LocalContext.current
    val numara = Cagri.numara(call)
    val bilgi = kisiBilgisi(call)
    val hat = hatYazisi(call)
    val ha = remember(call) { Depo.hat(Telesekreter.hatAnahtari(call)) }
    val karsilamaAd = remember(call) {
        if (ha.acik && ha.karsilama == "menu") "Tuşlu telesekreter menüsü"
        else Depo.ses(if (ha.acik && ha.karsilama != "yok") ha.karsilama else Depo.cevaplayincaId)?.let { "${it.ad} · ${SesAraclari.sureYazi(it.sureMs)}" }
    }
    var cevaplayincaCal by remember { mutableStateOf(ha.acik) }
    var mesajlar by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(R2.ust)) {
        Canvas(Modifier.fillMaxSize()) {
            val m = Offset(size.width / 2, size.height * 0.26f)
            drawCircle(Brush.radialGradient(listOf(Color(0x8C2F5BA8), Color.Transparent), m, size.width * 0.7f), size.width * 0.7f, m)
            listOf(0.42f, 0.33f, 0.25f).forEachIndexed { i, r -> drawCircle(Color.White.copy(alpha = 0.05f + i * 0.03f), size.width * r, m, style = Stroke(2f)) }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.07f)).border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(R2.yesilParlak)); Spacer(Modifier.width(8.dp))
                Yazi("GELEN ARAMA", 11.sp, Color.White, FontWeight.Medium, Mono, Modifier.weight(1f), 1.5.sp)
                Yazi(hat, 11.sp, R2.sisli, FontWeight.Medium)
            }
            Spacer(Modifier.weight(0.6f))
            Box(Modifier.size(126.dp).clip(CircleShape).border(2.dp, Color.White.copy(alpha = 0.2f), CircleShape).padding(5.dp)) { Avatar(bilgi.ad, 116.dp) }
            Spacer(Modifier.height(14.dp))
            Yazi(bilgi.ad ?: Numara.guzel(numara), 32.sp, Color.White, FontWeight.SemiBold, Dar)
            if (bilgi.ad != null) Yazi(Numara.guzel(numara), 15.sp, R2.sisli2, FontWeight.Medium, Mono, aralik = 0.5.sp)
            Spacer(Modifier.height(10.dp))
            Yazi(if (bilgi.ad != null) "Rehberde" else "Rehberde yok", 12.sp, Color.White, FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.1f)).padding(horizontal = 14.dp, vertical = 4.dp))
            Spacer(Modifier.weight(0.5f))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(R2.kartDegrade).padding(14.dp)) {
                Column(Modifier.weight(1f)) { Etiket("Son görüşme", R2.sisli3); Yazi(bilgi.sonGorusme ?: "İlk kez arıyor", 15.sp, Color.White, FontWeight.SemiBold) }
                Box(Modifier.width(1.dp).height(40.dp).background(Color.White.copy(alpha = 0.15f)))
                Column(Modifier.weight(1f).padding(start = 14.dp)) { Etiket("Bu numara", R2.sisli3); Yazi(if (bilgi.kez > 0) "${bilgi.kez + 1}. kez arıyor" else "İlk araması", 15.sp, Color.White, FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(10.dp))
            if (karsilamaAd != null) Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.06f)).border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KatIkon("bant", 30.dp, koyu = true); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Yazi("Cevaplayınca çal", 14.sp, Color.White, FontWeight.SemiBold)
                    Yazi(karsilamaAd, 12.5.sp, R2.sisli, FontWeight.Medium)
                }
                Anahtar(cevaplayincaCal) { cevaplayincaCal = it }
            }
            Spacer(Modifier.height(14.dp))
            if (karsilamaAd != null) Row(
                Modifier.fillMaxWidth().height(56.dp).shadow(10.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(R2.turuncuDegrade)
                    .clickable { Telesekreter.cevaplaVeCal(call) }.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) { CizgiIkon("oynat", 20.dp, Color.White) }
                Yazi("Cevapla ve karşılamayı çal", 16.sp, Color.White, FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 12.dp))
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                YuvarlakDugme("Reddet", R2.kirmiziDegrade, 80.dp, 135f) { Cagri.reddet(call) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape).clickable { mesajlar = true },
                        contentAlignment = Alignment.Center) { CizgiIkon("mesaj", 24.dp, Color.White) }
                    Spacer(Modifier.height(10.dp)); Yazi("Mesajla", 13.sp, R2.sisli2, FontWeight.Medium)
                }
                YuvarlakDugme("Cevapla", R2.yesilDegrade, 80.dp, 0f) { if (cevaplayincaCal && karsilamaAd != null) Telesekreter.cevaplaVeCal(call) else Cagri.cevapla(call) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (mesajlar) AlertDialog(
        onDismissRequest = { mesajlar = false },
        title = { Yazi("Mesajla reddet", 17.sp, R2.yazi, FontWeight.SemiBold) },
        text = { Column { Depo.hazirMesajlar.forEach { m -> Secenek(m) { mesajlar = false; Cagri.mesajlaReddet(call, m) }; Ayrac() } } },
        confirmButton = { TextButton(onClick = { mesajlar = false }) { Yazi("Vazgeç", 14.sp, R2.mavi, FontWeight.SemiBold) } }
    )
}

@Composable
private fun YuvarlakDugme(t: String, firca: Brush, boy: androidx.compose.ui.unit.Dp, aci: Float, tik: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(boy).shadow(12.dp, CircleShape).clip(CircleShape).background(firca).clickable { tik() }, contentAlignment = Alignment.Center) {
            Box(Modifier.rotate(aci)) { CizgiIkon("tel", 30.dp, Color.White, 2.2f) }
        }
        Spacer(Modifier.height(10.dp)); Yazi(t, 13.sp, Color.White, FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- GÖRÜŞME
@Composable
fun GorusmeEkrani(call: Call) {
    val c = LocalContext.current
    val numara = Cagri.numara(call)
    val bilgi = kisiBilgisi(call)
    val hat = hatYazisi(call)
    val calan by Calici.calan.collectAsState()
    val menu by Telesekreter.durum.collectAsState()
    val kayit by Kayit.kaydediyor.collectAsState()
    var sure by remember { mutableStateOf(0L) }
    var tusTakimi by remember { mutableStateOf(false) }
    var tumSesler by remember { mutableStateOf(false) }
    Depo.surum.collectAsState().value
    LaunchedEffect(call) { while (true) { sure = Cagri.baslangic[call]?.let { (System.currentTimeMillis() - it) / 1000 } ?: 0; delay(500) } }
    val d = Cagri.durum(call)
    val durumYazi = when (d) { Call.STATE_ACTIVE -> "GÖRÜŞMEDE"; Call.STATE_HOLDING -> "BEKLEMEDE"; Call.STATE_DIALING, Call.STATE_CONNECTING -> "ARANIYOR"; Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED -> "BİTİYOR"; else -> "BAĞLANIYOR" }
    Column(Modifier.fillMaxSize().background(R2.zemin)) {
        Column(Modifier.fillMaxWidth().background(R2.ust).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 34.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (d == Call.STATE_ACTIVE) R2.yesilParlak else R2.turuncuAcik)); Spacer(Modifier.width(8.dp))
                Yazi(durumYazi, 11.sp, if (d == Call.STATE_ACTIVE) R2.yesilParlak else R2.turuncuAcik, FontWeight.Medium, Mono, Modifier.weight(1f), 1.5.sp)
                if (kayit) { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFF5A52))); Spacer(Modifier.width(6.dp)); Yazi("KAYIT", 11.sp, Color(0xFFFF8A84), FontWeight.Medium, Mono, aralik = 1.5.sp); Spacer(Modifier.width(10.dp)) }
                Marka(boy = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(bilgi.ad, 58.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Yazi(bilgi.ad ?: Numara.guzel(numara), if (bilgi.ad != null) 24.sp else 20.sp, Color.White, FontWeight.SemiBold, if (bilgi.ad != null) Dar else Mono)
                    Yazi(listOf(if (bilgi.ad != null) Numara.guzel(numara) else "Rehberde yok", hat.substringBefore(" ·")).filter { it.isNotBlank() }.joinToString(" · "), 12.5.sp, R2.sisli2, FontWeight.Medium)
                }
                Yazi("%02d:%02d".format(sure / 60, sure % 60), 32.sp, Color.White, FontWeight.SemiBold, Dar)
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Kontrol("sessiz", "Sessiz", Cagri.sessizMi) { Cagri.sessiz(!Cagri.sessizMi) }
                Kontrol("tus", "Tuşlar", tusTakimi) { tusTakimi = !tusTakimi }
                Kontrol("hop", "Hoparlör", Cagri.hoparlorMu) { Cagri.hoparlor(!Cagri.hoparlorMu) }
                Kontrol("kayit", "Kayıt", kayit, kirmiziNokta = kayit) { if (kayit) Kayit.durdur(c) else Kayit.basla(c, call) }
                Kontrol("beklet", "Beklet", d == Call.STATE_HOLDING) { Cagri.beklet(call, d != Call.STATE_HOLDING) }
            }
            // Ses çalarken ya da telesekreter devredeyken bu şerit hep yerinde durur; düğmeler kaymaz, yanlış yere basılmaz.
            if (calan != null || menu != null) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.06f)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CizgiIkon("hop", 22.dp, if (calan != null) R2.turuncuAcik else R2.sisli); Spacer(Modifier.width(10.dp))
                    Column {
                        Yazi(if (calan != null) "Arayana ses gidiyor · hoparlör açık" else "Telesekreter devrede", 12.5.sp, Color.White, FontWeight.SemiBold)
                        Yazi(if (calan != null) "Ses bitince hoparlör eski haline döner" else "Konuşmak için aşağıdan görüşmeyi devral", 11.sp, R2.sisli)
                    }
                }
            }
        }
        Column(Modifier.weight(1f).offset(y = (-22).dp).clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(R2.zemin).padding(horizontal = 20.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp).size(40.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFC9C4B8)))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(12.dp))
                when {
                    tusTakimi -> TusTakimi(call)
                    menu != null -> MenuPaneli(call, menu!!)
                    else -> SesPaneli(call, calan, tumSesler) { tumSesler = !tumSesler }
                }
                Spacer(Modifier.height(10.dp))
            }
            BuyukDugme("Görüşmeyi bitir", firca = R2.kirmiziDegrade, ikon = "kapat", modifier = Modifier.padding(bottom = 4.dp)) { Telesekreter.durdur(c); Cagri.kapat(call) }
            Spacer(Modifier.navigationBarsPadding().height(8.dp))
        }
    }
}

@Composable
private fun Kontrol(ikon: String, ad: String, acik: Boolean, kirmiziNokta: Boolean = false, tik: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(50.dp).clip(CircleShape)
                .then(if (acik && !kirmiziNokta) Modifier.background(R2.turuncuCapraz) else Modifier.background(Color.White.copy(alpha = 0.08f)).border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape))
                .clickable { tik() }, contentAlignment = Alignment.Center
        ) {
            if (ikon == "kayit") {
                Box(Modifier.size(18.dp).border(1.9.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) { Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFFF5A52))) }
            } else CizgiIkon(ikon, 22.dp, Color.White, 1.9f)
        }
        Spacer(Modifier.height(6.dp))
        Yazi(ad, 11.5.sp, if (acik) Color.White else R2.sisli2, if (acik) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun SesPaneli(call: Call, calan: Calici.Calan?, tum: Boolean, tumDegis: () -> Unit) {
    val c = LocalContext.current
    val sesler = Depo.sesler()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Yazi("Karşıya ses çal", 19.sp, R2.yazi, FontWeight.Bold, modifier = Modifier.weight(1f))
        Yazi("Menüyü başlat ›", 13.sp, R2.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { Telesekreter.basla(c, call) })
    }
    Spacer(Modifier.height(10.dp))
    if (calan != null) {
        Kart(Modifier.fillMaxWidth(), koyu = true) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KatIkon("bant", 26.dp, koyu = true); Spacer(Modifier.width(10.dp))
                        Column { Etiket("Çalıyor", R2.turuncuAcik); Yazi(calan.ad, 15.sp, Color.White, FontWeight.SemiBold) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Dalga(Modifier.fillMaxWidth().height(26.dp), calan.ad.hashCode(), calan.pozMs / maxOf(1f, calan.sureMs.toFloat()), R2.turuncuAcik, Color.White.copy(alpha = 0.25f), 46)
                    Spacer(Modifier.height(6.dp))
                    Row { Yazi(SesAraclari.sureYazi(calan.pozMs), 12.sp, Color.White, aile = Mono, modifier = Modifier.weight(1f)); Yazi(SesAraclari.sureYazi(calan.sureMs), 12.sp, R2.sisli, aile = Mono) }
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White).clickable { Calici.durdur(c) }, contentAlignment = Alignment.Center) { CizgiIkon("dur", 20.dp, R2.lacivert) }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    if (sesler.isEmpty()) Yazi("Seslerim bölümüne kayıt ekleyince burada tuş olarak görünür.", 13.sp, R2.alt, satir = 3)
    val gosterilen = if (tum) sesler else sesler.take(4)
    gosterilen.chunked(2).forEachIndexed { si, satir ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            satir.forEachIndexed { i, s ->
                Kart(Modifier.weight(1f).clickable { Telesekreter.durdur(c, geriAl = false); Calici.cal(c, s, Cagri.numara(call)) }, yaricap = 16.dp) {
                    Column(Modifier.padding(12.dp)) {
                        Row { KatIkon(sesIkonu(s), 30.dp); Spacer(Modifier.weight(1f)); Yazi("${si * 2 + i + 1}", 22.sp, R2.numaraGri, FontWeight.SemiBold, Dar) }
                        Spacer(Modifier.height(6.dp))
                        Yazi(s.ad, 13.5.sp, R2.yazi, FontWeight.SemiBold)
                        Yazi(SesAraclari.sureYazi(s.sureMs), 11.sp, R2.alt, aile = Mono)
                    }
                }
            }
            if (satir.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    if (sesler.size > 4) Yazi(if (tum) "Daha az göster" else "Tüm sesler (${sesler.size})", 13.sp, R2.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { tumDegis() }.padding(4.dp))
}

@Composable
private fun MenuPaneli(call: Call, d: Telesekreter.Durum) {
    val c = LocalContext.current
    val m = Depo.menu()
    val calan by Calici.calan.collectAsState()
    val sessiz by Mikrofon.sessiz.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Yazi("Telesekreter", 19.sp, R2.yazi, FontWeight.Bold, modifier = Modifier.weight(1f))
        Yazi("Durdur", 13.sp, R2.kirmizi, FontWeight.SemiBold, modifier = Modifier.clickable { Telesekreter.durdur(c) })
    }
    Spacer(Modifier.height(10.dp))
    // En önemli düğme en üstte ve hep aynı yerde: arayanla konuşmaya geçmek.
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(R2.yesilDegrade).clickable { Telesekreter.devral(c) },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) { CizgiIkon("tel", 20.dp, Color.White, 2f); Spacer(Modifier.width(10.dp)); Yazi("Görüşmeyi devral", 15.sp, Color.White, FontWeight.Bold) }
    Spacer(Modifier.height(12.dp))
    Kart(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            val adimlar = buildList {
                if (d.karsilamaAd != null) add(Triple(d.adim != "karsilama", "Karşılama" + if (d.adim == "karsilama") " çalıyor" else " çalındı", d.karsilamaAd))
                if (d.basilan == null && d.adim == "bekliyor") add(Triple(false, "Tuş bekleniyor", if (sessiz) "Mikrofon kapalı, tuş duyulamıyor; aşağıdan sen seç" else "Arayanın tuşu hoparlörden dinleniyor"))
                if (d.basilan != null) add(Triple(true, "Seçilen: ${d.basilan}", if (d.duyuldu) "Tuş sesi duyuldu" else "Sen seçtin"))
                if (d.adim == "caliyor" || d.adim == "bekletiliyor") add(Triple(false, if (d.adim == "bekletiliyor") "Sen devralana kadar sürüyor" else "${d.calanAd ?: "Kayıt"} çalıyor", d.calanAd ?: ""))
                if (d.adim == "bitti") add(Triple(true, "Menü bitti", "Görüşmeyi sürdürebilirsin"))
            }
            adimlar.forEachIndexed { i, (tamam, t, alt) ->
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(bottom = 10.dp)) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(if (tamam) R2.yesilZemin else R2.turuncuZemin), contentAlignment = Alignment.Center) {
                        if (tamam) Yazi("✓", 13.sp, R2.yesil, FontWeight.Bold) else Box(Modifier.size(9.dp).clip(CircleShape).background(R2.turuncu))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Yazi(t, 14.5.sp, R2.yazi, FontWeight.SemiBold); if (alt.isNotEmpty()) Yazi(alt, 11.5.sp, R2.alt, satir = 2) }
                    if (i == adimlar.size - 1 && d.basilan != null && tamam) TusDaire(d.basilan, 30.dp, secili = true)
                }
            }
            val cal = calan
            if (cal != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dalga(Modifier.weight(1f).height(24.dp), cal.ad.hashCode(), cal.pozMs / maxOf(1f, cal.sureMs.toFloat()), R2.turuncu, Color(0xFFD5D9E2))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(36.dp).clip(CircleShape).background(R2.dugmeZemin).clickable { Calici.durdur(c, geriAl = false) }, contentAlignment = Alignment.Center) { CizgiIkon("dur", 16.dp, Color.White) }
                }
            } else if (d.adim == "caliyor" || d.adim == "bekletiliyor") {
                // Kayıtlar arasındaki kısa arada da aynı yükseklik: aşağıdaki düğmeler kaymasın.
                Spacer(Modifier.height(36.dp))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Etiket("Tuş duyulmazsa sen seç", modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
    m.tuslar.chunked(3).forEach { satir ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            satir.forEach { t ->
                val on = d.basilan == t.no
                Column(
                    Modifier.weight(1f).shadow(4.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(if (on) R2.turuncuZemin else R2.kart)
                        .border(1.5.dp, if (on) R2.turuncu else R2.kart, RoundedCornerShape(16.dp)).clickable { Telesekreter.tus(c, call, t.no, false) }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) { TusDaire(t.no, 32.dp, secili = on); Spacer(Modifier.height(6.dp)); Yazi(t.ad, 12.sp, R2.yazi, FontWeight.SemiBold) }
            }
            repeat(3 - satir.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun TusTakimi(call: Call) {
    var yazilan by remember { mutableStateOf("") }
    Yazi(yazilan.ifEmpty { " " }, 26.sp, R2.yazi, FontWeight.Medium, Mono, Modifier.fillMaxWidth().padding(bottom = 8.dp), 2.sp)
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#").chunked(3).forEach { satir ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            satir.forEach { n ->
                Box(Modifier.weight(1f).height(52.dp).shadow(4.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(R2.kart)
                    .clickable { yazilan += n; Cagri.tusSesi(call, n[0]) }, contentAlignment = Alignment.Center) { Yazi(n, 26.sp, R2.yazi, FontWeight.Medium, Dar) }
            }
        }
    }
}
