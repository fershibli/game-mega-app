# 27 — Fazenda: evolução visual das construções

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111). **Área:** visual (Fazenda). **Depende de:** [26](26-fazenda-melhorias.md) (os níveis das melhorias).

## Problema
Melhorar a fazenda não aparece na cena: o jogador não vê o resultado do que comprou.

## Solução combinada
Cada melhoria também evolui o desenho (pixel art, motor do [item 01](01-pixel-art-base.md)):

- **Moinho:** ao melhorar, fica **mais moderno e industrial**.
- **Celeiro:** evolui com as melhorias do **solo** (aumentar ou melhorar o terreno). A issue não define como; sugestão, nesta ordem: **tamanho, pintura, telhado** e, por último, o **número de portões**, e crescendo **para trás** (esticar para os fundos) mais do que para os lados.
- **Casa:** evolui com as melhorias do **pasto/cercadinho**: a cada evolução fica **ligeiramente maior, mais chique e mais colonial**.
- **Caminhonete (pedidos):** evolui por **conjuntos de melhorias no mesmo nível** (definidos no item 26). **Começa como carroça antiga**, vira **caminhonete dos anos 70**, vai ficando **mais moderna**, depois vira **caminhão de estrada**, e a **quantidade de caminhões aumenta até 3**.
- **Lago:** a cada melhoria **evolui visualmente**: começa com um **pier velho**, que vai **modernizando**; o **lago em si fica maior e mais geométrico**; por fim entra um **barco de pesca pequeno** e outros detalhes. A **rede de pesca automática** é uma melhoria separada.

## Notas
- Tudo em `FarmPixels.kt`, com versões claro, escuro e alto contraste (`PixelColors`). As construções maiores precisam caber na cena (veja o item [29](29-fazenda-maior-com-rolagem.md)).
- Desempenho: desenhar uma vez por nível, sem alocar por quadro.
- Os níveis (e, portanto, o visual) vêm do estado salvo; nenhum campo novo além do que o item 26 já cria.
- Os detalhes de cada nível ficam **a definir** com a dona do produto (um esboço por construção antes do PR).

## Pronto quando
- [x] Cada construção muda de aparência em cada nível de melhoria, na ordem descrita.
- [x] A caminhonete passa por carroça, caminhonete anos 70, versão moderna e caminhão de estrada, até 3 caminhões.
- [x] O lago ganha pier, depois forma maior e geométrica, depois o barco.
- [x] Nada se sobrepõe nem sai da cena em nenhum nível; toques continuam certos.
- [x] Capturas de cada construção no nível inicial e no máximo, em claro e escuro.

## Testes esperados
- `FarmTest`: o nível visual de cada construção é função do nível das melhorias.
- Teste de captura (`ScreenshotTest`) com a fazenda no nível máximo.

## Arquivos prováveis
- `games/farm/FarmPixels.kt` (sprites por nível)
- `games/farm/FarmArt.kt` e `games/farm/FarmGame.kt` (escolha do nível ao desenhar)
- `games/farm/FarmEngine.kt` (só se faltar expor o nível)

## Como ficou
- **Qual imagem:** `FarmLook` (em `games/farm/FarmBuildingArt.kt`) escolhe a imagem 0 a 4 de cada construção a partir de `FarmRules.tier`, sem campo novo no save: o **moinho** e o **lago** seguem a própria trilha; o **celeiro** segue **solo e canteiros** e a **casa** segue **pasto e cercado**, em ambos os casos a média dos dois níveis arredondada para cima (a primeira compra já aparece, e só as duas trilhas completas dão o nível 4); a **caminhonete** segue `FarmRules.farmTier` (o menor de todos). A rede do lago continua uma peça à parte.
- **Onde fica cada imagem:** cada uma mantém o **pé** e a **largura da pegada** da imagem do nível 0 (casa 22, celeiro 24, moinho 23 quadradinhos) e cresce só **para cima** (para o fundo da cena); nada se mexe nem se alarga. O lago mantém a esquerda e o topo do oval e cresce para a direita e para baixo, onde a cena tem folga (tem 4 quadradinhos de folga embaixo e 14 à direita). As âncoras restauradas (`HOUSE_COL`, `BARN_COL`, `MILL_COL`, `TRUCK_COL`, `LAKE_BEYOND`, `MIN_COLUMNS = 7`, as árvores) não foram tocadas.
- **Os níveis:**
  - **Casa:** casinha (a de sempre); janelas com venezianas, beiral sobre a porta e chaminé de tijolos; segundo andar; fachada colonial com pórtico de colunas e frontão e duas chaminés; casarão colonial com telhado azul-ardósia, lanternim com cata-vento e portas de sacada.
  - **Celeiro:** o de sempre; maior (mais alto, com a janela do feno); pintura vermelha nova com frisos brancos e base de pedra; telhado de metal cinza com torre de ventilação; mais portões (dois portões laterais além do central).
  - **Moinho:** de pedra com as velas de pano; mais um galpão; branco com velas de metal e um galpão com chaminé; de tijolos com silo; moderno, de concreto com faixas de vidro e dois silos. As quatro voltas das velas existem em cada nível.
  - **Caminhonete:** carroça velha; camionete dos anos 70 (laranja e creme); camionete moderna (a azul); **dois** e depois **três caminhões de estrada**.
  - **Lago:** oval de sempre; com pier de madeira velho; com pier moderno (concreto, aço, guarda-corpo e lampião); lago maior, geométrico (lados retos, borda de pedra, faixas de ladrilho); o mesmo com um barco de pesca pequeno que balança junto com a água.
- **Os três caminhões cabem no mesmo ladrilho:** o ladrilho tem 14 quadradinhos de largura e o canteiro ao lado já ocupa o resto, então a caminhonete tem no máximo **10 quadradinhos** de largura em qualquer nível (a regra de antes). Dois e três caminhões de 8 quadradinhos ficam **encostados em fila**, um atrás do outro (os de trás 5 quadradinhos mais altos e 1 a 2 à direita, com outras cores), em vez de lado a lado; a pilha cresce para cima, onde há espaço.
- **Cores:** todas as imagens passam por `sharp` (escuro e alto contraste, com o contorno preto), feitas uma vez por imagem e paleta; o cache não aloca por quadro (e a conta do `Triple` do caminhão antigo foi embora).
- **Toque:** casa, celeiro, caminhonete, moinho e lago têm alvo de pelo menos 48 dp, que segue a imagem do nível (o moinho e o lago ganharam o alvo mínimo, que não tinham).
- **Testes:** `FarmLookTest` (o nível de cada olhar como função dos níveis das melhorias, cinco imagens diferentes por construção, o mesmo pé e a mesma largura em todo nível, nenhuma sobreposição nova em dois tamanhos de tela e três tamanhos de fazenda, com canteiros maduros e faíscas, bolhas dos animais, árvores, arbustos e as outras construções) e `FarmLookUiTest` (toques nas construções crescidas, alvos de 48 dp). Capturas: `game_farm_look_low_pt`, `game_farm_look_low_dark_pt`, `game_farm_look_max_pt` e `game_farm_look_max_dark_pt`.
- **Escolhas fora da spec:** a carroça é a primeira imagem da caminhonete (a issue manda começar assim), então uma fazenda nova já não mostra a camionete azul de antes; a casa e o celeiro atrás de uma árvore (a árvore da esquerda da casa) escondem a árvore um pouco mais quando crescem, porque a árvore está atrás.

