#!/bin/bash
# Uso: bash chave-ibovespa.sh IP_DO_FIRE_STICK
# Guarda no Fire Stick a sua chave gratuita da brapi.dev, que libera o Ibovespa.
set -euo pipefail
source "$(dirname "$0")/comum.sh"
printf "Cole a chave da brapi e aperte Enter (ela não aparece na tela): "
read -rs CHAVE; echo
if ! [[ "$CHAVE" =~ ^[A-Za-z0-9._-]{8,200}$ ]]; then
  echo "Isso não parece uma chave da brapi. Nada foi mudado."
  exit 1
fi
conectar "$1"
printf '%s' "$CHAVE" | fire shell "run-as $PACOTE sh -c 'mkdir -p files; cat > files/brapi.txt'"
fire shell am force-stop "$PACOTE"
fire shell am start -n "$PACOTE/.Inicio" >/dev/null
echo "Pronto. O Ibovespa aparece em instantes."
