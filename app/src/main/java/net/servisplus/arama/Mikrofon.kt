package net.servisplus.arama

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlin.math.sqrt

/**
 * Görüşme sırasında mikrofonu dinler. Arayanın tuş sesi hoparlörden çıkınca mikrofon onu duyar,
 * burada tanınır. Görüşme kaydı da aynı akıştan yazılır.
 */
object Mikrofon {
    private const val HIZ = 16000
    private const val BLOK = 320
    @Volatile private var dtmfGeri: ((Char) -> Unit)? = null
    @Volatile private var yazici: WavYazici? = null
    private var kayit: AudioRecord? = null
    private var is_: Thread? = null
    @Volatile private var calis = false
    /** Android mikrofonu sessize aldıysa (erişilebilirlik izni yoksa) true olur. */
    val sessiz = MutableStateFlow(false)
    val seviye = MutableStateFlow(0f)

    @Synchronized fun dtmfDinle(c: Context, geri: ((Char) -> Unit)?) { dtmfGeri = geri; guncelle(c) }
    /** Kayıtta denenecek ses kaynakları sırayla; sessiz gelen kaynak atlanır. */
    private var kaynaklar: List<Int> = listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION)
    private var kaynakSira = 0
    @Volatile var aktifKaynak = -1; private set
    /** Bu kayıtta sessiz (boş) gelip atlanan kaynaklar. */
    val atlananlar = mutableListOf<Int>()
    private val ana = android.os.Handler(android.os.Looper.getMainLooper())

    @Synchronized fun kayitBasla(c: Context, f: File, liste: List<Int> = listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION)) {
        kaynaklar = liste; kaynakSira = 0; atlananlar.clear()
        yazici = WavYazici(f, HIZ)
        // Dinleme başka kaynakla açıksa kayıt kaynağıyla yeniden başlat
        if (calis && aktifKaynak != liste.first()) durdur()
        guncelle(c)
    }
    @Synchronized fun kayitBitir(c: Context): Long {
        val y = yazici ?: return 0
        yazici = null
        val ms = try { y.kapat() } catch (_: Exception) { 0L }
        kaynaklar = listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION); kaynakSira = 0
        if (calis && aktifKaynak != MediaRecorder.AudioSource.VOICE_RECOGNITION) durdur()
        guncelle(c)
        return ms
    }

    @Synchronized private fun sonrakiKaynak(c: Context) {
        if (yazici == null || kaynakSira >= kaynaklar.size - 1) return
        atlananlar.add(kaynaklar[kaynakSira]); kaynakSira++
        durdur(); guncelle(c)
    }

    private fun guncelle(c: Context) {
        if (dtmfGeri != null || yazici != null) baslat(c) else durdur()
    }

    @SuppressLint("MissingPermission")
    private fun baslat(c: Context) {
        if (calis) return
        if (c.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        val min = AudioRecord.getMinBufferSize(HIZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        var ar: AudioRecord? = null
        var kaynak = MediaRecorder.AudioSource.VOICE_RECOGNITION
        while (ar == null) {
            kaynak = if (yazici != null) kaynaklar[kaynakSira] else MediaRecorder.AudioSource.VOICE_RECOGNITION
            val a = try { AudioRecord(kaynak, HIZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, BLOK * 20)) } catch (_: Exception) { null }
            val ok = a != null && a.state == AudioRecord.STATE_INITIALIZED && try { a.startRecording(); a.recordingState == AudioRecord.RECORDSTATE_RECORDING } catch (_: Exception) { false }
            if (ok) ar = a else {
                a?.release()
                // Bu kaynak açılmadı (Android izin vermedi): sıradakine geç
                if (yazici != null && kaynakSira < kaynaklar.size - 1) { atlananlar.add(kaynak); kaynakSira++ } else return
            }
        }
        val ar1 = ar!!
        kayit = ar1; calis = true; aktifKaynak = kaynak
        val kayitKaynagi = yazici != null && kaynakSira < kaynaklar.size - 1
        is_ = Thread {
            val ar = ar1
            var basBlok = 0; var hepSifir = true
            val tampon = ShortArray(BLOK)
            val dtmf = Dtmf(HIZ, BLOK)
            var sifirBlok = 0
            while (calis) {
                val n = try { ar.read(tampon, 0, BLOK) } catch (_: Exception) { -1 }
                if (n <= 0) { if (n < 0) break else continue }
                var t = 0.0; var sifir = true
                for (i in 0 until n) { val v = tampon[i].toDouble(); t += v * v; if (tampon[i].toInt() != 0) sifir = false }
                seviye.value = (sqrt(t / n) / 6000.0).coerceIn(0.0, 1.0).toFloat()
                sifirBlok = if (sifir) sifirBlok + 1 else 0
                sessiz.value = sifirBlok > 50
                // Kayıt kaynağı ilk 1,5 saniye hiç ses vermezse (Android sessize almış) sıradaki kaynağa geç
                if (kayitKaynagi && basBlok < 75) {
                    basBlok++; if (!sifir) hepSifir = false
                    if (basBlok == 75 && hepSifir) { ana.post { sonrakiKaynak(c) }; break }
                }
                yazici?.let { try { it.yaz(tampon, n) } catch (_: Exception) {} }
                val g = dtmfGeri
                if (g != null && n == BLOK) dtmf.isle(tampon)?.let { g(it) }
            }
        }.apply { name = "mikrofon"; start() }
    }

    private fun durdur() {
        calis = false
        try { is_?.join(300) } catch (_: Exception) {}
        is_ = null
        kayit?.let { try { it.stop() } catch (_: Exception) {}; it.release() }
        kayit = null
        seviye.value = 0f
    }
}

