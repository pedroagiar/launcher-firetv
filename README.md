# launcher-firetv

Launcher pessoal para o Fire TV Stick (3ª geração, Fire OS 7): notícias, clima, economia e
sete apps, num visual minimalista em 16:9.

## Instalar pelo Mac

Com a **Depuração ADB** ligada no Fire Stick (Minha Fire TV > Opções do desenvolvedor):

```
bash instalar.sh IP_DO_FIRE_STICK
bash chave-ibovespa.sh IP_DO_FIRE_STICK   # opcional
bash relatorio.sh IP_DO_FIRE_STICK
bash desinstalar.sh IP_DO_FIRE_STICK
```

O instalador é gerado a cada envio, na aba **Actions**, no pacote `launcher`.

## Controle

- **« e »**: volume, em qualquer app
- **Home**: abre o launcher; segurar abre a tela da Amazon
- **☰**: todos os apps e ajustes
- **Segurar OK num bloco**: troca o app daquele lugar
- **No painel**: direita ou OK avança, esquerda volta para as notícias

## Código

- `Inicio`, `Painel`, `Bloco`, `TodosApps`: telas
- `Dados`, `Clima`: notícias, cotações e previsão, com o último dado bom guardado
- `Servico`: botões do controle; `MotorVolume`: baixa o som antes do HDMI
- `testes/simulador.sh`: roda tudo num Android TV 9 simulado a cada envio

O Fire Stick trava o volume do HDMI no máximo, então o app aplica um ganho negativo
(`DynamicsProcessing`) na mistura final. Se ele parar, o som volta ao máximo.

`app/teste.keystore` é uma chave só de uso pessoal. Fonte Inter sob a licença OFL.
