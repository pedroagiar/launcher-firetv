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
# Sem force-stop: ele desligaria o serviço que cuida do volume e do Home.
echo "Pronto. O Ibovespa aparece em até 10 minutos, com o launcher aberto na TV."
