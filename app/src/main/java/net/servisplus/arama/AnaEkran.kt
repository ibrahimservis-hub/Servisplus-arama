package net.servisplus.arama

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class AnaEkran : ComponentActivity() {
    val sekme = mutableStateOf("telefon")
    val sayfa = mutableStateOf<String?>(null)
    /** Ekranda gösterilecek bilgi penceresi (ör. "imei") */
    val uyari = mutableStateOf<String?>(null)

    /** Bir metnin içindeki ilk telefon numarası (paylaşılan ya da seçilen yazıdan). */
    fun numaraBul(metin: String?): String? {
        if (metin.isNullOrBlank()) return null
        return Regex("""\+?\d[\d\s().\-]{6,}\d""").findAll(metin).map { it.value.filter { ch -> ch.isDigit() || ch == '+' } }.firstOrNull { it.count(Char::isDigit) in 7..15 }
    }

    /** İnternetteki tel: bağlantısını hangi uygulama açıyor? null: bu uygulama, "secim": her seferinde soruluyor, diğer: o uygulamanın paketi */
    fun telBaglantisiSahibi(): String? = try {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("tel:05000000000")).addCategory(Intent.CATEGORY_BROWSABLE)
        val r = packageManager.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        when (r) { null, packageName -> null; "android" -> "secim"; else -> r }
    } catch (_: Exception) { null }
    /** Menü içinde menü: açılan sayfaların sırası, geri tuşu bir önceki sayfaya döner. */
    private val yigin = mutableListOf<String>()
    /** 1.21: sayfa geçiş hareketinin yönü (ileri: sağdan gelir, geri: sola kayarak gider) */
    var ileri = true
    fun git(s: String) { ileri = true; sayfa.value?.let { if (it != s) yigin.add(it) }; sayfa.value = s }
    fun geri() { ileri = false; sayfa.value = yigin.removeLastOrNull() }
    fun sifirla() { ileri = false; yigin.clear(); sayfa.value = null }
    val numaraGirisi = mutableStateOf("")
    val kisiler = mutableStateOf<List<Kisi>>(emptyList())
    val gecmis = mutableStateOf<List<AramaKaydi>>(emptyList())
    val hatlar = mutableStateOf<List<Hat>>(emptyList())
    val kurulumTam = mutableStateOf(true)
    val hatSorNumara = mutableStateOf<String?>(null)
    val erisimAcik = mutableStateOf(false)
    /** Telefon "Uygulamanın erişimi reddedildi" deyip varsayılan yapmayı engellediyse true. */
    val rolReddedildi = mutableStateOf(false)

    private val izinler = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { yenile() }
    private val rol = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        yenile()
        if (varsayilanMi()) { rolReddedildi.value = false; izinIste() }
        else { rolReddedildi.value = true; sayfa.value = "kurulum" }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        disNumara(intent)
        setContent { UygulamaTemasi { Kok(this) } }
        if (!Depo.kurulumGoruldu) { Depo.kurulumGoruldu = true; rolIste() }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); disNumara(intent) }

    private fun disNumara(i: Intent?) {
        if (BuildConfig.DEBUG && i != null) TestKancasi.uygula(this, i)
        i?.getStringExtra("sekme")?.let { sekme.value = it; sifirla() }
        // 1.21 Odak: bildirim, kontrol paneli düğmesine basılı tutma, bitiş özeti
        if (i?.action == "android.service.quicksettings.action.QS_TILE_PREFERENCES" || i?.getBooleanExtra("odak_sec", false) == true) { sifirla(); sekme.value = "telefon"; OdakSayfa.ac(); return }
        // 1.22: odak listesindeki Ayarlar, telefonun Ayarlar'ındaki "Uygulama ayarları" ve Rahatsız etmeyin kuralına dokunma
        if (i?.getBooleanExtra("odak_ayar", false) == true) { sifirla(); git("a_odak"); return }
        if (i?.action == "android.intent.action.APPLICATION_PREFERENCES") { sifirla(); git("ayarlar"); return }
        i?.getStringExtra(android.app.NotificationManager.EXTRA_AUTOMATIC_RULE_ID)?.let { k -> OdakDepo.baslat(this); sifirla(); git("a_odak"); OdakDepo.zenOdakBul(k)?.let { git("odak:$it") }; return }
        if (i?.getBooleanExtra("odak_ozet", false) == true) { sifirla(); git("odak_ozet"); return }
        if (i?.action == Intent.ACTION_PROCESS_TEXT || i?.action == Intent.ACTION_SEND) {
            val metin = (i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT) ?: i.getCharSequenceExtra(Intent.EXTRA_TEXT))?.toString()
            numaraBul(metin)?.let { numaraGirisi.value = it; sekme.value = "tuslar"; sifirla() }
                ?: Toast.makeText(this, "Metinde telefon numarası bulunamadı", Toast.LENGTH_SHORT).show()
            return
        }
        if (i?.action == Intent.ACTION_CALL_BUTTON) { sekme.value = "telefon"; sifirla(); return }
        if (i?.type == android.provider.CallLog.Calls.CONTENT_TYPE) { sekme.value = "telefon"; sifirla(); return }
        val d = i?.data ?: run { if (i?.action == Intent.ACTION_DIAL) { sekme.value = "tuslar"; sifirla() }; return }
        when (d.scheme) {
            "tel" -> { numaraGirisi.value = d.schemeSpecificPart ?: ""; sekme.value = "tuslar"; sifirla() }
            "voicemail" -> { sekme.value = "tuslar"; sifirla() }
            "content" -> {
                // Rehberden ya da başka uygulamadan gelen kişi / numara
                val numara = try { contentResolver.query(d, arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } } catch (_: Exception) { null }
                val kisiId = try { contentResolver.query(d, arrayOf(android.provider.ContactsContract.Contacts._ID), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else null } } catch (_: Exception) { null }
                sifirla()
                when {
                    numara != null -> { numaraGirisi.value = numara; sekme.value = "tuslar" }
                    kisiId != null -> git("kisi:$kisiId")
                    else -> sekme.value = "kisiler"
                }
            }
        }
    }

    override fun onResume() { super.onResume(); yenile() }

    val gerekenIzinler: Array<String> get() {
        val l = mutableListOf(
            Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS, Manifest.permission.GET_ACCOUNTS, Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG,
            Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_PHONE_NUMBERS,
            Manifest.permission.RECORD_AUDIO
        )
        if (android.os.Build.VERSION.SDK_INT >= 33) l.add(Manifest.permission.POST_NOTIFICATIONS)
        // Honor'un kendi kayıt servisinin dosyasını uygulamada göstermek için
        if (HonorKayit.varMi(this) && Depo.kayitYontemi in setOf("oto", "honor"))
            l.add(if (android.os.Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE)
        return l.toTypedArray()
    }

    fun eksikIzinler() = gerekenIzinler.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }

    fun varsayilanMi(): Boolean {
        val rm = getSystemService(RoleManager::class.java)
        return rm.isRoleAvailable(RoleManager.ROLE_DIALER) && rm.isRoleHeld(RoleManager.ROLE_DIALER)
    }

    fun rolIste() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
            try { rol.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER)) } catch (_: Exception) { izinIste() }
        } else izinIste()
    }

    fun izinIste() { val e = eksikIzinler(); if (e.isNotEmpty()) izinler.launch(e.toTypedArray()) }

    fun erisimAyari() {
        Toast.makeText(this, "Listeden \"ServisPlus Arama dinleyici\"yi açın", Toast.LENGTH_LONG).show()
        startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun uygulamaAyari() {
        startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    fun yenile() {
        kurulumTam.value = varsayilanMi() && eksikIzinler().isEmpty()
        erisimAcik.value = DinleyiciServis.acikMi(this)
        hatlar.value = Veri.hatlar(this)
        Thread {
            val k = Veri.kisiler(this); val g = Veri.gecmis(this)
            runOnUiThread { kisiler.value = k; gecmis.value = g }
        }.start()
    }

    /** Arama başlatır. hat: 0/1 sırası, null ise varsayılan ya da sor. */
    @SuppressLint("MissingPermission")
    fun ara(numara: String, hat: Int? = null) {
        val n = numara.trim()
        if (n.isEmpty()) return
        val h = hatlar.value.filter { !Depo.hat(it.anahtar).kapali }
        if (h.isEmpty() && hatlar.value.isNotEmpty()) { Toast.makeText(this, "Hatların ikisi de aramalara kapalı", Toast.LENGTH_SHORT).show(); return }
        val secim: Int? = hat ?: when {
            h.size <= 1 -> h.firstOrNull()?.sira
            Depo.varsayilanHat == "sor" -> { hatSorNumara.value = n; return }
            else -> Depo.varsayilanHat.toIntOrNull()?.takeIf { v -> h.any { it.sira == v } } ?: h.first().sira
        }
        if (secim != null && h.none { it.sira == secim } && hatlar.value.isNotEmpty()) { Toast.makeText(this, "Bu hat aramalara kapalı", Toast.LENGTH_SHORT).show(); return }
        try {
            val tm = getSystemService(TelecomManager::class.java)
            val ek = Bundle()
            secim?.let { s -> hatlar.value.getOrNull(s)?.let { ek.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it.handle) } }
            tm.placeCall(Uri.fromParts("tel", n, null), ek)
            numaraGirisi.value = ""
        } catch (e: SecurityException) {
            izinIste()
        } catch (e: Exception) {
            Toast.makeText(this, "Arama başlatılamadı", Toast.LENGTH_SHORT).show()
        }
    }

    fun simAyari() {
        val niyetler = listOf("android.settings.MANAGE_ALL_SIM_PROFILES_SETTINGS", android.provider.Settings.ACTION_NETWORK_OPERATOR_SETTINGS, android.provider.Settings.ACTION_WIRELESS_SETTINGS)
        for (n in niyetler) { try { startActivity(Intent(n)); return } catch (_: Exception) {} }
    }

    fun rehbereEkle(numara: String) {
        if (Gorunum.yeni) { git("kisi_yeni:" + numara); return }
        try {
            startActivity(Intent(Intent.ACTION_INSERT).setType(android.provider.ContactsContract.Contacts.CONTENT_TYPE)
                .putExtra(android.provider.ContactsContract.Intents.Insert.PHONE, numara))
        } catch (_: Exception) {}
    }
}

