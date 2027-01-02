package net.servisplus.arama

import android.content.ContentProviderOperation
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.DocumentsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow

// ---------------------------------------------------------------- 1.26: SIM ROZETİ
fun simRenk(sira: Int) = if (sira == 1) Color(0xFFFF375F) else Color(0xFFFF9F0A)

@Composable
fun SimRozet(sira: Int, boy: Dp = 15.dp) {
    Box(Modifier.height(boy).widthIn(min = boy + 3.dp).clip(RoundedCornerShape(4.dp)).background(simRenk(sira)).padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
        Yazi("${sira + 1}", (boy.value * 0.66f).sp, Color.White, FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- 1.26: KARŞI TARAF ÇALIYOR MU
/**
 * Android karşı tarafın çaldığını (ALERTING) yalnız "ayrıntılı telefon durumu" izni olan uygulamalara söylüyor.
 * Telefon bu izni arama uygulamasına veriyorsa "Çalıyor" yazarız; vermiyorsa "Aranıyor" kalır.
 */
object KarsiCalma {
    val caliyor = MutableStateFlow(false)
    private var alici: android.content.BroadcastReceiver? = null
    fun izinVar(c: Context) = c.checkSelfPermission("android.permission.READ_PRECISE_PHONE_STATE") == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Telefon ayrıntılı arama durumunu (TelephonyManager.ACTION_PRECISE_CALL_STATE_CHANGED) yalnız bu izni olanlara yayınlar. */
    fun baslat(c: Context) {
        caliyor.value = false
        if (alici != null) return
        android.util.Log.i("KarsiCalma", "izin: ${izinVar(c)}")
        if (!izinVar(c)) return
        try {
            val r = object : android.content.BroadcastReceiver() {
                override fun onReceive(x: Context, i: Intent) {
                    val on = i.getIntExtra("foreground_state", -1)
                    // 4 = PRECISE_CALL_STATE_ALERTING (karşı taraf çalıyor)
                    caliyor.value = on == 4
                    android.util.Log.i("KarsiCalma", "durum $on")
                }
            }
            val f = android.content.IntentFilter("android.intent.action.PRECISE_CALL_STATE")
            if (Build.VERSION.SDK_INT >= 33) c.applicationContext.registerReceiver(r, f, Context.RECEIVER_EXPORTED) else c.applicationContext.registerReceiver(r, f)
            alici = r
            android.util.Log.i("KarsiCalma", "dinleniyor")
        } catch (e: Exception) { android.util.Log.w("KarsiCalma", "dinlenemedi", e) }
    }

    fun durdur(c: Context) {
        caliyor.value = false
        val r = alici ?: return
        alici = null
        try { c.applicationContext.unregisterReceiver(r) } catch (_: Exception) {}
    }
}

// ---------------------------------------------------------------- 1.26: KAYIT KLASÖRÜ
object KayitKlasoru {
    fun sec(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)

    fun secildi(c: Context, uri: Uri?) {
        if (uri == null) return
        try { c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (_: Exception) {}
        Depo.kayitKlasoru = uri.toString()
    }

    fun kaldir(c: Context) {
        Depo.kayitKlasoru?.let { u -> try { c.contentResolver.releasePersistableUriPermission(Uri.parse(u), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (_: Exception) {} }
        Depo.kayitKlasoru = null
    }

    /** Klasörün okunaklı adı: "Dahili depolama › Kayıtlar › Telefon" */
    fun yazi(): String {
        val u = Depo.kayitKlasoru ?: return "Uygulamanın içinde"
        return try {
            val id = DocumentsContract.getTreeDocumentId(Uri.parse(u))
            val (kok, yol) = id.split(":", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
            val kokAd = if (kok == "primary") "Dahili depolama" else "SD kart"
            (listOf(kokAd) + yol.split("/").filter { it.isNotBlank() }).joinToString(" › ")
        } catch (_: Exception) { "Seçilen klasör" }
    }

    private fun dosyaAdi(g: Gorusme): String {
        val kim = (g.ad ?: g.numara.ifBlank { "Bilinmeyen" }).replace(Regex("[\\\\/:*?\"<>|]"), "").trim().ifBlank { "Arama" }
        val z = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm", Veri.tr).format(java.util.Date(g.zaman))
        return "${kim}_${z}"
    }

    /** Yeni kaydı seçilen klasöre de kopyalar (arka planda). */
    fun kopyala(c: Context, g: Gorusme) {
        val u = Depo.kayitKlasoru ?: return
        Thread {
            try {
                val agac = Uri.parse(u)
                val ust = DocumentsContract.buildDocumentUriUsingTree(agac, DocumentsContract.getTreeDocumentId(agac))
                val kaynak = java.io.File(Depo.kayitKlasor, g.dosya)
                if (!kaynak.exists()) return@Thread
                val uz = kaynak.extension.lowercase()
                val mime = when (uz) { "wav" -> "audio/wav"; "m4a", "mp4" -> "audio/mp4"; "amr" -> "audio/amr"; "mp3" -> "audio/mpeg"; else -> "audio/*" }
                val yeni = DocumentsContract.createDocument(c.contentResolver, ust, mime, dosyaAdi(g) + "." + uz) ?: return@Thread
                c.contentResolver.openOutputStream(yeni)?.use { o -> kaynak.inputStream().use { it.copyTo(o) } }
                android.util.Log.i("KayitKlasoru", "kopyalandı $yeni")
            } catch (e: Exception) { android.util.Log.w("KayitKlasoru", "kopyalanamadı", e) }
        }.start()
    }
}

// ---------------------------------------------------------------- 1.26: YİNELENEN KİŞİLER
object Yinelenen {
    data class Grup(val ad: String, val numara: String, val kisiler: List<Pair<Long, String>>)

    /** Aynı numarayı (son 10 hane) ya da aynı tam adı taşıyan ayrı kişiler */
    fun bul(c: Context): List<Grup> {
        val l = try { Veri.kisiler(c) } catch (_: Exception) { emptyList() }
        val ust = HashMap<Long, Long>()
        fun kok(x: Long): Long { var y = x; while (ust[y] != null && ust[y] != y) y = ust[y]!!; return y }
        fun birles(a: Long, b: Long) { val ka = kok(a); val kb = kok(b); if (ka != kb) ust[kb] = ka }
        l.forEach { ust.putIfAbsent(it.id, it.id) }
        l.filter { Numara.sade(it.numara).length >= 7 }.groupBy { Numara.sade(it.numara).takeLast(10) }.values.forEach { g -> g.map { it.id }.distinct().let { ids -> ids.drop(1).forEach { birles(ids[0], it) } } }
        l.filter { it.ad.isNotBlank() && !it.ad.first().isDigit() && !it.ad.startsWith("+") }.groupBy { it.ad.trim().lowercase(Veri.tr) }.values.forEach { g -> g.map { it.id }.distinct().let { ids -> ids.drop(1).forEach { birles(ids[0], it) } } }
        val adlar = l.groupBy { it.id }
        return adlar.keys.groupBy { kok(it) }.values.filter { it.size > 1 }.map { ids ->
            val ks = ids.map { it to (adlar[it]?.first()?.ad ?: "") }
            val ilk = adlar[ids.first()]!!.first()
            Grup(ks.maxByOrNull { it.second.length }?.second ?: ilk.ad, ilk.numara, ks)
        }.sortedWith(compareBy(java.text.Collator.getInstance(Veri.tr)) { it.ad })
    }

    private fun hamlar(c: Context, kisiId: Long): List<Long> = try {
        c.contentResolver.query(ContactsContract.RawContacts.CONTENT_URI, arrayOf(ContactsContract.RawContacts._ID),
            "${ContactsContract.RawContacts.CONTACT_ID}=? AND ${ContactsContract.RawContacts.DELETED}=0", arrayOf(kisiId.toString()), null)?.use { cu ->
            val r = mutableListOf<Long>(); while (cu.moveToNext()) r.add(cu.getLong(0)); r
        } ?: emptyList()
    } catch (_: Exception) { emptyList() }

    /** Telefonun rehberindeki "birleştir" ile aynı: kartlar tek kişi olarak görünür, hiçbir bilgi silinmez. */
    fun birlestir(c: Context, g: Grup): Boolean = try {
        val tum = g.kisiler.flatMap { hamlar(c, it.first) }.distinct()
        if (tum.size < 2) false else {
            val ops = ArrayList<ContentProviderOperation>()
            for (i in tum.indices) for (j in i + 1 until tum.size)
                ops.add(ContentProviderOperation.newUpdate(ContactsContract.AggregationExceptions.CONTENT_URI)
                    .withValue(ContactsContract.AggregationExceptions.TYPE, ContactsContract.AggregationExceptions.TYPE_KEEP_TOGETHER)
                    .withValue(ContactsContract.AggregationExceptions.RAW_CONTACT_ID1, tum[i])
                    .withValue(ContactsContract.AggregationExceptions.RAW_CONTACT_ID2, tum[j]).build())
            c.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            android.util.Log.i("Yinelenen", "birleştirildi ${g.ad} ${tum.size} kart")
            true
        }
    } catch (e: Exception) { android.util.Log.w("Yinelenen", "birleştirilemedi", e); false }
}

// ---------------------------------------------------------------- 1.26: TELEFONUN AYAR SAYFALARI
object TelAyar {
    /** Operatörün arama ayarları (yönlendirme, bekleyen arama, Wi-Fi araması) */
    fun aramaAyarlari(c: Context, hat: Hat?): Boolean {
        val denenecek = listOfNotNull(
            Intent("android.telecom.action.SHOW_CALL_SETTINGS").apply { hat?.let { putExtra("android.telecom.extra.PHONE_ACCOUNT_HANDLE", it.handle) } },
            Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)
        )
        return denenecek.any { ac(c, it) }
    }
    fun wifiArama(c: Context, hat: Hat?): Boolean =
        ac(c, Intent("android.settings.WIFI_CALLING_SETTINGS")) || aramaAyarlari(c, hat)
    fun erisilebilirlik(c: Context): Boolean =
        ac(c, Intent("android.telecom.action.SHOW_CALL_ACCESSIBILITY_SETTINGS")) || ac(c, Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
    fun zilSecici(baslik: String, mevcut: String?): Intent = Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
        .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_RINGTONE)
        .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, baslik)
        .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
        .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, mevcut?.let { Uri.parse(it) } ?: android.provider.Settings.System.DEFAULT_RINGTONE_URI)
    fun zilAdi(c: Context, uri: String?): String = try {
        if (uri == null) "Telefonun zil sesi" else android.media.RingtoneManager.getRingtone(c, Uri.parse(uri))?.getTitle(c) ?: "Zil sesi"
    } catch (_: Exception) { "Zil sesi" }
    private fun ac(c: Context, i: Intent): Boolean = try {
        if (c !is android.app.Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        c.startActivity(i); true
    } catch (_: Exception) { false }
}

// ---------------------------------------------------------------- 1.26: YÜKSELEN ZİL SESİ
/** Zil telefonun kendi zil sesiyle çalar; biz yalnız zil sesi seviyesini kısıktan başlatıp ayarlı seviyeye çıkarırız. */
object YukselenZil {
    private var eski = -1
    private var is_: Thread? = null
    fun baslat(c: Context) {
        if (!Depo.yukselenZil || eski >= 0) return
        try {
            val am = c.getSystemService(android.media.AudioManager::class.java)
            if (am.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL) return
            val hedef = am.getStreamVolume(android.media.AudioManager.STREAM_RING)
            val enCok = am.getStreamMaxVolume(android.media.AudioManager.STREAM_RING)
            if (hedef <= 1) return
            eski = hedef
            // başlangıçta düşükse ayarlı seviyenin biraz üzerine çıkar
            val son = if (hedef < enCok / 3) (hedef + 1).coerceAtMost(enCok) else hedef
            am.setStreamVolume(android.media.AudioManager.STREAM_RING, 1, 0)
            is_ = Thread {
                try {
                    var v = 1
                    while (v < son && eski >= 0) { Thread.sleep(1400); v++; if (eski >= 0) am.setStreamVolume(android.media.AudioManager.STREAM_RING, v, 0) }
                } catch (_: InterruptedException) {}
            }.also { it.start() }
            android.util.Log.i("YukselenZil", "başladı 1→$son")
        } catch (e: Exception) { eski = -1; android.util.Log.w("YukselenZil", "başlamadı", e) }
    }
    fun bitir(c: Context) {
        val v = eski; if (v < 0) return
        eski = -1; is_?.interrupt(); is_ = null
        try { c.getSystemService(android.media.AudioManager::class.java).setStreamVolume(android.media.AudioManager.STREAM_RING, v, 0); android.util.Log.i("YukselenZil", "geri $v") } catch (_: Exception) {}
    }
}

/** Telefonun SIM'lere göre zil sesleri (Honor'da SIM 2 için ayrı ayar var) */
fun zilSesleriYazi(c: Context, simSayisi: Int): List<String> = try {
    val r1 = android.media.RingtoneManager.getActualDefaultRingtoneUri(c, android.media.RingtoneManager.TYPE_RINGTONE)?.toString()
    val r2 = android.provider.Settings.System.getString(c.contentResolver, "ringtone2")
    if (simSayisi > 1) listOf("SIM 1: " + TelAyar.zilAdi(c, r1), "SIM 2: " + TelAyar.zilAdi(c, r2 ?: r1)) else listOf(TelAyar.zilAdi(c, r1))
} catch (_: Exception) { listOf("Telefonun zil sesi") }

// ---------------------------------------------------------------- 1.27: NUMARAYA BASILI TUTUNCA KOPYALA
/** Numara gösteren yazıya basılı tutunca telefon titrer ve numara kopyalanır (İbrahim 1.26'da istedi). */
@Composable
fun Modifier.numaraKopyala(numara: String?): Modifier {
    val n = numara?.takeIf { it.isNotBlank() } ?: return this
    val c = androidx.compose.ui.platform.LocalContext.current
    val h = androidx.compose.ui.platform.LocalHapticFeedback.current
    return this.then(Modifier.androidx_pointer(n) { h.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); numaraPanoya(c, n) })
}

private fun Modifier.androidx_pointer(anahtar: String, uzun: () -> Unit): Modifier =
    this.then(Modifier.pointerInput(anahtar) { detectTapGestures(onLongPress = { uzun() }) })
        .semantics { onLongClick(label = "Numarayı kopyala") { uzun(); true } }

fun numaraPanoya(c: Context, numara: String) {
    try {
        c.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("numara", numara))
        // Android 13 ve sonrası panoya kopyalanınca kendisi küçük bir bildirim gösterir
        if (Build.VERSION.SDK_INT < 33) android.widget.Toast.makeText(c, "Numara kopyalandı", android.widget.Toast.LENGTH_SHORT).show()
        android.util.Log.i("NumaraKopyala", "kopyalandı")
    } catch (_: Exception) {}
}
