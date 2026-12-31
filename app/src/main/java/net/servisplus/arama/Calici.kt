package net.servisplus.arama

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Görüşmede kayıtlı sesi karşı tarafa çalar.
 * Android uygulamalara hattın içine ses vermeye izin vermediği için: hoparlör açılır, ses en yükseğe alınır,
 * kayıt çalar ve mikrofon onu karşıya taşır. Bitince her şey eski haline döner.
 */
object Calici {
    data class Calan(val id: String?, val ad: String, val pozMs: Long, val sureMs: Long)

    val calan = MutableStateFlow<Calan?>(null)
    private val alan = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mp: MediaPlayer? = null
    private var takip: Job? = null
    private var eskiSes = -1
    private var hoparloruBizActik = false
    private var akis = AudioManager.STREAM_VOICE_CALL

    /** durdur() her çağrıldığında artar: hazırlanırken durdurulan ses sonradan çalmaya başlamasın. */
    @Volatile private var nesil = 0

    fun cal(c: Context, ses: Ses, numara: String?, zincir: Boolean = false, sonra: (() -> Unit)? = null) {
        val benim = ++nesil
        alan.launch {
            var dosya = Depo.sesDosyasi(ses.dosya)
            val metin = ses.metin
            if (metin != null && metin.contains("{ad}")) {
                val ad = Veri.adBul(c, numara)
                if (ad != null) {
                    val gecici = File(c.cacheDir, "kisisel.wav")
                    val ok = withTimeoutOrNull(6000) { Tts.olustur(c, metin.replace("{ad}", ilkAd(ad)), ses.sesHiz, ses.muzik, ses.muzikDosya, ses.muzikSeviye, gecici) }
                    if (ok != null && gecici.length() > 1000) dosya = gecici
                }
            }
            if (benim != nesil) return@launch
            dosyaCal(c, dosya, ses.id, ses.ad, numara, zincir, sonra)
        }
    }

    private class Son(val f: File, val id: String?, val ad: String, val numara: String?, val zincir: Boolean, val sonra: (() -> Unit)?)
    private var son: Son? = null

    /** Görüşmede "karşı taraf duymuyor" denince sıradaki ses yoluna geçer ve çalan sesi baştan yeniden çalar. */
    fun yoluDegistir(c: Context): String {
        val l = Depo.sesYollari
        val yeni = l[(l.indexOf(Depo.sesYolu) + 1).mod(l.size)]
        val calarken = mp != null
        if (calarken) geriAl(c)
        Depo.sesYolu = yeni
        val s = son
        if (calarken && s != null) dosyaCal(c, s.f, s.id, s.ad, s.numara, s.zincir, s.sonra)
        Telesekreter.olay("Ses yolu değişti: " + Depo.sesYoluAdi(yeni))
        return yeni
    }

    private fun ilkAd(ad: String) = ad.trim().split(" ").firstOrNull() ?: ad

