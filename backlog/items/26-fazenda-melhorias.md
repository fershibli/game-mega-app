# 26 — Fazenda: melhorias

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111). **Área:** jogo (Fazenda). **Depende de:** [21](21-fazenda-versao-do-save.md) e [22](22-fazenda-progressao-mais-longa.md).

## Problema
Depois das conquistas as moedas não têm uso prático. As melhorias dão um destino às moedas e alongam o jogo.

## Solução combinada
Cada melhoria custa **moedas** (valores **a definir**, com tabela como **sugestão** no PR). Estrelas nunca são gastas: no máximo uma melhoria pode exigir um número mínimo de estrelas para aparecer, como as conquistas (item 22). Elas devem formar **conjuntos de nível**, porque a evolução visual (item [27](27-fazenda-evolucao-visual.md)) usa os mesmos níveis.

**Moinho**
- Começa com **capacidade de 1 item** e sobe **1 a cada melhoria, até 5 itens por vez**.
- O moinho precisa de **melhorias para fazer receitas** (aumentar a quantidade de ingredientes), **intercaladas** com os aumentos de capacidade (a cada aumento de capacidade, uma melhoria de receita como conquista).

**Solo**
- Melhorar o solo aumenta o **aproveitamento da colheita**, **um por vez, até 3 vezes o que é hoje** (hoje `FarmRules.YIELD = 2`).
- **Aumentar a quantidade de solos disponíveis** (hoje `START_PLOTS = 6` e `MAX_PLOTS = 12`).

**Pasto**
- **Melhorar a qualidade do pasto** facilita um pouco o aumento do afeto do animal.
- **Aumentar o pasto** permite ter mais animais (hoje `MAX_PENS = 6`).

**Lago**
- A recuperação das iscas passa a ser **1 isca a cada X minutos, começando em 30 min** (hoje `BAIT_MINUTES = 10`).
- São **dois tipos de melhoria, intercalados** (como na rede): **velocidade**, em que X diminui **de 1 em 1 até 5 min**, e **quantidade**, que aumenta o **máximo de iscas** (hoje `BAITS`).
- Eventualmente aumenta a **quantidade de pescas simultâneas, até 4**; com 4, a **visão da pesca vira o próprio botão de pescar** daquela visão.

**Rede de pesca**
- Melhorar a rede aumenta a **quantidade máxima de pesca** e a **velocidade** (a cada X min um peixe: **máximo de 4 pescas acumuladas** e **5 min de velocidade**), **intercalando** o tipo de melhoria (quantidade e velocidade). Hoje `NET_MINUTES = 20`.
- A rede automática é uma melhoria separada das evoluções visuais do lago.

### Pontos em aberto
- Custos em moedas de cada nível, e se alguma melhoria exige um mínimo de estrelas para aparecer (item 22).
- Onde se compram as melhorias (sugestão: no diálogo de cada construção: moinho, lago, e solo/pasto pela tela de melhorias).

## Pronto quando
- [ ] Todas as melhorias acima existem, com níveis e custos documentados.
- [ ] Os limites da issue são respeitados (5 itens no moinho, 3x na colheita, 5 min nas iscas, 4 pescas simultâneas, 4 pescas acumuladas e 5 min na rede).
- [ ] Os níveis das melhorias são lidos pela evolução visual (item 27).
- [ ] Saves antigos migram sem perder o que já foi construído (item 21).
- [ ] Textos nos 10 idiomas e capturas dos diálogos em claro e escuro.

## Testes esperados
- `FarmTest`: cada melhoria muda só o que deve; limites; recuperação de iscas de 30 a 5 min com o relógio injetável; rede com quantidade e velocidade; várias pescas simultâneas.
- `FarmUiTest`: comprar uma melhoria e ver o efeito.

## Arquivos prováveis
- `games/farm/FarmEngine.kt` (`Mill`, `Lake`, `FarmRules`, regras e níveis)
- `games/farm/FarmPrice.kt` (custos)
- `games/farm/FarmGame.kt` (`MillDialog`, `LakeDialog` e a nova tela de melhorias)
- `res/values*/strings_farm*.xml`

## Valores escolhidos
Sugestão para a dona do produto revisar. Todos os números ficam num só lugar, `FarmUpgradeValues` em `games/farm/FarmUpgrades.kt`; a tabela do "Aprenda a jogar" é gerada deles (o teste `FarmUpgradesTest.printThePriceTable` imprime os preços). Decisões dela: estrelas nunca são gastas, tudo custa moedas (uma moeda só); algumas melhorias só aparecem com um mínimo de estrelas, como as conquistas. Cada passo custa um tanto a mais que o anterior (crescimento geométrico arredondado para números redondos, nunca com "1000").

