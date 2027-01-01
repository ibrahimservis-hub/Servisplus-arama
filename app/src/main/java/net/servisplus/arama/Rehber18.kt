package net.servisplus.arama

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts
import androidx.core.content.FileProvider
import java.io.File

/**
 * 1.18: rehber uygulamanın içinden yönetilir (İbrahim: "rehberde ekle, sil, toplu silme yok").
 * Her değişiklik telefonun kendi rehberine yazılır, başka uygulamalar da aynı kişiyi görür.
 */
data class Telefon18(val numara: String, val tur: Int)
data class KisiDetay(
    val id: Long, val ad: String, val soyad: String, val sirket: String,
    val telefonlar: List<Telefon18>, val epostalar: List<String>, val yildiz: Boolean, val gorunen: String
)

/** Kişinin kaydedileceği yer. tur/ad null: yalnız telefonun hafızası. */
data class Hesap(val tur: String?, val ad: String?) {
    val etiket: String get() = when {
        tur == null -> "Telefon"
        tur == "com.google" -> "Google · $ad"
        else -> (ad ?: tur)
    }
    val kisa: String get() = when { tur == null -> "Telefon"; tur == "com.google" -> "Gmail"; else -> ad ?: tur }
}

object Rehber {
    val TELEFON = Hesap(null, null)

