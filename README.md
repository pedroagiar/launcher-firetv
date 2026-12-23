# launcher-firetv

Launcher pessoal para o Fire TV Stick (3ª geração, Fire OS 7).

**Fase atual: app de teste.** Ele responde a três perguntas antes de montarmos o launcher:

1. Os botões + e − do controle chegam ao nosso app?
2. O som baixa em todos os apps, inclusive na Netflix?
3. As fontes de notícias, clima e economia abrem de dentro do Fire Stick?

## Instalar pelo Mac

No Fire Stick, ligue **Depuração ADB** em Configurações > Minha Fire TV > Opções do desenvolvedor.
Se essa opção não aparecer, entre em Sobre e aperte 7 vezes no nome do aparelho.

```
bash instalar.sh IP_DO_FIRE_STICK
bash relatorio.sh IP_DO_FIRE_STICK
bash desinstalar.sh IP_DO_FIRE_STICK
```

O instalador é gerado a cada envio, na aba **Actions**, no pacote `teste-launcher`.

## Como o volume funciona

O Fire Stick trava o volume do HDMI no máximo. O app aplica um ganho negativo
(`DynamicsProcessing`) na mistura final de áudio, antes de ela sair pelo HDMI.
Se o app parar, o som volta ao máximo.

`app/teste.keystore` é uma chave só de teste.
