#!/usr/bin/env python3
"""Emülatöre örnek kişiler ve arama geçmişi ekler."""
import subprocess, time, re
def sh(*a): return subprocess.run(["adb", "shell"] + list(a), capture_output=True, text=True).stdout
kisiler = [("Ahmet Yılmaz", "05324182790", 1), ("Ali Demir", "05052116308", 0), ("Ayşe Kaya", "05449021735", 1),
           ("Bülent Usta", "05337704122", 1), ("Burcu Şahin", "03125552140", 0), ("Cem Arslan", "05423186690", 0), ("Merkez Ofis", "08502427808", 1)]
for ad, no, yildiz in kisiler:
    sh("content", "insert", "--uri", "content://com.android.contacts/raw_contacts", "--bind", "account_type:n:", "--bind", "account_name:n:", "--bind", f"starred:i:{yildiz}")
    r = sh("content", "query", "--uri", "content://com.android.contacts/raw_contacts", "--projection", "_id", "--sort", "\"_id DESC\"")
    m = re.search(r"_id=(\d+)", r)
    if not m: continue
    rid = m.group(1)
    sh("content", "insert", "--uri", "content://com.android.contacts/data", "--bind", f"raw_contact_id:i:{rid}", "--bind", "mimetype:s:vnd.android.cursor.item/name", "--bind", f"data1:s:'{ad}'")
    sh("content", "insert", "--uri", "content://com.android.contacts/data", "--bind", f"raw_contact_id:i:{rid}", "--bind", "mimetype:s:vnd.android.cursor.item/phone_v2", "--bind", f"data1:s:{no}", "--bind", "data2:i:2")
# Gmail hesabında duran bir kişi (1.20: hesap seçimi denemesi)
sh("content", "insert", "--uri", "content://com.android.contacts/raw_contacts", "--bind", "account_type:s:com.google", "--bind", "account_name:s:ornek.kullanici@gmail.com")
r = sh("content", "query", "--uri", "content://com.android.contacts/raw_contacts", "--projection", "_id", "--sort", "\"_id DESC\"")
m = re.search(r"_id=(\d+)", r)
if m:
    rid = m.group(1)
    sh("content", "insert", "--uri", "content://com.android.contacts/data", "--bind", f"raw_contact_id:i:{rid}", "--bind", "mimetype:s:vnd.android.cursor.item/name", "--bind", "data1:s:'Gul Gmail'")
    sh("content", "insert", "--uri", "content://com.android.contacts/data", "--bind", f"raw_contact_id:i:{rid}", "--bind", "mimetype:s:vnd.android.cursor.item/phone_v2", "--bind", "data1:s:05376660011", "--bind", "data2:i:2")
print(sh("content", "query", "--uri", "content://com.android.contacts/raw_contacts", "--projection", "account_type:account_name:display_name"))
simdi = int(time.time() * 1000)
gecmis = [("05324182790", 1, 252, 20), ("03125552140", 3, 0, 37), ("05449021735", 2, 65, 95), ("05337704122", 1, 520, 180), ("05449021735", 1, 130, 1500), ("05423186690", 3, 0, 1700)]
for no, tur, sure, dk in gecmis:
    sh("content", "insert", "--uri", "content://call_log/calls", "--bind", f"number:s:{no}", "--bind", f"type:i:{tur}", "--bind", f"date:l:{simdi - dk*60000}", "--bind", f"duration:i:{sure}", "--bind", "new:i:0")
print("veri tamam")
