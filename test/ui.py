#!/usr/bin/env python3
"""Emülatörde ekrandaki yazıyı bulup dokunur: ui.py tap "Metin" | ui.py long "Metin" | ui.py has "Metin" """
import subprocess, sys, re, time, xml.etree.ElementTree as ET

def dump():
    for _ in range(8):
        subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/u.xml"], capture_output=True)
        r = subprocess.run(["adb", "exec-out", "cat", "/sdcard/u.xml"], capture_output=True)
        try:
            return ET.fromstring(r.stdout)
        except Exception:
            time.sleep(1)
    return None

def bul(metin):
    k = dump()
    if k is None: return None
    tam, parca = [], []
    for n in k.iter("node"):
        t = n.get("text") or ""; d = n.get("content-desc") or ""
        b = re.findall(r"\d+", n.get("bounds"))
        x1, y1, x2, y2 = map(int, b)
        p = ((x1 + x2) // 2, (y1 + y2) // 2)
        if metin == t or metin == d: tam.append(p)
        elif metin in t or metin in d: parca.append(p)
    if tam: return tam[-1]
    if parca: return parca[-1]
    return None

eylem, metin = sys.argv[1], sys.argv[2]
p = bul(metin)
if p is None:
    print("BULUNAMADI:", metin); sys.exit(1)
if eylem == "yer":
    print(p[0], p[1]); sys.exit(0)
if eylem == "tap":
    subprocess.run(["adb", "shell", "input", "tap", str(p[0]), str(p[1])])
elif eylem == "long":
    subprocess.run(["adb", "shell", "input", "swipe", str(p[0]), str(p[1]), str(p[0]), str(p[1]), "900"])
print("TAMAM:", eylem, metin, p)
