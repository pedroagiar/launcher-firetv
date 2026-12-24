#!/bin/bash
# Uso: bash desinstalar.sh IP_DO_FIRE_STICK
set -euo pipefail
source "$(dirname "$0")/comum.sh"
conectar "$1"
OUTROS="$(outros_servicos)"
if [ -n "$OUTROS" ]; then
  fire shell settings put secure enabled_accessibility_services "$OUTROS"
else
  fire shell settings delete secure enabled_accessibility_services
  fire shell settings put secure accessibility_enabled 0
fi
ALARMES="$(outros_alarmes)"
if [ -n "$ALARMES" ]; then
  fire shell settings put global alarm_manager_constants "'$ALARMES'"
else
  fire shell settings delete global alarm_manager_constants >/dev/null
fi
fire uninstall "$PACOTE"
echo "Removido. O som e o botão Home voltam ao normal."
