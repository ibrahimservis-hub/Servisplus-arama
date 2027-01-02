package net.servisplus.arama

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.service.notification.Condition
import android.service.notification.ZenPolicy

/**
 * 1.22: odakları telefonun kendi "Rahatsız etmeyin" kurallarına ekler (iPhone'da Odak'ın Ayarlar'da görünmesi gibi).
 * Kullanıcı "Rahatsız etmeyin erişimi"ni bir kez kendisi verir. Odak açılınca kural açılır: diğer uygulamaların
 * bildirimleri susar; aramalar kuralda herkese açık bırakılır, kimin arayacağına yine uygulamanın süzgeci karar verir.
 * Telefonun ayarından kural açılıp kapatılırsa (Android 15) uygulamadaki odak da açılıp kapanır.
 */
object OdakZen {
    private fun nm(c: Context) = c.getSystemService(NotificationManager::class.java)
    fun erisimVar(c: Context) = try { nm(c).isNotificationPolicyAccessGranted } catch (_: Exception) { false }
    fun acik(c: Context): Boolean { OdakDepo.baslat(c); return OdakDepo.zenEsle && erisimVar(c) }

    fun erisimSayfasi(c: Context) {
        try { c.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }

    /** Uygulamalar kartı: telefonun Rahatsız etmeyin (Android 15'te bu odağın kendi) ayar sayfası. */
    fun ayarSayfasi(c: Context, odakId: String?): Boolean {
        val kural = odakId?.let { OdakDepo.zenKural(it) }
        val adaylar = mutableListOf<Intent>()
        if (Build.VERSION.SDK_INT >= 35 && kural != null)
            adaylar.add(Intent(android.provider.Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS).putExtra(android.provider.Settings.EXTRA_AUTOMATIC_ZEN_RULE_ID, kural))
        adaylar.add(Intent("android.settings.ZEN_MODE_SETTINGS"))
        for (i in adaylar) try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true } catch (_: Exception) {}
        return false
    }

    private fun kosul(id: String): Uri = Uri.parse("condition://net.servisplus.arama/odak/$id")

    /** 1.28: izin verilen kişiler telefonun kendi Rahatsız etmeyin ayarında da izinli olsun (favoriler / rehber / herkes) */
    private fun politika(o: Odak? = null): ZenPolicy {
        val mesaj = when {
            o == null || o.kisiMod == "sustur" -> ZenPolicy.PEOPLE_TYPE_NONE
            o.izin == "herkes" -> ZenPolicy.PEOPLE_TYPE_ANYONE
            o.izin == "rehber" -> ZenPolicy.PEOPLE_TYPE_CONTACTS
            o.izin == "favori" -> ZenPolicy.PEOPLE_TYPE_STARRED
            else -> ZenPolicy.PEOPLE_TYPE_NONE
        }
        val b = ZenPolicy.Builder()
            .allowCalls(ZenPolicy.PEOPLE_TYPE_ANYONE).allowRepeatCallers(true)
            .allowMessages(mesaj)
            .allowAlarms(true).allowMedia(true).allowSystem(false).allowReminders(false).allowEvents(false)
        if (Build.VERSION.SDK_INT >= 30) b.allowConversations(if (mesaj == ZenPolicy.PEOPLE_TYPE_ANYONE) ZenPolicy.CONVERSATION_SENDERS_ANYONE else ZenPolicy.CONVERSATION_SENDERS_IMPORTANT)
        return b.build()
    }

    private fun tetik(o: Odak): String {
        val z = o.zamanlar.firstOrNull { it.acik } ?: return "Telefon uygulamasından açılır"
        val gun = when (z.gunler) { 0b1111111 -> "Her gün"; 0b0011111 -> "Hafta içi"; 0b1100000 -> "Hafta sonu"; else -> "Seçili günler" }
        return "$gun ${dk(z.bas)}–${dk(z.bit)}"
    }

