# 30 — Janelas (diálogos) seguem o tamanho da letra

**Origem:** achado ao fazer o item 26 da Fazenda. **Área:** acessibilidade, todos os jogos. **Status:** feito (decisão: letreiro, item 13 de [17-decisoes](17-decisoes.md)).

## Problema
Com "Tamanho da letra" no máximo, o jogo e as telas crescem, mas as **janelas de diálogo** (por exemplo "O que vamos construir?", a escolha de semente, as confirmações) continuam com a letra no tamanho normal. As capturas de tela feitas com letra grande saem iguais às de letra normal (veja `game_farm_sow_big_text.png`). Tudo indica que o mesmo acontece no app de verdade: os diálogos (`BigDialog`, `AlertDialog`) abrem numa janela própria que não recebe a escala de texto do app.

## O que fazer
1. Fazer os diálogos usarem a mesma escala de texto do resto do app (a configuração "Tamanho da letra"), em todos os jogos.
2. Decidir o que acontece quando um texto, já grande, não cabe na largura (botões e títulos longos, idiomas como alemão e russo).

## Decidido: letreiro
Fernando escolheu o letreiro, como componente reutilizável com parâmetros ([17-decisoes](17-decisoes.md), item 13).

## Como ficou
- A causa: a janela do diálogo traz de volta o tamanho de letra do celular. `AppAlertDialog` e `AppDialog` (em `ui/components/AppDialog.kt`) levam o tamanho do app para dentro do diálogo; todos os `AlertDialog` e `Dialog` do app passaram a usá-los, e o `BigDialog` também.
- Dentro deles, um texto que não cabe rola como letreiro (`MarqueeText`, em `ui/components/Marquee.kt`) em vez de diminuir: títulos com até 3 linhas, botões com até 2 linhas (1 se for uma palavra só) e os nomes nas listas da Fazenda com até 2 linhas. Uma palavra que teria que quebrar no meio também vira letreiro.
- O texto principal quebra linhas e rola para baixo. Preços com a moedinha (Fazenda) quebram linhas em vez de diminuir, porque a figura não rola.
- Com Movimento desligado, o letreiro não anda: o texto quebra em mais linhas.

## Pronto quando
- [x] Com letra no máximo, os diálogos ficam com a letra grande, como o resto do app.
- [x] Nenhum texto de diálogo some cortado, em nenhum dos 10 idiomas (teste com a pergunta de recomeçar nos 10 idiomas, letra máxima).
- [x] Capturas de tela de diálogos em letra máxima (claro e escuro) diferentes das de letra normal (`dialog_big_text`, `dialog_big_text_dark`, `dialog_normal_text` no `ScreenshotTest`).
- [x] Teste que abre um diálogo com letra máxima e confere o tamanho do texto (`MarqueeUiTest`).
