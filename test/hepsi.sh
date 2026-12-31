#!/bin/bash
bash test/calistir.sh app/build/outputs/apk/yeni/debug/app-yeni-debug.apk net.servisplus.arama y
cat shots/y-hatalar.txt > shots/hatalar.txt 2>/dev/null
exit 0
