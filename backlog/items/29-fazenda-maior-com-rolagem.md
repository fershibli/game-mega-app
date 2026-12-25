# 29 — Fazenda: fazenda maior com rolagem

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111), "Ponto de Atenção 2". **Área:** jogo (Fazenda), tela. **Depende de:** [26](26-fazenda-melhorias.md) (os tamanhos de solo e pasto).

## Problema
Com as melhorias do item 26, o solo e o pasto/cercadinho podem crescer bastante. A disposição atual (um embaixo do outro) não comporta isso.

## Solução combinada
- **Solo e pasto lado a lado**, **crescendo para baixo** (no sentido em que hoje são dispostos, um abaixo do outro).
- Permitir **rolagem** da cena. Quando a pessoa rolar **em tela cheia**, exibir um **botão para voltar à posição original** ("voltar à posição").
- **Mover o lago para atrás da casa e do moinho**, na **diagonal entre os dois**.
- **Não permitir zoom out além do zoom inicial atual.**

## Notas
- Hoje a cena usa `ZoomableBoard` (pinça e arraste, `panWithOneFinger = true`) e `IsoGrid` (item 02). A rolagem deve conviver com o zoom e com os toques das construções (item [25](25-fazenda-construcoes-como-botoes.md)).
- A cena sem rolar deve continuar cabendo num celular em pé com a fazenda pequena (6 canteiros e 3 animais), como no item 02.
- O limite de zoom out é o zoom inicial atual da cena.
- Pode ser preciso reposicionar a casa, o celeiro e o moinho; confira com a evolução visual (item 27), cujas construções crescem.

## Pronto quando
- [x] Solo e pasto ficam lado a lado e crescem para baixo; a cena rola.
- [x] Em tela cheia, depois de rolar, aparece o botão "voltar à posição" e ele volta ao ponto original.
- [x] O lago fica atrás da casa e do moinho, na diagonal entre os dois.
- [x] Não é possível afastar além do zoom inicial.
- [x] Alvos de toque de pelo menos 48 dp; árabe (RTL) conferido; capturas com a fazenda pequena e a máxima.

## Testes esperados
- `FarmPanUiTest`: rolar mostra o botão; tocar nele volta à posição; o zoom mínimo é o inicial.
- `FarmUiTest`: os toques de plantar, regar e recolher continuam certos com rolagem.

## Arquivos prováveis
- `games/farm/FarmGame.kt` (`SceneTab`, `ZoomableBoard`)
- `games/farm/FarmPixels.kt` (posições do cenário e do lago)
- `ui/components/ZoomableBoard.kt` (limite de zoom e botão de volta, se for do componente)
- `res/values*/strings_farm*.xml`

## Como ficou
- **Disposição** (`FarmMap` em `games/farm/FarmPixels.kt`): o mapa tem 13 colunas e pelo menos 8 fileiras. O **pasto** fica à esquerda (animais nas colunas 0, 2 e 4, fileiras 6, 11, 16…, cerca a partir da fileira 5) e a **horta** à direita (canteiros nas colunas 8, 10 e 12, fileiras 3, 5, 7…). Os dois crescem para a frente (para baixo na tela) e o mapa ganha fileiras conforme a fazenda cresce.
- **Casa, caminhonete e celeiro não se mexeram** (1,2/−0,3, 3/0 e 4,6/−0,6, presos por teste). O **moinho** foi para trás e um pouco à esquerda da casa (de −3,5/2,9 para −5,3/1), e o **lago** saiu da direita do cercado para trás da casa e do moinho, na diagonal entre os dois (−5,3/−3,4), fora dos ladrilhos do mapa. Árvores e arbustos foram reposicionados para não encostar em nada.
- **Rolagem** (`ZoomableBoard`): ganhou `board` (o tamanho da cena inteira) e `restX` (onde a cena repousa na largura que sobra). A cena sem rolar abre **centralizada** (`FarmMap.openingLeft`): corta tanto do pasto à esquerda quanto das árvores e canteiros à direita, mas se desloca o mínimo para manter a fileira casa, caminhonete e celeiro inteira em qualquer nível e tamanho de fazenda; quando a fazenda passa da tela, um dedo arrasta mesmo sem zoom, e aparece o botão **Voltar à posição original** (`zoom_home`, pelo menos 48 dp, no canto de baixo do lado da mão escolhida) que volta à vista inicial. Com zoom, continua o botão redondo de sempre, que agora também volta à vista inicial. O zoom mínimo segue 1, a vista inicial.
- **Tamanho:** a fazenda pequena (6 canteiros, 3 animais) cabe num celular em pé sem rolar; os ladrilhos ficaram cerca de 12 % menores para caber o pasto ao lado da horta.
- **Limite conhecido:** na fazenda grande, a vista inicial corta um pouco das duas bordas (animais à esquerda, árvores e canteiros à direita); a rolagem mostra o resto.
- **Testes:** `FarmPanUiTest` (rolar mostra o botão, ele volta, o zoom não passa do inicial, fazenda pequena sem botão), `FarmUiTest` (plantar, regar, colher e recolher depois de rolar; o botão de volta e a casa), `FarmTest` e `FarmLookTest` (nada se sobrepõe em todo nível e tamanho de fazenda; posições do lago, do moinho e da fileira casa/caminhonete/celeiro). Capturas novas: `game_farm_small_pt`, `game_farm_small_dark_pt`, `game_farm_upgraded_dark_pt`, `game_farm_scrolled_pt`, `game_farm_scrolled_ar` e `game_farm_upgraded_ar`.
