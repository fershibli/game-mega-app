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
- [ ] Cada construção muda de aparência em cada nível de melhoria, na ordem descrita.
- [ ] A caminhonete passa por carroça, caminhonete anos 70, versão moderna e caminhão de estrada, até 3 caminhões.
- [ ] O lago ganha pier, depois forma maior e geométrica, depois o barco.
- [ ] Nada se sobrepõe nem sai da cena em nenhum nível; toques continuam certos.
- [ ] Capturas de cada construção no nível inicial e no máximo, em claro e escuro.

## Testes esperados
- `FarmTest`: o nível visual de cada construção é função do nível das melhorias.
- Teste de captura (`ScreenshotTest`) com a fazenda no nível máximo.

## Arquivos prováveis
- `games/farm/FarmPixels.kt` (sprites por nível)
- `games/farm/FarmArt.kt` e `games/farm/FarmGame.kt` (escolha do nível ao desenhar)
- `games/farm/FarmEngine.kt` (só se faltar expor o nível)
