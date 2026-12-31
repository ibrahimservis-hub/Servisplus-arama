package net.servisplus.arama

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Yazıyı telefonun kendi Türkçe sesiyle okur; istenirse arkasına fon müziği ekler. İnternet gerekmez. */
object Tts {
    private var tts: TextToSpeech? = null
    private var hazir: CompletableDeferred<Boolean>? = null
    private var hazirMi = false
    private val bekleyen = HashMap<String, CompletableDeferred<Boolean>>()
    var sonHata: String? = null
        private set

    private suspend fun baslat(c: Context): TextToSpeech? = withContext(Dispatchers.Main) {
        val mevcut = tts
        if (mevcut != null && hazirMi) return@withContext mevcut
        val d = CompletableDeferred<Boolean>()
        hazir = d
        var yeni: TextToSpeech? = null
        yeni = TextToSpeech(c.applicationContext) { durum ->
            val t = yeni
            if (durum == TextToSpeech.SUCCESS && t != null) {
                val r = t.setLanguage(Veri.tr)
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    sonHata = "Telefonda Türkçe ses paketi yok. Ayarlar > Metin okuma çıkışı bölümünden Türkçe sesi indirin."
                    d.complete(false)
                } else d.complete(true)
            } else { sonHata = "Telefonda metin okuma motoru bulunamadı."; d.complete(false) }
        }
        yeni.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { bekleyen.remove(utteranceId)?.complete(true) }
            @Deprecated("eski") override fun onError(utteranceId: String?) { bekleyen.remove(utteranceId)?.complete(false) }
            override fun onError(utteranceId: String?, errorCode: Int) { bekleyen.remove(utteranceId)?.complete(false) }
        })
        tts = yeni
        val ok = withTimeoutOrNull(8000) { d.await() } ?: false
        hazirMi = ok
        if (ok) yeni else null
    }

    suspend fun turkceSesler(c: Context): List<Voice> {
        val t = baslat(c) ?: return emptyList()
        return try { t.voices?.filter { it.locale.language == "tr" && !it.isNetworkConnectionRequired }?.sortedBy { it.name } ?: emptyList() } catch (_: Exception) { emptyList() }
    }

    suspend fun sentezle(c: Context, metin: String, hiz: Float, hedef: File): Boolean {
        val t = baslat(c) ?: return false
        val id = "u" + System.nanoTime()
        val d = CompletableDeferred<Boolean>()
        withContext(Dispatchers.Main) {
            bekleyen[id] = d
            t.setSpeechRate(hiz)
            Depo.ttsSes?.let { ad -> t.voices?.firstOrNull { it.name == ad }?.let { v -> t.voice = v } }
            val r = t.synthesizeToFile(metin, Bundle(), hedef, id)
            if (r != TextToSpeech.SUCCESS) { bekleyen.remove(id); d.complete(false) }
        }
        return (withTimeoutOrNull(30000) { d.await() } ?: false) && hedef.length() > 100
    }

    /** Konuşmayı üretir, müzikle karıştırır, WAV olarak yazar. Süreyi (ms) ya da hata varsa null döner. */
    suspend fun olustur(c: Context, metin: String, hiz: Float, muzik: String, muzikDosya: String?, seviye: Float, hedef: File): Long? {
        val gecici = File(c.cacheDir, "tts_" + System.nanoTime() + ".wav")
        if (!sentezle(c, metin, hiz, gecici)) return null
        return withContext(Dispatchers.Default) {
            val (konusma, oran) = Wav.oku(gecici)
            gecici.delete()
            if (konusma.isEmpty()) return@withContext null
            if (muzik == "yok") { Wav.yaz(hedef, konusma, oran); return@withContext konusma.size * 1000L / oran }
            val giris = 2 * oran
            val kuyruk = (oran * 1.8).toInt()
            val boy = giris + konusma.size + kuyruk
            val fon: FloatArray = when (muzik) {
                "akustik" -> Muzik.akustik(oran, boy)
                "dosya" -> muzikDosya?.let { Kod.coz(it, oran, boy) } ?: Muzik.piyano(oran, boy)
                else -> Muzik.piyano(oran, boy)
            }
            val cikis = ShortArray(boy)
            val girisSon = (oran * 0.4).toInt()
            for (i in 0 until boy) {
                var zarf = 1f
                if (i < girisSon) zarf = i / girisSon.toFloat()
                if (i > boy - kuyruk) zarf = (boy - i) / kuyruk.toFloat()
                val k = i - giris
                val s = if (k in konusma.indices) konusma[k].toFloat() else 0f
                val m = fon[i] * 32767f * seviye * zarf * (if (k in konusma.indices) 0.8f else 1.4f)
                cikis[i] = (s + m).toInt().coerceIn(-32767, 32767).toShort()
            }
            Wav.yaz(hedef, cikis, oran)
            boy * 1000L / oran
        }
    }
}

/** Uygulamanın kendi ürettiği telifsiz fon müzikleri. */
object Muzik {
    private val akorlar = listOf(
        floatArrayOf(261.63f, 329.63f, 392.00f, 493.88f),
        floatArrayOf(220.00f, 261.63f, 329.63f, 392.00f),
        floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f),
        floatArrayOf(196.00f, 246.94f, 293.66f, 329.63f)
    )

    private fun nota(d: FloatArray, oran: Int, bas: Int, frek: Float, guc: Float, sonum: Float, uzunluk: Int) {
        val atak = oran / 200
        for (i in 0 until uzunluk) {
            val k = bas + i
            if (k >= d.size) break
            val t = i / oran.toFloat()
            val z = (if (i < atak) i / atak.toFloat() else 1f) * exp(-t * sonum)
            val w = 2 * PI * frek * t
            d[k] += (guc * z * (sin(w) + 0.45 * sin(2 * w) + 0.18 * sin(3 * w) + 0.06 * sin(4 * w))).toFloat()
        }
    }

    private fun normalle(d: FloatArray, tepe: Float): FloatArray {
        val m = d.maxOfOrNull { kotlin.math.abs(it) } ?: 0f
        if (m > 0) for (i in d.indices) d[i] = d[i] / m * tepe
        return d
    }

    /** Kurumsal piyano: dört akorlu yumuşak arpej. */
    fun piyano(oran: Int, boy: Int): FloatArray {
        val d = FloatArray(boy)
        val adim = (oran * 0.25).toInt()
        var i = 0; var n = 0
        val sira = intArrayOf(0, 1, 2, 3, 2, 1, 2, 3)
        while (i < boy) {
            val akor = akorlar[(n / 8) % akorlar.size]
            if (n % 8 == 0) nota(d, oran, i, akor[0] / 2, 0.55f, 1.2f, oran * 3)
            nota(d, oran, i, akor[sira[n % 8]], 0.35f, 3.2f, oran * 2)
            i += adim; n++
        }
        return normalle(d, 0.9f)
    }

    /** Sakin akustik: daha yavaş, daha yumuşak tonlar ve hafif bir zemin. */
    fun akustik(oran: Int, boy: Int): FloatArray {
        val d = FloatArray(boy)
        val adim = (oran * 0.5).toInt()
        var i = 0; var n = 0
        val sira = intArrayOf(0, 2, 1, 3)
        while (i < boy) {
            val akor = akorlar[(n / 4) % akorlar.size]
            if (n % 4 == 0) for (f in akor) nota(d, oran, i, f / 2, 0.12f, 0.6f, oran * 2)
            nota(d, oran, i, akor[sira[n % 4]] * 2, 0.22f, 2.2f, oran * 2)
            i += adim; n++
        }
        return normalle(d, 0.9f)
    }
}
