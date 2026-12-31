package net.servisplus.arama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Yeni görünümde başka, klasikte başka yazı. */
fun ad(klasik: String, yeni: String) = if (Gorunum.yeni) yeni else klasik

/** Yeni görünüm: beş sekmeli, etiketleri açık alt çubuk. */
@Composable
fun YeniAltBar(secili: String, sec: (String) -> Unit) {
    val ogeler = listOf("tuslar" to ("tus" to "Tuşlar"), "gecmis" to ("gecmis" to "Son aramalar"), "rehber" to ("kisi" to "Kişiler"),
        "seslerim" to ("dalga" to "Sesler"), "ayarlar" to ("ayar" to "Ayarlar"))
    Column(Modifier.fillMaxWidth().background(R2.kart)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(R2.kartCizgi))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 6.dp, bottom = 6.dp)) {
            ogeler.forEach { (anahtar, v) ->
                val on = anahtar == secili
                Column(Modifier.weight(1f).clickable { sec(anahtar) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(width = 28.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(if (on) R2.turuncu else Color.Transparent))
                    Spacer(Modifier.height(6.dp))
                    CizgiIkon(v.first, 24.dp, if (on) R2.turuncuAcik else R2.alt, if (on) 2f else 1.7f)
                    Spacer(Modifier.height(4.dp))
                    Yazi(v.second, 11.sp, if (on) R2.yazi else R2.alt, if (on) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}

/** Tuşlar ekranının üstünde: telesekreter açık mı, tek bakışta. */
@Composable
fun TelesekreterDurumu(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val hatlar = a.hatlar.value
    val acik = if (hatlar.isEmpty()) listOf("Hat").takeIf { Depo.hat("tek").acik } ?: emptyList()
        else hatlar.filter { Depo.hat(it.anahtar).acik }.map { it.baslik }
    Row(
        Modifier.clip(RoundedCornerShape(18.dp)).background(if (acik.isEmpty()) Color.White.copy(alpha = 0.08f) else R2.turuncu.copy(alpha = 0.22f))
            .border(1.dp, if (acik.isEmpty()) Color.White.copy(alpha = 0.16f) else R2.turuncuAcik, RoundedCornerShape(18.dp))
            .clickable { a.sayfa.value = "hatlar" }.padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (acik.isEmpty()) R2.sisli3 else R2.turuncuAcik))
        Spacer(Modifier.width(8.dp))
        Column {
            Yazi("Telesekreter", 10.sp, R2.sisli, FontWeight.Medium)
            Yazi(if (acik.isEmpty()) "Kapalı" else "Açık · " + acik.joinToString(", "), 12.5.sp, Color.White, FontWeight.SemiBold)
        }
    }
}

/** Yeni görünüm: bütün ayarlar tek sayfada, her satırda ne işe yaradığı yazılı. */
@Composable
fun AyarlarEkrani(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val kurulumTam = a.kurulumTam.value && a.erisimAcik.value
    val hatlar = a.hatlar.value
    val acikHat = hatlar.count { Depo.hat(it.anahtar).acik }
    Column(Modifier.fillMaxSize()) {
        UstAlan("Ayarlar", geri = if (a.sayfa.value != null) ({ a.sayfa.value = null }) else null)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp)) {
            if (!kurulumTam) {
                AyarKarti("ayar", "Kurulumu tamamla", "Varsayılan arama uygulaması, izinler ve tuş algılama", "Eksik", true) { a.sayfa.value = "kurulum" }
                Spacer(Modifier.height(14.dp))
            }
            Etiket("Arayanı karşıla", modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
            AyarKarti("duyuru", "Telesekreter menüsü", "Arayana “servis için 2'ye basın” gibi seçenekler dinletir", null) { a.sayfa.value = "menu" }
            AyarKarti("tel", "Hatlar", if (hatlar.size > 1) "Hat 1 ve Hat 2 için ayrı ayar: kendisi açsın, aramaları kapat" else "Kendisi açsın, aramaları kapat",
                if (acikHat > 0) "$acikHat açık" else null) { a.sayfa.value = "hatlar" }
            AyarKarti("yazi", "Yazıdan ses", "Yazdığın metni okutur, arkasına müzik ekler", null) { a.sayfa.value = "yazidan" }
            Spacer(Modifier.height(14.dp))
            Etiket("Güvenlik ve kayıt", modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
            AyarKarti("kalkan", "Numara engelleme", "Gizli, istenmeyen ya da seçtiğin numaralar çalmaz", if (Depo.spamListe().isNotEmpty()) "${Depo.spamListe().size} numara" else null) { a.sayfa.value = "toplu" }
            AyarKarti("mik", "Görüşme kayıtları", "Görüşmeleri kaydet ve dinle", when (Depo.kayitModu) { "hepsi" -> "Hepsi"; "secili" -> "Seçili"; "elle" -> "Elle"; "kapali" -> "Kapalı"; else -> null }) { a.sayfa.value = "kayitlar" }
            AyarKarti("bant", "İzinler ve kurulum", "Varsayılan uygulama, izinler, tuş algılama", if (kurulumTam) "Tamam" else "Eksik", !kurulumTam) { a.sayfa.value = "kurulum" }
            Spacer(Modifier.height(14.dp))
            Etiket("Ses karşıya giderken", modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
            Kart(Modifier.fillMaxWidth()) {
                AyarSatiri("Hoparlörü aç", "Ses mikrofon üzerinden karşıya gider", Depo.hoparlorAc) { Depo.hoparlorAc = it }
                Ayrac(14.dp)
                AyarSatiri("Sesi en yükseğe al", "Bitince eski seviyeye döner", Depo.sesiYukselt) { Depo.sesiYukselt = it }
                Ayrac(14.dp)
                Column(Modifier.padding(14.dp)) {
                    Yazi("Ses yolu", 13.5.sp, R2.yazi, FontWeight.SemiBold)
                    Yazi("Karşı taraf kısık duyarsa diğerini seç", 11.sp, R2.alt)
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
}

@Composable
private fun AyarKarti(ikon: String, baslik: String, aciklama: String, rozet: String?, uyari: Boolean = false, tik: () -> Unit) {
    Kart(Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { tik() }, yaricap = 16.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            KatIkon(ikon, 32.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Yazi(baslik, 15.sp, R2.yazi, FontWeight.SemiBold)
                Yazi(aciklama, 12.sp, R2.alt, satir = 2)
            }
            if (rozet != null) {
                Spacer(Modifier.width(8.dp))
                Yazi(rozet, 11.sp, if (uyari) R2.turuncuKoyu else R2.yesil, FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(if (uyari) R2.turuncuZemin else R2.yesilZemin).padding(horizontal = 8.dp, vertical = 3.dp))
            }
            Spacer(Modifier.width(6.dp))
            CizgiIkon("ok", 18.dp, R2.alt)
        }
    }
}
