# 23 — Fazenda: "Coletar tudo" e "Regar tudo" pagos

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111). **Área:** jogo (Fazenda). **Depende de:** [21](21-fazenda-versao-do-save.md).

## Problema
"Coletar tudo" e "Regar tudo" são de graça, então tirar proveito de fazendas grandes não tem custo, e as moedas perdem utilidade.

## Solução combinada
Cobrar moedas por **"Coletar tudo"** e por **"Regar tudo"**, com **custo crescente**:
- quanto **mais solo e mais animais**, mais caro;
- no caso de **regar, só considerar o solo** (os animais não entram na conta).

A fórmula e os valores ficam **a definir**. Sugestão: custo base mais um valor por canteiro (e por animal, na coleta), pequeno o bastante para o jogador nunca ficar sem moedas por um toque.

## Notas
- Os toques individuais (um canteiro, um animal) continuam de graça.
- O botão mostra o custo. Se faltar moeda, o botão fica inativo com a explicação (nada de castigo, regra de [produto](../../rules/02-produto.md)); a dica diz que dá para tocar um a um.
- Hoje: `FarmRules.harvestAll`, `collectAll` e `waterAll`.

## Pronto quando
- [ ] "Coletar tudo" e "Regar tudo" cobram moedas, mostram o preço e o preço cresce com solo e animais (regar: só solo).
- [ ] Sem moedas suficientes, nada é cobrado nem some; a mensagem é clara.
- [ ] Os toques individuais continuam grátis.
- [ ] Textos nos 10 idiomas e capturas.

## Testes esperados
- `FarmTest`: custo por quantidade de canteiros e animais; regar ignora os animais; sem moedas, o mundo não muda.
- `FarmUiTest`: o botão mostra o preço e age ao tocar.

## Arquivos prováveis
- `games/farm/FarmEngine.kt` (`harvestAll`, `collectAll`, `waterAll`, uma função de custo)
- `games/farm/FarmPrice.kt` (se os preços ficarem ali)
- `games/farm/FarmGame.kt` (os botões grandes de baixo)
