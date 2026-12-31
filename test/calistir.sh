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

ac --es test_ornek 1 --es test_sekme tuslar
cek tuslar
ac --es test_sekme gecmis; cek gecmis
sleep 2; uzun "Ahmet"; cek gecmis-uzun-basma; adb shell input keyevent BACK; sleep 1
ac --es test_sekme rehber; cek rehber
ac --es test_sekme seslerim; cek seslerim
adb shell input swipe 540 1800 540 600 300; sleep 1; cek seslerim-alt
ac --es test_sekme seslerim
dokun "Yeni ses kaydet" 4; cek ses-kaydediliyor
dokun "Bitir" 2; cek ses-ad-ver
dokun "Kaydet" 2; cek ses-kaydedildi
dokun "Hoş geldiniz" 2; cek onizleme-caliyor
ac --es test_sayfa menu; cek telesekreter-menusu
dokun "Muhasebe" 2; cek menu-ses-sec; adb shell input keyevent BACK; sleep 1
ac --es test_sayfa yazidan; cek yazidan-ses
dokun "Hazır metinler" 2; cek hazir-metinler; adb shell input keyevent BACK; sleep 1
adb shell input swipe 540 1800 540 700 300; sleep 1; cek yazidan-ses-alt
python3 test/ui.py tap "Kaydetmeden önce dinle" ; sleep 4; cek on-dinleme
ac --es test_sayfa toplu; cek toplu-engelle
dokun "Ali Demir" 1; dokun "Ayşe Kaya" 1; cek toplu-secili
python3 test/ui.py tap "numarayı engelle"; sleep 2; cek toplu-sonrasi
ac --es test_sayfa kayitlar; cek gorusme-kayitlari
ac --es test_sayfa kurulum; cek kurulum
[ "$ON" = "y" ] && {
  ac --es test_sekme ayarlar; cek ayarlar; adb shell input swipe 540 1800 540 600 300; sleep 1; cek ayarlar-alt
  dokun "Gelişmiş ayarlar" 2; cek gelismis; adb shell input keyevent BACK; sleep 1; cek gelismis-geri
  for p in a_kapsul a_plan a_telesekreter a_hat:ilk a_mesai a_bekle a_sesler a_kayit a_yontem a_hatlar a_engel a_liste a_engellenen; do ac --es test_sayfa $p; cek ${p/:/-}; done
  ac --es test_sayfa a_kayit; adb shell input swipe 540 1800 540 600 300; sleep 1; cek a_kayit-alt
  ac --es test_sekme telesekreter; dokun "Yazıyla" 2; cek yaziyla-olustur; adb shell input swipe 540 1800 540 700 300; sleep 1; cek yaziyla-alt; adb shell input keyevent BACK; sleep 1; cek geri-telesekreter
}
ac --es test_sekme gecmis; dokun "Diğer seçenekler" 2; cek uc-nokta-menusu; adb shell input keyevent BACK; sleep 1
dokun "Engellenen" 2; cek engellenen-listesi; dokun "Tümü" 1
ac --es test_sekme favoriler; cek favoriler
ac --es test_sekme telesekreter; cek telesekreter-sekmesi; adb shell input swipe 540 1800 540 600 300; sleep 1; cek telesekreter-alt
ac --es test_sekme tuslar
for k in 0 5 3 2 4 1 8 2 7 9 0; do python3 test/ui.py tap "$k" >/dev/null; done
sleep 1; cek tuslar-numara-yazildi

