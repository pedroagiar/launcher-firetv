#!/bin/bash
# Roda o app no Android TV 9 simulado e mostra o relatório e fotos da tela.
# "input keyevent" não passa pelo filtro de teclas; "emu event" imita o botão físico.
set -eu
P=br.launcher.firetv.teste
botao() { adb emu event send "1:$1:1" >/dev/null; adb emu event send 0:0:0 >/dev/null; sleep 0.2
          adb emu event send "1:$1:0" >/dev/null; adb emu event send 0:0:0 >/dev/null; sleep 0.4; }
foto() { adb exec-out screencap -p > "/tmp/$1.png"; python3 - "$1" <<'PY'
import sys,base64
d=base64.b64encode(open(f'/tmp/{sys.argv[1]}.png','rb').read()).decode()
for i in range(0,len(d),1000): print(f'IMG{sys.argv[1]}:'+d[i:i+1000])
PY
}
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell settings put secure enabled_accessibility_services $P/$P.ServicoVolume
adb shell settings put secure accessibility_enabled 1
adb shell am start -W -n $P/.TelaTeste
sleep 4
echo "=== TECLAS QUE O APARELHO RECEBE"
(timeout 12 adb shell getevent -lq > /tmp/teclas.txt || true) &
sleep 1
botao 114; botao 115; botao 113                # volume -, volume +, mudo
botao 168; botao 208                           # voltar, avançar
wait
grep KEY_ /tmp/teclas.txt || true
adb shell input keyevent DPAD_DOWN; adb shell input keyevent DPAD_DOWN
adb shell input keyevent DPAD_CENTER           # liga volume em « e »
sleep 1
for i in 1 2 3 4 5 6 7 8; do botao 168; done
botao 208
foto A
adb shell input keyevent HOME
sleep 4
botao 168; botao 168
foto B
echo "=== RELATORIO"
adb shell run-as $P cat files/relatorio.txt
echo "=== FALHAS"
adb logcat -d -s AndroidRuntime:E | grep -A15 "Process: $P" || echo nenhuma
adb shell pidof $P >/dev/null
echo "=== FIM"
