# Launcher Fire Stick TV - Pedro Aguiar

Uma tela inicial feita do zero para o Fire TV Stick, no lugar da tela da Amazon: sem anúncios,
com notícias, clima, economia e sete apps, num visual minimalista em 16:9. Também resolve um
problema antigo do aparelho: **mudar o volume quando ele está ligado num monitor**.

![Tela inicial](docs/prints/tela-inicial.png)

## O que ele faz

- **Volume em qualquer app**, inclusive na Netflix, pelos botões « e » do controle
- **Notícias por tema** (economia, política e Rio), sempre com a fonte e um QR code para ler no celular
- **Clima do Rio:** agora, próximas horas e próximos sete dias
- **Economia:** dólar, euro, Selic, Bitcoin, Ethereum e, com uma chave gratuita, Ibovespa
- **Sete apps** com a imagem oficial de cada um
- **Botão Home** que volta para este launcher
- **Repouso:** um botão que põe o Fire Stick para dormir

## Telas

| Clima de hoje | Próximos dias |
|---|---|
| ![Clima de hoje](docs/prints/clima-hoje.png) | ![Próximos dias](docs/prints/proximos-dias.png) |

| Notícia aberta | Volume |
|---|---|
| ![Notícia aberta](docs/prints/noticia-aberta.png) | ![Barra de volume](docs/prints/volume.png) |

Os prints são de um Android TV simulado, com manchetes de exemplo. No Fire Stick, os blocos dos
apps mostram as imagens oficiais.

## Como usar o controle

| Botão | O que faz |
|---|---|
| « e » | Volume, em qualquer app |
| Home | Volta para o launcher (a tela da Amazon pode piscar por um instante) |
| ☰ | Todos os apps, ajustes e a tela da Amazon |
| Direita ou OK, no painel | Passa para a próxima tela: economia, hoje, próximos dias |
| Segurar OK num bloco | Troca o app daquele lugar |

## Instalar pelo Mac

Testado num Fire TV Stick de 3ª geração. Não funciona nos modelos com Vega OS, que não aceitam
apps de Android.

1. No Fire Stick, ligue a **Depuração ADB** em Configurações > Minha Fire TV > Opções do
   desenvolvedor. Se a opção não aparecer, entre em Sobre e aperte 7 vezes no nome do aparelho.
2. Anote o IP em Sobre > Rede.
3. Na aba **Actions** deste repositório, abra a execução mais recente de "Gerar instalador",
   baixe o pacote `launcher` e descompacte em Downloads.
4. No Terminal:

```
bash ~/Downloads/launcher/instalar.sh IP_DO_FIRE_STICK
```

Depois de instalar, a Depuração ADB pode ser desligada.

| Script | Para quê |
|---|---|
| `instalar.sh` | Instala ou atualiza |
| `chave-ibovespa.sh` | Guarda a chave gratuita da [brapi.dev](https://brapi.dev), que libera o Ibovespa |
| `relatorio.sh` | Salva na Mesa um histórico para investigar problemas |
| `desinstalar.sh` | Remove tudo e desfaz os ajustes |

## Como funciona

**Volume.** O Fire Stick trava o volume do HDMI no máximo. O launcher aplica um ganho negativo
(`DynamicsProcessing`) na mistura final de áudio, antes de ela sair pelo HDMI. Se ele parar, o som
volta ao máximo.

**Home.** O Fire OS não entrega esse botão aos apps. Um serviço de acessibilidade percebe quando a
tela da Amazon aparece e traz a nossa por cima. Como o Android segura por 5 segundos as telas
abertas por apps logo depois do Home, a volta é feita por um alarme do sistema, com
`min_futurity=0` em `alarm_manager_constants`.

**Privacidade.** O serviço só recebe os botões do controle e o nome do app que está na frente. Ele
não lê o conteúdo da tela, e nada é enviado para fora do aparelho além das consultas às fontes abaixo.

### Código

| Arquivo | Papel |
|---|---|
| `Inicio`, `Painel`, `Bloco`, `TodosApps` | Telas |
| `Dados`, `Clima` | Notícias, cotações e previsão, com o último dado bom guardado |
| `Servico` | Botões do controle, Home e repouso |
| `MotorVolume` | Controle do som |
| `testes/simulador.sh` | Roda tudo num Android TV 9 simulado |

### Fontes de dados

Notícias de g1, Folha e Forbes (feeds públicos), clima da [Open-Meteo](https://open-meteo.com),
cotações da AwesomeAPI, do Banco Central, do Mercado Bitcoin e da brapi.

---

Projeto pessoal de Pedro Aguiar, sem vínculo com a Amazon nem com os serviços citados. Os nomes e
as marcas pertencem aos seus donos. Fonte [Inter](https://rsms.me/inter/), sob a licença OFL.
`app/teste.keystore` é uma chave de assinatura de teste, não um segredo.