    private fun kural(c: Context, o: Odak): AutomaticZenRule {
        val ayar = ComponentName(c, AnaEkran::class.java)
        if (Build.VERSION.SDK_INT >= 35) {
            val b = AutomaticZenRule.Builder(o.ad, kosul(o.id))
                .setConfigurationActivity(ayar)
                .setZenPolicy(politika(o))
                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                .setTriggerDescription(tetik(o))
                .setIconResId(OdakYonet.simgeKaynak(o.simge))
                .setManualInvocationAllowed(true)
                .setEnabled(true)
            try {
                b.setType(when {
                    o.id == "arac" -> AutomaticZenRule.TYPE_DRIVING
                    o.zamanlar.any { it.acik } -> AutomaticZenRule.TYPE_SCHEDULE_TIME
                    else -> AutomaticZenRule.TYPE_OTHER
                })
            } catch (_: Exception) {}
            return b.build()
        }
        return AutomaticZenRule(o.ad, null, ayar, kosul(o.id), politika(o), NotificationManager.INTERRUPTION_FILTER_PRIORITY, true)
    }

    /** Kuralları odaklarla eşler ve açık odağın kuralını açar. OdakYonet.guncelle her seferinde çağırır. */
    fun esitle(c: Context, a: OdakYonet.Acik?) {
        OdakDepo.baslat(c)
        if (!erisimVar(c)) return
        val n = nm(c)
        try {
            val mevcut = n.automaticZenRules ?: emptyMap()
            if (!OdakDepo.zenEsle) {
                // Eşleme kapalı: bu uygulamanın eklediği kuralları kaldır
                mevcut.keys.forEach { k ->
                    val ok = try { n.removeAutomaticZenRule(k) } catch (e: Exception) { android.util.Log.w("OdakZen", "kaldırılamadı $k", e); false }
                    android.util.Log.i("OdakZen", "kural kaldırıldı $k: $ok")
                    OdakDepo.zenOdakBul(k)?.let { OdakDepo.zenKuralYaz(it, null, null) }
                }
                return
            }
            val odaklar = OdakDepo.odaklar()
            // silinen odakların kuralları
            mevcut.keys.forEach { k -> val oid = OdakDepo.zenOdakBul(k); if (oid == null || odaklar.none { it.id == oid }) { try { n.removeAutomaticZenRule(k) } catch (_: Exception) {}; if (oid != null) OdakDepo.zenKuralYaz(oid, null, null) } }
            for (o in odaklar) {
                val imza = "${o.ad}|${o.simge}|${tetik(o)}|${o.id == "arac"}|${o.izin}|${o.kisiMod}|p2"
                val k = OdakDepo.zenKural(o.id)
                if (k == null || !mevcut.containsKey(k)) {
                    val yeni = try { n.addAutomaticZenRule(kural(c, o)) } catch (e: Exception) { android.util.Log.w("OdakZen", "eklenemedi ${o.id}", e); null }
                    android.util.Log.i("OdakZen", "kural eklendi ${o.id}: $yeni")
                    OdakDepo.zenKuralYaz(o.id, yeni, imza)
                } else if (OdakDepo.zenImza(o.id) != imza) {
                    try { n.updateAutomaticZenRule(k, kural(c, o)) } catch (_: Exception) {}
                    OdakDepo.zenKuralYaz(o.id, k, imza)
                }
            }
            for (o in odaklar) {
                val k = OdakDepo.zenKural(o.id) ?: continue
                val on = a?.odak?.id == o.id
                try { n.setAutomaticZenRuleState(k, Condition(kosul(o.id), if (on) "${o.ad} açık" else "${o.ad} kapalı", if (on) Condition.STATE_TRUE else Condition.STATE_FALSE)) } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
    }

    /** Telefonun ayarından kural açıldı / kapandı / silindi (Android 15). */
    fun durumDegisti(c: Context, i: Intent) {
        OdakDepo.baslat(c)
        val kural = i.getStringExtra(NotificationManager.EXTRA_AUTOMATIC_ZEN_RULE_ID)
        val oid = OdakDepo.zenOdakBul(kural) ?: return
        val durum = i.getIntExtra(NotificationManager.EXTRA_AUTOMATIC_ZEN_RULE_STATUS, -1)
        val simdiki = OdakYonet.acik(c)
        when (durum) {
            4 /* ACTIVATED */ -> if (simdiki?.odak?.id != oid) OdakYonet.ac(c, oid, 0L)
            5 /* DEACTIVATED */ -> if (simdiki?.odak?.id == oid) OdakYonet.kapat(c)
            3 /* REMOVED */ -> { OdakDepo.zenKuralYaz(oid, null, null) }
        }
    }
}
