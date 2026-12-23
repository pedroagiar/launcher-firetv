#!/bin/bash
# Roda o app no Android TV 9 simulado e mostra o relatório e fotos da tela.
# "input keyevent" não passa pelo filtro de teclas; um controle HID falso passa.
set -eu
P=br.launcher.firetv.teste
botoes() { python3 testes/controle.py "$@" > /tmp/b.json; adb push /tmp/b.json /data/local/tmp/ >/dev/null
           adb shell hid /data/local/tmp/b.json; }
foto() { adb exec-out screencap -p > "/tmp/$1.png"; python3 - "$1" <<'PY'
import sys,base64
d=base64.b64encode(open(f'/tmp/{sys.argv[1]}.png','rb').read()).decode()
for i in range(0,len(d),1000): print(f'IMG{sys.argv[1]}:'+d[i:i+1000])
PY
}
adb root; sleep 3; adb wait-for-device
adb shell ls -l /dev/uhid /system/bin/hid || true
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell settings put secure enabled_accessibility_services $P/$P.ServicoVolume
adb shell settings put secure accessibility_enabled 1
adb shell am start -W -n $P/.TelaTeste
sleep 4
echo "=== TECLAS QUE O APARELHO RECEBE"
(adb shell timeout 14 getevent -l > /tmp/teclas.txt 2>&1 || true) &
sleep 1
botoes menos mais mudo voltar avancar
wait
grep KEY_ /tmp/teclas.txt || true
adb shell input keyevent DPAD_DOWN; adb shell input keyevent DPAD_DOWN
adb shell input keyevent DPAD_CENTER           # liga volume em « e »
sleep 1
(sleep 7; foto A) & 
botoes voltar voltar voltar voltar voltar voltar voltar voltar avancar
wait
adb shell input keyevent HOME
sleep 4
(sleep 4; foto B) &
botoes voltar voltar menos
wait
echo "=== RELATORIO"
adb shell run-as $P cat files/relatorio.txt
echo "=== FALHAS"
adb logcat -d -s AndroidRuntime:E | grep -A15 "Process: $P" || echo nenhuma
adb shell pidof $P >/dev/null
echo "=== FIM"
