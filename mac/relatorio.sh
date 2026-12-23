#!/bin/bash
# Uso: bash relatorio.sh IP_DO_FIRE_STICK
set -euo pipefail
source "$(dirname "$0")/comum.sh"
conectar "$1"
SAIDA="$HOME/Desktop/relatorio-launcher.txt"

echo
echo "Durante 20 segundos, aperte no controle, devagar:  +  +  −  −  mudo  «  »"
fire shell getevent -lq > "$SAIDA.teclas" 2>&1 &
ESCUTA=$!
sleep 20
kill "$ESCUTA" 2>/dev/null || true
wait "$ESCUTA" 2>/dev/null || true

{
  echo "== Botões que o Fire Stick recebeu"
  grep KEY_ "$SAIDA.teclas" | grep DOWN || echo "nenhum"
  echo
  echo "== Histórico do app"
  fire shell run-as "$PACOTE" cat files/relatorio.txt
} > "$SAIDA"
rm -f "$SAIDA.teclas"
echo "Salvo na Mesa: relatorio-launcher.txt"
