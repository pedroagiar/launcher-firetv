#!/bin/bash
# Roda o app no Android TV 9 simulado e mostra o relatório e uma foto da tela.
set -eu
P=br.launcher.firetv.teste
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell settings put secure enabled_accessibility_services $P/$P.ServicoVolume
adb shell settings put secure accessibility_enabled 1
adb logcat -c
adb shell am start -W -n $P/.TelaTeste
sleep 4
adb shell input keyevent DPAD_CENTER          # toca o som de teste
sleep 1
for i in 1 2 3 4 5 6; do adb shell input keyevent VOLUME_DOWN; done
adb shell input keyevent VOLUME_UP
sleep 1
adb shell dumpsys media.audio_flinger | grep -iE -A12 'effect chain|Effects in' | head -60 || true
adb exec-out screencap -p > /tmp/tela.png
adb shell input keyevent VOLUME_MUTE
adb shell input keyevent VOLUME_MUTE
for i in 1 2 3; do adb shell input keyevent DPAD_DOWN; done
adb shell input keyevent DPAD_CENTER          # testa as fontes
sleep 45
adb shell input keyevent DPAD_DOWN
adb shell input keyevent DPAD_CENTER          # lista os apps
sleep 3
adb shell input keyevent HOME
sleep 2
adb shell input keyevent VOLUME_DOWN          # fora do app
sleep 1
echo "=== RELATORIO"
adb shell run-as $P cat files/relatorio.txt
echo "=== FALHAS"
adb logcat -d -s AndroidRuntime:E | tail -30
echo "=== TELA"
convert /tmp/tela.png -resize 1280x -quality 60 /tmp/tela.jpg 2>/dev/null \
  || python3 -c "import shutil; shutil.copy('/tmp/tela.png','/tmp/tela.jpg')"
base64 -w 1000 /tmp/tela.jpg | sed 's/^/IMG:/'
adb shell pidof $P >/dev/null
