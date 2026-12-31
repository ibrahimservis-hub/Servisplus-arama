package net.servisplus.arama

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.io.File

fun sesIkonu(s: Ses) = when (s.tur) { "nota" -> "nota"; "duyuru" -> "duyuru"; "konum" -> "konum"; "yazi" -> "yazi"; else -> "bant" }

@Composable
fun AdDialog(baslik: String, ilk: String, tamam: (String) -> Unit, vazgec: () -> Unit) {
    var t by remember { mutableStateOf(ilk) }
    AlertDialog(
        onDismissRequest = vazgec,
        title = { Yazi(baslik, 17.sp, R2.yazi, FontWeight.SemiBold) },
        text = { OutlinedTextField(t, { t = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 15.sp)) },
        confirmButton = { TextButton(onClick = { if (t.isNotBlank()) tamam(t.trim()) }) { Yazi("Kaydet", 14.sp, R2.mavi, FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = vazgec) { Yazi("Vazgeç", 14.sp, R2.alt, FontWeight.SemiBold) } }
    )
}

/** Kayıtlı seslerden birini seçtirir. yok: "Ses yok" seçeneği metni. */
@Composable
fun SesSecici(baslik: String, yok: String?, ekstra: List<Pair<String, String>> = emptyList(), sec: (String?) -> Unit, vazgec: () -> Unit) {
    val sesler = Depo.sesler()
    AlertDialog(
        onDismissRequest = vazgec,
        title = { Yazi(baslik, 17.sp, R2.yazi, FontWeight.SemiBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ekstra.forEach { (k, t) -> Secenek(t, R2.mavi) { sec(k) } }
                sesler.forEach { s ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { sec(s.id) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        KatIkon(sesIkonu(s), 26.dp); Spacer(Modifier.width(10.dp))
                        Yazi(s.ad, 15.sp, R2.yazi, FontWeight.Medium, modifier = Modifier.weight(1f))
                        Yazi(SesAraclari.sureYazi(s.sureMs), 12.sp, R2.alt, aile = Mono)
                    }
                }
                if (sesler.isEmpty()) Yazi("Önce Seslerim bölümünden bir ses kaydedin ya da ekleyin.", 13.sp, R2.alt)
                if (yok != null) Secenek(yok, R2.alt) { sec(null) }
            }
        },
        confirmButton = { TextButton(onClick = vazgec) { Yazi("Kapat", 14.sp, R2.mavi, FontWeight.SemiBold) } }
    )
}

// ---------------------------------------------------------------- SESLERİM
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SeslerimEkrani(a: AnaEkran) {
    val c = LocalContext.current
    Depo.surum.collectAsState().value
    val sesler = Depo.sesler()
    val onizle by Onizleme.durum.collectAsState()
    var kayitDialog by remember { mutableStateOf(false) }
    var adla by remember { mutableStateOf<File?>(null) }
    var secili by remember { mutableStateOf<Ses?>(null) }
    var yenidenAd by remember { mutableStateOf<Ses?>(null) }
    val mikIzin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) kayitDialog = true }
    val dosyaSec = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { val f = SesAraclari.ice(c, uri); if (f != null) adla = f else Toast.makeText(c, "Dosya eklenemedi", Toast.LENGTH_SHORT).show() }
    }
    Column(Modifier.fillMaxSize()) {
        UstAlan(ad("Seslerim", "Seslerim"), "${sesler.size} kayıt · ${SesAraclari.sureYazi(sesler.sumOf { it.sureMs })}", geri = if (a.sayfa.value != null) ({ a.sayfa.value = null }) else null) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().height(70.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.weight(1.8f).fillMaxHeight().shadow(8.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(R2.turuncuDegrade)
                        .clickable { if (c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) kayitDialog = true else mikIzin.launch(Manifest.permission.RECORD_AUDIO) }
                        .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) { CizgiIkon("mik", 22.dp, Color.White, 2f) }
                    Spacer(Modifier.width(10.dp))
                    Column { Yazi("Yeni ses kaydet", 15.sp, Color.White, FontWeight.Bold); Yazi("Kendi sesinle oku", 12.sp, Color.White.copy(alpha = 0.85f)) }
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp)).clickable { dosyaSec.launch("audio/*") }.padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) { CizgiIkon("dosya", 22.dp, Color.White); Yazi("Dosyadan ekle", 12.5.sp, Color.White, FontWeight.SemiBold) }
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple("yazi", "Yazıdan ses", "yazidan"), Triple("duyuru", "Telesekreter menüsü", "menu")).forEach { (ik, t, s) ->
                    Kart(Modifier.weight(1f).clickable { a.sayfa.value = s }, yaricap = 16.dp) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            KatIkon(ik, 28.dp); Spacer(Modifier.width(8.dp)); Yazi(t, 13.sp, R2.yazi, FontWeight.SemiBold, satir = 2)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Kart(Modifier.fillMaxWidth()) {
                if (sesler.isEmpty()) Yazi("Henüz kayıt yok. Kendi sesinle kaydedebilir, dosyadan ekleyebilir ya da yazıdan ses oluşturabilirsin.", 13.5.sp, R2.alt, modifier = Modifier.padding(16.dp), satir = 4)
                sesler.forEachIndexed { i, s ->
                    val calan = onizle?.anahtar == s.id
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(onClick = { Onizleme.cal(Depo.sesDosyasi(s.dosya), s.id) }, onLongClick = { secili = s }).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Yazi("${i + 1}", 22.sp, R2.numaraGri, FontWeight.SemiBold, Dar, Modifier.width(18.dp))
                        KatIkon(sesIkonu(s), 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Yazi(s.ad, 14.5.sp, R2.yazi, FontWeight.SemiBold)
                            Yazi("${SesAraclari.sureYazi(s.sureMs)} · ${s.kez} kez çalındı", 11.5.sp, R2.alt, FontWeight.Medium)
                            Spacer(Modifier.height(4.dp))
                            Dalga(Modifier.fillMaxWidth().height(18.dp), s.id.hashCode(), if (calan) onizle!!.pozMs / maxOf(1f, onizle!!.sureMs.toFloat()) else 0f, R2.turuncu)
                            val etiketler = buildList {
                                if (Depo.cevaplayincaId == s.id) add("Cevaplayınca çal" to true)
                                val m = Depo.menu()
                                if (m.karsilamaId == s.id || m.tuslar.any { it.sesId == s.id } || m.bekleSesId == s.id) add("Telesekreter" to false)
                            }
                            if (etiketler.isNotEmpty()) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                etiketler.forEach { (t, tur) ->
                                    Yazi(t, 10.sp, if (tur) R2.turuncuKoyu else R2.murekkep, FontWeight.SemiBold,
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (tur) R2.turuncuZemin else R2.ton).padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.size(40.dp).clip(CircleShape).background(R2.dugmeZemin).clickable { Onizleme.cal(Depo.sesDosyasi(s.dosya), s.id) }, contentAlignment = Alignment.Center) {
                            CizgiIkon(if (calan) "dur" else "oynat", 17.dp, Color.White)
                        }
                    }
                    if (i < sesler.size - 1) Ayrac(14.dp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Etiket("Çalma ayarları", modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
            Kart(Modifier.fillMaxWidth()) {
                AyarSatiri("Çalarken hoparlörü aç", "Ses mikrofon üzerinden karşıya gider", Depo.hoparlorAc) { Depo.hoparlorAc = it }
                Ayrac(14.dp)
                AyarSatiri("Sesi en yükseğe al", "Bitince eski seviyeye döner", Depo.sesiYukselt) { Depo.sesiYukselt = it }
                Ayrac(14.dp)
                Column(Modifier.padding(14.dp)) {
                    Yazi("Ses yolu", 13.5.sp, R2.yazi, FontWeight.SemiBold)
                    Yazi("Karşı taraf sesi kısık duyarsa diğerini dene", 11.sp, R2.alt)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Cip("Arama sesi", Depo.sesYolu == "arama") { Depo.sesYolu = "arama" }
                        Cip("Medya sesi", Depo.sesYolu == "medya") { Depo.sesYolu = "medya" }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    if (kayitDialog) KayitDialog(bitti = { f -> kayitDialog = false; if (f != null) adla = f }, iptal = { kayitDialog = false })
    adla?.let { f ->
        AdDialog("Sese ad ver", "Hoş geldiniz karşılaması", tamam = { ad ->
            val s = Ses(Depo.yeniId(), ad, f.name, SesAraclari.sure(f), if (ad.lowercase(Veri.tr).contains("müzik")) "nota" else "bant")
            Depo.sesEkle(s)
            if (Depo.cevaplayincaId == null) Depo.cevaplayincaId = s.id
            adla = null
        }, vazgec = { f.delete(); adla = null })
    }
    secili?.let { s ->
        AlertDialog(
            onDismissRequest = { secili = null },
            title = { Yazi(s.ad, 17.sp, R2.yazi, FontWeight.SemiBold) },
            text = {
                Column {
                    Secenek("Cevaplayınca çalınacak ses yap") { Depo.cevaplayincaId = s.id; secili = null }
                    Secenek("Yeniden adlandır") { yenidenAd = s; secili = null }
                    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("bant" to "Karşılama", "nota" to "Müzik", "duyuru" to "Duyuru", "konum" to "Adres").forEach { (k, t) ->
                            Cip(t, s.tur == k) { Depo.sesGuncelle(s.copy(tur = k)); secili = null }
                        }
                    }
                    Secenek("Sil", R2.kirmizi) { Onizleme.durdur(); Depo.sesSil(s.id); if (Depo.cevaplayincaId == s.id) Depo.cevaplayincaId = null; secili = null }
                }
            },
            confirmButton = { TextButton(onClick = { secili = null }) { Yazi("Kapat", 14.sp, R2.mavi, FontWeight.SemiBold) } }
        )
    }
    yenidenAd?.let { s -> AdDialog("Yeniden adlandır", s.ad, tamam = { Depo.sesGuncelle(s.copy(ad = it)); yenidenAd = null }, vazgec = { yenidenAd = null }) }
}

@Composable
fun AyarSatiri(t: String, alt: String?, acik: Boolean, degis: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Yazi(t, 13.5.sp, R2.yazi, FontWeight.SemiBold, satir = 2)
            if (alt != null) Yazi(alt, 11.sp, R2.alt, satir = 2)
        }
        Spacer(Modifier.width(10.dp))
        Anahtar(acik, degis)
    }
}

@Composable
fun KayitDialog(bitti: (File?) -> Unit, iptal: () -> Unit) {
    val c = LocalContext.current
    val sure by SesKaydedici.sureMs.collectAsState()
    val sev by SesKaydedici.seviye.collectAsState()
    val calis by SesKaydedici.calisiyor.collectAsState()
    LaunchedEffect(Unit) { if (!SesKaydedici.basla(c)) { Toast.makeText(c, "Mikrofon açılamadı", Toast.LENGTH_SHORT).show(); iptal() } }
    AlertDialog(
        onDismissRequest = {},
        title = { Yazi("Kaydediliyor", 17.sp, R2.yazi, FontWeight.SemiBold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Yazi(SesAraclari.sureYazi(sure), 40.sp, R2.yazi, FontWeight.SemiBold, Dar)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(R2.kum)) {
                    Box(Modifier.fillMaxWidth(sev.coerceIn(0.02f, 1f)).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(R2.turuncuDegrade))
                }
                Spacer(Modifier.height(10.dp))
                Yazi("Telefonu ağzına yakın tut, sessiz bir yerde oku.", 12.sp, R2.alt, satir = 2)
            }
        },
        confirmButton = { TextButton(onClick = { bitti(SesKaydedici.bitir()) }, enabled = calis) { Yazi("Bitir", 15.sp, R2.turuncu, FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { SesKaydedici.iptal(); iptal() }) { Yazi("Vazgeç", 14.sp, R2.alt, FontWeight.SemiBold) } }
    )
}

// ---------------------------------------------------------------- TELESEKRETER MENÜSÜ
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MenuEkrani(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val m = Depo.menu()
    var secim by remember { mutableStateOf<String?>(null) } // karsilama / bekle / tus:N
    var tusAdi by remember { mutableStateOf<TusAyar?>(null) }
    var saatSec by remember { mutableStateOf<String?>(null) }
    val karsilama = Depo.ses(m.karsilamaId)
    val menuluHatlar = a.hatlar.value.filter { Depo.hat(it.anahtar).let { h -> h.acik && h.karsilama == "menu" } }
    Column(Modifier.fillMaxSize()) {
        UstAlan("Telesekreter menüsü", geri = { a.sayfa.value = null }) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)).clickable { a.sayfa.value = "hatlar" }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Etiket("Hangi hatlarda", R2.sisli3)
                    Yazi(if (menuluHatlar.isEmpty()) "Henüz hiçbir hatta açık değil" else menuluHatlar.joinToString(" ve ") { it.baslik } + " · plan hat ayarında", 13.sp, Color.White, FontWeight.SemiBold)
                }
                CizgiIkon("ok", 20.dp, Color.White)
            }
            Spacer(Modifier.height(10.dp))
            Etiket("Mesai saatleri", R2.sisli3)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Cip("Başlangıç ${m.mesaiBas}", false, koyuZemin = true) { saatSec = "bas" }
                Cip("Bitiş ${m.mesaiBit}", false, koyuZemin = true) { saatSec = "bit" }
                Cip(if (m.pazarKapali) "Pazar kapalı" else "Pazar açık", m.pazarKapali, koyuZemin = true) { Depo.menuYaz(m.copy(pazarKapali = !m.pazarKapali)) }
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp)) {
            Etiket("Menü akışı", modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
            Kart(Modifier.fillMaxWidth().clickable { secim = "karsilama" }, koyu = true) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    KatIkon("bant", 30.dp, koyu = true); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Etiket("Karşılama", R2.turuncuAcik)
                        Yazi(karsilama?.ad ?: "Karşılama sesi seç", 15.sp, Color.White, FontWeight.SemiBold)
                    }
                    if (karsilama != null) Yazi(SesAraclari.sureYazi(karsilama.sureMs), 12.sp, R2.sisli, aile = Mono)
                }
                Yazi(
                    karsilama?.metin?.let { "“$it”" } ?: "Karşılamada tuşları söyle: “" + m.tuslar.joinToString(", ") { "${it.ad.lowercase(Veri.tr)} için ${it.no}" } + "'e basın.”",
                    11.5.sp, R2.sisli2, modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), satir = 3
                )
            }
            Box(Modifier.padding(start = 28.dp).width(2.dp).height(14.dp).background(R2.kumCizgi))
            Kart(Modifier.fillMaxWidth()) {
                m.tuslar.forEachIndexed { i, t ->
                    val s = Depo.ses(t.sesId)
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(onClick = { secim = "tus:${t.no}" }, onLongClick = { tusAdi = t }).padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TusDaire(t.no, 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Yazi(t.ad, 14.5.sp, R2.yazi, FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CizgiIkon("oynat", 12.dp, if (s != null) R2.turuncuKoyu else R2.alt); Spacer(Modifier.width(4.dp))
                                Yazi(s?.let { "${it.ad} · ${SesAraclari.sureYazi(it.sureMs)}" } ?: "Ses seç", 11.5.sp, R2.alt, FontWeight.Medium)
                            }
                        }
                        CizgiIkon("ok", 20.dp, Color(0xFF9AA2B1))
                    }
                    if (i < m.tuslar.size - 1) Ayrac(64.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Kart(Modifier.fillMaxWidth().clickable { secim = "bekle" }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(R2.gri), contentAlignment = Alignment.Center) { Yazi("${m.bekleSn} sn", 11.sp, R2.murekkep, FontWeight.SemiBold) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Yazi("Tuşa basılmazsa", 14.sp, R2.yazi, FontWeight.SemiBold)
                        Yazi(Depo.ses(m.bekleSesId)?.let { "${it.ad} çalar, sen açarsın" } ?: "Menü biter, sen konuşursun", 11.5.sp, R2.alt)
                    }
                    CizgiIkon("ok", 20.dp, Color(0xFF9AA2B1))
                }
                Row(Modifier.padding(start = 64.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 8, 12, 20).forEach { sn -> Cip("$sn sn", m.bekleSn == sn) { Depo.menuYaz(m.copy(bekleSn = sn)) } }
                }
            }
            Spacer(Modifier.height(10.dp))
            val bos = (1..9).map { "$it" }.firstOrNull { n -> m.tuslar.none { it.no == n } }
            if (bos != null) Row(
                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).border(1.4.dp, R2.murekkep.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .clickable { tusAdi = TusAyar(bos, "", null) },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
            ) { CizgiIkon("arti", 22.dp, R2.murekkep, 2f); Spacer(Modifier.width(8.dp)); Yazi("Tuş ekle ($bos)", 13.5.sp, R2.murekkep, FontWeight.SemiBold) }
            Spacer(Modifier.height(12.dp))
            Yazi("Arayanın bastığı tuşu duymak için uygulama hoparlörden gelen sesi mikrofonla dinler. Telefon tuşu duyamazsa görüşme ekranındaki numaralardan sen seçersin.", 11.5.sp, R2.alt, satir = 4)
            if (!a.erisimAcik.value) {
                Spacer(Modifier.height(10.dp))
                Kart(Modifier.fillMaxWidth().clickable { a.sayfa.value = "kurulum" }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Yazi("Tuş algılama kapalı", 14.sp, R2.turuncuKoyu, FontWeight.SemiBold)
                            Yazi("Dinleyici iznini açınca arayanın tuşları duyulabilir", 11.5.sp, R2.alt, satir = 2)
                        }
                        CizgiIkon("ok", 20.dp, R2.turuncuKoyu)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    when (val s = secim) {
        "karsilama" -> SesSecici("Karşılama sesi", "Karşılama yok", sec = { Depo.menuYaz(m.copy(karsilamaId = it)); secim = null }, vazgec = { secim = null })
        "bekle" -> SesSecici("Tuşa basılmazsa", "Hiçbir şey çalma", sec = { Depo.menuYaz(m.copy(bekleSesId = it)); secim = null }, vazgec = { secim = null })
        null -> {}
        else -> {
            val no = s.removePrefix("tus:")
            SesSecici("$no tuşunda çalacak ses", "Ses yok", ekstra = listOf("@ad" to "Tuşun adını değiştir", "@sil" to "Bu tuşu kaldır"), sec = { id ->
                when (id) {
                    "@ad" -> tusAdi = m.tuslar.firstOrNull { it.no == no }
                    "@sil" -> Depo.menuYaz(m.copy(tuslar = m.tuslar.filter { it.no != no }))
                    else -> Depo.menuYaz(m.copy(tuslar = m.tuslar.map { if (it.no == no) it.copy(sesId = id) else it }))
                }
                secim = null
            }, vazgec = { secim = null })
        }
    }
    tusAdi?.let { t ->
        AdDialog("${t.no} tuşunun adı", t.ad, tamam = { ad ->
            val l = if (m.tuslar.any { it.no == t.no }) m.tuslar.map { if (it.no == t.no) it.copy(ad = ad) else it } else (m.tuslar + t.copy(ad = ad)).sortedBy { it.no }
            Depo.menuYaz(m.copy(tuslar = l)); tusAdi = null
        }, vazgec = { tusAdi = null })
    }
    saatSec?.let { hangi ->
        AlertDialog(
            onDismissRequest = { saatSec = null },
            title = { Yazi(if (hangi == "bas") "Mesai başlangıcı" else "Mesai bitişi", 17.sp, R2.yazi, FontWeight.SemiBold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    (6..23).flatMap { h -> listOf("%02d:00".format(h), "%02d:30".format(h)) }.chunked(4).forEach { satir ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                            satir.forEach { s -> Cip(s, s == (if (hangi == "bas") m.mesaiBas else m.mesaiBit)) {
                                Depo.menuYaz(if (hangi == "bas") m.copy(mesaiBas = s) else m.copy(mesaiBit = s)); saatSec = null } }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { saatSec = null }) { Yazi("Kapat", 14.sp, R2.mavi, FontWeight.SemiBold) } }
        )
    }
}

@Composable
fun TusDaire(no: String, boy: androidx.compose.ui.unit.Dp, secili: Boolean = false, koyu: Boolean = false) {
    Box(
        Modifier.size(boy).clip(CircleShape).background(
            when { secili -> R2.turuncuCapraz; koyu -> androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.08f)); else -> R2.avatarlar[1] }
        ), contentAlignment = Alignment.Center
    ) { Yazi(no, (boy.value * 0.55f).sp, Color.White, FontWeight.SemiBold, Dar) }
}