@Composable
fun Kok(a: AnaEkran) {
    val sayfa by a.sayfa
    val sekme by a.sekme
    Depo.surum.collectAsState().value
    BackHandler(enabled = sayfa != null) { a.geri() }
    Box(Modifier.fillMaxSize().background(R2.zemin)) {
        if (Gorunum.yeni) {
            // 1.22: odak listesi açıkken arkadaki ekran bulanıklaşır (iPhone Denetim Merkezi gibi; Android 12+)
            val bulanik by androidx.compose.animation.core.animateDpAsState(if (OdakSayfa.acik.value) 24.dp else 0.dp, androidx.compose.animation.core.tween(240), label = "bulanik")
            Box(Modifier.fillMaxSize().then(if (bulanik > 0.dp) Modifier.blur(bulanik) else Modifier)) { YeniIcerik(a) }
            OdakAcmaSayfasi(a)
        } else when (sayfa) {
            "menu" -> MenuEkrani(a)
            "yazidan" -> YazidanSesEkrani(a)
            "hatlar" -> HatlarEkrani(a)
            "kayitlar" -> KayitlarEkrani(a)
            "kurulum" -> KurulumEkrani(a)
            "toplu" -> TopluEngelEkrani(a)
            else -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (sekme) {
                        "gecmis" -> GecmisEkrani(a)
                        "rehber" -> RehberEkrani(a)
                        "seslerim" -> SeslerimEkrani(a)
                        "ayarlar" -> AyarlarEkrani(a)
                        else -> TuslarEkrani(a)
                    }
                }
                AltBar(sekme) { a.sekme.value = it }
            }
        }
        if (a.uyari.value == "imei") AlertDialog(
            onDismissRequest = { a.uyari.value = null },
            containerColor = Ik.kutu,
            title = { Yazi("IMEI", 17.sp, Ik.yazi, FontWeight.SemiBold) },
            text = { Yazi("Android 10'dan sonra IMEI numarasını yalnız telefonun kendi sistemi gösterebiliyor. Ayarlar > Telefon hakkında bölümünde görünür.", 14.sp, Ik.alt, satir = 5) },
            confirmButton = { TextButton(onClick = { a.uyari.value = null; try { a.startActivity(Intent(android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS)) } catch (_: Exception) {} }) { Yazi("Telefon hakkında", 15.sp, Ik.mavi, FontWeight.SemiBold) } },
            dismissButton = { TextButton(onClick = { a.uyari.value = null }) { Yazi("Kapat", 15.sp, Ik.mavi, FontWeight.SemiBold) } }
        )
        a.hatSorNumara.value?.let { n ->
            AlertDialog(
                onDismissRequest = { a.hatSorNumara.value = null },
                title = { Yazi("Hangi hattan arayalım?", 17.sp, R2.yazi, FontWeight.SemiBold) },
                text = {
                    Column {
                        Yazi(Numara.guzel(n), 15.sp, R2.alt, FontWeight.Medium, Mono)
                        Spacer(Modifier.height(12.dp))
                        a.hatlar.value.filter { !Depo.hat(it.anahtar).kapali }.forEach { h ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(R2.yesilDegrade)
                                    .clickable { a.hatSorNumara.value = null; a.ara(n, h.sira) }.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CizgiIkon("tel", 20.dp, Color.White, 2f)
                                Spacer(Modifier.width(12.dp))
                                Yazi("${h.baslik} · ${h.ad}", 15.sp, Color.White, FontWeight.Bold)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { a.hatSorNumara.value = null }) { Yazi("Vazgeç", 14.sp, R2.mavi, FontWeight.SemiBold) } }
            )
        }
    }
}

@Composable
fun AltBar(secili: String, sec: (String) -> Unit) {
    if (Gorunum.yeni) { YeniAltBar(secili, sec); return }
    val ogeler = listOf("tuslar" to ("tus" to "Tuşlar"), "gecmis" to ("gecmis" to "Geçmiş"), "rehber" to ("kisi" to "Rehber"), "seslerim" to ("dalga" to "Seslerim"))
    Column(Modifier.fillMaxWidth().background(R2.kart)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(R2.cizgi))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 8.dp)) {
            ogeler.forEach { (anahtar, v) ->
                val on = anahtar == secili
                Column(Modifier.weight(1f).clickable { sec(anahtar) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(60.dp, 30.dp).clip(RoundedCornerShape(15.dp)).background(if (on) R2.ton else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) { CizgiIkon(v.first, 22.dp, if (on) R2.murekkep else R2.alt, if (on) 2f else 1.7f) }
                    Spacer(Modifier.height(4.dp))
                    Yazi(v.second, 11.5.sp, if (on) R2.murekkep else R2.alt, if (on) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}
