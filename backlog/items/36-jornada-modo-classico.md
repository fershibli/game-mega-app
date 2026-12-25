# 36 — Jornada: modo clássico

**Issue:** [#98](https://github.com/fershibli/game-mega-app/issues/98). **Área:** jogo (Jornada). **Depende de:** [35](35-jornada-ficha-do-personagem.md) (a ficha). **Status:** feito.

## A ideia (decisão 17.12)
Os três modos contam **a mesma aventura**, nas mesmas cinco regiões, com os mesmos amigos e chefes; o clássico só acrescenta camadas por cima do simplificado.

## O que fazer
- **Escolha do modo ao criar o herói,** que pode ser trocada depois **na estalagem**, como a dificuldade. Um save antigo começa no simplificado (regra de adaptar saves antigos).
- **Atributos:** os cinco que o jogo já usa (**Vida, Mana, Ataque, Defesa e Velocidade**). **Carisma fica de fora** (talvez no avançado).
- **Derivados**, calculados a partir deles e do equipamento: chance e dano de crítico, ataque mágico e **resistências por elemento** (as armaduras e amuletos podem dar resistência a Fogo, Gelo etc.; os inimigos já têm fraquezas).
- **Evolução:** pontos para distribuir nos atributos e uma **árvore de talentos** no lugar do "escolha um extra" a cada nível.
- **Mochila com limite de espaços** (em vez de peso de carga).
- A ficha (item 35) ganha as seções do clássico: atributos com os pontos livres, derivados e talentos.

## Pontos em aberto (propor tabela no PR)
- Quantos pontos por nível, a forma da árvore de talentos (sugestão: 3 ramos por classe, poucos nós, todos com texto simples) e o tamanho da mochila.
- Como os derivados aparecem sem virar "conta" (sugestão: frase + número pequeno).

## Pronto quando
- [x] Escolha do modo ao criar o herói e troca na estalagem; save antigo vira simplificado.
- [x] Pontos, talentos, derivados e mochila funcionando só no clássico; o simplificado continua igual.
- [x] Textos nos 10 idiomas, "Aprenda a jogar", capturas e testes de regras (`JourneyTest`) e de tela.

## Como ficou
- **Onde se escolhe:** na criação do herói, dois cartões ("Como você quer jogar?": Simples ou Clássico; Simples vem marcado). Na vila, uma linha **Modo** logo abaixo da força dos inimigos, com dois botões; trocar mostra uma mensagem curta do que muda. Durante uma batalha a troca não acontece. Saves antigos não têm o campo `mode` e abrem no Simples, com tudo igual.
- **Pontos:** 2 por nível a partir do 2. Um ponto vale Vida +4, Mana +3, Ataque +1, Defesa +1 ou Velocidade +1, metade de um extra do Simples (Vida +8, Mana +5, Ataque +2, Defesa +2, Velocidade +1); dois pontos ficam perto de um extra, e a escolha é livre.
- **Talentos:** um a cada 2 níveis (2, 4, 6…: 10 até o nível 20 para 9 nós, então a árvore se completa). 3 ramos por classe, 3 passos cada, em ordem; todos com frase simples ("Mais vida: +10%."). No clássico as magias da classe chegam sozinhas, uma a cada 2 níveis (no Simples continuam sendo escolhas).

  | Classe | Ramo 1 | Ramo 2 | Ramo 3 |
  |---|---|---|---|
  | Cavaleiro | Guardião: vida +10%, barreira no começo, resistências +15% | Lâmina: crítico +5%, golpe crítico +25%, crítico +10% | Estandarte: coragem no começo, poções +25%, mochila +4 |
  | Arqueira | Olho certeiro: crítico +5%, golpe crítico +25%, crítico +10% | Pés ligeiros: velocidade +2, mochila +4, velocidade +3 | Magia da mata: poder mágico +3, resistências +10%, poder mágico +4 |
  | Mago | Poder: poder mágico +3, +4, golpe crítico +25% | Proteção: resistências +10%, vida +15%, barreira no começo | Fonte de mana: mana +15%, mana ao defender +2, mana +15% |
  | Curandeira | Cura: cura +15%, poções +25%, cura +20% | Luz do sol: poder mágico +3, crítico +5%, poder mágico +4 | Abrigo: resistências +10%, vida +10%, mana ao defender +2 |

- **Derivados (frase + número):** chance de crítico = 5% + velocidade/2 (+ talentos), no máximo 50%; golpe crítico = 150% + 5% a cada 10 de ataque (+ talentos); poder mágico = ataque + mana/10 (+ talentos), usado pelas magias que não são golpes físicos; resistências (Fogo, Gelo, Natureza, Arcana) = armadura + amuleto + talentos, no máximo 60%. Na ficha, cada um tem uma linha em negrito com o número e uma frase do que ele faz; as resistências aparecem uma por linha. Os inimigos ganharam a escola do golpe (`Foe.blow`): Natureza (gosma, cogumelo, sapo, aranha), Gelo (caranguejo gigante, fantasma), Fogo (gnomo, diabinho), Arcana (golem, cavaleiro sombrio, Rei das Sombras); os outros batem físico. A defesa continua valendo para todos. Só o herói usa os derivados; os amigos jogam como no Simples (sem crítico nem resistências), para o Clássico não mexer em quem já se conhece.
- **Resistências do equipamento:** colete de couro Natureza 10%; cota de malha Gelo 15%; armadura de placas Fogo 15% e Gelo 15%; amuleto da lua Arcana 15%; amuleto da estrela Arcana 25% e Fogo 10%. A loja mostra isso na linha da peça (só no Clássico).
- **Mochila:** 10 espaços (+4 com o último passo do Estandarte ou o segundo dos Pés ligeiros); cada poção ou éter ocupa 1, equipamento não ocupa. Cheia, a loja avisa e não vende; o que um baú ou amigo dá e não cabe é vendido pela metade do preço (poção 10, éter 15 de ouro), com uma linha dizendo o ouro; o Zeca, com a mochila cheia, rouba ouro no lugar da poção. A ficha mostra a mochila em quadradinhos com os frascos.
- **Cartão de nível:** aparece sozinho no nível novo do Clássico (o cartão do Simples não aparece). Um "+" grande (64 × 56 dp) por número, com a mudança em palavras e setinha, Desfazer, e a escolha do talento. Deixar para depois é permitido e explicado: uma frase acima de **Pronto** diz que o que sobrar espera na ficha, em **Pontos e talentos** (botão na ficha). Escolhemos assim, e não travar o Pronto, porque o Clássico pode chegar com muitos pontos de uma vez (trocando de modo num nível alto) e o público precisa poder pensar com calma; o cartão volta sozinho no nível seguinte. Os "+" ficam desabilitados (também para leitores de tela) quando não há pontos. Na batalha a ficha mostra o que sobrou, mas sem o botão: os números da luta já estão fixos, e o cartão espera o fim dela.
- **Troca de modo, seguro e previsível:** extras do Simples (`Hero.bonus`), pontos (`Hero.points`) e talentos (`Hero.talents`) ficam todos salvos; cada modo usa só os seus, então ir e voltar devolve exatamente os mesmos números. Os níveis ganhos no Clássico também somam os extras do Simples (`levelUps`), que aparecem ao voltar para o Simples: nunca se perde nada. Vida e mana acima do novo máximo descem até ele. Mochila com mais de 10 coisas guarda tudo e só não aceita mais.
- **Equilíbrio:** a simulação de jornada inteira (`JourneyTest`, melhor jogada, praticando quando trava) roda nos dois modos. Batalhas até o fim (perdidas entre parênteses), Simples → Clássico: Fácil, todas as classes 25 (0) → 25 (0); Médio: cavaleiro 26 (1) → 25 (0), arqueira 28 (3) → 25 (0), mago 33 (8) → 25 (0), curandeira 26 (1) → 25 (0); Difícil: cavaleiro 39 (14) → 28 (3), arqueira 40 (15) → 27 (2), mago travado no castelo → 30 (6), curandeira 33 (8) → 29 (4). Mesmo espalhando os pontos sem plano, o cavaleiro no Difícil termina com 29 (4). O Clássico fica um pouco mais gentil, sobretudo para o mago, e o teste exige que ele nunca seja mais difícil que o Simples.
- **Regras:** tudo em Kotlin puro no `Journey` (`setMode`, `spend`, `learn`, `grew`, `needsGrowing`, `derived`, `edge`, `bagSize`, `bagFull`, `stow`, `soldFor`). Campos novos no save com valor padrão (`mode`, `grown`, `points`, `talents`, `Fighter.edge`, `Battle.bag`); nomes de enum salvos nunca mudam.
- **Miniatura:** não mudou. O Clássico acrescenta cartões e partes da ficha, mas o visual do jogo (mapa, vila, batalha) é o mesmo, e a miniatura mostra o jogo, não um modo.