// ---------------------------------------------------------------- YAZIDAN SES
private val HAZIR_METINLER = listOf(
    "Merhaba {ad}, ServisPlus'a hoş geldiniz. Muhasebe için 1'e, servis kaydı için 2'ye, bayilik işlemleri için 3'e basabilirsiniz.",
    "Merhaba, şu an mesai saatlerimiz dışındasınız. Mesai saatlerimiz 09:00 ile 18:00 arasıdır. En kısa sürede size dönüş yapacağız.",
    "Merhaba, bayram tatili nedeniyle şu an hizmet veremiyoruz. Tatil sonrası size dönüş yapacağız. İyi bayramlar dileriz.",
    "Görüşmeniz bekletiliyor, lütfen hattan ayrılmayın. En kısa sürede sizinle ilgileneceğiz."
)

@Composable
fun YazidanSesEkrani(a: AnaEkran) {
    val c = LocalContext.current
    val alan = rememberCoroutineScope()
    var metin by remember { mutableStateOf(HAZIR_METINLER[0]) }
    var hiz by remember { mutableStateOf(1f) }
    var muzik by remember { mutableStateOf("piyano") }
    var muzikDosya by remember { mutableStateOf<String?>(null) }
    var seviye by remember { mutableStateOf(0.25f) }
    var mesgul by remember { mutableStateOf(false) }
    var hazirlar by remember { mutableStateOf(false) }
    var kaydet by remember { mutableStateOf(false) }
    var sesSec by remember { mutableStateOf(false) }
    var sesler by remember { mutableStateOf<List<android.speech.tts.Voice>>(emptyList()) }
    val onizle by Onizleme.durum.collectAsState()
    val onDosya = remember { File(c.cacheDir, "onizleme.wav") }
    LaunchedEffect(Unit) { sesler = Tts.turkceSesler(c) }
    val muzikSec = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) SesAraclari.ice(c, uri)?.let { muzikDosya = it.path; muzik = "dosya" }
    }
    fun uret(hedef: File, ad: String, sonra: (Long) -> Unit) {
        mesgul = true
        alan.launch {
            val ornek = metin.replace("{ad}", ad)
            val ms = Tts.olustur(c, ornek, hiz, muzik, muzikDosya, seviye, hedef)
            mesgul = false
            if (ms == null) Toast.makeText(c, Tts.sonHata ?: "Ses oluşturulamadı", Toast.LENGTH_LONG).show() else sonra(ms)
        }
    }
    Column(Modifier.fillMaxSize()) {
        UstAlan("Yazıdan ses oluştur", "İnternetsiz", geri = { Onizleme.durdur(); a.sayfa.value = null })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
            Kart(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp)) {
                    Etiket("Metin", modifier = Modifier.weight(1f)); Yazi("${metin.length} / 600", 10.5.sp, R2.alt, aile = Mono)
                }
                androidx.compose.foundation.text.BasicTextField(
                    metin, { if (it.length <= 600) metin = it },
                    textStyle = TextStyle(fontFamily = Plex, fontSize = 15.sp, color = R2.yazi, lineHeight = 21.sp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp).padding(14.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Cip("+ Arayanın adı", true) { metin = metin + if (metin.endsWith(" ") || metin.isEmpty()) "{ad}" else " {ad}" }
                Cip("+ Mesai saatleri", false) { val m = Depo.menu(); metin = metin.trimEnd() + " Mesai saatlerimiz ${m.mesaiBas} ile ${m.mesaiBit} arasıdır." }
                Cip("Hazır metinler", false) { hazirlar = true }
            }
            Yazi("{ad} yazan yere, arayan rehberdeyse adı okunur.", 11.sp, R2.alt, modifier = Modifier.padding(start = 2.dp, top = 6.dp))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kart(Modifier.weight(1f).clickable { sesSec = true }, yaricap = 16.dp) {
                    Column(Modifier.padding(12.dp)) {
                        Etiket("Ses")
                        val i = sesler.indexOfFirst { it.name == Depo.ttsSes }
                        Yazi(if (i >= 0) "Türkçe · Ses ${i + 1}" else "Türkçe · Varsayılan", 14.sp, R2.yazi, FontWeight.SemiBold)
                    }
                }
                Kart(Modifier.weight(1f), yaricap = 16.dp) {
                    Column(Modifier.padding(12.dp)) {
                        Etiket("Okuma hızı")
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0.8f to "Yavaş", 1f to "Normal", 1.2f to "Hızlı").forEach { (v, t) ->
                                Yazi(t, 11.5.sp, if (hiz == v) R2.murekkep else R2.alt, if (hiz == v) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.clip(RoundedCornerShape(11.dp)).background(if (hiz == v) R2.ton else Color.Transparent).clickable { hiz = v }.padding(horizontal = 6.dp, vertical = 3.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Kart(Modifier.fillMaxWidth()) {
                Etiket("Fon müziği", modifier = Modifier.padding(start = 14.dp, top = 12.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("piyano" to "Kurumsal piyano", "akustik" to "Sakin akustik", "dosya" to "Kendi müziğin", "yok" to "Müziksiz").forEach { (k, t) ->
                        val on = muzik == k
                        Column(
                            Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(12.dp)).then(if (on) Modifier.background(R2.seciliDegrade) else Modifier.background(R2.kum))
                                .clickable { if (k == "dosya") muzikSec.launch("audio/*") else muzik = k }.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (k != "yok") Dalga(Modifier.fillMaxWidth().height(14.dp), k.hashCode(), if (on) 1f else 0f, R2.turuncuAcik, Color(0xFFB8C3D6), 16)
                            else Spacer(Modifier.height(14.dp))
                            Yazi(t, 9.5.sp, if (on) Color.White else R2.yazi, FontWeight.SemiBold)
                        }
                    }
                }
                if (muzik != "yok") {
                    Row(Modifier.padding(horizontal = 14.dp)) { Yazi("Müzik seviyesi", 12.5.sp, R2.yazi, FontWeight.SemiBold, modifier = Modifier.weight(1f)); Yazi("%${(seviye * 100).toInt()}", 12.sp, R2.alt, aile = Mono) }
                    Slider(seviye, { seviye = it }, valueRange = 0.05f..0.6f, modifier = Modifier.padding(horizontal = 8.dp),
                        colors = SliderDefaults.colors(thumbColor = R2.turuncu, activeTrackColor = R2.turuncu, inactiveTrackColor = R2.kumCizgi))
                    Yazi("Konuşmadan önce 2 sn müzik · sonda yavaşça kısılır", 11.sp, R2.alt, modifier = Modifier.padding(start = 14.dp, bottom = 12.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Kart(Modifier.fillMaxWidth(), koyu = true) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Etiket("Ön dinleme", R2.turuncuAcik)
                        Spacer(Modifier.height(8.dp))
                        val oran = if (onizle?.anahtar == "on") onizle!!.pozMs / maxOf(1f, onizle!!.sureMs.toFloat()) else 0f
                        Dalga(Modifier.fillMaxWidth().height(28.dp), 41, oran, R2.turuncuAcik, Color(0xFF4F6FA8), 50)
                        Spacer(Modifier.height(6.dp))
                        Yazi(if (mesgul) "Hazırlanıyor…" else "Kaydetmeden önce dinle", 11.sp, R2.sisli)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White).clickable(enabled = !mesgul) {
                        if (onizle?.anahtar == "on") Onizleme.durdur() else uret(onDosya, "Ahmet") { Onizleme.cal(onDosya, "on") }
                    }, contentAlignment = Alignment.Center) {
                        if (mesgul) CircularProgressIndicator(Modifier.size(20.dp), color = R2.lacivert, strokeWidth = 2.dp)
                        else CizgiIkon(if (onizle?.anahtar == "on") "dur" else "oynat", 20.dp, R2.lacivert)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding()) {
            BuyukDugme(if (mesgul) "Hazırlanıyor…" else "Kaydet ve Seslerim'e ekle") { if (!mesgul && metin.isNotBlank()) kaydet = true }
        }
    }
    if (hazirlar) AlertDialog(
        onDismissRequest = { hazirlar = false },
        title = { Yazi("Hazır metinler", 17.sp, R2.yazi, FontWeight.SemiBold) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { HAZIR_METINLER.forEach { t -> Secenek(t.replace("{ad}", "[ad]")) { metin = t; hazirlar = false }; Ayrac() } } },
        confirmButton = { TextButton(onClick = { hazirlar = false }) { Yazi("Kapat", 14.sp, R2.mavi, FontWeight.SemiBold) } }
    )
    if (sesSec) AlertDialog(
        onDismissRequest = { sesSec = false },
        title = { Yazi("Okuyan ses", 17.sp, R2.yazi, FontWeight.SemiBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Secenek("Varsayılan") { Depo.ttsSes = null; sesSec = false }
                sesler.forEachIndexed { i, v -> Secenek("Ses ${i + 1}" + if (v.name.contains("local")) "" else " (${v.name.takeLast(8)})") { Depo.ttsSes = v.name; sesSec = false } }
                if (sesler.isEmpty()) Yazi(Tts.sonHata ?: "Telefonda başka Türkçe ses bulunamadı.", 13.sp, R2.alt, satir = 4)
            }
        },
        confirmButton = { TextButton(onClick = { sesSec = false }) { Yazi("Kapat", 14.sp, R2.mavi, FontWeight.SemiBold) } }
    )
    if (kaydet) AdDialog("Sese ad ver", metin.take(28).trim(), tamam = { ad ->
        kaydet = false
        val f = Depo.yeniSesDosyasi("wav")
        uret(f, "değerli müşterimiz") { ms ->
            Depo.sesEkle(Ses(Depo.yeniId(), ad, f.name, ms, "yazi", 0, metin, hiz, muzik, muzikDosya, seviye))
            Onizleme.durdur()
            Toast.makeText(c, "Seslerim'e eklendi", Toast.LENGTH_SHORT).show()
            a.sayfa.value = null; a.sekme.value = "seslerim"
        }
    }, vazgec = { kaydet = false })
}
