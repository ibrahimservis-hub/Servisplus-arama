package net.servisplus.arama

import android.content.Context
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow

/** Sürmekte olan aramalar ve onlara uygulanan komutlar. */
object Cagri {
    var servis: AramaServisi? = null
    val aramalar = MutableStateFlow<List<Call>>(emptyList())
    val sesDurumu = MutableStateFlow<CallAudioState?>(null)
    /** Arama durumları değiştikçe artar. */
    val tik = MutableStateFlow(0)
    /** Arama açıldığı an (ekranda süre için). */
    val baslangic = HashMap<Call, Long>()

    fun ekle(c: Call) { aramalar.value = aramalar.value + c; tikla() }
    fun cikar(c: Call) { aramalar.value = aramalar.value - c; baslangic.remove(c); tikla() }
    fun tikla() { tik.value = tik.value + 1 }

    @Suppress("DEPRECATION")
    fun durum(c: Call): Int = if (Build.VERSION.SDK_INT >= 31) c.details.state else c.state

    fun numara(c: Call): String? = c.details?.handle?.schemeSpecificPart?.ifBlank { null }

    fun calan(): Call? = aramalar.value.firstOrNull { durum(it) == Call.STATE_RINGING }
    fun aktif(): Call? = aramalar.value.firstOrNull { durum(it) == Call.STATE_ACTIVE }
        ?: aramalar.value.firstOrNull { durum(it) in listOf(Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_HOLDING, Call.STATE_PULLING_CALL) }
    fun ekrandaki(): Call? = calan() ?: aktif() ?: aramalar.value.firstOrNull { durum(it) != Call.STATE_DISCONNECTED }

    fun hatSirasi(ctx: Context, c: Call): Int = Veri.hatSirasi(ctx, c.details?.accountHandle?.id)

    fun cevapla(c: Call) { try { c.answer(VideoProfile.STATE_AUDIO_ONLY) } catch (_: Exception) {} }
    fun reddet(c: Call) { try { c.reject(false, null) } catch (_: Exception) {} }
    fun mesajlaReddet(c: Call, mesaj: String) { try { c.reject(true, mesaj) } catch (_: Exception) { reddet(c) } }
    fun kapat(c: Call) { try { if (durum(c) == Call.STATE_RINGING) c.reject(false, null) else c.disconnect() } catch (_: Exception) {} }
    fun beklet(c: Call, evet: Boolean) { try { if (evet) c.hold() else c.unhold() } catch (_: Exception) {} }
    fun tusSesi(c: Call, ch: Char) { try { c.playDtmfTone(ch); c.stopDtmfTone() } catch (_: Exception) {} }

    @Suppress("DEPRECATION")
    fun sessiz(evet: Boolean) { try { servis?.setMuted(evet) } catch (_: Exception) {} }
    val sessizMi: Boolean get() = sesDurumu.value?.isMuted == true

    @Suppress("DEPRECATION")
    fun hoparlor(evet: Boolean) {
        try { servis?.setAudioRoute(if (evet) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE) } catch (_: Exception) {}
    }
    val hoparlorMu: Boolean get() = sesDurumu.value?.route == CallAudioState.ROUTE_SPEAKER
}
