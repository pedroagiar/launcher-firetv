#!/bin/bash
# Uso: bash relatorio.sh IP_DO_FIRE_STICK
set -euo pipefail
source "$(dirname "$0")/comum.sh"
conectar "$1"
SAIDA="$HOME/Desktop/relatorio-launcher.txt"
fire shell run-as "$PACOTE" cat files/relatorio.txt > "$SAIDA"
echo "Salvo na Mesa: relatorio-launcher.txt"
