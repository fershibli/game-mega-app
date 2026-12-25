# 25 — Fazenda: construções como botões

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111). **Área:** jogo (Fazenda), tela. **Depende de:** — (independente; pode andar logo depois dos itens 21 e 22).

## Problema
Para ir às conquistas, ao celeiro e aos pedidos é preciso usar as abas. A própria cena da fazenda poderia ser o caminho.

## Solução combinada
Na cena da fazenda, as construções viram botões:
- **tocar na casa** leva às **conquistas**;
- **tocar no celeiro** leva ao **celeiro**;
- **tocar numa "camionete com caçamba estacionada ao lado de uma caixa postal"**, **ao lado da casa** (elemento novo a desenhar), leva aos **pedidos**.

As abas continuam existindo (acessibilidade e quem prefere abas).

## Notas
- Alvos de toque de pelo menos 48 dp, com `contentDescription` e `testTag` (por exemplo `farm-house`, `farm-barn`, `farm-orders-truck`).
- A camionete e a caixa postal são pixel art novo em `FarmPixels.kt`, com a casa como referência de lugar. A evolução visual da camionete vem no item [27](27-fazenda-evolucao-visual.md); aqui basta a versão inicial.
- O desenho das construções hoje fica em `FarmPixels.kt`; o toque, no `SceneTab` de `FarmGame.kt` (que já trata `tapMill`, `tapLake`, `tapPlot` e `tapPen`).
- Atenção ao zoom e à rolagem da cena (item [29](29-fazenda-maior-com-rolagem.md)): os toques devem continuar certos ao ampliar e arrastar.

## Pronto quando
- [ ] Casa, celeiro e camionete respondem ao toque e levam à aba certa.
- [ ] A camionete com a caixa postal aparece ao lado da casa, em claro, escuro e alto contraste.
- [ ] Tocar e arrastar a cena não aciona as construções sem querer.
- [ ] Textos de acessibilidade nos 10 idiomas; capturas.

## Testes esperados
- `FarmUiTest`: tocar na casa abre as conquistas, no celeiro abre o celeiro e na camionete abre os pedidos.
- `FarmPanUiTest`: arrastar a cena sobre uma construção não troca de aba.

## Arquivos prováveis
- `games/farm/FarmGame.kt` (`SceneTab`, `Tab`)
- `games/farm/FarmPixels.kt` (camionete e caixa postal)
- `res/values*/strings_farm*.xml`