# --- Gelen arama (elle) ---
ac --es test_hat "menu,her,0" --es test_sekme tuslar
adb emu gsm call 05324182790; sleep 4; cek gelen-arama
dokunYa "Telesekreterle aç" 810 1690 4; cek gorusme-karsilama
sleep 2; cek gorusme-menu-bekliyor
dokunYa "Servis" 540 1025 3; cek gorusme-tus-2
dokunYa "Görüşmeyi devral" 540 1214 3; cek gorusme-devralindi
dokunYa "Karşıya ses" 900 1700 2; cek gorusme-ses-sayfasi
dokunYa "Bekleme müziği" 750 1500 3; cek gorusme-ses-caliyor
adb shell input keyevent BACK; sleep 2; cek gorusme-ses-calarken
dokunYa "Tuş takımı" 180 2160 2; cek gorusme-tus-takimi; dokunYa "Tuş takımı" 180 2160 1
dokunYa "Kayıt" 180 1700 3; cek gorusme-kayit
adb shell input tap 540 2160; sleep 0.8; n=$((n+1)); adb exec-out screencap -p > $S/$(printf "%s%02d-%s.png" $ON $n gorusme-bitti); echo "FOTO gorusme-bitti"
sleep 3; cek ozet-kapandi
adb emu gsm cancel 05324182790; sleep 2

# --- Gelen arama (kendisi açsın) ---
ac --es test_hat "menu,her,1" --es test_sekme tuslar
adb emu gsm call 05051112233; sleep 7; cek otomatik-acildi
sleep 5; cek otomatik-menu
adb shell input keyevent HOME; sleep 3; cek kapsul-sekreter
adb shell cmd statusbar expand-notifications; sleep 2; cek kapsul-bildirim; adb shell cmd statusbar collapse; sleep 1
adb shell input tap 706 187; sleep 3; cek kapsul-devral-sonrasi
adb shell input keyevent HOME; sleep 3; cek kapsul-konusma
adb shell input tap 470 187; sleep 3; cek kapsul-dokun-geri
dokunYa "Görüşmeyi devral" 540 1214 3; cek otomatik-devral
dokun "Görüşmeyi bitir" 3
adb emu gsm cancel 05051112233; sleep 2

# --- Başka işteyken gelen arama (kapsül) ---
ac --es test_hat "menu,elle,0" --es test_sekme tuslar
adb shell input keyevent HOME; sleep 2
adb emu gsm call 05337776655; sleep 5; cek kapsul-gelen
adb shell input keyevent HOME; sleep 3; cek kapsul-gelen-evde
adb shell input swipe 540 250 540 20 200; sleep 2; cek kapsul-gelen-serit-kalkinca
adb shell input tap 960 187; sleep 3; cek kapsul-gelen-cevaplandi
adb emu gsm cancel 05337776655; sleep 3; cek kapsul-kalkti

# --- Engellenen numara ---
ac --es test_hat "menu,elle,0" --es test_spam 05449998877 --es test_sekme tuslar
adb emu gsm call 05449998877; sleep 5; cek engellenen-arama
adb emu gsm cancel 05449998877; sleep 2
ac --es test_sayfa hatlar; adb shell input swipe 540 1800 540 500 300; sleep 1; cek engel-sayaci

# --- Giden arama ---
adb shell am start -a android.intent.action.DIAL -d tel:05321234567 >/dev/null; sleep 3; cek giden-numara
python3 test/ui.py tap "Hat 1" || python3 test/ui.py tap "Ara"; sleep 5; cek giden-arama
python3 test/ui.py tap "Görüşmeyi bitir"; sleep 2
ac --es test_sekme gecmis; cek gecmis-son

ac --es test_sekme kayitlar; cek kayitlar-sekmesi
ac --es test_sekme gecmis; uzun "Ahmet Yılmaz" 3; cek kisinin-kayitlari
ac --es test_sayfa kayitlar; cek kayit-ayarlari; adb shell input swipe 540 1800 540 600 300; sleep 1; cek kayit-ayarlari-alt

adb logcat -d > $S/${ON}-logcat.txt
grep -B2 -A25 "FATAL EXCEPTION" $S/${ON}-logcat.txt | head -150 > $S/${ON}-hatalar.txt
echo "HATA SATIRI: $(wc -l < $S/${ON}-hatalar.txt)"
head -60 $S/${ON}-hatalar.txt
adb uninstall $PK >/dev/null
exit 0