| Melhoria | Onde se compra | Aparece com | Cada passo | Passos | Preços (moedas) | Soma |
|---|---|---|---|---|---|---|
| Solo (terra mais fértil) | lista do **Construir** | 56 estrelas (ovelha) | cada canteiro maduro dá 1 a mais: 2 → 6 (3x) | 4 | 1500, 3750, 9400, 23400 | 38050 |
| Canteiros (mais lugar) | lista do **Construir** | 86 estrelas (morango) | o máximo de canteiros sobe 2: 12 → 18 | 3 | 3000, 7500, 18800 | 29300 |
| Pasto (capim melhor) | lista do **Construir** | 56 estrelas | +1 ponto de afeto por dia na fazenda (1 → 4 por dia) | 3 | 1200, 3000, 7500 | 11700 |
| Cercado (mais animais) | lista do **Construir** | 86 estrelas | o máximo de animais sobe 1: 6 → 9 | 3 | 4000, 10100, 25000 | 39100 |
| Moinho | cartão do moinho e **Construir** | o moinho | mói 1 a mais ao mesmo tempo: 1 → 5 (a fila guarda 2 além dos que moem: 3 → 7); cada passo também libera um passo de receita (até 5 ingredientes) | 4 | 5000, 10100, 20000, 40000 | 75100 |
| Lago | menu do lago (**Melhorias do lago**) e **Construir** | o lago | cada passo deixa a isca alguns minutos mais rápida e a lata maior, juntos; o 2º, o 5º e o 8º trazem mais uma vara (veja a tabela abaixo) | 9 | 5000, 7600, 11600, 17600, 26700, 40600, 61500, 93500, 142500 | 406600 |
| Rede | menu do lago (**Melhorias do lago**) e **Construir** | a rede | alterna enquanto dá: mais rápida (20 → 15 → 10 → 5 min) e +1 peixe guardado (3 → 4) | 4 | 20000, 32000, 51500, 82000 | 185500 |

Revisão da dona do produto no PR #141: o lago não precisa de 53 melhorias. Agora são **9 passos maiores** com o mesmo resultado final (1 isca a cada 5 min, 30 iscas, 4 varas), num só lugar (`FarmUpgradeValues.LAKE_STEPS`), e o total gasto ficou parecido (406600 moedas em vez de 423520):

| Passo do lago | Uma isca a cada | Iscas na lata | Varas | Preço |
|---|---|---|---|---|
| (sem melhoria) | 30 min | 5 | 1 | — |
| 1 | 26 min | 7 | 1 | 5000 |
| 2 | 22 min | 10 | 2 | 7600 |
| 3 | 19 min | 13 | 2 | 11600 |
| 4 | 16 min | 16 | 2 | 17600 |
| 5 | 13 min | 19 | 3 | 26700 |
| 6 | 11 min | 22 | 3 | 40600 |
| 7 | 9 min | 25 | 3 | 61500 |
| 8 | 7 min | 28 | 4 | 93500 |
| 9 | 5 min | 30 | 4 | 142500 |

Um lago de um save antigo continua com 1 isca a cada 10 min e 5 iscas: a velocidade dele já passa a dos passos 1 a 6, então esses passos só aumentam a lata (e trazem as varas), e o passo 7 é o primeiro que o deixa mais rápido (9 min).

**Balanceamento** (`FarmBalanceTest`, agora com compras de melhorias): o jogador simulado compra, com o que sobra depois de animais, canteiros e construções (e guardando a mesma margem), a melhoria aberta mais barata; mais canteiros e cercado maior só quando a horta ou o cercado estão cheios. Todas as conquistas e todos os passos de melhoria são alcançados. Em quanto tempo (a fazenda começa à 0h do dia 1):

| Marco | Ávida: a cada 5 min, das 7h às 23h | Sem parar: a cada 2 min | Calma: uma olhada por hora, das 8h às 22h |
|---|---|---|---|
| Moinho | dia 1, 17h30 | dia 1, 21h26 | dia 3, 12h |
| Lago | dia 3, 10h | dia 2, 17h26 | dia 6, 12h |
| Rede do lago | dia 6, 7h20 | dia 4, 4h48 | dia 11, 9h |
| Solo completo | dia 5, 22h25 | dia 2, 10h26 | dia 22, 20h |
| Canteiros completos | dia 4, 22h | dia 2, 2h54 | dia 17, 9h |
| Pasto completo | dia 2, 16h10 | dia 1, 16h | dia 7, 20h |
| Cercado completo | dia 6, 19h05 | dia 2, 13h50 | dia 25, 8h |
| Moinho completo | dia 8, 14h25 | dia 3, 4h30 | dia 32, 19h |
| Lago completo (9 passos) | dia 16, 8h45 | dia 6, 1h34 | dia 68, 11h |
| Rede completa | dia 12, 13h10 | dia 4, 18h44 | dia 50, 17h |

A jogadora ávida ganha cerca de 40 mil moedas por dia no dia 4 e 60 mil no dia 12; as melhorias somam cerca de 785 mil moedas, e ela termina a última (o lago) no dia 16, dez dias depois da rede. Como o jogador simulado gasta em melhorias assim que pode (e o primeiro passo do lago custa 5000), a rede chega um pouco mais tarde que sem melhorias para a ávida (dia 6 em vez do dia 4) e para a calma (dia 11 em vez do dia 10). (Os tempos foram medidos depois do merge da `stag` com o item 25 e os pedidos especiais que vendem os animais.)

