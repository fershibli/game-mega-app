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

Revisão da dona do produto no PR #128: "acho que dá pra esticar um pouco mais entre um e outro (...) Gostaria que o jogo pudesse durar dias antes de chegar no lago com rede." A tabela foi esticada para que mesmo uma jogadora ávida leve dias até a rede, mantendo cenoura, galinha e milho na primeira hora.

| Conquista | Estrelas antes | 1ª sugestão | Estrelas agora | Passo desde a anterior |
|---|---|---|---|---|
| Alface | 0 | 0 | 0 | — |
| Cenoura | 0 | 3 | 3 | 3 |
| Galinha | 0 | 6 | 6 | 3 |
| Milho | 1 | 10 | 10 | 4 |
| Vaca | 2 | 16 | 19 | 9 |
| Tomate | 3 | 24 | 34 | 15 |
| Ovelha | 4 | 34 | 56 | 22 |
| Morango | 5 | 46 | 86 | 30 |
| Moinho (e trigo) | 6 | 60 | 126 | 40 |
| Abóbora | 8 | 78 | 178 | 52 |
| Lago | 10 | 100 | 244 | 66 |
| Rede do lago | 15 | 130 | 330 | 86 |

| Afeto | Antes | Agora |
|---|---|---|
| Um carinho conta no máximo a cada | 3 min | 2 h |
| Pontos por coração | 3 | 10 |
| Pontos por dia com o animal | 2 | 1 |
| 5 corações fazendo carinho sempre que conta (dia e noite) | 36 min | 3,1 dias |
| 5 corações com carinho a cada 2 h, das 8 às 22 | menos de 1 dia | cerca de 4,4 dias |
| 5 corações sem nenhum carinho | 6 dias | 40 dias |

**Teste de balanceamento** (`FarmBalanceTest`): um jogador simples entrega os pedidos, planta o que eles pedem (e, sobrando canteiro, o que mais rende), rega, recolhe, mói, pesca, compra animais, canteiros e construções quando liberam. Ele usa "Coletar tudo" e "Regar tudo" (pagos desde o item 23) quando as moedas cobrem o preço e, senão, toca um a um, de graça. Todas as conquistas são alcançadas. Três jeitos de jogar, com o horário em que cada conquista abre (a fazenda começa à 0h do dia 1):

| Conquista | Ávida: olha a cada 5 min, das 7h às 23h | Sem parar: a cada 2 min, dia e noite | Calma: uma olhada por hora, das 8h às 22h |
|---|---|---|---|
| Cenoura | dia 1, 7h05 | dia 1, 0h02 | dia 1, 9h |
| Galinha | dia 1, 7h10 | dia 1, 0h06 | dia 1, 10h |
| Milho | dia 1, 7h15 | dia 1, 0h10 | dia 1, 11h |
| Vaca | dia 1, 7h35 | dia 1, 0h30 | dia 1, 13h |
| Tomate | dia 1, 8h35 | dia 1, 1h36 | dia 1, 17h |
| Ovelha | dia 1, 10h55 | dia 1, 5h46 | dia 2, 10h |
| Morango | dia 1, 13h30 | dia 1, 11h06 | dia 2, 17h |
| Moinho e trigo | dia 1, 17h30 | dia 1, 19h36 | dia 3, 14h |
| Abóbora | dia 2, 8h35 | dia 2, 5h | dia 4, 18h |
| Lago | dia 2, 18h15 | dia 2, 14h48 | dia 6, 15h |
| Rede do lago | dia 4, 17h15 | dia 3, 22h50 | dia 10, 8h |

Com a tabela antiga, olhando a cada 2 minutos tudo abria em 58 minutos, e com uma olhada por hora, no primeiro dia às 15h. O teste exige: cenoura, galinha e milho na primeira hora da jogadora ávida; a rede só a partir do quarto dia para ela (e depois de dois dias mesmo sem parar); mais de uma semana na olhada por hora.

**Afeto na tela:** o afeto aparece como uma fileira de corações em pixel art (o mesmo coração que sobe do animal), coloridos os conquistados e cinza os que faltam, do tamanho do texto: no cartão sobre a fazenda ao tocar num animal e nos pedidos especiais. Leitores de tela ouvem "Afeto: 2 de 5" (o texto `farm_affection` virou "Afeto: %1$d de %2$d" nos 10 idiomas, também na descrição de cada animal na cena).
