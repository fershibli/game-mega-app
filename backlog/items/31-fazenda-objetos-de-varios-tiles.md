# 31 — Fazenda: objetos que ocupam mais de um tile

**Origem:** pedido da dona do produto ao aprovar o item 24, depois do problema com a caminhonete (PRs #127 e #135). **Área:** motor da cena da Fazenda. **Status:** feito. **Pré-requisito do item 32.**

## Problema
Hoje cada construção da Fazenda é um desenho solto, com uma posição fracionária ("pé") e sem uma área própria no mapa. Para caber, a caminhonete teve que ser redesenhada para um tile só, e cada construção nova (moinho, lago, caminhonete) precisa de um teste de sobreposição feito à mão.

## O que fazer
- Um objeto da cena passa a declarar a área que ocupa no mapa isométrico: 1×1, 1×2, 2×1, 2×2 (e o que mais for preciso), ancorada num tile.
- O desenho do objeto se ajusta à área (largura do losango), e a profundidade de desenho segue a área.
- Uma regra única impede que dois objetos ocupem os mesmos tiles, e que um objeto cubra canteiros, animais ou a estrada.
- O toque usa a área do objeto (com o mínimo de 48 dp).
- Migrar para esse motor a casa, o celeiro, a caminhonete, o moinho e o lago **sem mudar onde eles aparecem hoje** (layout restaurado no #135). A caminhonete pode voltar a ser maior se ganhar uma área de 2 tiles.
- Nada muda no save.

## Pronto quando
- [x] Objetos de 1×1, 1×2, 2×1 e 2×2 desenhados e testados.
- [x] O teste de sobreposição usa as áreas, sem retângulos escritos à mão.
- [x] Capturas da fazenda iguais às de hoje (ou com a caminhonete maior, se aprovado).

## Como ficou
- `games/farm/FarmArea.kt`: `FarmArea` (um bloco de tiles a partir do canto de trás, com os tiles, a sobreposição, a profundidade de desenho e a largura do losango em quadradinhos), `FarmThing` (a área de um objeto e o ponto onde o desenho fica em pé) e `FarmTarget` (o toque: o desenho aumentado até 48 dp mais o chão da área).
- `FarmMap.HOUSE`, `TRUCK`, `BARN`, `MILL` e `LAKE`: casa, celeiro e moinho com 2×2, caminhonete com 1×1 (o cascalho é o tile dela) e lago com 4×3. Os desenhos ficam exatamente onde estavam (os pontos do #135, cada um dentro da sua área); um objeto novo fica em pé no meio da área.
- A regra única é `FarmMap.clashes()`: dois objetos não dividem tiles, nenhum cobre canteiro, animal, cercadinho ou estrada (os da fazenda maior, para comprar mais nunca cair embaixo de uma construção) e o ponto do desenho fica dentro da área. Para achar lugar para um objeto novo (como o forno do item 32), use `FarmMap.isFree(area)`.
- A profundidade de desenho segue a área (a soma do meio dela, menos meio tile, igual à de um canteiro num 1×1). Ela ordena certo blocos de até 2 de lado; um objeto comprido (3 ou mais tiles numa direção) ao lado de um pequeno precisa de conferência no `FarmAreaTest`.
- A caminhonete continua com 1 tile: ficar maior com 2 tiles depende de aprovação.
- Árvores e arbustos continuam como enfeites, fora dessa regra.
- O save não mudou.