## Como ficou
- **Níveis salvos** em `FarmWorld.upgrades` (`FarmUpgrades`, um contador por tipo: `mill`, `soil`, `beds`, `pasture`, `pens`, `baitSpeed`, `baitTin`, `lines`, `netSpeed`, `netSize`); sem o campo, tudo vale 0, que é a fazenda como era. `FarmRules.SAVE_VERSION = 2`.
- **Migração da versão 1 para a 2** (`FarmRules.migrate`): nada muda, com uma exceção. A isca de um lago novo passa a voltar a cada 30 minutos (decisão da issue), então **um lago que já existia ganha os 20 passos de velocidade já comprados** e continua com 1 isca a cada 10 minutos e 5 iscas; o próximo passo dele é o da lata. Teste com um save da versão 1 (JSON) em `FarmUpgradesTest`; um save v0 passa pelas duas migrações.
- **Onde se compra:** a lista do botão **Construir** mostra as construções e, depois delas, as melhorias abertas (as que ainda pedem estrelas ou a construção não aparecem; as completas somem). Quando tudo está construído, o botão passa a se chamar **Melhorias**, e some quando não sobra nada. O moinho tem a sua melhoria no fim do cartão dele, e o lago e a rede em **Melhorias do lago**, no menu do lago. Cada linha mostra o desenho, o nome, o que o próximo passo muda ("Agora: Uma isca a cada 30 min", "Depois: Uma isca a cada 29 min"), o preço com a moeda e "Faltam moedas: N" quando não dá; a linha inteira é o botão, com a descrição completa para leitores de tela. Comprar mostra "Melhorou! ..." no cartão de mensagem.
- **Moinho:** mói vários ao mesmo tempo; a fila é planejada de novo ao melhorar (o que espera começa assim que um lugar fica livre). O passo de receita (até 5 ingredientes, `FarmRules.recipeIngredients`) vem junto com cada passo de capacidade, como conquista; desde a issue #111 ele aparece no fim das **Conquistas**, em "Das melhorias do moinho": receitas com 2, 3, 4 e 5 ingredientes, cada uma dizendo qual melhoria do moinho a traz.
- **Lago:** ao melhorar, a isca que estava voltando mantém o progresso. Uma lata maior não enche na hora: as iscas novas voltam com o tempo. Fechar o cartão de pesca devolve as iscas de todas as varas na água.
- **Lago (revisão do PR #141):** tocar no lago abre um **menu** com botões grandes: **Pescar** (com as iscas), **Rede do lago** (só com a rede: mostra os peixes esperando e um toque os leva ao celeiro; parado, com o horário do próximo peixe, quando não há peixe), **Melhorias do lago** (enquanto houver uma) e **Fechar**. O menu **flutua no meio da tela**, na frente da fazenda (um diálogo do tamanho da janela que centraliza o cartão sozinho, para ficar no meio também nas capturas), ao alcance do polegar. Escolha: o toque no lago **sempre** abre o menu (antes ele coletava a rede direto), porque uma regra só é mais fácil de entender; "Coletar tudo" continua levando os peixes da rede.
- **Pesca (3ª revisão):** o cartão mostra só a pescaria. Em cima, uma linha "Toque na cena para lançar a vara e recolher", as iscas e quando volta a próxima. Embaixo, uma cena por vara, e **a própria cena é o botão** (tocar lança; tocar quando o peixe morde puxa), sem texto nem botões embaixo de cada vara: 1 vara é uma cena grande; 2 ficam lado a lado; 3 são uma no meio em cima e duas embaixo; 4 formam uma grade 2 × 2. O estado aparece no desenho (boia na água, anel claro da fisgada com a moldura acesa, o peixe pulando, cena apagada sem isca), cada cena tem pelo menos 48 dp e os leitores de tela ouvem "Vara 2: o peixe mordeu, toque para puxar" (com cortesia, também a fisgada); a fisgada também vibra.
- **Ícones:** o solo agora é uma minhoca comprida, com o corpo pela terra antes e depois do U invertido e anéis claros e escuros alternados, e o pasto um tufo de capim com uma cerquinha atrás (pixel art, com as cores adaptadas ao alto contraste).
- **Pasto:** soma pontos por dia na fazenda, então o efeito vale para os dias que o animal já passou (o afeto só sobe).
- **Visual (item 27):** `FarmRules.tier(world, trilha)` vai de 0 a 4 conforme os passos de cada melhoria, e `FarmRules.farmTier(world)` é o menor deles (o conjunto de mesmo nível, para a caminhonete).
- **Cena:** os canteiros 13 a 18 e os animais 7 a 9 ficam à direita dos atuais, e a fazenda fica mais larga (a rolagem é o item 29).
- Testes: `FarmUpgradesTest` (cada efeito, limites, preços, só moedas, estrelas, varas, rede, isca de 30 a 5 min com o relógio, migração), `FarmBalanceTest` (as três formas de jogar compram melhorias e alcançam tudo), `FarmUpgradeUiTest` (comprar no Construir, no moinho e na pescaria; 2 e 4 varas; botão "Melhorias").
