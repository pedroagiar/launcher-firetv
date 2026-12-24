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
K=alarm_manager_constants
v() { echo "$1: [$(adb shell settings get global $K)] $(adb shell dumpsys alarm | grep -m1 min_futurity)"; }
v "depois de instalar"
adb shell settings put global $K min_futurity=0; v "sem aspas"
adb shell settings put global $K min_futurity=1,min_interval=60000; v "dois valores"
adb shell "settings put global $K 'min_futurity=0'"; v "com aspas"; sleep 2; v "2 s depois"
adb shell settings list global | grep -i alarm || true
for u in https://forbes.com.br/feed/ https://feeds.folha.uol.com.br/emcimadahora/rss091.xml; do
  echo "Seções em $u"; curl -sL -A Mozilla/5.0 "$u" | grep -oE '(forbes.com.br|folha.uol.com.br)/[a-z-]+/' | sort | uniq -c | sort -rn | head -14
done
frente
foto A
tecla DPAD_RIGHT DPAD_RIGHT; foto B
tecla DPAD_RIGHT; foto C
tecla DPAD_LEFT DPAD_CENTER; sleep 1; foto D
tecla BACK DPAD_DOWN DPAD_DOWN DPAD_DOWN; sleep 1; foto E
tecla MENU; sleep 2; foto F
echo "=== HOME QUE NAO CHEGA AO APP (como no Fire OS)"
adb shell settings get global alarm_manager_constants
for i in 1 2 3; do
  adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 7
  adb shell input keyevent HOME                    # "input" não passa pelo serviço
  sleep 2; frente
  sleep 2
done
echo "=== TELA DA AMAZON PELO MENU"
tecla MENU; sleep 2; foto F
tecla DPAD_UP DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT DPAD_CENTER; sleep 4; frente
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 7
(sleep 4; foto G) & botoes voltar voltar; wait
adb shell input keyevent HOME; sleep 2; frente
echo "=== REPOUSO"
tecla DPAD_UP DPAD_UP DPAD_UP DPAD_UP; sleep 1; foto H
tecla DPAD_CENTER; sleep 5
adb shell dumpsys power | grep -E 'mWakefulness='
tecla WAKEUP; sleep 3; adb shell dumpsys power | grep -E 'mWakefulness='; frente
echo "=== RELATORIO"
adb shell run-as $P cat files/relatorio.txt
echo "=== DADOS"
adb shell run-as $P cat files/dados.json | python3 -c "
import json,sys; d=json.load(sys.stdin); d.pop('clima',None); print(json.dumps(d,ensure_ascii=False,indent=1))"
echo "=== MEMORIA"
adb shell dumpsys meminfo $P | grep -E 'TOTAL|Graphics' | head -3
bash /tmp/pacote/desinstalar.sh 127.0.0.1 | tail -1; adb shell settings get global alarm_manager_constants
echo "=== FALHAS"
adb logcat -d -s AndroidRuntime:E | grep -A15 "Process: $P" || echo nenhuma
echo "=== FIM"
