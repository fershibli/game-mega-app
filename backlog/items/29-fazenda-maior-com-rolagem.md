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
- [ ] Solo e pasto ficam lado a lado e crescem para baixo; a cena rola.
- [ ] Em tela cheia, depois de rolar, aparece o botão "voltar à posição" e ele volta ao ponto original.
- [ ] O lago fica atrás da casa e do moinho, na diagonal entre os dois.
- [ ] Não é possível afastar além do zoom inicial.
- [ ] Alvos de toque de pelo menos 48 dp; árabe (RTL) conferido; capturas com a fazenda pequena e a máxima.

## Testes esperados
- `FarmPanUiTest`: rolar mostra o botão; tocar nele volta à posição; o zoom mínimo é o inicial.
- `FarmUiTest`: os toques de plantar, regar e recolher continuam certos com rolagem.

## Arquivos prováveis
- `games/farm/FarmGame.kt` (`SceneTab`, `ZoomableBoard`)
- `games/farm/FarmPixels.kt` (posições do cenário e do lago)
- `ui/components/ZoomableBoard.kt` (limite de zoom e botão de volta, se for do componente)
- `res/values*/strings_farm*.xml`
