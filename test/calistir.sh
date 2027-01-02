#!/bin/bash
# Emülatörde ServisPlus Arama uçtan uca deneme. Ekran görüntüleri ../shots, günlük ../shots/logcat.txt
set +e
APK=${1:-app/build/outputs/apk/klasik/debug/app-klasik-debug.apk}
PK=${2:-net.servisplus.arama}
S=shots
ON=${3:-k}
mkdir -p $S
n=0
anr() { for i in 1 2 3; do adb shell uiautomator dump /sdcard/a.xml >/dev/null 2>&1; adb shell cat /sdcard/a.xml 2>/dev/null | grep -q "isn't responding" || return 0; python3 test/ui.py tap "Wait" >/dev/null 2>&1; sleep 2; done; }
cek() { sleep 1; anr; n=$((n+1)); f=$(printf "%s%02d-%s.png" $ON $n "$1"); adb exec-out screencap -p > $S/$f; echo "FOTO $f"; }
dokun() { anr; python3 test/ui.py tap "$1"; sleep ${2:-2}; }
uzun() { anr; python3 test/ui.py long "$1"; sleep ${2:-2}; }
# Yazıyı bulamazsa (görüşme ekranı sürekli hareket ettiği için uiautomator okuyamayabilir) bilinen yere dokunur
dokunYa() { anr; python3 test/ui.py tap "$1" || { adb shell input tap $2 $3; echo "SABIT: $1 ($2,$3)"; }; sleep ${4:-2}; }
ac() { adb shell am start -n $PK/net.servisplus.arama.AnaEkran "$@" >/dev/null; sleep 4; anr; }

adb wait-for-device
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb shell settings put global hide_error_dialogs 1
adb shell settings put secure anr_show_background 0
sleep 45
adb install -r $APK || exit 1
for p in READ_CONTACTS WRITE_CONTACTS READ_CALL_LOG WRITE_CALL_LOG CALL_PHONE READ_PHONE_STATE READ_PHONE_NUMBERS RECORD_AUDIO POST_NOTIFICATIONS; do adb shell pm grant $PK android.permission.$p 2>/dev/null; done
adb shell appops set $PK SYSTEM_ALERT_WINDOW allow 2>/dev/null
sleep 20
for i in 1 2 3 4 5 6; do
  adb shell cmd role add-role-holder android.app.role.DIALER $PK 2>/dev/null
  adb shell cmd role get-role-holders android.app.role.DIALER | grep -q "$PK" && break
  sleep 10
done
echo "VARSAYILAN: $(adb shell cmd role get-role-holders android.app.role.DIALER)"
adb shell settings put secure enabled_accessibility_services $PK/net.servisplus.arama.DinleyiciServis
adb shell settings put secure accessibility_enabled 1
adb logcat -c

# Örnek rehber ve arama geçmişi
python3 test/veri.py

son_arama_testi() {
# ================= 1.28: SON ARAMALAR ARAMASINDA REHBER SONUÇLARI =================
ac --es test_sekme telefon --es test_son_ara Merkez; sleep 3; cek son-aramalar-rehber-sonucu
kayit "Son aramalarda yok, rehberde var (Rehberde bulunanlar ve Merkez Ofis görünmeli): $(python3 test/ui.py yer 'Rehberde bulunanlar') / $(python3 test/ui.py yer 'Merkez Ofis')"
ac --es test_son_ara 05559876543; sleep 3; cek son-aramalar-numara-ara
kayit "Rehberde de olmayan numara (numarasını ara satırı görünmeli): $(python3 test/ui.py yer 'numarasını ara')"
ac --es test_son_ara Ahmet; sleep 3; cek son-aramalar-sonuc-var
kayit "Son aramalarda sonuç varken rehber bölümü çıkmamalı (BULUNAMADI olmalı): $(python3 test/ui.py yer 'Rehberde bulunanlar')"
ac --es test_son_ara _; sleep 2
}
odak_bildirim_testi() {
# ================= 1.30: Rahatsız etmeyin olmadan susturma (ay simgesi yok) =================
adb shell cmd notification allow_listener $PK/net.servisplus.arama.OdakBildirimDinleyici; adb shell cmd notification allow_dnd $PK; sleep 2
durum() { adb shell dumpsys notification | tr -d '\r' | grep -o 'mZenMode=[A-Z_]*\|SoundNotificationKey=[^ ]*\|VibrateNotificationKey=[^ ]*\|ListenerHints[^,]*\|DisableNotificationEffects[^,]*' | sort -u | tr '\n' ' '; }
olay() { adb logcat -d -s OdakUyg | tr -d '\r' | grep -o 'uygulama sesle uyardı\|kanalla uyarıldı\|sessizde kaldı.*\|izinli kişi [^(]*\|bildirim sesleri [a-zç]*\|bildirim efektleri ipucu: [0-9]*\|telefon zaten sesle geçirdi' | tr '\n' ' '; }
ac --es test_odak kapat --es test_sustur ac --es test_zen kapat; sleep 3
adb logcat -c; ac --es test_uyg_kisi com.ornek,Kontrol_Bir; sleep 4
kayit "A odak kapalı (telefon bildirimi sesle çalmalı): $(durum)"
ac --es test_odak_esle kapat --es test_odak is --es test_odak_izin is,favori --es test_odak_kisi is,05052116308,Ali_Demir; sleep 5
kayit "B odak açık, Bildirimleri Sustur açık (ZEN_MODE_OFF ve ipucu 2 olmalı): $(durum) | $(olay)"
adb logcat -c; ac --es test_uyg_kisi com.whatsapp,Yabanci_Kisi; sleep 4
kayit "B izinsiz kişi (ses anahtarı değişmemeli, sessizde kaldı): $(durum) | $(olay)"
adb logcat -c; ac --es test_uyg_kisi_tel Ahmet_Yılmaz,05324182790; sleep 4
kayit "B favori kişi (uygulama sesle uyardı, tek ses): $(durum) | $(olay)"
adb logcat -c; ac --es test_uyg_kisi com.whatsapp,Ali_Demir; sleep 4
kayit "B seçili izinli kişi (uygulama sesle uyardı): $(olay)"
adb logcat -c; ac --es test_zen ac; sleep 4
kayit "C Rahatsız Etme ile Eşle açık (ZEN_MODE_IMPORTANT, ipucu 0): $(durum) | $(olay)"
adb logcat -c; ac --es test_uyg_kisi com.whatsapp,Ali_Demir2; sleep 1; ac --es test_uyg_kisi_tel Ahmet_Yilmaz,05324182790; sleep 4
kayit "C favori kişi (kanalla uyarıldı): $(olay)"
adb logcat -c; ac --es test_zen kapat --es test_odak_izin is,secili --es test_odak kapat; sleep 4
kayit "D odak kapandı (ZEN_MODE_OFF, ipucu 0, bildirim sesleri açıldı): $(durum) | $(olay)"
}
gorusme_testi() {
# ================= 1.30: yeni görüşme ekranı (taslak v130-gorusme) =================
adb logcat -c
adb shell am start -a android.intent.action.CALL -d tel:05324182790 >/dev/null; sleep 6; cek g130-1-araniyor
kayit "Görüşme ekranı üstte yalnız SIM adı (Turkcell/operatör BULUNAMADI olmalı): $(python3 test/ui.py yer 'Android') / $(python3 test/ui.py yer 'T-Mobile')"
adb emu gsm accept 05324182790; sleep 3
dokun "Hoparlör" 2; dokun "Kayıt" 4; cek g130-2-gorusmede
kayit "Kayıt çipi (KAYIT yazısı bulunmalı): $(python3 test/ui.py yer 'KAYIT 00:0')"
dokun "Tuş takımı" 2; dokun "1" 1; dokun "2" 1; dokun "#" 1; cek g130-3-tus-takimi
dokun "Tuş takımını gizle" 2; cek g130-4-geri
dokunYa "Görüşmeyi bitir" 540 2180 3; adb emu gsm cancel 05324182790 >/dev/null 2>&1; sleep 3; adb shell input keyevent BACK
kayit "Görüşme ekranında çökme: $(adb logcat -d | grep -c 'FATAL EXCEPTION')"
}
if [ -f test/HIZLI ]; then
  kayit() { echo "$*" >> $S/${ON}-sonuc.txt; echo "SONUC: $*"; }
  son_arama_testi
  odak_bildirim_testi
  gorusme_testi
  adb logcat -d > $S/${ON}-logcat.txt; grep -c "FATAL EXCEPTION" $S/${ON}-logcat.txt; adb uninstall $PK >/dev/null; exit 0
