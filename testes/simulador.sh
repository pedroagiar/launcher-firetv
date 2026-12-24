#!/bin/bash
# Roda o launcher no Android TV 9 simulado, com os scripts do Mac e um controle Bluetooth falso.
# "input keyevent" não passa pelo filtro de teclas; o controle HID falso passa.
set -eu
P=br.launcher.firetv
botoes() { python3 testes/controle.py "$@" > /tmp/b.json; adb push /tmp/b.json /data/local/tmp/ >/dev/null
           adb shell hid /data/local/tmp/b.json; }
tecla() { for k in "$@"; do adb shell input keyevent "$k"; sleep 0.4; done; }
foto() { adb exec-out screencap -p > "/tmp/$1.png"; python3 - "$1" <<'PY'
import sys,base64
d=base64.b64encode(open(f'/tmp/{sys.argv[1]}.png','rb').read()).decode()
for i in range(0,len(d),1000): print(f'IMG{sys.argv[1]}:'+d[i:i+1000])
PY
}
frente() { adb shell dumpsys activity activities | grep -m1 mResumedActivity; }
adb root; sleep 3; adb wait-for-device
adb shell setprop persist.sys.timezone America/Sao_Paulo
export ANDROID_SERIAL=emulator-5554
mkdir -p /tmp/pacote ~/Desktop
cp app/build/outputs/apk/debug/app-debug.apk /tmp/pacote/launcher.apk; cp mac/*.sh /tmp/pacote/
bash /tmp/pacote/instalar.sh 127.0.0.1
sleep 35
echo "=== INICIO"
frente
foto A
tecla DPAD_RIGHT DPAD_RIGHT; foto B
tecla DPAD_RIGHT; foto C
tecla DPAD_LEFT DPAD_CENTER; sleep 1; foto D
tecla BACK DPAD_DOWN DPAD_DOWN DPAD_DOWN; sleep 1; foto E
tecla MENU; sleep 2; foto F
echo "=== HOME DENTRO DE OUTRO APP"
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 3; frente
(sleep 4; foto G) & botoes voltar voltar voltar; wait
botoes home; sleep 2; frente
botoes home_longo; sleep 2; frente                 # segurar abre a tela original
echo "=== RELATORIO"
adb shell run-as $P cat files/relatorio.txt
echo "=== DADOS"
adb shell run-as $P cat files/dados.json | python3 -c "
import json,sys; d=json.load(sys.stdin); d.pop('clima',None); print(json.dumps(d,ensure_ascii=False,indent=1))"
echo "=== MEMORIA"
adb shell dumpsys meminfo $P | grep -E 'TOTAL|Graphics' | head -3
echo "=== FALHAS"
adb logcat -d -s AndroidRuntime:E | grep -A15 "Process: $P" || echo nenhuma
adb shell pidof $P >/dev/null
echo "=== FIM"
