#!/bin/bash
# Uso: bash instalar.sh IP_DO_FIRE_STICK
set -euo pipefail
source "$(dirname "$0")/comum.sh"
conectar "$1"

echo "Instalando..."
fire install -r "$PASTA/teste-launcher.apk"

echo "Ligando os botões de volume..."
OUTROS="$(outros_servicos)"
fire shell settings put secure enabled_accessibility_services "${OUTROS:+$OUTROS:}$SERVICO"
fire shell settings put secure accessibility_enabled 1

fire shell am start -n "$PACOTE/.TelaTeste" >/dev/null
echo "Pronto. O app de teste está aberto na TV."