    /** Kişi yazılabilen hesaplar: Google hesapları (ve rehber yükleyebilen diğerleri) + telefonun hafızası. */
    fun hesaplar(c: Context): List<Hesap> {
        val l = LinkedHashSet<Hesap>()
        try {
            val yazilabilir = android.content.ContentResolver.getSyncAdapterTypes()
                .filter { it.authority == ContactsContract.AUTHORITY && it.supportsUploading() }.map { it.accountType }.toSet() + "com.google"
            val am = android.accounts.AccountManager.get(c)
            yazilabilir.forEach { t -> am.getAccountsByType(t).forEach { a -> l.add(Hesap(a.type, a.name)) } }
        } catch (e: Exception) { android.util.Log.w("Rehber", "hesaplar", e) }
        // Hesap listesi görünmezse rehberdeki Google kişilerinden bul
        try {
            c.contentResolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME), "${RawContacts.ACCOUNT_TYPE}=? AND ${RawContacts.DELETED}=0", arrayOf("com.google"), null)?.use {
                while (it.moveToNext()) it.getString(1)?.let { ad -> l.add(Hesap("com.google", ad)) }
            }
        } catch (_: Exception) {}
        val google = l.filter { it.tur == "com.google" }.sortedBy { it.ad }
        return google + l.filter { it.tur != "com.google" } + TELEFON
    }

    private fun tercih(c: Context) = c.getSharedPreferences("ayar18", Context.MODE_PRIVATE)
    /** Yeni kişinin yeri: Ayarlar'da seçilen; seçilmediyse en çok kişinin durduğu Google hesabı; Google yoksa telefon. */
    fun varsayilanHesap(c: Context, liste: List<Hesap> = hesaplar(c)): Hesap {
        val p = tercih(c); val t = p.getString("hesapTur", "-"); val a = p.getString("hesapAd", null)
        if (t != "-") liste.firstOrNull { it.tur == (if (t == "") null else t) && it.ad == a }?.let { return it }
        val google = liste.filter { it.tur == "com.google" }
        if (google.size > 1) try {
            val sayi = HashMap<String, Int>()
            c.contentResolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts.ACCOUNT_NAME), "${RawContacts.ACCOUNT_TYPE}=? AND ${RawContacts.DELETED}=0", arrayOf("com.google"), null)?.use {
                while (it.moveToNext()) it.getString(0)?.let { ad -> sayi[ad] = (sayi[ad] ?: 0) + 1 } }
            google.maxByOrNull { sayi[it.ad] ?: 0 }?.let { return it }
        } catch (_: Exception) {}
        return google.firstOrNull() ?: TELEFON
    }
    fun hesapHatirla(c: Context, h: Hesap) { tercih(c).edit().putString("hesapTur", h.tur ?: "").putString("hesapAd", h.ad).apply() }

    /** Kişinin kayıtlı olduğu yerler (bir kişi birden fazla hesapta olabilir). */
    fun kisiHesaplari(c: Context, id: Long): List<Hesap> = try {
        val l = LinkedHashSet<Hesap>()
        c.contentResolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME), "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0", arrayOf(id.toString()), null)?.use {
            while (it.moveToNext()) { val t = it.getString(0); l.add(if (t == null || t.contains("phone", true) || t.contains("local", true)) TELEFON else Hesap(t, it.getString(1))) }
        }
        l.toList()
    } catch (_: Exception) { emptyList() }

    /** Yalnız telefonda duran kişiyi Google hesabına taşır: hesapta yeni kaydı açar, telefondakini siler. Yeni id döner. */
    fun hesabaTasi(c: Context, id: Long, h: Hesap): Long? {
        val d = detay(c, id) ?: return null
        // Eski ham kayıtları yeni kaydı açmadan ÖNCE topla: yeni kayıt girince telefon kişiyi yeniden birleştirip id'yi değiştirebiliyor
        val eskiHam = mutableListOf<Long>()
        try {
            c.contentResolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts._ID, RawContacts.ACCOUNT_TYPE), "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0", arrayOf(id.toString()), null)?.use {
                while (it.moveToNext()) if (it.getString(1) != h.tur) eskiHam.add(it.getLong(0))
            }
        } catch (_: Exception) {}
        val yeni = kaydet(c, null, d.ad, d.soyad, d.sirket, d.telefonlar, d.epostalar, h) ?: return null
        if (d.yildiz) yildiz(c, yeni, true)
        eskiHam.forEach { r -> try { c.contentResolver.delete(ContentUris.withAppendedId(RawContacts.CONTENT_URI, r), null, null) } catch (e: Exception) { android.util.Log.w("Rehber", "tasi", e) } }
        return idBul(c, d.telefonlar.firstOrNull()?.numara) ?: yeni
    }

    val TURLER = listOf(Phone.TYPE_MOBILE to "cep", Phone.TYPE_WORK to "iş", Phone.TYPE_HOME to "ev", Phone.TYPE_MAIN to "ana", Phone.TYPE_OTHER to "diğer")
    fun turAdi(t: Int) = TURLER.firstOrNull { it.first == t }?.second ?: "cep"

    fun idBul(c: Context, numara: String?): Long? {
        if (numara.isNullOrBlank()) return null
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(numara))
            c.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else null }
        } catch (_: Exception) { null }
    }

    fun detay(c: Context, id: Long): KisiDetay? { return try {
        var ad = ""; var soyad = ""; var sirket = ""; var gorunen = ""; var yildiz = false
        val tel = mutableListOf<Telefon18>(); val ep = mutableListOf<String>()
        c.contentResolver.query(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id),
            arrayOf(ContactsContract.Contacts.DISPLAY_NAME, ContactsContract.Contacts.STARRED), null, null, null)?.use {
            if (it.moveToFirst()) { gorunen = it.getString(0) ?: ""; yildiz = it.getInt(1) == 1 } else return null
        }
        c.contentResolver.query(Data.CONTENT_URI, arrayOf(Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3),
            "${Data.CONTACT_ID}=?", arrayOf(id.toString()), null)?.use { k ->
            while (k.moveToNext()) {
                when (k.getString(0)) {
                    StructuredName.CONTENT_ITEM_TYPE -> { ad = k.getString(2) ?: ad; soyad = k.getString(3) ?: soyad; if (ad.isEmpty() && soyad.isEmpty()) ad = k.getString(1) ?: "" }
                    Phone.CONTENT_ITEM_TYPE -> k.getString(1)?.let { n -> if (tel.none { Numara.sade(it.numara) == Numara.sade(n) }) tel.add(Telefon18(n, k.getInt(2))) }
                    Email.CONTENT_ITEM_TYPE -> k.getString(1)?.let { if (it !in ep) ep.add(it) }
                    Organization.CONTENT_ITEM_TYPE -> sirket = k.getString(1) ?: sirket
                }
            }
        }
        if (ad.isEmpty() && soyad.isEmpty()) ad = gorunen
        KisiDetay(id, ad, soyad, sirket, tel, ep, yildiz, gorunen)
    } catch (_: Exception) { null } }

    private fun hamKisiGoogle(c: Context, id: Long): Long? = try {
        c.contentResolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts._ID), "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0 AND ${RawContacts.ACCOUNT_TYPE}=?", arrayOf(id.toString(), "com.google"), null)?.use { if (it.moveToFirst()) it.getLong(0) else null }
    } catch (_: Exception) { null }

    private fun hamKisiler(c: Context, id: Long): List<Long> {
        val l = mutableListOf<Long>()
        c.contentResolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts._ID), "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0", arrayOf(id.toString()), null)?.use {
            while (it.moveToNext()) l.add(it.getLong(0))
        }
        return l
    }

    /** Yeni kişi ya da düzenleme. Dönen değer kişinin id'si (hata olursa null). */
    fun kaydet(c: Context, eski: KisiDetay?, ad: String, soyad: String, sirket: String, telefonlar: List<Telefon18>, epostalar: List<String>, hesap: Hesap = TELEFON): Long? { return try {
        val ops = ArrayList<ContentProviderOperation>()
        val tel = telefonlar.filter { it.numara.isNotBlank() }
        val ep = epostalar.map { it.trim() }.filter { it.isNotEmpty() }
        if (eski == null) {
            ops.add(ContentProviderOperation.newInsert(RawContacts.CONTENT_URI).withValue(RawContacts.ACCOUNT_TYPE, hesap.tur).withValue(RawContacts.ACCOUNT_NAME, hesap.ad).build())
            fun ekle(mime: String, vararg d: Pair<String, Any?>) {
                val b = ContentProviderOperation.newInsert(Data.CONTENT_URI).withValueBackReference(Data.RAW_CONTACT_ID, 0).withValue(Data.MIMETYPE, mime)
                d.forEach { (k, v) -> b.withValue(k, v) }
                ops.add(b.build())
            }
            ekle(StructuredName.CONTENT_ITEM_TYPE, StructuredName.GIVEN_NAME to ad.trim(), StructuredName.FAMILY_NAME to soyad.trim())
            if (sirket.isNotBlank()) ekle(Organization.CONTENT_ITEM_TYPE, Organization.COMPANY to sirket.trim())
            tel.forEach { ekle(Phone.CONTENT_ITEM_TYPE, Phone.NUMBER to it.numara.trim(), Phone.TYPE to it.tur) }
            ep.forEach { ekle(Email.CONTENT_ITEM_TYPE, Email.ADDRESS to it, Email.TYPE to Email.TYPE_HOME) }
            val sonuc = c.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            val ham = sonuc.firstOrNull()?.uri?.let { ContentUris.parseId(it) } ?: return null
            c.contentResolver.query(ContentUris.withAppendedId(RawContacts.CONTENT_URI, ham), arrayOf(RawContacts.CONTACT_ID), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else null }
        } else {
            val hamlar = hamKisiler(c, eski.id)
            // Birleşik kişide Google kopyası varsa yeni bilgiler ona yazılır (Gmail'e gitsin, Google kopyası boş kalmasın)
            val ilk = hamKisiGoogle(c, eski.id) ?: hamlar.firstOrNull() ?: return null
            val hamSec = "${Data.RAW_CONTACT_ID} IN (${hamlar.joinToString(",")}) AND ${Data.MIMETYPE}=?"
            listOf(StructuredName.CONTENT_ITEM_TYPE, Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE, Organization.CONTENT_ITEM_TYPE).forEach { m ->
                ops.add(ContentProviderOperation.newDelete(Data.CONTENT_URI).withSelection(hamSec, arrayOf(m)).build())
            }
            fun ekle(mime: String, vararg d: Pair<String, Any?>) {
                val b = ContentProviderOperation.newInsert(Data.CONTENT_URI).withValue(Data.RAW_CONTACT_ID, ilk).withValue(Data.MIMETYPE, mime)
                d.forEach { (k, v) -> b.withValue(k, v) }
                ops.add(b.build())
            }
            ekle(StructuredName.CONTENT_ITEM_TYPE, StructuredName.GIVEN_NAME to ad.trim(), StructuredName.FAMILY_NAME to soyad.trim())
            if (sirket.isNotBlank()) ekle(Organization.CONTENT_ITEM_TYPE, Organization.COMPANY to sirket.trim())
            tel.forEach { ekle(Phone.CONTENT_ITEM_TYPE, Phone.NUMBER to it.numara.trim(), Phone.TYPE to it.tur) }
            ep.forEach { ekle(Email.CONTENT_ITEM_TYPE, Email.ADDRESS to it, Email.TYPE to Email.TYPE_HOME) }
            c.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            eski.id
        }
    } catch (e: Exception) { android.util.Log.w("Rehber", "kaydet", e); null } }

    fun sil(c: Context, idler: Collection<Long>): Int {
        var n = 0
        idler.forEach { id ->
            try { n += c.contentResolver.delete(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id), null, null).coerceAtMost(1) } catch (e: Exception) { android.util.Log.w("Rehber", "sil", e) }
        }
        return n
    }

    fun yildiz(c: Context, id: Long, evet: Boolean): Boolean = try {
        val v = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (evet) 1 else 0) }
        c.contentResolver.update(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id), v, null, null) > 0
    } catch (_: Exception) { false }

    /** Favorilerin sırası: telefonun rehberindeki "sabitleme" sırasına yazılır. */
    fun sirala(c: Context, idler: List<Long>) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 31) idler.forEachIndexed { i, id -> ContactsContract.PinnedPositions.pin(c.contentResolver, id, i + 1) }
            else {
                val v = ContentValues()
                idler.forEachIndexed { i, id -> v.put(id.toString(), i + 1) }
                c.contentResolver.update(Uri.parse("content://com.android.contacts/pinned_position_update"), v, null, null)
            }
        } catch (e: Exception) { android.util.Log.w("Rehber", "sirala", e) }
    }

    fun paylas(c: Context, id: Long) {
        try {
            var anahtar: String? = null
            c.contentResolver.query(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id), arrayOf(ContactsContract.Contacts.LOOKUP_KEY), null, null, null)?.use { if (it.moveToFirst()) anahtar = it.getString(0) }
            val d = detay(c, id)
            val i = Intent(Intent.ACTION_SEND)
            if (anahtar != null) {
                i.type = ContactsContract.Contacts.CONTENT_VCARD_TYPE
                i.putExtra(Intent.EXTRA_STREAM, Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_VCARD_URI, anahtar))
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else i.type = "text/plain"
            if (d != null) i.putExtra(Intent.EXTRA_TEXT, (listOf(d.gorunen) + d.telefonlar.map { Numara.guzel(it.numara) }).joinToString("\n"))
            c.startActivity(Intent.createChooser(i, "Kişiyi paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {}
    }

    /** Telefonun kendi engel listesi (varsayılan telefon uygulaması yazabilir). */
    fun engelliMi(c: Context, n: String): Boolean = try { android.provider.BlockedNumberContract.isBlocked(c, n) } catch (_: Exception) { false }
    fun engelle(c: Context, n: String, evet: Boolean): Boolean = try {
        if (evet) { c.contentResolver.insert(android.provider.BlockedNumberContract.BlockedNumbers.CONTENT_URI, ContentValues().apply { put(android.provider.BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, n) }); true }
        else android.provider.BlockedNumberContract.unblock(c, n) > 0
    } catch (e: Exception) { android.util.Log.w("Rehber", "engel", e); false }

    data class Engelli(val id: Long, val numara: String)
    fun engelliler(c: Context): List<Engelli> = try {
        val l = mutableListOf<Engelli>()
        c.contentResolver.query(android.provider.BlockedNumberContract.BlockedNumbers.CONTENT_URI,
            arrayOf(android.provider.BlockedNumberContract.BlockedNumbers.COLUMN_ID, android.provider.BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER), null, null, null)?.use {
            while (it.moveToNext()) l.add(Engelli(it.getLong(0), it.getString(1) ?: ""))
        }
        l
    } catch (e: Exception) { android.util.Log.w("Rehber", "engelliler", e); emptyList() }
    fun engelKaldir(c: Context, idler: Collection<Long>) {
        idler.forEach { id -> try { c.contentResolver.delete(ContentUris.withAppendedId(android.provider.BlockedNumberContract.BlockedNumbers.CONTENT_URI, id), null, null) } catch (_: Exception) {} }
    }

    fun mesaj(c: Context, numara: String) {
        try { c.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + numara)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }

    /** Arama geçmişinden silme (tek, toplu ya da hepsi). */
    fun gecmisSil(c: Context, kayitlar: Collection<AramaKaydi>) {
        kayitlar.forEach { k -> try { c.contentResolver.delete(CallLog.Calls.CONTENT_URI, "${CallLog.Calls.DATE}=? AND ${CallLog.Calls.NUMBER}=?", arrayOf(k.zaman.toString(), k.numara)) } catch (_: Exception) {} }
    }
    fun gecmisTemizle(c: Context) { try { c.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null) } catch (_: Exception) {} }

    /** Görüşme kayıtlarını paylaşma (WhatsApp, e-posta, Drive...). */
    fun kayitPaylas(c: Context, dosyalar: List<String>) {
        try {
            val uriler = ArrayList(dosyalar.map { File(Depo.kayitKlasor, it) }.filter { it.exists() }.map { FileProvider.getUriForFile(c, c.packageName + ".dosyalar", it) })
            if (uriler.isEmpty()) return
            val i = if (uriler.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uriler[0])
            else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uriler)
            i.type = "audio/*"
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            c.startActivity(Intent.createChooser(i, if (uriler.size == 1) "Kaydı paylaş" else "${uriler.size} kaydı paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
        } catch (e: Exception) { android.util.Log.w("Rehber", "paylas", e) }
    }
}
