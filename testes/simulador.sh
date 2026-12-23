#!/bin/bash
# Roda o app no Android TV 9 simulado e mostra o relatório e fotos da tela.
# "input keyevent" não passa pelo filtro de teclas; "sendevent" imita o botão físico.
set -eu
P=br.launcher.firetv.teste
botao() { adb shell "sendevent $DEV 1 $1 1; sendevent $DEV 0 0 0; sleep 0.1; sendevent $DEV 1 $1 0; sendevent $DEV 0 0 0"; sleep 0.4; }
foto() { adb exec-out screencap -p > "/tmp/$1.png"; python3 - "$1" <<'PY'
import sys,base64
d=base64.b64encode(open(f'/tmp/{sys.argv[1]}.png','rb').read()).decode()
for i in range(0,len(d),1000): print(f'IMG{sys.argv[1]}:'+d[i:i+1000])
PY
}
adb root; sleep 3; adb wait-for-device
adb shell getevent -lp > /tmp/entradas.txt
DEV=$(python3 - <<'PY'
import re
for b in re.split(r'(?=add device)',open('/tmp/entradas.txt').read()):
    if 'KEY_VOLUMEDOWN' in b and 'KEY_REWIND' in b and 'KEY_FASTFORWARD' in b:
        print(re.search(r'/dev/\S+',b).group()); break
PY
)
echo "Teclado simulado: ${DEV:-nenhum}"
[ -n "$DEV" ] || { cat /tmp/entradas.txt; exit 1; }
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell settings put secure enabled_accessibility_services $P/$P.ServicoVolume
adb shell settings put secure accessibility_enabled 1
adb shell am start -W -n $P/.TelaTeste
sleep 4
echo "=== TECLAS QUE O APARELHO RECEBE"
(adb shell timeout 12 getevent -l > /tmp/teclas.txt 2>&1 || true) &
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
