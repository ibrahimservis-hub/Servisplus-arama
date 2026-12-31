package net.servisplus.arama

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

object Wav {
    /** 16 bit WAV okur, tek kanala indirir. */
    fun oku(f: File): Pair<ShortArray, Int> {
        val b = f.readBytes()
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        var kanal = 1; var hiz = 22050; var bit = 16
        var i = 12
        var veriBas = -1; var veriBoy = 0
        while (i + 8 <= b.size) {
            val ad = String(b, i, 4, Charsets.US_ASCII)
            val boy = bb.getInt(i + 4)
            if (ad == "fmt ") { kanal = bb.getShort(i + 10).toInt(); hiz = bb.getInt(i + 12); bit = bb.getShort(i + 22).toInt() }
            if (ad == "data") { veriBas = i + 8; veriBoy = if (boy <= 0 || i + 8 + boy > b.size) b.size - i - 8 else boy; break }
            i += 8 + boy + (boy and 1)
        }
        if (veriBas < 0 || bit != 16) return ShortArray(0) to hiz
        val ornek = veriBoy / 2 / kanal
        val cikis = ShortArray(ornek)
        for (k in 0 until ornek) {
            var t = 0
            for (ch in 0 until kanal) t += bb.getShort(veriBas + (k * kanal + ch) * 2).toInt()
            cikis[k] = (t / kanal).toShort()
        }
        return cikis to hiz
    }

    fun yaz(f: File, s: ShortArray, hiz: Int) {
        val y = WavYazici(f, hiz)
        y.yaz(s, s.size)
        y.kapat()
    }
}

class WavYazici(dosya: File, private val hiz: Int) {
    private val r = RandomAccessFile(dosya, "rw")
    private var boy = 0L
    init { r.setLength(0); r.write(ByteArray(44)) }

    @Synchronized fun yaz(s: ShortArray, n: Int) {
        val b = ByteArray(n * 2)
        for (i in 0 until n) { b[i * 2] = (s[i].toInt() and 0xff).toByte(); b[i * 2 + 1] = (s[i].toInt() shr 8).toByte() }
        r.write(b); boy += b.size
    }

    /** Dosyayı kapatır, süreyi milisaniye olarak verir. */
    @Synchronized fun kapat(): Long {
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()); h.putInt((36 + boy).toInt()); h.put("WAVE".toByteArray())
        h.put("fmt ".toByteArray()); h.putInt(16); h.putShort(1); h.putShort(1); h.putInt(hiz); h.putInt(hiz * 2); h.putShort(2); h.putShort(16)
        h.put("data".toByteArray()); h.putInt(boy.toInt())
        r.seek(0); r.write(h.array()); r.close()
        return boy / 2 * 1000 / hiz
    }
}

object WavSes {
    /**
     * Kaydın sesini yükseltir: en yüksek nokta kısıksa en fazla 4 kat büyütür.
     * Kulakta konuşurken karşı tarafın sesi mikrofona hafif geldiğinde dinlerken duyulsun diye.
     */
    fun normallestir(f: File) {
        try {
            RandomAccessFile(f, "rw").use { r ->
                if (r.length() <= 44) return
                val n = ((r.length() - 44) / 2).toInt()
                val b = ByteArray(n * 2); r.seek(44); r.readFully(b)
                var tepe = 1
                for (i in 0 until n) { val v = kotlin.math.abs(((b[i * 2 + 1].toInt() shl 8) or (b[i * 2].toInt() and 0xff)).toShort().toInt()); if (v > tepe) tepe = v }
                val kat = minOf(4.0, 30000.0 / tepe)
                if (kat < 1.2) return
                for (i in 0 until n) {
                    val v = ((b[i * 2 + 1].toInt() shl 8) or (b[i * 2].toInt() and 0xff)).toShort().toInt()
                    val y = (v * kat).toInt().coerceIn(-32768, 32767)
                    b[i * 2] = (y and 0xff).toByte(); b[i * 2 + 1] = (y shr 8).toByte()
                }
                r.seek(44); r.write(b)
            }
        } catch (_: Exception) {}
    }
}
