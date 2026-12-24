# Funções usadas pelos outros scripts. Não precisa rodar este arquivo.
PACOTE=br.launcher.firetv
SERVICO=$PACOTE/$PACOTE.Servico
PASTA="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [ -z "${1:-}" ]; then
  echo "Faltou o IP do Fire Stick. Exemplo: bash $(basename "$0") 192.168.0.15"
  echo "Ele aparece em Configurações > Minha Fire TV > Sobre > Rede."
  exit 1
fi
ALVO="$1:5555"

ADB="$(command -v adb || true)"
if [ -z "$ADB" ]; then
  ADB="$HOME/.launcher-firetv/platform-tools/adb"
  if [ ! -x "$ADB" ]; then
    echo "Baixando o adb, a ferramenta oficial do Google (só na primeira vez)..."
    mkdir -p "$HOME/.launcher-firetv"
    curl -fL --progress-bar -o "$HOME/.launcher-firetv/pt.zip" \
      https://dl.google.com/android/repository/platform-tools-latest-darwin.zip
    unzip -qo "$HOME/.launcher-firetv/pt.zip" -d "$HOME/.launcher-firetv"
    rm -f "$HOME/.launcher-firetv/pt.zip"
  fi
fi

fire() { "$ADB" -s "$ALVO" "$@"; }

conectar() {
  "$ADB" connect "$ALVO" || true
  for i in $(seq 1 30); do
    if [ "$(fire get-state 2>/dev/null)" = device ]; then
      return 0
    fi
    [ "$i" = 1 ] && echo "Olhe para a TV e aceite o pedido de depuração (marque 'sempre permitir')."
    sleep 2
    "$ADB" connect "$ALVO" >/dev/null 2>&1 || true
  done
  echo "Não consegui conectar em $1. Confira o IP, se o Mac está no mesmo Wi-Fi e se a depuração ADB está ligada."
  exit 1
}

# Lista de serviços de acessibilidade ligados, sem o nosso.
outros_servicos() {
  fire shell settings get secure enabled_accessibility_services | tr -d '\r' | tr ':' '\n' \
    | grep -v -e "^$PACOTE/" -e "^$PACOTE.teste/" -e '^null$' -e '^$' | paste -sd: - || true
}

# Ajustes de alarme do Android, sem o nosso.
outros_alarmes() {
  fire shell settings get global alarm_manager_constants | tr -d '\r' | tr ',' '\n' \
    | grep -v -e '^min_futurity=' -e '^null$' -e '^$' | paste -sd, - || true
}
