package net.servisplus.arama

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import java.text.Collator
import java.util.Locale

data class Hat(val sira: Int, val handle: PhoneAccountHandle, val ad: String, val telefonAdi: String = ad) {
    val anahtar: String get() = handle.id
    /** 1.26: Hat 1 yerine SIM 1 */
    val baslik: String get() = "SIM ${sira + 1}"
}

data class Kisi(val id: Long, val ad: String, val numara: String, val yildiz: Boolean, val kez: Int, val sabit: Int = 0)

data class AramaKaydi(val numara: String, val ad: String?, val tur: Int, val zaman: Long, val sure: Long, val hesap: String?) {
    val cevapsiz get() = tur == CallLog.Calls.MISSED_TYPE || tur == CallLog.Calls.REJECTED_TYPE
    val giden get() = tur == CallLog.Calls.OUTGOING_TYPE
    val engellendi get() = tur == CallLog.Calls.BLOCKED_TYPE
}

object Veri {
    val tr: Locale = Locale("tr", "TR")
    private val siralayici: Collator = Collator.getInstance(tr)

    @SuppressLint("MissingPermission")
    fun hatlar(c: Context): List<Hat> = try {
        val tm = c.getSystemService(TelecomManager::class.java)
        tm.callCapablePhoneAccounts.mapIndexed { i, h ->
            val tel = tm.getPhoneAccount(h)?.label?.toString()?.ifBlank { null } ?: "SIM ${i + 1}"
            Hat(i, h, (if (Depo.hazirMi()) Depo.simAdi(h.id) else null) ?: tel, tel)
        }
    } catch (e: Exception) { emptyList() }

    fun hatSirasi(c: Context, hesapId: String?): Int {
        if (hesapId == null) return -1
        val l = hatlar(c)
        // Honor arama geçmişinde hattı farklı biçimde (büyük/küçük harf, başında/sonunda ek) yazabiliyor
        return (l.firstOrNull { it.anahtar == hesapId } ?: l.firstOrNull { it.anahtar.equals(hesapId, true) }
            ?: l.firstOrNull { it.anahtar.isNotBlank() && (it.anahtar.endsWith(hesapId) || hesapId.endsWith(it.anahtar)) }
            ?: l.singleOrNull())?.sira ?: -1
    }

    fun kisiler(c: Context): List<Kisi> = try {
        val l = mutableListOf<Kisi>()
        val gorulen = HashSet<Long>()
        c.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.STARRED,
                ContactsContract.CommonDataKinds.Phone.TIMES_CONTACTED,
                ContactsContract.CommonDataKinds.Phone.PINNED
            ), null, null, null
        )?.use { k ->
            while (k.moveToNext()) {
                val id = k.getLong(0)
                if (!gorulen.add(id)) continue
                val ad = k.getString(1) ?: continue
                l.add(Kisi(id, ad, k.getString(2) ?: "", k.getInt(3) == 1, k.getInt(4), k.getInt(5)))
            }
        }
        l.sortedWith { a, b -> siralayici.compare(a.ad, b.ad) }
    } catch (e: Exception) { emptyList() }

    fun adBul(c: Context, numara: String?): String? {
        if (numara.isNullOrBlank()) return null
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(numara))
            c.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (e: Exception) { null }
    }

    fun rehberdeMi(c: Context, numara: String?) = adBul(c, numara) != null

    fun gecmis(c: Context, sinir: Int = 400): List<AramaKaydi> = try {
        val l = mutableListOf<AramaKaydi>()
        c.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION, CallLog.Calls.PHONE_ACCOUNT_ID),
            null, null, CallLog.Calls.DATE + " DESC"
        )?.use { k ->
            while (k.moveToNext() && l.size < sinir) {
                l.add(AramaKaydi(k.getString(0) ?: "", k.getString(1), k.getInt(2), k.getLong(3), k.getLong(4), k.getString(5)))
            }
        }
        l
    } catch (e: Exception) { emptyList() }

    /** Türkçe harf sırası: rehber dizini için. */
    val harfler = listOf("A","B","C","Ç","D","E","F","G","H","I","İ","J","K","L","M","N","O","Ö","P","R","S","Ş","T","U","Ü","V","Y","Z")
    fun basHarf(ad: String): String {
        val h = ad.trim().take(1).uppercase(tr)
        return if (h in harfler) h else "#"
    }
    fun basHarfler(ad: String): String {
        val p = ad.trim().split(" ").filter { it.isNotBlank() }
        return when {
            p.isEmpty() -> "?"
            p.size == 1 -> p[0].take(2).uppercase(tr)
            else -> (p[0].take(1) + p[1].take(1)).uppercase(tr)
        }
    }
}
