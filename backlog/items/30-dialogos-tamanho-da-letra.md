# 30 — Janelas (diálogos) seguem o tamanho da letra

**Origem:** achado ao fazer o item 26 da Fazenda. **Área:** acessibilidade, todos os jogos. **Status:** aguardando decisão (como tratar o texto que não cabe).

## Problema
Com "Tamanho da letra" no máximo, o jogo e as telas crescem, mas as **janelas de diálogo** (por exemplo "O que vamos construir?", a escolha de semente, as confirmações) continuam com a letra no tamanho normal. As capturas de tela feitas com letra grande saem iguais às de letra normal (veja `game_farm_sow_big_text.png`). Tudo indica que o mesmo acontece no app de verdade: os diálogos (`BigDialog`, `AlertDialog`) abrem numa janela própria que não recebe a escala de texto do app.

## O que fazer
1. Fazer os diálogos usarem a mesma escala de texto do resto do app (a configuração "Tamanho da letra"), em todos os jogos.
2. Decidir o que acontece quando um texto, já grande, não cabe na largura (botões e títulos longos, idiomas como alemão e russo).

## Em aberto (a dona do produto escolhe)
- **Diminuir a letra** só daquele texto até caber (com um limite mínimo, como o placar do pinball), ou
- **Animar como letreiro**: o texto longo desliza devagar de um lado para o outro, sem diminuir.

Os dois respeitam o ajuste de Movimento: com Movimento desligado, o letreiro não anda (o texto quebra em mais linhas ou diminui).

## Pronto quando
- [ ] Com letra no máximo, os diálogos ficam com a letra grande, como o resto do app.
- [ ] Nenhum texto de diálogo some cortado, em nenhum dos 10 idiomas.
- [ ] Capturas de tela de diálogos em letra máxima (claro e escuro) diferentes das de letra normal.
- [ ] Teste que abre um diálogo com letra máxima e confere o tamanho do texto.