/** Goertzel yöntemiyle tuş sesi (DTMF) tanıma. */
class Dtmf(private val hiz: Int, private val n: Int) {
    private val alt = doubleArrayOf(697.0, 770.0, 852.0, 941.0)
    private val ust = doubleArrayOf(1209.0, 1336.0, 1477.0, 1633.0)
    private val tablo = arrayOf(charArrayOf('1', '2', '3', 'A'), charArrayOf('4', '5', '6', 'B'), charArrayOf('7', '8', '9', 'C'), charArrayOf('*', '0', '#', 'D'))
    private val katAlt = alt.map { 2 * Math.cos(2 * Math.PI * it / hiz) }
    private val katUst = ust.map { 2 * Math.cos(2 * Math.PI * it / hiz) }
    private var onceki: Char? = null
    private var ayni = 0
    private var verildi = false

    private fun guc(x: ShortArray, k: Double): Double {
        var s1 = 0.0; var s2 = 0.0
        for (i in 0 until n) { val s = x[i] + k * s1 - s2; s2 = s1; s1 = s }
        return s1 * s1 + s2 * s2 - k * s1 * s2
    }

    fun isle(x: ShortArray): Char? {
        var e = 0.0
        for (i in 0 until n) e += x[i].toDouble() * x[i]
        val bulunan: Char? = if (e / n < 200.0 * 200.0) null else {
            val pa = katAlt.map { guc(x, it) / (n * e) }
            val pu = katUst.map { guc(x, it) / (n * e) }
            val ia = pa.indices.maxBy { pa[it] }; val iu = pu.indices.maxBy { pu[it] }
            val a = pa[ia]; val u = pu[iu]
            val altBaskin = pa.filterIndexed { i, _ -> i != ia }.all { it * 4 < a }
            val ustBaskin = pu.filterIndexed { i, _ -> i != iu }.all { it * 4 < u }
            val oran = if (a > u) a / u else u / a
            if (a > 0.06 && u > 0.06 && altBaskin && ustBaskin && oran < 8) tablo[ia][iu] else null
        }
        if (bulunan == null) { onceki = null; ayni = 0; verildi = false; return null }
        if (bulunan == onceki) ayni++ else { onceki = bulunan; ayni = 1; verildi = false }
        if (ayni >= 2 && !verildi) { verildi = true; return bulunan }
        return null
    }
}
