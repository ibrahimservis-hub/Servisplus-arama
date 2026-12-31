package net.servisplus.arama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Toplu engelleme: rehberden, geçmişten ya da yapıştırılan numaralardan seçip hat bazında engeller. */
@Composable
fun TopluEngelEkrani(a: AnaEkran) {
    Depo.surum.collectAsState().value
    val hatlar = a.hatlar.value
    var hedef by remember { mutableStateOf(setOf("*")) }
    var sekme by remember { mutableStateOf("rehber") }
    var ara by remember { mutableStateOf("") }
    var yapistir by remember { mutableStateOf("") }
    val secili = remember { mutableStateListOf<String>() }
    val kurallar = Depo.engelKurallari()
    data class Aday(val ad: String?, val numara: String)
    val adaylar: List<Aday> = remember(sekme, ara, a.kisiler.value, a.gecmis.value, kurallar.size) {
        val q = ara.trim().lowercase(Veri.tr); val qs = Numara.sade(ara)
        val ham = when (sekme) {
            "gecmis" -> a.gecmis.value.distinctBy { Numara.sade(it.numara) }.filter { it.numara.isNotBlank() }.map { Aday(it.ad?.ifBlank { null }, it.numara) }
            "liste" -> kurallar.keys.map { Aday(Veri.adBul(a, "0$it"), "0$it") }
            else -> a.kisiler.value.map { Aday(it.ad, it.numara) }
        }
        ham.filter { q.isEmpty() || (it.ad?.lowercase(Veri.tr)?.contains(q) == true) || (qs.length >= 3 && Numara.sade(it.numara).contains(qs)) }
    }
    val yapistirilan = remember(yapistir) { yapistir.split('\n', ',', ';').map { it.trim() }.filter { Numara.sade(it).length >= 7 } }
    val toplam = (secili + yapistirilan).map { Numara.sade(it) }.toSet()

    Column(Modifier.fillMaxSize()) {
        UstAlan("Numara engelle", "${kurallar.size} engelli", geri = { a.sayfa.value = null }) {
            Spacer(Modifier.height(10.dp))
            Etiket("Hangi hatta engellensin", R2.sisli3)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (hatlar.size > 1) {
                    Cip("İki hatta", "*" in hedef, koyuZemin = true) { hedef = setOf("*") }
                    hatlar.forEach { h ->
                        Cip("Yalnız ${h.baslik}", hedef == setOf(h.anahtar), koyuZemin = true) { hedef = setOf(h.anahtar) }
                    }
                } else Cip("Bu hatta", true, koyuZemin = true) { hedef = setOf("*") }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(21.dp)).background(R2.kart).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                CizgiIkon("ara", 20.dp, R2.alt); Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (ara.isEmpty()) Yazi("İsim ya da numara ara", 14.sp, Color(0xFF8B93A3))
                    BasicTextField(ara, { ara = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 14.sp, color = R2.yazi), modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("rehber" to "Rehber", "gecmis" to "Geçmiş", "yapistir" to "Numara yaz", "liste" to "Engel listem").forEach { (k, t) -> Cip(t, sekme == k, koyuZemin = true) { sekme = k; secili.clear() } }
            }
        }
        if (sekme == "yapistir") {
            Column(Modifier.weight(1f).padding(20.dp)) {
                Kart(Modifier.fillMaxWidth()) {
                    Etiket("Numaralar (alt alta ya da virgülle)", modifier = Modifier.padding(start = 14.dp, top = 12.dp))
                    BasicTextField(yapistir, { yapistir = it }, textStyle = TextStyle(fontFamily = Mono, fontSize = 15.sp, color = R2.yazi, lineHeight = 22.sp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp).padding(14.dp))
                }
                Spacer(Modifier.height(8.dp))
                Yazi("${yapistirilan.size} geçerli numara", 12.sp, R2.alt)
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
                if (adaylar.isEmpty()) item { Yazi("Liste boş", 14.sp, R2.alt, modifier = Modifier.padding(16.dp)) }
                items(adaylar, key = { it.numara + (it.ad ?: "") }) { k ->
                    val on = k.numara in secili
                    val kural = kurallar[Numara.sade(k.numara)]
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp)).background(if (on) R2.turuncuZemin else R2.kart)
                            .border(1.dp, if (on) R2.turuncu else R2.kart, RoundedCornerShape(14.dp))
                            .clickable { if (on) secili.remove(k.numara) else secili.add(k.numara) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).then(if (on) Modifier.background(R2.turuncuCapraz) else Modifier.border(1.5.dp, R2.kumCizgi, RoundedCornerShape(6.dp))),
                            contentAlignment = Alignment.Center) { if (on) Yazi("✓", 13.sp, Color.White, FontWeight.Bold) }
                        Spacer(Modifier.width(12.dp))
                        Avatar(k.ad, 32.dp); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Yazi(k.ad ?: Numara.guzel(k.numara), 14.sp, R2.yazi, FontWeight.SemiBold, if (k.ad == null) Mono else Plex)
                            if (k.ad != null) Yazi(Numara.guzel(k.numara), 11.5.sp, R2.alt, aile = Mono)
                        }
                        if (kural != null) Yazi(hatlarYazisi(kural, hatlar), 10.sp, R2.kirmizi, FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(R2.kirmiziZemin).padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(R2.kart).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            if (sekme == "liste") {
                BuyukDugme(if (secili.isEmpty()) "Listeden çıkarmak için seç" else "${secili.size} numarayı listeden çıkar", firca = R2.kartDegrade) {
                    if (secili.isNotEmpty()) { Depo.engelCikar(secili.toList()); secili.clear() }
                }
            } else {
                val hedefYazi = if ("*" in hedef || hatlar.size <= 1) "" else " (" + hatlar.filter { it.anahtar in hedef }.joinToString { it.baslik } + ")"
                BuyukDugme(if (toplam.isEmpty()) "Engellenecek numaraları seç" else "${toplam.size} numarayı engelle$hedefYazi", firca = R2.kirmiziDegrade, ikon = "engel") {
                    if (toplam.isNotEmpty()) {
                        Depo.engelEkle(toplam.map { "0$it" }, hedef)
                        if (!Depo.engelSpam) Depo.engelSpam = true
                        secili.clear(); yapistir = ""
                        a.sayfa.value = "hatlar"
                    }
                }
            }
        }
    }
}
