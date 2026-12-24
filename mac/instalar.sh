#!/bin/bash
# Uso: bash instalar.sh IP_DO_FIRE_STICK
set -euo pipefail
source "$(dirname "$0")/comum.sh"
conectar "$1"

echo "Instalando..."
fire install -r "$PASTA/launcher.apk"

echo "Ligando os botões do controle..."
OUTROS="$(outros_servicos)"
fire shell settings put secure enabled_accessibility_services "${OUTROS:+$OUTROS:}$SERVICO"
fire shell settings put secure accessibility_enabled 1

# Deixa o launcher abrir na hora depois do Home, em vez de esperar 5 segundos.
fire shell pm grant "$PACOTE" android.permission.WRITE_SECURE_SETTINGS || true
ALARMES="$(outros_alarmes)"
fire shell settings put global alarm_manager_constants "'${ALARMES:+$ALARMES,}min_futurity=0'"

# O app de teste usa o mesmo controle de som: os dois juntos baixariam o volume em dobro.
if fire shell pm list packages | tr -d '\r' | grep -qx "package:$PACOTE.teste"; then
  echo "Removendo o app de teste antigo..."
  fire uninstall "$PACOTE.teste" >/dev/null
fi

fire shell am start -n "$PACOTE/.Inicio" >/dev/null
echo "Pronto. O launcher está aberto na TV."
