# 22 — Fazenda: progressão mais longa

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111). **Área:** jogo (Fazenda), balanceamento. **Prioridade:** alta. **Depende de:** [21](21-fazenda-versao-do-save.md).

## Problema
É muito fácil e rápido concluir todas as conquistas, e fácil demais chegar ao afeto máximo dos animais. Depois de concluir tudo o jogo fica desinteressante: só se acumulam moedas, sem uso prático.

## Solução combinada
- **Melhorar a progressão das conquistas**, aumentando a **quantidade de estrelas necessária** para cada uma (hoje em `Crop`, `Animal` e `Building`, e listadas por `FarmRules.achievements()`).
- A **rede de pesca do lago** precisa ser uma conquista que **exige mais estrelas do que o lago** (hoje a rede pede 15 estrelas e o lago 10; os valores novos continuam respeitando "rede > lago").
- **Estrelas nunca são gastas.** Elas só dizem o que está liberado (quantas estrelas cada conquista exige). Decisão da dona do produto: um segundo sistema de "moeda" só aumentaria a complexidade; tudo o que se compra usa moedas.
- **Dificultar muito o aumento do afeto** dos animais (hoje em `FarmRules.affection`, `PAT_COOLDOWN_MINUTES`, `POINTS_PER_HEART` e a contagem por dia).
- Os números novos ficam **a definir** com a dona do produto; o PR propõe uma tabela marcada como **sugestão** e a mostra antes de implementar. Princípio: as conquistas devem durar bem mais do que hoje e o afeto máximo deve levar dias.

## Pronto quando
- [ ] Cada conquista exige mais estrelas que hoje, numa curva crescente e documentada.
- [ ] A rede exige mais estrelas que o lago, e nenhuma conquista gasta estrelas.
- [ ] O afeto sobe bem mais devagar; o máximo não é alcançado em poucos dias.
- [ ] Nenhuma conquista fica inalcançável: há estrelas suficientes de pedidos e colheitas (teste de balanceamento).
- [ ] Textos e tela de conquistas atualizados; capturas em claro e escuro.

## Testes esperados
- `FarmTest`: ordem e valores das conquistas; rede acima do lago; o afeto sobe pelos novos limites com o relógio injetável (`FarmClock`).
- Teste que simula um jogo contínuo e confere que o total de estrelas disponíveis alcança a última conquista.

## Arquivos prováveis
- `games/farm/FarmEngine.kt` (`Crop`, `Animal`, `Building`, `achievements()`, `affection`, `FarmRules`)
- `games/farm/FarmGame.kt` (`AchievementsTab`)
- `res/values*/strings_farm*.xml`
