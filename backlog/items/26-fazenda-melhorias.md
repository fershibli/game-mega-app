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