    fun dosyaCal(c: Context, f: File, id: String?, ad: String, numara: String?, zincir: Boolean = false, sonra: (() -> Unit)? = null) {
        durdur(c, geriAl = false)
        hazirla(c)
        val oyuncu = MediaPlayer()
        try {
            val yol = Depo.sesYolu
            oyuncu.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(when (yol) {
                        "medya" -> AudioAttributes.USAGE_MEDIA
                        "alarm" -> AudioAttributes.USAGE_ALARM
                        "zil" -> AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                        else -> AudioAttributes.USAGE_VOICE_COMMUNICATION
                    })
                    .setContentType(if (yol == "arama") AudioAttributes.CONTENT_TYPE_SPEECH else AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            son = Son(f, id, ad, numara, zincir, sonra)
            oyuncu.setDataSource(f.path)
            oyuncu.prepare()
            oyuncu.setOnCompletionListener {
                birak()
                if (!zincir) geriAl(c)
                sonra?.invoke()
            }
            oyuncu.start()
        } catch (e: Exception) {
            android.util.Log.w("Calici", "Ses calinamadi: " + f.name + " " + f.length(), e)
            Telesekreter.olay("\"$ad\" çalınamadı · ses dosyası açılmadı")
            oyuncu.release()
            if (!zincir) geriAl(c)
            sonra?.invoke()
            return
        }
        mp = oyuncu
        val sure = oyuncu.duration.toLong()
        calan.value = Calan(id, ad, 0, sure)
        takip = alan.launch {
            while (isActive) {
                val m = mp ?: break
                calan.value = Calan(id, ad, try { m.currentPosition.toLong() } catch (_: Exception) { 0 }, sure)
                delay(150)
            }
        }
        if (id != null) Depo.sesCalindi(id)
        if (numara != null) Depo.calmaIziEkle(numara, ad)
    }

    private fun hazirla(c: Context) {
        val am = c.getSystemService(AudioManager::class.java)
        akis = when (Depo.sesYolu) {
            "medya" -> AudioManager.STREAM_MUSIC
            "alarm" -> AudioManager.STREAM_ALARM
            "zil" -> AudioManager.STREAM_RING
            else -> AudioManager.STREAM_VOICE_CALL
        }
        if (Depo.hoparlorAc && !Cagri.hoparlorMu && Cagri.aramalar.value.isNotEmpty()) { Cagri.hoparlor(true); hoparloruBizActik = true }
        if (Depo.sesiYukselt && eskiSes < 0) {
            try { eskiSes = am.getStreamVolume(akis); am.setStreamVolume(akis, am.getStreamMaxVolume(akis), 0) } catch (_: Exception) {}
        }
        if (Cagri.sessizMi) Cagri.sessiz(false)
        // Telefonun gürültü bastırması hoparlörden gelen sesi de silebiliyor; çalarken kapatmayı dene (telefon kabul etmezse bir şey değişmez).
        if (eskiGurultu == null) try {
            eskiGurultu = am.getParameters("noise_suppression").substringAfter("=", "").ifBlank { "auto" }
            am.setParameters("noise_suppression=off")
        } catch (_: Exception) {}
        // Mikrofon açma isteği telefona biraz geç ulaşabilir: çalarken kapalı kalırsa ses karşıya hiç gitmez, o yüzden kontrol edip yeniden aç.
        alan.launch {
            for (deneme in 1..3) {
                delay(600)
                if (mp == null) return@launch
                if (Cagri.sessizMi) Cagri.sessiz(false) else break
            }
            delay(300)
            Telesekreter.olay("Ses çalıyor · yol ${Depo.sesYoluAdi()} · hoparlör ${if (Cagri.hoparlorMu) "açık" else "kapalı"} · mikrofon ${if (Cagri.sessizMi) "kapalı" else "açık"} · ses ${try { am.getStreamVolume(akis) } catch (_: Exception) { -1 }}/${try { am.getStreamMaxVolume(akis) } catch (_: Exception) { -1 }}")
        }
    }
    private var eskiGurultu: String? = null

    private fun birak() {
        takip?.cancel(); takip = null
        mp?.let { try { it.release() } catch (_: Exception) {} }
        mp = null
        calan.value = null
    }

    /** Sesi durdurur; geriAl true ise hoparlör ve ses seviyesi eski haline döner. */
    fun durdur(c: Context, geriAl: Boolean = true) {
        nesil++
        mp?.let { try { it.stop() } catch (_: Exception) {} }
        birak()
        if (geriAl) geriAl(c)
    }

    fun geriAl(c: Context) {
        val am = c.getSystemService(AudioManager::class.java)
        if (eskiSes >= 0) { try { am.setStreamVolume(akis, eskiSes, 0) } catch (_: Exception) {}; eskiSes = -1 }
        eskiGurultu?.let { try { am.setParameters("noise_suppression=$it") } catch (_: Exception) {} }; eskiGurultu = null
        if (hoparloruBizActik) {
            hoparloruBizActik = false
            val kayittaKalsin = Kayit.kaydediyor.value && Depo.kayitHoparlor
            if (!kayittaKalsin && Cagri.aramalar.value.isNotEmpty()) Cagri.hoparlor(false)
        }
    }
}