fi

# ================= 1.18: gerçek telefon uygulaması gibi her işlem =================
kayit() { echo "$*" >> $S/${ON}-sonuc.txt; echo "SONUC: $*"; }
kisisay() { adb shell content query --uri content://com.android.contacts/contacts --projection _id 2>/dev/null | grep -c "Row"; }
kisi() { adb shell "content query --uri content://com.android.contacts/contacts --projection display_name:starred:pinned" 2>/dev/null | grep -i "$1" | tr -d '\r'; }
aramasay() { adb shell content query --uri content://call_log/calls --projection _id 2>/dev/null | grep -c "Row"; }
klavyeKapat() { adb shell input keyevent 111; sleep 1; }
adb shell cmd uimode night yes; sleep 2

# --- KİŞİLER: yeni kişi ---
ac --es test_sekme kisiler; cek kisiler
kayit "Başta rehberde $(kisisay) kişi"
dokun "Yeni kişi"; cek kisi-formu-bos
dokun "Ad" 1; adb shell input text "Deniz"; dokun "Soyad" 1; adb shell input text "Aksoy"; dokun "Şirket" 1; adb shell input text "Kombi%sServis"
dokun "Telefon" 1; adb shell input text "05551112233"; klavyeKapat
dokun "telefon ekle" 1; dokun "Telefon" 1; adb shell input text "02125550000"; klavyeKapat
dokun "cep" 1
cek kisi-formu-dolu
adb shell input swipe 540 1500 540 700 300; sleep 1; cek kisi-formu-kaydedilecek-yer
dokun "Bitti" 3; cek kisi-karti-yeni
kayit "Yeni kişi rehberde: [$(kisi 'Deniz Aksoy')]"
kayit "Yeni kişinin kaydedildiği hesap (com.google olmalı): $(adb shell "content query --uri content://com.android.contacts/raw_contacts --projection account_type:account_name:display_name" | grep -i deniz | tr -d '\r')"
# --- düzenle ---
dokun "Düzenle"; cek kisi-duzenle
dokun "Aksoy" 1; adb shell input keyevent KEYCODE_MOVE_END; for i in 1 2 3; do adb shell input keyevent 67; done; adb shell input text "su"; klavyeKapat
dokun "Bitti" 3; cek kisi-karti-duzenlendi
kayit "Düzenleme sonrası: [$(kisi 'Deniz Aks')]"
kayit "Düzenleme Gmail'e gidecek mi (dirty=1): $(adb shell "content query --uri content://com.android.contacts/raw_contacts --projection account_type:display_name:dirty:deleted" | grep -i deniz | tr -d '\r')"
dokun "Favorile" 2; cek kisi-karti-favori
kayit "Favori olarak işaretlendi (starred=1 olmalı): [$(kisi 'Deniz Aksu')]"
dokun "Paylaş" 3; cek kisi-paylas; adb shell input keyevent BACK; sleep 2
dokun "Geri" 2

# --- FAVORİLER ---
ac --es test_sekme favoriler; cek favoriler
dokun "Favori ekle"; cek favori-sec
dokun "Ali Demir" 2; cek favoriler-ali-eklendi
kayit "Ali favori: [$(kisi 'Ali Demir')]"
dokun "Düzenle"; cek favoriler-duzenle
dokun "Yukarı taşı" 2; cek favoriler-sira-degisti
kayit "Sıra (pinned): $(adb shell "content query --uri content://com.android.contacts/contacts --projection display_name:pinned --where starred=1" | tr -d '\r' | tr '\n' ' ')"
dokun "Favoriden çıkar" 2; cek favoriler-cikarildi
dokun "Bitti" 2
uzun "Ahmet Yılmaz"; cek favori-basili-menu; adb shell input keyevent BACK; sleep 1

# --- KİŞİLER: basılı tutma menüsü, toplu silme ---
ac --es test_sekme kisiler
uzun "Cem Arslan"; cek kisi-basili-menu; adb shell input keyevent BACK; sleep 1
yer=$(python3 test/ui.py yer "Ali Demir"); set -- $yer; adb shell input swipe 800 $2 480 $2 250; sleep 2; cek kisi-sola-kaydir
yer=$(python3 test/ui.py yer "Ali Demir"); set -- $yer; adb shell input tap 300 $2; sleep 2; adb shell input keyevent BACK; sleep 1
ac --es test_sekme kisiler
yer=$(python3 test/ui.py yer "Ali Demir"); set -- $yer; adb shell input swipe 200 $2 520 $2 250; sleep 2; cek kisi-saga-kaydir
once=$(kisisay)
dokun "Seç" 1; dokun "Burcu Şahin" 1; dokun "Cem Arslan" 1; cek kisiler-secim
dokun "Sil (2)" 2; cek kisiler-sil-onay
dokun "Sil" 3; cek kisiler-toplu-silindi
kayit "Toplu silme: önce $once kişi, sonra $(kisisay) kişi. Burcu kaldı mı: [$(kisi Burcu)]"
# --- kişi kartından silme ---
dokun "Deniz Aksu" 2; cek kisi-karti-acildi
adb shell input swipe 540 1900 540 400 300; sleep 1; adb shell input swipe 540 1900 540 400 300; sleep 1
dokun "Kişiyi Sil" 2; cek kisi-sil-onay; dokun "Kişiyi Sil" 3; cek kisi-silindi
kayit "Karttan silme, Deniz kaldı mı: [$(kisi Deniz)]"
kayit "Silme Gmail'e gidecek mi (Google kaydı deleted=1): $(adb shell "content query --uri content://com.android.contacts/raw_contacts --projection account_type:account_name:dirty:deleted:sourceid" | grep -i google | tr -d '\r' | tr '\n' ' ')"
# --- Gmail hesabına taşı (telefondaki kişi) ---
ac --es test_sekme kisiler; dokun "Ali Demir" 2
adb shell input swipe 540 1900 540 400 300; sleep 1; adb shell input swipe 540 1900 540 400 300; sleep 1
cek kisi-karti-kayitli-yer
dokun "Gmail Hesabına Taşı" 2; cek gmail-tasi-onay; dokun "Taşı" 3; cek gmail-tasindi
kayit "Ali taşındıktan sonra hesabı: $(adb shell "content query --uri content://com.android.contacts/raw_contacts --projection account_type:account_name:display_name:deleted" | grep -i 'Ali Demir' | tr -d '\r' | tr '\n' ' ')"

# --- SON ARAMALAR ---
ac --es test_sekme telefon; cek son-aramalar-tel-karti
dokun "Kapat" 1; ac --es test_sekme telefon; cek son-aramalar
kayit "Tel kartı Kapat sonrası görünüyor mu (0 olmalı): $(python3 test/ui.py has 'İnternette bir numaraya' | grep -c TAMAM)"
uzun "Ayşe Kaya"; cek son-basili-menu; adb shell input keyevent BACK; sleep 1
once=$(aramasay)
# kaydırma: sola Sil, sağa Engelle
yer=$(python3 test/ui.py yer "Bülent Usta"); set -- $yer; adb shell input swipe 800 $2 480 $2 250; sleep 2; cek son-sola-kaydir
yer=$(python3 test/ui.py yer "Bülent Usta"); set -- $yer; adb shell input tap 300 $2; sleep 2; cek son-acikken-dokun-kapandi
kayit "Açık satıra dokununca arama başladı mı (0 olmalı): $(adb shell dumpsys telecom | grep -c 'state=ACTIVE\|state=DIALING')"
yer=$(python3 test/ui.py yer "Bülent Usta"); set -- $yer; adb shell input swipe 200 $2 520 $2 250; sleep 2; cek son-saga-kaydir
python3 test/ui.py tap "Engelle" >/dev/null; sleep 2; cek son-kaydirip-engellendi
yer=$(python3 test/ui.py yer "Bülent Usta"); set -- $yer; adb shell input swipe 200 $2 520 $2 250; sleep 2; python3 test/ui.py tap "Engeli kaldır" >/dev/null; sleep 2
once=$(aramasay); yer=$(python3 test/ui.py yer "0312 555 21 40"); set -- $yer; adb shell input swipe 800 $2 480 $2 250; sleep 2; python3 test/ui.py tap "Sil" >/dev/null; sleep 2; cek son-kaydirip-silindi
kayit "Kaydırıp silme: önce $once, sonra $(aramasay) arama kaydı"
dokun "Düzenle" 1; dokun "Ayşe Kaya" 1; cek son-secim
dokun "Sil (1)" 2; cek son-sil-onay; dokun "Sil" 2; cek son-silindi
kayit "Son aramalardan silme: önce $once, sonra $(aramasay) kayıt"
dokun "Bitti" 1
ac --es test_sayfa "bilgi:05551230000"; cek numara-karti-rehberde-yok
dokun "Kaydet" 2; cek kisi-formu-numarali; dokun "Vazgeç" 1
ac --es test_sayfa "bilgi:05324182790"; cek kisi-karti-ahmet
ac --es test_sayfa "bilgi:05441119988"
adb shell input swipe 540 1900 540 400 300; sleep 1
dokun "Bu Arayanı Engelle" 2; cek numara-engellendi
kayit "Engel listesinde: $(adb shell content query --uri content://com.android.blockednumber/blocked 2>&1 | tr -d '\r' | head -3 | tr '\n' ' ')"
dokun "Engeli Kaldır" 2
ac --es test_sayfa ayarlar; cek ayarlar
dokun "Yeni kişiler" 1; cek ayarlar-yeni-kisiler-yeri; adb shell input keyevent BACK; sleep 1
# --- ENGELLENEN NUMARALAR: ekle, engelli numara arayınca çalmasın, toplu kaldır ---
adb shell content insert --uri content://com.android.blockednumber/blocked --bind original_number:s:05339990011 2>/dev/null
ac --es test_sayfa a_engellenenler; cek engellenenler
dokun "Engellenecek numara" 1; adb shell input text "05441119988"; klavyeKapat; dokun "Engelle" 2; cek engellenenler-eklendi
kayit "Engel listesi: $(adb shell content query --uri content://com.android.blockednumber/blocked --projection original_number 2>&1 | tr -d '\r' | tr '\n' ' ')"
adb shell input keyevent HOME; sleep 1
adb emu gsm call 05441119988; sleep 7; cek engelli-numara-aradi
adb emu gsm cancel 05441119988; sleep 3
kayit "Engelli numaranın araması geçmişte (type=6 engellendi demek): $(adb shell content query --uri content://call_log/calls --projection number:type --where "number='05441119988'" | tr -d '\r' | tr '\n' ' ')"
ac --es test_sekme telefon; cek son-aramalar-engellendi
ac --es test_sayfa a_engellenenler
dokun "Seç" 1; dokun "Tümünü Seç" 1; cek engellenenler-secim; dokun "Engeli Kaldır (" 2; dokun "Kaldır" 2; cek engellenenler-kaldirildi
kayit "Kaldırınca engel listesi: [$(adb shell content query --uri content://com.android.blockednumber/blocked --projection original_number 2>&1 | tr -d '\r')]"
ac --es test_sayfa a_mesajlar; cek mesajla-yanitlar
dokun "yanıt ekle" 1; dokun "Yanıt" 1; adb shell input text "Aksam%sararim"; klavyeKapat; cek mesajla-yanit-eklendi; dokun "Geri" 1

# --- İNTERNETTEKİ NUMARA (tel: bağlantısı) VE DİĞER UYGULAMALARDAN GELEN ARAMA İSTEKLERİ ---
adb shell input keyevent HOME; sleep 2
kayit "Varsayılan: $(adb shell cmd role get-role-holders android.app.role.DIALER | tr -d '\r')"
kayit "Tarayıcı tel: (DIAL+BROWSABLE) açan: $(adb shell cmd package resolve-activity --brief -a android.intent.action.DIAL -c android.intent.category.BROWSABLE -d tel:05551234567 | tail -1 | tr -d '\r')"
kayit "tel: (VIEW+BROWSABLE) açan: $(adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d tel:05551234567 | tail -1 | tr -d '\r')"
kayit "Tuş takımı (DIAL) açan: $(adb shell cmd package resolve-activity --brief -a android.intent.action.DIAL | tail -1 | tr -d '\r')"
kayit "Arama geçmişi (VIEW calls) açan: $(adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW -t vnd.android.cursor.dir/calls | tail -1 | tr -d '\r')"
adb shell am start -a android.intent.action.DIAL -c android.intent.category.BROWSABLE -d tel:05551234567 >/dev/null; sleep 3; cek tarayicidan-tel-baglantisi
kayit "Tel bağlantısından sonra öndeki ekran: $(adb shell dumpsys activity activities | grep -m1 topResumedActivity | tr -d '\r')"
adb shell input keyevent HOME; sleep 1
adb shell am start -a android.intent.action.VIEW -d tel:05324182790 >/dev/null; sleep 3; cek view-tel
adb shell input keyevent BACK; adb shell input keyevent HOME; sleep 1
kayit "Seçili metin menüsü (PROCESS_TEXT) listesinde: $(adb shell cmd package query-activities -a android.intent.action.PROCESS_TEXT -t text/plain | grep -c net.servisplus.arama)"
adb shell am start -a android.intent.action.PROCESS_TEXT -t text/plain --es android.intent.extra.PROCESS_TEXT "'Kombi servisi tel: 0312 555 44 33 hafta ici'" -n $PK/net.servisplus.arama.AnaEkran >/dev/null; sleep 3; cek secili-metinden-numara
adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "'Bizi arayin +90 532 111 22 33'" -n $PK/net.servisplus.arama.AnaEkran >/dev/null; sleep 3; cek paylasilan-metinden-numara
kayit "Kısayollar: $(adb shell dumpsys shortcut | grep -o 'id=tuslar\|id=kisiler\|id=kayitlar' | sort -u | tr '\n' ' ')"

# --- TUŞ KODU *#06# ---
ac --es test_sekme tuslar
for k in "*" "#" "0" "6" "#"; do python3 test/ui.py tap "$k" >/dev/null; sleep 0.5; done; sleep 2; cek tus-kodu-imei
dokun "Kapat" 1

# --- CEVAPSIZ ARAMA BİLDİRİMİ ---
adb shell input keyevent HOME; sleep 1
adb emu gsm call 05441112233; sleep 6; adb emu gsm cancel 05441112233; sleep 5
adb shell cmd statusbar expand-notifications; sleep 2; cek cevapsiz-bildirim
kayit "Cevapsız bildirimi bizde mi (1+ olmalı): $(adb shell dumpsys notification --noredact | grep -c 'cevapsiz_arama')"
adb shell cmd statusbar collapse; sleep 1

# --- GELEN ARAMA (ekran açık): Sessiz, mesajla reddet ---
ac --es test_sekme telefon
# 1.23: ekran açıkken üstte tek görünüm: kapsül var, sistemin açılır bildirimi yok
adb emu gsm call 05324182790; sleep 5; cek gelen-acik-kapsul
kayit "Ekran açıkken gelen arama: açılır kanal (0 olmalı)=$(adb shell dumpsys notification --noredact | grep -c 'channel=gelen_arama ') · sessiz kanal (1+)=$(adb shell dumpsys notification --noredact | grep -c 'gelen_arama_ekranda') · öndeki=$(adb shell dumpsys activity activities | grep -m1 topResumedActivity | grep -o 'net.servisplus[^ ]*' | tr -d '\r')"
adb shell input tap 420 237; sleep 3; cek gelen-kapsulden-ekran
dokun "Sessiz" 1; cek gelen-sessize-alindi
dokun "Mesaj" 2; cek gelen-mesaj-sayfasi
dokun "Özel mesaj yaz..." 2; adb shell input text "Toplantidayim%sbirazdan%sararim"; sleep 1; cek gelen-ozel-mesaj
dokun "Gönder" 3; cek mesajla-reddedildi
kayit "Mesajla reddetme (telefonun arama kaydı): $(adb shell dumpsys telecom | grep -i -m4 'sms\|respond\|reject' | tr -d '\r' | cut -c1-200 | tr '\n' ' ')"
adb root >/dev/null 2>&1; sleep 4
kayit "Gönderilen kısa mesajlar: $(adb shell content query --uri content://sms/sent --projection address:body 2>&1 | tr -d '\r' | head -3 | tr '\n' ' ')"
adb emu gsm cancel 05324182790; sleep 3

# --- 1.23: REDDET gerçekten hattı kapatsın (kapsül ve tam ekran) ---
adb shell input keyevent HOME; sleep 1
adb emu gsm call 05443334455; sleep 5; cek reddet-oncesi-kapsul
adb shell input tap 817 237; sleep 3
kayit "Kapsülden reddet sonrası şebeke (boş olmalı): $(adb emu gsm list 2>&1 | tr -d '\r' | grep -v '^OK' | tr '\n' ' ') · telefon: $(adb shell dumpsys telecom | grep -m2 -o 'state=[A-Z_]*' | tr '\n' ' ')"
cek reddet-sonrasi; adb emu gsm cancel 05443334455 >/dev/null 2>&1; sleep 2
kayit "Reddedilen arama geçmişte (type=5 reddedildi ya da 3 cevapsız): $(adb shell content query --uri content://call_log/calls --projection number:type --where "number='05443334455'" | tr -d '\r' | tr '\n' ' ')"
adb emu gsm call 05443334466; sleep 5; adb shell input tap 420 237; sleep 3; cek reddet-tam-ekran; dokun "Reddet" 3
kayit "Tam ekrandan reddet sonrası şebeke (boş olmalı): $(adb emu gsm list 2>&1 | tr -d '\r' | grep -v '^OK' | tr '\n' ' ')"
adb emu gsm cancel 05443334466 >/dev/null 2>&1; sleep 2

# --- GÖRÜŞME: her düğme ---
adb emu gsm call 05324182790; sleep 5
adb shell input tap 959 237; sleep 4; cek gorusme
cek gorusme-once; dokun "Hoparlör" 2; cek gorusme-hoparlor-degisti; dokun "Hoparlör" 2; cek gorusme-hoparlor-geri
dokun "Sessiz" 1; cek gorusme-sessiz; dokun "Sessiz" 1
dokun "Beklet" 3; cek gorusme-beklet; dokun "Beklet" 3; cek gorusme-devam
dokun "Tuş takımı" 1; cek gorusme-tus-takimi; dokun "Tuş takımı" 1
dokun "Kayıt" 2; cek gorusme-kayit-durdu; dokun "Kayıt" 2; cek gorusme-kayit-basladi
sleep 4
dokun "Kişiler" 3; cek gorusmede-kisiler
adb shell input tap 470 187; sleep 3; cek kapsulle-geri
dokunYa "Görüşmeyi bitir" 540 2180 0.8; n=$((n+1)); adb exec-out screencap -p > $S/$(printf "%s%02d-%s.png" $ON $n arama-sonu-ozet); echo "FOTO arama-sonu-ozet"
sleep 3; adb emu gsm cancel 05324182790; sleep 2

# --- GELEN ARAMA (ekran kilitli): kaydırarak cevapla ---
adb shell locksettings set-pin 1111; sleep 1
adb shell input keyevent 26; sleep 3
adb emu gsm call 05449021735; sleep 7; cek gelen-kilitli
kayit "Kilit ekranı: $(adb shell dumpsys window | grep -m2 -o 'mShowingLockscreen=[a-z]*\|KeyguardShowing=[a-z]*\|keyguardShowing=[a-z]*' | tr -d '\r' | tr '\n' ' ')"
yer=$(python3 test/ui.py yer "Kaydırarak cevapla")
if [ -n "$yer" ] && [ "${yer#BULUNAMADI}" = "$yer" ]; then set -- $yer; adb shell input swipe $1 $2 1040 $2 700; kayit "Kaydırıcı bulundu ($yer), kaydırıldı"; else kayit "Kaydırıcı görünmedi (ekran kilitli sayılmadı)"; python3 test/ui.py tap "Cevapla"; fi
sleep 5; cek kilitliyken-cevaplandi
kayit "Kaydırınca görüşme: $(adb shell dumpsys telecom | grep -m3 -o 'state=[A-Z]*' | tr '\n' ' ')"
sleep 3; dokunYa "Görüşmeyi bitir" 540 2180 2
adb emu gsm cancel 05449021735; sleep 2
adb shell locksettings clear --old 1111; sleep 1; adb shell input keyevent 26; sleep 1; adb shell input keyevent 82; adb shell wm dismiss-keyguard; sleep 2

# --- KAYITLAR: dinle, paylaş, toplu sil ---
ac --es test_sekme kayitlar; cek kayitlar
kayit "Kayıt sayısı: $(adb shell run-as $PK ls files/gorusmeler 2>/dev/null | wc -l)"
dokun "Dinle" 2; cek kayit-caliyor
dokun "Durdur" 1
uzun "Ahmet Yılmaz"; cek kayit-basili-menu; adb shell input keyevent BACK; sleep 1
dokun "Seç" 1; dokun "Tümünü Seç" 1; cek kayitlar-tumu-secili
dokun "Paylaş" 3; cek kayit-paylas; adb shell input keyevent BACK; sleep 2
dokun "Sil (" 2; cek kayit-sil-onay; dokun "Sil" 2; cek kayitlar-silindi
kayit "Silmeden sonra kayıt dosyası: $(adb shell run-as $PK ls files/gorusmeler 2>/dev/null | wc -l)"


# ================= 1.26: AYARLAR, SIM ADI, YİNELENEN KİŞİLER, MENÜ, HARF ÇUBUĞU, ÇALIYOR =================
ac --es test_sekme telefon; sleep 2; cek son-aramalar-dort-sekme
kayit "Sekme çubuğunda Kayıtlar (BULUNAMADI olmalı): $(python3 test/ui.py yer 'Kayıtlar') · Son Aramalar'da odak düğmesi (BULUNAMADI olmalı): $(python3 test/ui.py yer 'Odak')"
ac --es test_sayfa ayarlar; sleep 2; cek ayarlar-ust
adb shell input swipe 540 1700 540 700 500; sleep 1; cek ayarlar-orta
adb shell input swipe 540 1700 540 500 500; sleep 1; cek ayarlar-alt
adb shell input swipe 540 1700 540 500 500; sleep 1; cek ayarlar-en-alt
ac --es test_sayfa ayarlar; sleep 2
for i in 1 2 3; do adb shell input swipe 540 600 540 1800 300; done; sleep 1
dokun "SIM adı" 2; cek sim-adi-duzenle
dokun "SIM adı" 1; adb shell input keyevent KEYCODE_MOVE_END; for i in $(seq 1 30); do adb shell input keyevent 67; done; adb shell input text "Is%sHatti"; sleep 1; dokun "Kaydet" 2; cek sim-adi-degisti
kayit "SIM adı değişti (ekranda İS HATTI ya da Is Hatti): $(python3 test/ui.py yer 'Is Hatti') / $(python3 test/ui.py yer 'SIM 1 · IS HATTI')"
ac --es test_sayfa kayitlar; sleep 2; cek ayarlardan-kayitlar
dokun "Ayarlar" 2; cek kayitlardan-geri
# yinelenen kişiler
ac --es test_yinele 1; sleep 3
kayit "Birleştirmeden önce 05329990011 kaç kişide (2 olmalı): $(adb shell content query --uri content://com.android.contacts/data/phones --projection contact_id --where "data1 LIKE '%999%00%11'" | tr -d '\r' | grep -o 'contact_id=[0-9]*' | sort -u | wc -l)"
ac --es test_sayfa a_yinelenen; sleep 4; cek yinelenen-kisiler
dokun "Tümünü Birleştir" 4; cek yinelenen-birlestirildi
kayit "Birleştirmeden sonra 05329990011 kaç kişide (1 olmalı): $(adb shell content query --uri content://com.android.contacts/data/phones --projection contact_id --where "data1 LIKE '%999%00%11'" | tr -d '\r' | grep -o 'contact_id=[0-9]*' | sort -u | wc -l) · günlük: $(adb logcat -d -s Yinelenen | tr -d '\r' | tail -2 | tr '\n' ' ')"
# basılı tutma menüsü (titreşim + bulanık arka + yaylı açılış)
ac --es test_sekme kisiler; sleep 3
adb shell input swipe 300 700 300 700 900; sleep 1; cek kisiler-basili-tutma-menusu
adb shell input keyevent BACK; sleep 1
ac --es test_sekme telefon; sleep 2
adb shell input swipe 300 620 300 620 900; sleep 1; cek son-aramalar-basili-tutma-menusu
adb shell input keyevent BACK; sleep 1
# harf çubuğu: basılı tutarken büyük harf
ac --es test_sekme kisiler; sleep 3
adb shell input motionevent DOWN 1066 900; sleep 0.4; adb shell input motionevent MOVE 1066 1250; sleep 0.6; cek kisiler-harf-cubugu-basili; adb shell input motionevent UP 1066 1250; sleep 1
# hızlı arama sayfası
ac --es test_sayfa a_hizli; sleep 2; cek hizli-arama
# giden arama: karşı taraf çalınca "Çalıyor"
kayit "Ayrıntılı telefon durumu izni (granted=true ise Çalıyor yazabilir): $(adb shell dumpsys package $PK | grep -m1 -o 'READ_PRECISE_PHONE_STATE: granted=[a-z]*')"
adb logcat -c
adb shell am start -a android.intent.action.CALL -d tel:05551230099 >/dev/null; sleep 6; cek giden-arama-caliyor
kayit "Giden aramada durum yazısı (Çalıyor ya da Aranıyor): $(python3 test/ui.py yer 'Çalıyor') / $(python3 test/ui.py yer 'Aranıyor') · Rehberde yazısı (BULUNAMADI olmalı): $(python3 test/ui.py yer 'Rehberde') · günlük: $(adb logcat -d -s KarsiCalma | tr -d '\r' | tail -3 | tr '\n' ' ')"
adb emu gsm accept 05551230099; sleep 4; cek giden-arama-acildi
dokunYa "Görüşmeyi bitir" 540 2180 3; adb emu gsm cancel 05551230099 >/dev/null 2>&1; sleep 2; adb shell input keyevent BACK

# ================= 1.27: NUMARAYA BASILI TUTUNCA KOPYALA =================
uzunbas() { xy=$(python3 test/ui.py yer "$1"); set -- $xy; [ -n "$2" ] && [ "$1" != "BULUNAMADI:" ] && adb shell input swipe $1 $2 $1 $2 900; sleep 1; }
ac --es test_sayfa "bilgi:08509010240"; sleep 2
adb logcat -c; uzunbas "0850 901 02 40"; cek numara-basili-kopyalandi
kayit "Kişi kartında büyük numaraya basılı tutunca (kopyalandı olmalı): $(adb logcat -d -s NumaraKopyala | grep -c kopyalandı)"
adb logcat -c; uzunbas "telefon"
kayit "Kişi kartında telefon satırına basılı tutunca (1 olmalı, arama başlamamalı): $(adb logcat -d -s NumaraKopyala | grep -c kopyalandı) · şebeke: $(adb emu gsm list 2>&1 | tr -d '\r' | grep -v '^OK' | tr '\n' ' ')"

son_arama_testi
odak_bildirim_testi

# ================= 1.22: ODAK (iPhone düzeni) =================
odakacik() { adb shell dumpsys notification --noredact | grep -c "android.title=String (.*odağı açık"; }
odaklog() { adb logcat -d | grep -i "OdakServisi\|CallScreening" | tail -3 | tr -d '\r' | tr '\n' ' '; }
telecomDurum() { adb shell dumpsys telecom | grep -m3 -o "state=[A-Z_]*" | tr '\n' ' '; }
zenmod() { adb shell dumpsys notification | grep -m1 -o "mZenMode=[A-Z_]*" | tr -d '\r'; }
zenkural() { adb shell dumpsys notification | grep -o "condition://net.servisplus.arama/odak/[a-z0-9]*" | sort -u | tr -d '\r' | tr '\n' ' '; }
onde() { adb shell dumpsys activity activities | grep -m1 topResumedActivity | grep -o "net.servisplus[^ ]*" | tr -d '\r'; }
ac --es test_sekme telefon; cek odak-dugmesi-kapali
ac --es test_sayfa a_odak; cek odak-ayarlar-listesi
adb shell input swipe 540 1700 540 600 400; sleep 1; cek odak-ayarlar-listesi-asagi
ac --es test_sayfa odak:is; cek odak-is-sayfasi
adb shell input swipe 540 1700 540 600 400; sleep 1; cek odak-is-sayfasi-2
adb shell input swipe 540 1700 540 600 400; sleep 1; cek odak-is-sayfasi-3
ac --es test_sayfa odak_kisiler:is; cek odak-kisiler
dokun "Ekle" 2; cek odak-kisi-secimi; dokun "Ali Demir" 1; dokun "Bitti" 2; cek odak-kisiler-ali-eklendi
dokun "Aramalara İzin Ver" 2; cek odak-aramalara-izin-ver; dokun "Favoriler" 1; cek odak-izin-favoriler
dokun "İzin Verilen Kişiler" 1; adb shell input keyevent BACK; sleep 2
ac --es test_odak_mod "is,sustur" --es test_sayfa odak_kisiler:is; cek odak-kisiler-sessize-al
ac --es test_odak_mod "is,izin" --es test_sayfa odak_zaman:is:0; cek odak-zamanlama
dokun "Cumartesi" 1; cek odak-zamanlama-cumartesi; dokun "Cumartesi" 1
ac --es test_sayfa odak_sec:is:kime; cek odak-otomatik-yanit-kime
ac --es test_sayfa odak_mesaj:is; cek odak-otomatik-yanit-mesaj
ac --es test_sayfa odak_yeni; cek odak-yeni; dokun "Okul" 1; cek odak-yeni-okul; dokun "Oluştur" 2; cek odak-yeni-olusturuldu
ac --es test_sayfa a_odak; cek odak-ayarlar-listesi-okul
# Son Aramalar'daki düğme: kontrol paneli tarzı odak listesi
ac --es test_sekme telefon; dokun "Odak" 2; cek odak-liste
dokun "İş seçenekleri" 1; cek odak-liste-secenekler
dokun "1 saat için" 2; cek odak-liste-is-1-saat-izin-sorusu
dokun "Vazgeç" 1; cek odak-liste-is-1-saat
kayit "Listeden açınca açık odak bildirimi (1 olmalı): $(odakacik)"
kayit "Odak bildirim yazısı: $(adb shell dumpsys notification --noredact | grep -A40 'odak_durum' | grep -o 'android.title=[^)]*' | head -1 | tr -d '\r')"
adb shell input keyevent BACK; sleep 1
ac --es test_sekme telefon; cek odak-acik-son-aramalar
ac --es test_sayfa a_odak; cek odak-listesi-acik
# İzinsiz numara arıyor: çalmadan reddedilmeli (İş odağı, izinli: Ali Demir)
ac --es test_odak is --es test_odak_ayar "is,reddet,-"; sleep 1
adb shell input keyevent HOME; sleep 1
adb emu gsm call 05447776655; sleep 3; kayit "İzinsiz aramada telefon durumu (boş ya da DISCONNECTED olmalı): $(telecomDurum)"; cek odak-izinsiz-aradi; sleep 3
adb emu gsm cancel 05447776655; sleep 3
kayit "İzinsiz arama geçmişte: $(adb shell content query --uri content://call_log/calls --projection number:type --where "number='05447776655'" | tr -d '\r' | tr '\n' ' ')"
adb emu gsm call 05447776655; sleep 5; kayit "Tekrar eden aramada durum (RINGING olmalı): $(telecomDurum)"; cek odak-tekrar-eden-caldi
adb emu gsm cancel 05447776655; sleep 3
adb emu gsm call 05052116308; sleep 5; kayit "İzinli kişide durum (RINGING olmalı): $(telecomDurum)"; cek odak-izinli-caldi
adb emu gsm cancel 05052116308; sleep 3
ac --es test_odak_ayar "is,reddet,mesaj"; adb shell input keyevent HOME; sleep 1
adb emu gsm call 05448889900; sleep 6; kayit "Mesajlı reddetmede durum: $(telecomDurum)"
adb emu gsm cancel 05448889900; sleep 3
kayit "Odak mesajı gitti mi: $(adb shell content query --uri content://sms/sent --projection address:body 2>&1 | tr -d '\r' | tail -3 | tr '\n' ' ')"
ac --es test_odak_ayar "is,sessiz,-"; adb shell input keyevent HOME; sleep 1
adb emu gsm call 05446665544; sleep 5; kayit "Sessize alınan aramada durum (RINGING, ekran açılmamalı): $(telecomDurum) · öndeki: $(onde)"; cek odak-sessize-alindi
adb emu gsm cancel 05446665544; sleep 3
# Sessize Al modu: listedeki kişi (Ali Demir) susturulur, yabancı numara çalar
ac --es test_odak_mod "is,sustur" --es test_odak_ayar "is,reddet,-"; adb shell input keyevent HOME; sleep 1
adb emu gsm call 05052116308; sleep 4; kayit "Sessize Al modunda listedeki kişi (boş ya da DISCONNECTED olmalı): $(telecomDurum)"; adb emu gsm cancel 05052116308; sleep 3
adb emu gsm call 05441112233; sleep 5; kayit "Sessize Al modunda yabancı numara (RINGING olmalı): $(telecomDurum)"; adb emu gsm cancel 05441112233; sleep 3
ac --es test_odak_mod "is,izin"
ac --es test_sekme telefon; cek odak-reddedilenler-listede
kayit "Süzgeç günlüğü: $(odaklog)"
# WhatsApp aramaları (emülatörde WhatsApp yok: aynı biçimde örnek gelen arama bildirimi; izni kabukla veriyoruz)
adb shell cmd notification allow_listener $PK/net.servisplus.arama.OdakBildirimDinleyici; sleep 2
ac --es test_odak is --es test_wa ac --es test_sayfa a_odak; sleep 2; cek odak-whatsapp-acik
adb logcat -c
ac --es test_wa_arama Yabanci_Kisi; sleep 4
kayit "WhatsApp izinsiz arayan (reddedilmeli): $(adb logcat -d -s OdakWhatsApp | tr -d '\r' | grep -o 'reddedildi.*\|TEST_WA_REDDEDILDI.*' | tr '\n' ' ')"
adb logcat -c
ac --es test_wa_arama Ali_Demir; sleep 4
kayit "WhatsApp izinli kişi (boş olmalı, bildirim duruyor): $(adb logcat -d -s OdakWhatsApp | tr -d '\r' | grep -o 'reddedildi.*\|TEST_WA_REDDEDILDI.*' | tr '\n' ' ') · bildirim: $(adb shell dumpsys notification --noredact | grep -c 'android.title=String (Ali Demir')"
adb shell cmd statusbar expand-notifications; sleep 2; cek whatsapp-izinli-bildirim-duruyor; adb shell cmd statusbar collapse
# 1.23: WhatsApp aramaları Son Aramalar'da: Ali Demir cevaplandı, 6 sn konuştu
ac --es test_wa_gorusme Ali_Demir; sleep 6; ac --es test_wa_bitir 1; sleep 2
ac --es test_sekme telefon; sleep 2; cek son-aramalar-whatsapp
kayit "Son Aramalar'da WhatsApp satırları: $(python3 test/ui.py yer 'WhatsApp · odakta reddedildi') / $(python3 test/ui.py yer 'WhatsApp · gelen')"
ac --es test_odak kapat; sleep 1; ac --es test_odak is
# Telefonun Rahatsız etmeyin ayarıyla eşleme (izni emülatörde kabukla veriyoruz; telefonda kullanıcı verir)
adb shell cmd notification allow_dnd $PK; sleep 1
ac --es test_odak_esle ac --es test_sayfa a_odak; sleep 2; cek odak-esle-acik
kayit "Eşlemede telefona eklenen odak kuralları: $(zenkural)"
kayit "İş açıkken telefonun Rahatsız etmeyin durumu (IMPORTANT_INTERRUPTIONS olmalı): $(zenmod)"
# 1.25: odakta izinli uygulamalar
ac --es test_sayfa odak:is; sleep 2; cek odak-detay-uygulamalar-karti
ac --es test_sayfa odak_uyg:is; sleep 2; cek odak-uygulamalar-bos
dokun "Ekle" 4; cek odak-uygulama-ekle
dokun "Chrome" 1; dokun "Settings" 1; cek odak-uygulama-ekle-secildi
dokun "Bitti" 2; cek odak-uygulamalar-secildi
kayit "Uygulamalar sayfasında seçilenler (iki sayı, boş olmamalı): $(python3 test/ui.py yer 'Chrome çıkar') / $(python3 test/ui.py yer 'Settings çıkar')"
dokun "Sessize Al" 1; cek odak-uygulamalar-sessize-al; dokun "İzin Ver" 1
ac --es test_uyg "is,izin,com.android.chrome"; adb shell input keyevent HOME; sleep 1
adb logcat -c; ac --es test_uyg_bildirim com.android.chrome; sleep 3
ac --es test_uyg_bildirim com.android.settings; sleep 3
kayit "İzin Ver modunda: Chrome uyarılmalı, Ayarlar sessiz kalmalı: $(adb logcat -d -s OdakUyg | tr -d '\r' | grep -o 'uyarıldı.*\|sessizde kaldı.*' | tr '\n' ' ')"
ac --es test_uyg "is,sustur,com.android.chrome"; sleep 1
adb logcat -c; ac --es test_uyg_bildirim com.android.chrome; sleep 3
ac --es test_uyg_bildirim com.android.settings; sleep 3
kayit "Sessize Al modunda: Chrome sessiz kalmalı, Ayarlar uyarılmalı: $(adb logcat -d -s OdakUyg | tr -d '\r' | grep -o 'uyarıldı.*\|sessizde kaldı.*' | tr '\n' ' ')"
adb shell cmd statusbar expand-notifications; sleep 2; cek izinli-uygulama-bildirimleri; adb shell cmd statusbar collapse
ac --es test_uyg "is,izin,com.android.chrome|com.android.settings"
# 1.26: izinli kişiden (Ali Demir) gelen WhatsApp mesajı sesle gelsin, izinsiz kişiden gelen sessiz kalsın
ac --es test_uyg "is,izin,"; sleep 1
adb logcat -c; ac --es test_uyg_kisi com.whatsapp,Ali_Demir; sleep 3
ac --es test_uyg_kisi com.whatsapp,Yabanci_Kisi; sleep 3
kayit "İzinli kişiden WhatsApp mesajı (izinli kişi Ali Demir + sessizde kaldı com.whatsapp olmalı): $(adb logcat -d -s OdakUyg | tr -d '\r' | grep -o 'izinli kişi.*\|uyarıldı.*\|sessizde kaldı.*' | tr '\n' ' ')"
kayit "İzinli kişi uyarısı kendi kanalımızla mı (kanalla uyarıldı, kanal aşar: true olmalı): $(adb logcat -d -s OdakUyg | tr -d '\r' | grep -o 'kanalla uyarıldı\|rahatsız etmeyini aşar: [a-z]*\|alarm sesiyle.*' | sort -u | tr '\n' ' ') · kopya bildirim: $(adb shell dumpsys notification --noredact | grep -c 'odak_izinli_')"
adb shell cmd statusbar expand-notifications; sleep 2; cek izinli-kisi-bildirimi-sesli; adb shell cmd statusbar collapse
kayit "Rahatsız etmeyin kuralı mesajları geçirmiyor (allowMessagesFrom=none ya da boş): $(adb shell dumpsys notification | grep -o 'messages=[A-Z_]*\|allowMessagesFrom=[a-z]*\|priorityMessageSenders=[0-9]*' | sort -u | tr -d '\r' | tr '\n' ' ')"
adb shell input keyevent HOME; sleep 1
adb emu gsm call 05052116308; sleep 4; kayit "Rahatsız etmeyin açıkken izinli kişi (RINGING olmalı, İzin modu): $(telecomDurum)"; adb emu gsm cancel 05052116308; sleep 3
adb shell am start -a android.settings.ZEN_MODE_SETTINGS >/dev/null; sleep 3; cek telefon-rahatsiz-etmeyin
adb shell input swipe 540 1700 540 600 400; sleep 1; cek telefon-rahatsiz-etmeyin-2
adb shell input swipe 540 1700 540 600 400; sleep 1; cek telefon-rahatsiz-etmeyin-3
adb shell am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:$PK >/dev/null; sleep 3; cek telefon-uygulama-bilgisi
kayit "Uygulama ayarları girişi (1 olmalı): $(adb shell cmd package query-activities -a android.intent.action.APPLICATION_PREFERENCES 2>/dev/null | grep -c 'servisplus')"
adb shell am start -a android.intent.action.APPLICATION_PREFERENCES -p $PK >/dev/null; sleep 3; cek uygulama-ayarlari-acildi
ac --es test_odak kapat; sleep 2; kayit "Odak kapanınca Rahatsız etmeyin (OFF olmalı): $(zenmod)"
# Kontrol paneli düğmesi: dokununca odak listesi açılır
adb shell cmd statusbar add-tile $PK/net.servisplus.arama.OdakKutucuk 2>&1 | head -1
sleep 2; adb shell cmd statusbar expand-settings; sleep 3; cek odak-kontrol-paneli
adb shell cmd statusbar click-tile $PK/net.servisplus.arama.OdakKutucuk 2>&1 | head -1; sleep 3; cek odak-panelden-liste
kayit "Düğmeye dokununca öndeki ekran (OdakPanelEkran olmalı): $(onde)"
dokun "İş aç" 2; cek odak-panelden-is-acildi
kayit "Panelden açınca açık odak bildirimi (1 olmalı): $(odakacik) · Rahatsız etmeyin: $(zenmod)"
dokun "İş kapat" 2; cek odak-panelden-is-kapandi
kayit "Panelden kapatınca açık odak bildirimi (0 olmalı): $(odakacik) · Rahatsız etmeyin: $(zenmod)"
kayit "Odak bitti özeti bildirimi: $(adb shell dumpsys notification --noredact | grep -o 'android.title=String (.*odağı bitti' | head -1)"
adb shell input keyevent BACK; sleep 1
# Düğmeye basılı tutma (sistem bu isteği gönderir)
adb shell am start -a android.service.quicksettings.action.QS_TILE_PREFERENCES -p $PK >/dev/null; sleep 3; cek odak-basili-tutma-liste
kayit "Basılı tutunca öndeki ekran (OdakPanelEkran olmalı): $(onde)"
dokun "Ayarlar" 3; cek odak-listeden-ayarlar
# Bildirim panelinde odak bildirimi
ac --es test_odak is; adb shell input keyevent HOME; sleep 1; adb shell cmd statusbar expand-notifications; sleep 2; cek odak-bildirimi
adb shell cmd statusbar collapse; sleep 1
ac --es test_odak kapat; sleep 2
adb shell am start -n $PK/net.servisplus.arama.AnaEkran --ez odak_ozet true >/dev/null; sleep 3; cek odak-bitti-ozeti
ac --es test_odak_esle kapat; sleep 2; kayit "Eşleme kapatınca kalan kurallar (boş olmalı): $(zenkural) · uygulamanın kural sayısı: $(adb shell dumpsys notification | grep -c 'pkg=net.servisplus.arama')"
kayit "OdakZen günlüğü: $(adb logcat -d -s OdakZen | tail -8 | tr -d '\r' | tr '\n' ' ')"
kayit "Silinen kurallar bölümü: $(adb shell dumpsys notification | grep -o -i 'deletedRules[^}]\{0,80\}' | head -2 | tr -d '\r' | tr '\n' ' ')"
adb shell am start -a android.settings.ZEN_MODE_SETTINGS >/dev/null; sleep 3; adb shell input swipe 540 1700 540 600 400; sleep 1; cek telefon-rahatsiz-etmeyin-esleme-kapali
ac --es test_sayfa a_odak; cek odak-listesi-son
# Kaydırma yarıda bırakılınca düğme açık kalır
ac --es test_sekme telefon; sleep 1
Y=$(python3 test/ui.py yer "0544 666 55 44" | awk '{print $2}'); [ -n "$Y" ] && { adb shell input swipe 900 $Y 620 $Y 350; sleep 1; cek kaydir-yarim-acik; adb shell input tap 300 $Y; sleep 1; cek kaydir-kapandi; }

# --- 1.23: listelerde kaydırma yeri korunsun ---
ac --es test_sekme kisiler; adb shell input swipe 540 1800 540 700 300; sleep 2; cek kisiler-asagi
y1=$(python3 test/ui.py yer "Merkez Ofis" | awk '{print $2}')
dokun "Merkez Ofis" 3; cek kisi-karti-asagidan; adb shell input keyevent BACK; sleep 3; cek kisiler-geri-donunce
y2=$(python3 test/ui.py yer "Merkez Ofis" | awk '{print $2}')
kayit "Kişilerde geri gelince yer (iki sayı aynı olmalı): $y1 $y2"
ac --es test_sekme tuslar; cek tus-takimi-yerlesim
kayit "Tuş takımında Ara düğmesi ile alt çubuk arası: ara=$(python3 test/ui.py yer 'Ara' | awk '{print $2}') kayıtlar sekmesi=$(python3 test/ui.py yer 'Kayıtlar' | awk '{print $2}')"

# --- AÇIK MOD ---
adb shell cmd uimode night no; sleep 2
ac --es test_sekme telefon; cek acik-son-aramalar
dokun "Düzenle" 1; dokun "Bülent Usta" 1; cek acik-son-duzenle; dokun "Bitti" 1
ac --es test_sekme kisiler; cek acik-kisiler
dokun "Seç" 1; dokun "Ali Demir" 1; cek acik-kisiler-secim; dokun "Vazgeç" 1
dokun "Yeni kişi"; cek acik-kisi-formu; dokun "Vazgeç" 1
ac --es test_sayfa "bilgi:05324182790"; cek acik-kisi-karti
ac --es test_sekme favoriler; cek acik-favoriler; dokun "Düzenle" 1; cek acik-favoriler-duzenle; dokun "Bitti" 1
ac --es test_sekme tuslar; cek acik-tuslar
ac --es test_sekme kayitlar; cek acik-kayitlar
ac --es test_sayfa ayarlar; cek acik-ayarlar
adb shell cmd uimode night yes; sleep 2

# --- Son Aramalar: Tümünü temizle ---
ac --es test_sekme telefon
dokun "Düzenle" 1; dokun "Temizle" 2; cek temizle-onay; dokun "Tümünü Temizle" 2; cek temizlendi
kayit "Temizledikten sonra arama geçmişi: $(aramasay) kayıt"

adb logcat -d > $S/${ON}-logcat.txt
grep -B2 -A25 "FATAL EXCEPTION" $S/${ON}-logcat.txt | head -150 > $S/${ON}-hatalar.txt
echo "HATA SATIRI: $(wc -l < $S/${ON}-hatalar.txt)"
head -60 $S/${ON}-hatalar.txt
adb uninstall $PK >/dev/null
exit 0
