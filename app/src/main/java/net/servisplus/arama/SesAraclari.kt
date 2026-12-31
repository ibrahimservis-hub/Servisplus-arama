package net.servisplus.arama

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

object SesAraclari {
    fun sure(f: File): Long = try {
        val r = MediaMetadataRetriever(); r.setDataSource(f.path)
        val s = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
        r.release(); s
    } catch (_: Exception) { 0 }

    /** Seçilen dosyayı uygulama klasörüne kopyalar. */
    fun ice(c: Context, uri: Uri): File? = try {
        val ad = c.contentResolver.getType(uri) ?: ""
        val uz = when { ad.contains("mpeg") -> "mp3"; ad.contains("wav") -> "wav"; ad.contains("ogg") -> "ogg"; ad.contains("aac") -> "aac"; else -> "m4a" }
        val f = Depo.yeniSesDosyasi(uz)
        c.contentResolver.openInputStream(uri)?.use { g -> f.outputStream().use { g.copyTo(it) } }
        if (f.length() > 0) f else null
    } catch (_: Exception) { null }

    fun sureYazi(ms: Long): String {
        val s = ms / 1000
        return "%d:%02d".format(s / 60, s % 60)
    }
}

/** Uygulama içinde kendi sesinle kayıt (karşılama hazırlamak için). */
object SesKaydedici {
    private var mr: MediaRecorder? = null
    private var dosya: File? = null
    private var izle: Job? = null
    private val alan = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val seviye = MutableStateFlow(0f)
    val sureMs = MutableStateFlow(0L)
    val calisiyor = MutableStateFlow(false)

    @Suppress("DEPRECATION")
    fun basla(c: Context): Boolean {
        val f = Depo.yeniSesDosyasi("m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100); r.setAudioEncodingBitRate(128000)
            r.setOutputFile(f.path)
            r.prepare(); r.start()
            mr = r; dosya = f; calisiyor.value = true
            val bas = System.currentTimeMillis()
            izle = alan.launch {
                while (isActive) {
                    seviye.value = ((mr?.maxAmplitude ?: 0) / 20000f).coerceIn(0f, 1f)
                    sureMs.value = System.currentTimeMillis() - bas
                    delay(80)
                }
            }
            true
        } catch (_: Exception) { r.release(); false }
    }

    fun bitir(): File? {
        izle?.cancel(); izle = null
        val r = mr; mr = null; calisiyor.value = false; seviye.value = 0f
        return try { r?.stop(); r?.release(); dosya } catch (_: Exception) { r?.release(); dosya?.delete(); null }
    }

    fun iptal() { bitir()?.delete() }
}

/** Uygulama içinde dinleme (görüşme dışında). */
object Onizleme {
    data class Durum(val anahtar: String, val pozMs: Long, val sureMs: Long)
    val durum = MutableStateFlow<Durum?>(null)
    private var mp: MediaPlayer? = null
    private var izle: Job? = null
    private val alan = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun cal(f: File, anahtar: String) {
        if (durum.value?.anahtar == anahtar) { durdur(); return }
        durdur()
        val m = MediaPlayer()
        try {
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            m.setDataSource(f.path); m.prepare()
            m.setOnCompletionListener { durdur() }
            m.start()
        } catch (_: Exception) { m.release(); return }
        mp = m
        izle = alan.launch {
            while (isActive) {
                val x = mp ?: break
                durum.value = Durum(anahtar, x.currentPosition.toLong(), x.duration.toLong())
                delay(120)
            }
        }
    }

    fun durdur() {
        izle?.cancel(); izle = null
        mp?.let { try { it.stop() } catch (_: Exception) {}; it.release() }
        mp = null; durum.value = null
    }
}
