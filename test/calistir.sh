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

# --- 1.16: iPhone düzeni, önce koyu mod ---
adb shell cmd uimode night yes; sleep 2
ac --es test_sekme telefon; cek son-aramalar
dokun "Düzenle" 1; cek son-aramalar-duzenle; dokun "Bitti" 1
ac --es test_sekme tuslar; adb shell input tap 540 1300; adb shell input tap 300 1300; cek tuslar
ac --es test_sekme gecmis; cek gecmis
ac --es test_sekme rehber; cek kisiler
ac --es test_sekme favoriler; cek favoriler
ac --es test_sekme kayitlar; cek kayitlar-sekmesi
ac --es test_sekme gecmis; dokun "Diğer seçenekler" 2; cek uc-nokta-menusu; adb shell input keyevent BACK; sleep 1
ac --es test_sayfa ayarlar; cek ayarlar
dokun "Gelişmiş ayarlar" 2; cek gelismis; adb shell input keyevent BACK; sleep 1; cek gelismis-geri
for p in a_kapsul a_kayit a_yontem a_hatlar kurulum kayitlar; do ac --es test_sayfa $p; cek $p; done
ac --es test_sayfa "bilgi:05324182790"; cek numara-bilgisi
# --- Açık mod ---
adb shell cmd uimode night no; sleep 2
ac --es test_sekme telefon; cek acik-son-aramalar
ac --es test_sekme tuslar; cek acik-tuslar
ac --es test_sekme rehber; cek acik-kisiler
ac --es test_sekme favoriler; cek acik-favoriler
ac --es test_sekme kayitlar; cek acik-kayitlar
ac --es test_sayfa ayarlar; cek acik-ayarlar
ac --es test_sayfa a_kayit; cek acik-a_kayit
ac --es test_sayfa "bilgi:05324182790"; cek acik-numara-bilgisi
ac --es test_sayfa kurulum; cek acik-kurulum
adb shell cmd uimode night yes; sleep 2

# --- Gelen arama ---
ac --es test_sekme tuslar
adb emu gsm call 05324182790; sleep 4; cek gelen-arama
adb shell input tap 810 2088; sleep 4; cek gorusme
sleep 3; cek gorusme-kayit-suruyor
dokunYa "Tuş takımı" 860 1950 2; cek gorusme-tus-takimi; dokunYa "Tuş takımı" 860 1950 1
adb shell input keyevent HOME; sleep 3; cek kapsul-konusma
adb shell input tap 470 187; sleep 3; cek kapsul-dokun-geri
python3 test/ui.py tap "Görüşmeyi bitir" || adb shell input tap 540 2180; sleep 0.8; n=$((n+1)); adb exec-out screencap -p > $S/$(printf "%s%02d-%s.png" $ON $n gorusme-bitti); echo "FOTO gorusme-bitti"
sleep 3; cek ozet-kapandi
adb emu gsm cancel 05324182790; sleep 2

# --- Başka işteyken gelen arama ---
adb shell input keyevent HOME; sleep 2
adb emu gsm call 05337776655; sleep 5; adb shell input keyevent HOME; sleep 3; cek kapsul-gelen
adb shell input swipe 540 250 540 20 200; sleep 2; cek kapsul-gelen-serit-kalkinca
adb emu gsm cancel 05337776655; sleep 3; cek kapsul-kalkti

# --- Giden arama ---
adb shell am start -a android.intent.action.DIAL -d tel:05321234567 >/dev/null; sleep 3; cek giden-numara
python3 test/ui.py tap "Hat 1" || python3 test/ui.py tap "Ara"; sleep 5; cek giden-arama
python3 test/ui.py tap "Görüşmeyi bitir"; sleep 2
ac --es test_sekme gecmis; cek gecmis-son
ac --es test_sekme kayitlar; cek kayitlar-son

adb logcat -d > $S/${ON}-logcat.txt
grep -B2 -A25 "FATAL EXCEPTION" $S/${ON}-logcat.txt | head -150 > $S/${ON}-hatalar.txt
echo "HATA SATIRI: $(wc -l < $S/${ON}-hatalar.txt)"
head -60 $S/${ON}-hatalar.txt
adb uninstall $PK >/dev/null
exit 0
