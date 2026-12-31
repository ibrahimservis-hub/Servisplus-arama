package net.servisplus.arama

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun SimKart(sira: Int, boy: androidx.compose.ui.unit.Dp = 30.dp) {
    val firca = if (sira == 0) R2.turuncuCapraz else R2.avatarlar[2]
    Box(Modifier.size(boy * 0.8f, boy).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp)).background(firca), contentAlignment = Alignment.Center) {
        Box(Modifier.size(boy * 0.42f, boy * 0.36f).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
            Yazi("${sira + 1}", (boy.value * 0.3f).sp, if (sira == 0) R2.turuncuKoyu else R2.mavi, FontWeight.Bold)
        }
    }
}

// ---------------------------------------------------------------- HATLAR VE ENGELLEME
@Composable
fun HatlarEkrani(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val hatlar = a.hatlar.value
    var karsilamaSec by remember { mutableStateOf<String?>(null) }
    var spamEkle by remember { mutableStateOf(false) }
    var listeAcik by remember { mutableStateOf(false) }
    val engellenen = Depo.engellenenler()
    val haftalik = engellenen.count { it.zaman > System.currentTimeMillis() - 7L * 24 * 3600 * 1000 }
    Column(Modifier.fillMaxSize()) {
        UstAlan("Hatlar ve engelleme", geri = { a.geri() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
            val liste: List<Pair<String, String>> = if (hatlar.isEmpty()) listOf("tek" to "Telefon hattı") else hatlar.map { it.anahtar to "${it.baslik} · ${it.ad}" }
            liste.forEachIndexed { i, (anahtar, baslik) ->
                val h = Depo.hat(anahtar)
                Kart(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        SimKart(i, 30.dp); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Yazi(baslik, 15.sp, R2.yazi, FontWeight.SemiBold)
                            Yazi(if (h.acik) "Telesekreter açık" else "Telesekreter kapalı, normal çalar", 11.5.sp, R2.alt)
                        }
                        Anahtar(h.acik) { Depo.hatYaz(anahtar, h.copy(acik = it)) }
                    }
                    Ayrac(14.dp)
                    AyarSatiri("Aramaları kapat", if (h.kapali) "Bu hatta gelen aramalar çalmadan reddedilir, bu hattan arama yapılmaz" else "Hattı aramalara kapatıp açabilirsin", h.kapali) { Depo.hatYaz(anahtar, h.copy(kapali = it)) }
                    if (h.kapali) Yazi("SIM'i tamamen kapat (telefon ayarı) ›", 12.sp, R2.mavi, FontWeight.SemiBold, modifier = Modifier.padding(start = 14.dp, bottom = 12.dp).clickable { a.simAyari() })
                    Ayrac(14.dp)
                    Row(Modifier.fillMaxWidth().clickable { karsilamaSec = anahtar }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Etiket("Karşılama")
                            Yazi(when (h.karsilama) { "menu" -> "Tuşlu telesekreter menüsü"; "yok" -> "Karşılama yok, normal çalsın"; else -> Depo.ses(h.karsilama)?.ad ?: "Seç" },
                                13.sp, if (h.acik) R2.yazi else R2.alt, FontWeight.SemiBold)
                        }
                        CizgiIkon("ok", 18.dp, Color(0xFF9AA2B1))
                    }
                    Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                        Etiket("Ne zaman")
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("her" to "Her aramada", "mesai" to "Mesai dışında", "elle" to "Ben başlatınca").forEach { (k, t) -> Cip(t, h.plan == k) { Depo.hatYaz(anahtar, h.copy(plan = k)) } }
                        }
                        Spacer(Modifier.height(10.dp))
                        Etiket("Kendisi açsın")
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 1, 5, 10, 15, 20).forEach { sn -> Cip(when (sn) { 0 -> "Kapalı"; 1 -> "Hemen"; else -> "$sn sn" }, h.otoAcSn == sn) { Depo.hatYaz(anahtar, h.copy(otoAcSn = sn)) } }
                        }
                        if (h.otoAcSn > 0) Yazi((if (h.otoAcSn == 1) "Arama gelir gelmez" else "Telefon ${h.otoAcSn} saniye çaldıktan sonra") + " uygulama açar ve telesekreter sen devralana kadar sürer.", 11.sp, R2.alt, modifier = Modifier.padding(top = 6.dp), satir = 2)
                    }
                }
            }
            if (hatlar.size > 1) {
                Kart(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Etiket("Aramalarda varsayılan hat")
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Cip("Her seferinde sor", Depo.varsayilanHat == "sor") { Depo.varsayilanHat = "sor" }
                            hatlar.forEach { h -> Cip(h.baslik, Depo.varsayilanHat == "${h.sira}") { Depo.varsayilanHat = "${h.sira}" } }
                        }
                    }
                }
            }
            Etiket("Sessiz engelleme · iki hatta", modifier = Modifier.padding(start = 2.dp, top = 6.dp, bottom = 8.dp))
            Kart(Modifier.fillMaxWidth()) {
                AyarSatiri("Gizli numaralar", null, Depo.engelGizli) { Depo.engelGizli = it }
                Ayrac(14.dp)
                AyarSatiri("Engel listemdekiler", "${Depo.spamListe().size} numara · her numara için hat seçilebilir", Depo.engelSpam) { Depo.engelSpam = it }
                Ayrac(14.dp)
                AyarSatiri("Rehberde olmayan yurt dışı numaraları", null, Depo.engelYurtdisi) { Depo.engelYurtdisi = it }
                Ayrac(14.dp)
                AyarSatiri("Reklam hatları (444, 0850)", "Rehberinde kayıtlı olanlar engellenmez", Depo.engelReklam) { Depo.engelReklam = it }
                Ayrac(14.dp)
                Yazi("Engellenen arama çalmaz, geçmişte ve bildirimde görünmez.", 11.sp, R2.alt, modifier = Modifier.padding(14.dp), satir = 2)
            }
            Spacer(Modifier.height(10.dp))
            BuyukDugme("Numara engelle (tek tek ya da toplu)", firca = R2.kartDegrade, ikon = "engel") { a.git("toplu") }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(R2.kirmiziZemin).clickable { listeAcik = true }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CizgiIkon("engel", 22.dp, R2.kirmizi); Spacer(Modifier.width(10.dp))
                Yazi("Bu hafta $haftalik arama engellendi", 13.sp, R2.kirmizi, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Yazi("Listeyi gör ›", 12.sp, R2.kirmizi, FontWeight.SemiBold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    karsilamaSec?.let { an ->
        SesSecici("Karşılama", "Karşılama yok, normal çalsın", ekstra = listOf("menu" to "Tuşlu telesekreter menüsü"), sec = { id ->
            Depo.hatYaz(an, Depo.hat(an).copy(karsilama = id ?: "yok")); karsilamaSec = null
        }, vazgec = { karsilamaSec = null })
    }
    if (spamEkle) AdDialog("Engellenecek numara", "", tamam = { Depo.spamEkle(it); spamEkle = false }, vazgec = { spamEkle = false })
    if (listeAcik) AlertDialog(
        onDismissRequest = { listeAcik = false },
        title = { Yazi("Engellenenler", 17.sp, R2.yazi, FontWeight.SemiBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Etiket("Engel listem")
                if (Depo.spamListe().isEmpty()) Yazi("Liste boş", 13.sp, R2.alt)
                Depo.engelKurallari().forEach { (n, hl) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        Column(Modifier.weight(1f)) {
                            Yazi(Numara.guzel("0$n"), 14.sp, R2.yazi, aile = Mono)
                            Yazi(hatlarYazisi(hl, hatlar), 11.sp, R2.alt)
                        }
                        Yazi("Çıkar", 13.sp, R2.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { Depo.spamCikar(n) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                Etiket("Son engellenen aramalar")
                if (engellenen.isEmpty()) Yazi("Henüz yok", 13.sp, R2.alt)
                engellenen.take(60).forEach { e ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Yazi(if (e.numara.isBlank()) "Gizli numara" else Numara.guzel(e.numara), 13.sp, R2.yazi, aile = Mono, modifier = Modifier.weight(1f))
                        Yazi("${Zaman.gunAdi(e.zaman)} ${Zaman.saat(e.zaman)} · ${e.neden}", 11.sp, R2.alt)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { listeAcik = false }) { Yazi("Kapat", 14.sp, R2.mavi, FontWeight.SemiBold) } }
    )
}

// ---------------------------------------------------------------- GÖRÜŞME KAYITLARI
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KayitlarEkrani(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val kayitlar = Depo.gorusmeler()
    val onizle by Onizleme.durum.collectAsState()
    var silinecek by remember { mutableStateOf<Gorusme?>(null) }
    var kisiEkle by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        UstAlan("Görüşme kayıtları", "${kayitlar.size} kayıt", geri = { Onizleme.durdur(); a.geri() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
            if (!a.erisimAcik.value) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(R2.turuncuZemin).clickable { a.git("kurulum") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Yazi("Dinleyici izni kapalı", 14.sp, R2.turuncuKoyu, FontWeight.SemiBold)
                        Yazi("Android görüşmede mikrofonu ancak bu izinle verir. Kapalıyken kayıt sessiz olur.", 11.5.sp, R2.turuncuKoyu, satir = 3)
                    }
                    CizgiIkon("ok", 20.dp, R2.turuncuKoyu)
                }
                Spacer(Modifier.height(10.dp))
            }
            Kart(Modifier.fillMaxWidth()) {
                Etiket("Ne kaydedilsin", modifier = Modifier.padding(start = 14.dp, top = 12.dp))
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("hepsi" to "Her görüşme", "secili" to "Seçtiğim kişiler", "elle" to "Ben başlatınca", "kapali" to "Kapalı").forEach { (k, t) ->
                        val on = Depo.kayitModu == k
                        Yazi(t, 11.sp, if (on) Color.White else R2.yazi, FontWeight.SemiBold, modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .then(if (on) Modifier.background(R2.seciliDegrade) else Modifier.background(R2.kum)).clickable { Depo.kayitModu = k }.padding(vertical = 10.dp, horizontal = 6.dp), satir = 2)
                    }
                }
                if (Depo.kayitModu == "secili") {
                    Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
                        Depo.kayitKisiler().forEach { n ->
                            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Yazi(Veri.adBul(LocalContext.current, "0$n") ?: Numara.guzel("0$n"), 13.sp, R2.yazi, modifier = Modifier.weight(1f))
                                Yazi("Çıkar", 12.sp, R2.mavi, FontWeight.SemiBold, modifier = Modifier.clickable { Depo.kayitKisiDegistir(n, false) })
                            }
                        }
                        Cip("+ Numara ekle", false) { kisiEkle = true }
                    }
                }
                if (Depo.kayitModu == "hepsi" && a.hatlar.value.isNotEmpty()) {
                    Ayrac(14.dp)
                    a.hatlar.value.forEach { h ->
                        AyarSatiri("${h.baslik} · ${h.ad}", "Bu hattaki bütün aramaları kaydet", h.anahtar !in Depo.kayitKapaliHatlar()) { Depo.kayitHatAyarla(h.anahtar, it) }
                    }
                }
                Ayrac(14.dp)
                AyarSatiri("Başta bilgilendirme çal", "“${Kayit.BILGI_METNI}”", Depo.kayitBilgilendir) { Depo.kayitBilgilendir = it }
                Ayrac(14.dp)
                Yazi("Kayıtlar yalnızca bu telefonda saklanır. Karşı tarafa haber vermeden kayıt almak yasal sorun doğurabilir.", 10.5.sp, R2.alt, modifier = Modifier.padding(14.dp), satir = 3)
            }
            Spacer(Modifier.height(12.dp))
            KayitYontemi(a)
            val gruplar = kayitlar.groupBy { Zaman.gunAdi(it.zaman) }
            if (kayitlar.isEmpty()) Yazi("Henüz görüşme kaydı yok. Görüşme ekranındaki Kayıt düğmesiyle de başlatabilirsin.", 13.sp, R2.alt, modifier = Modifier.padding(vertical = 16.dp), satir = 3)
            gruplar.forEach { (gun, l) ->
                Etiket(gun, modifier = Modifier.padding(start = 2.dp, top = 14.dp, bottom = 8.dp))
                Kart(Modifier.fillMaxWidth()) {
                    l.forEachIndexed { i, g ->
                        val calan = onizle?.anahtar == g.dosya
                        Row(
                            Modifier.fillMaxWidth().combinedClickable(onClick = { Onizleme.cal(File(Depo.kayitKlasor, g.dosya), g.dosya) }, onLongClick = { silinecek = g }).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(g.ad, 34.dp); Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Yazi(g.ad ?: Numara.guzel(g.numara), 14.sp, R2.yazi, FontWeight.SemiBold, if (g.ad == null) Mono else Plex)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Yazi("${Zaman.saat(g.zaman)} · ${SesAraclari.sureYazi(g.sureMs)}", 11.5.sp, R2.alt, FontWeight.Medium, Mono)
                                    Spacer(Modifier.width(8.dp)); HatRozet(g.hat)
                                }
                                Spacer(Modifier.height(4.dp))
                                Dalga(Modifier.fillMaxWidth().height(14.dp), g.dosya.hashCode(), if (calan) onizle!!.pozMs / maxOf(1f, onizle!!.sureMs.toFloat()) else 0f, R2.turuncu, adet = 44)
                            }
                            Spacer(Modifier.width(10.dp))
                            Box(Modifier.size(38.dp).clip(CircleShape).background(R2.dugmeZemin), contentAlignment = Alignment.Center) { CizgiIkon(if (calan) "dur" else "oynat", 16.dp, Color.White) }
                        }
                        if (i < l.size - 1) Ayrac(14.dp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    silinecek?.let { g ->
        AlertDialog(
            onDismissRequest = { silinecek = null },
            title = { Yazi("Kaydı sil", 17.sp, R2.yazi, FontWeight.SemiBold) },
            text = { Yazi("${g.ad ?: Numara.guzel(g.numara)} ile ${Zaman.gunAdi(g.zaman)} ${Zaman.saat(g.zaman)} görüşmesinin kaydı silinsin mi?", 14.sp, R2.yazi, satir = 3) },
            confirmButton = { TextButton(onClick = { Onizleme.durdur(); Depo.gorusmeSil(g.dosya); silinecek = null }) { Yazi("Sil", 14.sp, R2.kirmizi, FontWeight.SemiBold) } },
            dismissButton = { TextButton(onClick = { silinecek = null }) { Yazi("Vazgeç", 14.sp, R2.alt, FontWeight.SemiBold) } }
        )
    }
    if (kisiEkle) AdDialog("Kaydedilecek numara", "", tamam = { Depo.kayitKisiDegistir(it, true); kisiEkle = false }, vazgec = { kisiEkle = false })
}

// ---------------------------------------------------------------- KURULUM
@Composable
fun KurulumEkrani(a: AnaEkran) {
    val c = LocalContext.current
    var tik by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { a.yenile() }
    val varsayilan = remember(tik, a.kurulumTam.value) { a.varsayilanMi() }
    val eksik = remember(tik, a.kurulumTam.value) { a.eksikIzinler() }
    val erisim = a.erisimAcik.value
    val tamEkran = remember(tik) { if (Build.VERSION.SDK_INT >= 34) c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent() else true }
    Column(Modifier.fillMaxSize()) {
        UstAlan("İzinler ve kurulum", geri = { a.geri() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp)) {
            if (!varsayilan && a.rolReddedildi.value) KisitliIzinKarti(a)
            Adim(1, "Varsayılan arama uygulaması yap", "Aramalar, rehber ve geçmiş bu uygulamada açılır.", varsayilan, if (a.rolReddedildi.value) "Tekrar dene" else "Varsayılan yap") { a.rolIste(); tik++ }
            Adim(2, "İzinleri ver", if (eksik.isEmpty()) "Rehber, arama geçmişi, telefon, mikrofon ve bildirim izinleri tamam." else "Rehber, arama geçmişi, telefon, mikrofon ve bildirim izinleri gerekiyor.", eksik.isEmpty(), "İzin ver") {
                a.izinIste(); tik++
            }
            Adim(3, "Gelen aramada tam ekran", "Telefon kilitliyken gelen arama ekranı açılsın.", tamEkran, "Ayarı aç") {
                if (Build.VERSION.SDK_INT >= 34) try { c.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + c.packageName))) } catch (_: Exception) { a.uygulamaAyari() }
            }
            val kapsulIzin = remember(tik) { Kapsul.izinVar(c) }
            Adim(4, "Üstte arama kapsülü", "Başka uygulamadayken arama üstte küçük bir kapsül olarak dursun, dokununca aramaya dön.", kapsulIzin, "İzin ver") { Kapsul.izinAyari(c); tik++ }
            Adim(5, "Tuş algılama ve görüşme kaydı (dinleyici)",
                "Android görüşme sırasında mikrofonu yalnızca erişilebilirlik hizmetlerine verir. Erişilebilirlik listesinden \"ServisPlus Arama dinleyici\"yi aç. Açılmıyorsa önce Uygulama bilgisi > sağ üst üç nokta > \"Kısıtlanmış ayarlara izin ver\" adımını yap.",
                erisim, "Ayarı aç") { a.erisimAyari() }
            if (!erisim) Yazi("Uygulama bilgisini aç ›", 13.sp, R2.mavi, FontWeight.SemiBold, modifier = Modifier.padding(start = 46.dp, bottom = 12.dp).clickable { a.uygulamaAyari() })
            Adim(6, "Türkçe okuma sesi", "Yazıdan ses için telefonun metin okuma ayarında Türkçe ses paketi yüklü olmalı.", null, "Ayarı aç") {
                try { c.startActivity(Intent("com.android.settings.TTS_SETTINGS")) } catch (_: Exception) {}
            }
            Spacer(Modifier.height(10.dp))
            Kart(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Yazi("Kayıtlı ses karşıya nasıl gider?", 14.sp, R2.yazi, FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Yazi("Android uygulamaların sesi doğrudan hattın içine vermesine izin vermez. Bu yüzden tuşa basınca hoparlör açılır, ses en yükseğe çıkar, kayıt çalar ve mikrofon onu karşıya taşır. Bitince her şey eski haline döner. Karşı taraf sesi biraz telefondan dinler gibi duyar. Sesi kısık giderse Seslerim > Çalma ayarları > Ses yolu bölümünden diğer seçeneği dene.",
                        12.5.sp, R2.alt, satir = 10)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun Adim(no: Int, baslik: String, aciklama: String, tamam: Boolean?, dugme: String, tik: () -> Unit) {
    Kart(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(if (tamam == true) R2.yesilZemin else R2.ton), contentAlignment = Alignment.Center) {
                Yazi(if (tamam == true) "✓" else "$no", 14.sp, if (tamam == true) R2.yesil else R2.murekkep, FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Yazi(baslik, 14.5.sp, R2.yazi, FontWeight.SemiBold, satir = 2)
                Spacer(Modifier.height(2.dp))
                Yazi(aciklama, 12.sp, R2.alt, satir = 6)
                if (tamam != true) {
                    Spacer(Modifier.height(8.dp))
                    Yazi(dugme, 13.sp, Color.White, FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(R2.turuncuDegrade).clickable { tik() }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }
    }
}

fun hatlarYazisi(hl: Set<String>, hatlar: List<Hat>): String =
    if ("*" in hl || hatlar.isEmpty()) "İki hatta engelli" else hatlar.filter { it.anahtar in hl }.joinToString(" ve ") { it.baslik }.ifEmpty { "Engelli" } + "'de engelli"

/** Android 13 ve sonrası, dışarıdan kurulan uygulamalarda "Uygulamanın erişimi reddedildi" der. */
@Composable
fun KisitliIzinKarti(a: AnaEkran) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(18.dp)).background(R2.turuncuZemin).padding(16.dp)) {
        Yazi("Telefon \"Uygulamanın erişimi reddedildi\" dediyse", 15.sp, R2.turuncuKoyu, FontWeight.Bold, satir = 2)
        Spacer(Modifier.height(4.dp))
        Yazi("Uygulama Play Store dışından kurulduğu için Android bu izni kilitliyor. Kilidi bir kere açman yeterli:", 12.5.sp, R2.yazi, satir = 4)
        Spacer(Modifier.height(10.dp))
        listOf(
            "Aşağıdaki düğmeyle Uygulama bilgisi sayfasını aç.",
            "Sağ üstteki üç noktaya dokun, \"Kısıtlanmış ayarlara izin ver\"i seç ve ekran kilidi şifreni gir.",
            "Bu sayfaya dön, \"Tekrar dene\"ye bas ve ServisPlus Arama'yı seç."
        ).forEachIndexed { i, t ->
            Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(R2.turuncu), contentAlignment = Alignment.Center) { Yazi("${i + 1}", 12.sp, Color.White, FontWeight.Bold) }
                Spacer(Modifier.width(10.dp))
                Yazi(t, 13.sp, R2.yazi, satir = 3)
            }
        }
        Yazi("Üç noktada bu seçenek yoksa önce varsayılan yapmayı bir kez dene, uyarı çıktıktan sonra görünür.", 11.5.sp, R2.alt, satir = 3)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Yazi("Uygulama bilgisini aç", 13.sp, Color.White, FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(R2.turuncuDegrade).clickable { a.uygulamaAyari() }.padding(horizontal = 14.dp, vertical = 8.dp))
            Yazi("Tekrar dene", 13.sp, R2.lacivert, FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).clickable { a.rolIste() }.padding(horizontal = 14.dp, vertical = 8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Yazi("Seçim penceresi açılmazsa: Varsayılan uygulamalar ayarı ›", 12.sp, R2.mavi, FontWeight.SemiBold, satir = 2, modifier = Modifier.clickable {
            try { a.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) } catch (_: Exception) { a.uygulamaAyari() }
        })
    }
}


/** Karşı tarafın sesini almak için yöntem seçimi. Hangisinin çalıştığı telefona göre değişir. */
@Composable
fun KayitYontemi(a: AnaEkran) {
    val c = LocalContext.current
    val honorVar = remember { HonorKayit.varMi(c) }
    val secenekler = buildList {
        add(Triple("oto", "Otomatik dene", if (honorVar) "Önce Honor'un kendi kayıt servisi, olmazsa arama sesi, o da sessizse mikrofon" else "Önce arama sesi, sessiz gelirse mikrofon"))
        if (honorVar) add(Triple("honor", "Honor'un kayıt servisi", "Telefonun kendi kaydı; izin verirse iki taraf da net girer"))
        add(Triple("arama", "Arama sesi", "Hattın sesini doğrudan alır; çoğu telefon izin vermez"))
        add(Triple("iletisim", "İletişim sesi", "Bazı telefonlarda karşı tarafı da alır"))
        add(Triple("tanima", "Mikrofon (dinleyici izniyle)", "Kendi sesin net, karşı taraf kısık olabilir"))
        add(Triple("hoparlor", "Hoparlörü aç", "En garanti yol: kayıt boyunca hoparlör açılır"))
    }
    Kart(Modifier.fillMaxWidth()) {
        Etiket("Karşı tarafın sesi nasıl alınsın", modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp))
        secenekler.forEachIndexed { i, (k, t, alt) ->
            val on = Depo.kayitYontemi == k
            Row(Modifier.fillMaxWidth().clickable {
                Depo.kayitYontemi = k
                if (k == "oto" || k == "honor") a.izinIste()
            }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(20.dp).clip(CircleShape).background(if (on) R2.turuncu else R2.gri), contentAlignment = Alignment.Center) {
                    if (on) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Yazi(t, 15.sp, R2.yazi, FontWeight.Medium)
                    Yazi(alt, 12.sp, R2.alt, satir = 2)
                }
            }
            if (i < secenekler.size - 1) Ayrac(46.dp)
        }
        val sonuc = Depo.kayitSonuc
        if (sonuc.isNotEmpty()) {
            Ayrac(14.dp)
            Row(Modifier.padding(14.dp)) {
                CizgiIkon("bilgi", 18.dp, R2.turuncuAcik); Spacer(Modifier.width(10.dp))
                Yazi(sonuc, 12.5.sp, R2.yazi, satir = 5)
            }
        }
        Ayrac(14.dp)
        Yazi("Hangi yolun çalıştığı telefona göre değişir. Bir deneme araması yapıp kaydı dinle; karşı taraf duyulmuyorsa başka bir yol seç.", 11.5.sp, R2.alt, modifier = Modifier.padding(14.dp), satir = 3)
    }
}
