package net.servisplus.arama

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File

/** Kullanıcının seçtiği müzik dosyasını çözüp ham sese çevirir (fon müziği için). */
object Kod {
    fun coz(yol: String, hedefOran: Int, boy: Int): FloatArray? = try {
        val ex = MediaExtractor()
        ex.setDataSource(yol)
        var iz = -1
        for (i in 0 until ex.trackCount) if (ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) { iz = i; break }
        if (iz < 0) { ex.release(); null } else {
            ex.selectTrack(iz)
            val bicim = ex.getTrackFormat(iz)
            val dc = MediaCodec.createDecoderByType(bicim.getString(MediaFormat.KEY_MIME)!!)
            dc.configure(bicim, null, null, 0)
            dc.start()
            var oran = bicim.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var kanal = bicim.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val ham = ArrayList<Float>()
            val bilgi = MediaCodec.BufferInfo()
            var girisBitti = false; var bitti = false
            val sinir = hedefOran.toLong() * 300
            while (!bitti && ham.size < sinir * 2) {
                if (!girisBitti) {
                    val gi = dc.dequeueInputBuffer(10000)
                    if (gi >= 0) {
                        val tb = dc.getInputBuffer(gi)!!
                        val n = ex.readSampleData(tb, 0)
                        if (n < 0) { dc.queueInputBuffer(gi, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); girisBitti = true }
                        else { dc.queueInputBuffer(gi, 0, n, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val ci = dc.dequeueOutputBuffer(bilgi, 10000)
                if (ci == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val f = dc.outputFormat
                    oran = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); kanal = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else if (ci >= 0) {
                    val ob = dc.getOutputBuffer(ci)!!
                    ob.position(bilgi.offset); ob.limit(bilgi.offset + bilgi.size)
                    val sb = ob.order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    val ornek = ShortArray(sb.remaining()); sb.get(ornek)
                    var k = 0
                    while (k + kanal <= ornek.size) {
                        var t = 0f
                        for (ch in 0 until kanal) t += ornek[k + ch]
                        ham.add(t / kanal / 32768f); k += kanal
                    }
                    dc.releaseOutputBuffer(ci, false)
                    if (bilgi.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) bitti = true
                }
            }
            dc.stop(); dc.release(); ex.release()
            if (ham.isEmpty()) null else {
                // Hedef örnekleme hızına çevir, gerekirse başa sararak doldur
                val d = FloatArray(boy)
                val oranK = oran.toDouble() / hedefOran
                var tepe = 0f
                for (i in 0 until boy) {
                    val kaynak = (i * oranK) % ham.size
                    val a = kaynak.toInt(); val b = (a + 1) % ham.size
                    val f = (kaynak - a).toFloat()
                    d[i] = ham[a] * (1 - f) + ham[b] * f
                    tepe = maxOf(tepe, kotlin.math.abs(d[i]))
                }
                if (tepe > 0) for (i in d.indices) d[i] = d[i] / tepe * 0.9f
                d
            }
        }
    } catch (_: Exception) { null }
}
