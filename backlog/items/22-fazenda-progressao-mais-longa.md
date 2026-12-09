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

## Valores escolhidos
Sugestão para a dona do produto revisar. Os números ficam num só lugar, `FarmProgress` em `FarmEngine.kt`; a tabela do "Aprenda a jogar" é gerada deles. Estrelas nunca são gastas: só dizem o que está liberado, e tudo o que se compra continua custando moedas (a rede continua grátis em moedas, como antes).

| Conquista | Estrelas antes | Estrelas agora | Passo desde a anterior |
|---|---|---|---|
| Alface | 0 | 0 | — |
| Cenoura | 0 | 3 | 3 |
| Galinha | 0 | 6 | 3 |
| Milho | 1 | 10 | 4 |
| Vaca | 2 | 16 | 6 |
| Tomate | 3 | 24 | 8 |
| Ovelha | 4 | 34 | 10 |
| Morango | 5 | 46 | 12 |
| Moinho (e trigo) | 6 | 60 | 14 |
| Abóbora | 8 | 78 | 18 |
| Lago | 10 | 100 | 22 |
| Rede do lago | 15 | 130 | 30 |

| Afeto | Antes | Agora |
|---|---|---|
| Um carinho conta no máximo a cada | 3 min | 2 h |
| Pontos por coração | 3 | 10 |
| Pontos por dia com o animal | 2 | 1 |
| 5 corações fazendo carinho sempre que conta (dia e noite) | 36 min | 3,1 dias |
| 5 corações com carinho a cada 2 h, das 8 às 22 | menos de 1 dia | cerca de 4,4 dias |
| 5 corações sem nenhum carinho | 6 dias | 40 dias |

**Teste de balanceamento** (`FarmBalanceTest`): um jogador simples entrega os pedidos, planta o que eles pedem (e, sobrando canteiro, o que mais rende), rega, recolhe, mói, pesca, compra animais, canteiros e construções quando liberam. Ele usa "Coletar tudo" e "Regar tudo" (pagos desde o item 23) quando as moedas cobrem o preço e, senão, toca um a um, de graça. Todas as conquistas são alcançadas. Tempo desde o começo da fazenda até cada uma:

| Conquista | Antes, olhando a cada 2 min | Agora, olhando a cada 2 min | Agora, uma olhada por hora das 8h às 22h |
|---|---|---|---|
| Cenoura | 0 min | 2 min | dia 1, 9h |
| Galinha | 0 min | 6 min | dia 1, 10h |
| Milho | 2 min | 10 min | dia 1, 11h |
| Vaca | 4 min | 20 min | dia 1, 12h |
| Tomate | 6 min | 46 min | dia 1, 14h |
| Ovelha | 6 min | 2,0 h | dia 1, 17h |
| Morango | 8 min | 3,2 h | dia 1, 20h |
| Moinho e trigo | 8 min | 5,1 h | dia 2, 10h |
| Abóbora | 14 min | 7,8 h | dia 2, 16h |
| Lago | 26 min | 10,6 h | dia 3, 8h |
| Rede do lago | 58 min | 23,4 h | dia 4, 17h |

Antes, quem olhava a fazenda uma vez por hora abria tudo no primeiro dia (às 15h, sete horas depois da primeira olhada); agora leva quase quatro dias. A coluna "Antes" é o mesmo teste rodado com a tabela antiga (e sem os botões pagos do item 23).
