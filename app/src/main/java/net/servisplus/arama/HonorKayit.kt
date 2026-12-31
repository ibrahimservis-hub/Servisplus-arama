package net.servisplus.arama

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.provider.MediaStore
import android.util.Log
import java.io.File

/**
 * Honor telefonlarda arama kaydını telefonun kendi kayıt servisi yapar (iki tarafın sesi de girer).
 * Bu servis Honor'un sistem uygulamasında durur; biz yalnızca ona "kaydı başlat/durdur" deriz.
 * Servis üçüncü taraf uygulamalara izin vermezse bağlantı reddedilir; o zaman mikrofon yöntemine geçilir.
 */
object HonorKayit {
    private const val PAKET = "com.hihonor.phone.recorder"
    private const val SINIF = "com.android.phone.recorder.RecorderServer"
    private const val EYLEM = "com.android.phone.action.voiceRecoderService"
    private const val ARAYUZ = "com.android.phone.recorder.IRecordService"
    private const val KOD_KAYIT = 1          // voiceRecord(ad, numara): kaydı aç/kapat
    private const val KOD_KAYITTA_MI = 5     // isRecording()

    private var baglayici: IBinder? = null
    private var baglanti: ServiceConnection? = null
    private val h = Handler(Looper.getMainLooper())
    var sonHata: String? = null; private set

    fun varMi(c: Context): Boolean = try { c.packageManager.getPackageInfo(PAKET, 0); true } catch (_: Exception) { false }

    private fun baglan(c: Context, sonra: (IBinder?) -> Unit) {
        baglayici?.let { if (it.isBinderAlive) { sonra(it); return } }
        val i = Intent(EYLEM).setClassName(PAKET, SINIF)
        var verildi = false
        val b = object : ServiceConnection {
            override fun onServiceConnected(n: ComponentName?, s: IBinder?) { baglayici = s; if (!verildi) { verildi = true; sonra(s) } }
            override fun onServiceDisconnected(n: ComponentName?) { baglayici = null }
        }
        val ok = try { c.applicationContext.bindService(i, b, Context.BIND_AUTO_CREATE) }
            catch (e: SecurityException) { sonHata = "Honor kayıt servisi bu uygulamaya izin vermedi"; false }
            catch (e: Exception) { sonHata = "Honor kayıt servisine bağlanılamadı"; false }
        if (!ok) { if (sonHata == null) sonHata = "Honor kayıt servisi bulunamadı"; sonra(null); return }
        baglanti = b
        h.postDelayed({ if (!verildi) { verildi = true; sonHata = "Honor kayıt servisi yanıt vermedi"; sonra(null) } }, 3000)
    }

    private fun kayit(b: IBinder, ad: String, numara: String): Boolean {
        val v = Parcel.obtain(); val y = Parcel.obtain()
        return try {
            v.writeInterfaceToken(ARAYUZ); v.writeString(ad); v.writeString(numara)
            b.transact(KOD_KAYIT, v, y, 0); y.readException(); true
        } catch (e: Exception) { Log.w("HonorKayit", "kayıt komutu", e); sonHata = "Honor kayıt servisi komutu reddetti"; false }
        finally { v.recycle(); y.recycle() }
    }

    private fun kayittaMi(b: IBinder): Boolean {
        val v = Parcel.obtain(); val y = Parcel.obtain()
        return try {
            v.writeInterfaceToken(ARAYUZ); b.transact(KOD_KAYITTA_MI, v, y, 0); y.readException(); y.readInt() != 0
        } catch (e: Exception) { false } finally { v.recycle(); y.recycle() }
    }

    /** Kaydı başlatır; 2 sn sonra gerçekten kaydediyor mu diye bakar ve sonucu verir. */
    fun basla(c: Context, ad: String?, numara: String?, sonuc: (Boolean) -> Unit) {
        sonHata = null
        baglan(c) { b ->
            if (b == null) { sonuc(false); return@baglan }
            if (kayittaMi(b)) { sonuc(true); return@baglan }
            if (!kayit(b, ad ?: "", numara ?: "")) { sonuc(false); return@baglan }
            h.postDelayed({
                val ok = kayittaMi(b)
                if (!ok && sonHata == null) sonHata = "Honor kayıt servisi kayda başlamadı"
                sonuc(ok)
            }, 2000)
        }
    }

    fun durdur(c: Context, ad: String?, numara: String?) {
        val b = baglayici ?: return
        if (kayittaMi(b)) kayit(b, ad ?: "", numara ?: "")
    }

    fun birak(c: Context) {
        baglanti?.let { try { c.applicationContext.unbindService(it) } catch (_: Exception) {} }
        baglanti = null; baglayici = null
    }

    /**
     * Honor'un kaydettiği dosyayı bulup uygulamanın kayıt klasörüne kopyalar.
     * Görüşmenin başladığı andan sonra eklenen, yolunda "record" geçen ses dosyalarına bakar.
     */
    fun dosyayiAl(c: Context, baslangicMs: Long, hedefAd: String): Pair<File, Long>? {
        val sutunlar = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.DATE_ADDED,
            if (Build.VERSION.SDK_INT >= 29) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA)
        val secim = "${MediaStore.Audio.Media.DATE_ADDED} >= ?"
        val arg = arrayOf(((baslangicMs - 10_000) / 1000).toString())
        return try {
            c.contentResolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, sutunlar, secim, arg, "${MediaStore.Audio.Media.DATE_ADDED} DESC")?.use { cur ->
                while (cur.moveToNext()) {
                    val ad = cur.getString(1) ?: ""; val yol = cur.getString(3) ?: ""
                    if (!(yol + "/" + ad).lowercase().contains("record")) continue
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cur.getLong(0))
                    val uzanti = ad.substringAfterLast('.', "m4a")
                    val f = File(Depo.kayitKlasor, "$hedefAd.$uzanti")
                    c.contentResolver.openInputStream(uri)?.use { g -> f.outputStream().use { g.copyTo(it) } } ?: continue
                    val ms = try { MediaMetadataRetriever().run { setDataSource(f.path); val d = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L; release(); d } } catch (_: Exception) { 0L }
                    return f to ms
                }
                null
            }
        } catch (e: Exception) { Log.w("HonorKayit", "dosya", e); null }
    }
}
