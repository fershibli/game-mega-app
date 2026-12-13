# 31 — Fazenda: objetos que ocupam mais de um tile

**Origem:** pedido da dona do produto ao aprovar o item 24, depois do problema com a caminhonete (PRs #127 e #135). **Área:** motor da cena da Fazenda. **Status:** livre. **Pré-requisito do item 32.**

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
- [ ] Objetos de 1×1, 1×2, 2×1 e 2×2 desenhados e testados.
- [ ] O teste de sobreposição usa as áreas, sem retângulos escritos à mão.
- [ ] Capturas da fazenda iguais às de hoje (ou com a caminhonete maior, se aprovado).
