# 32 — Fazenda: forno a lenha ao lado do moinho

**Origem:** decisão da dona do produto ao aprovar o item 24. **Área:** jogo + visual. **Depende de:** 31 (objetos de vários tiles). **Status:** feito.

## Problema
As receitas secretas do item 24 (queijo, pudim, bolo, torta de morango e bolo de festa) saem do moinho, com o botão "Moer". Funciona, mas não faz sentido moer um bolo.

## O que fazer
- Uma melhoria nova do moinho constrói um **forno a lenha** pequeno, no formato de iglu, **ao lado do desenho do moinho** (um objeto de vários tiles, item 31).
- As receitas que precisam de forno só podem ser feitas depois dessa melhoria. Definir quais são (sugestão: pudim, bolo, torta e bolo de festa; o queijo pode continuar sem forno).
- O botão dessas receitas diz algo como "Assar" em vez de "Moer".
- Quem já descobriu essas receitas antes do forno continua com elas descobertas; elas só ficam esperando o forno (regra de adaptar saves antigos).
- Preço e estrelas da melhoria: **a definir**, com tabela como sugestão no PR.

## Pronto quando
- [x] Forno visível ao lado do moinho depois da melhoria, sem cobrir nada.
- [x] Receitas de forno travadas antes, com a explicação "Precisa do forno a lenha".
- [x] Textos nos 10 idiomas, "Aprenda a jogar" atualizado, capturas em claro e escuro.

## Valores escolhidos
Sugestão para quem decide o produto revisar; ficam num lugar só, `FarmUpgradeValues.OVEN_PRICE` em `FarmUpgrades.kt`.

| O quê | Valor provisório | Por quê |
|---|---|---|
| Preço | 3000 moedas | Um pouco abaixo do 1º passo do moinho (5000): o pudim, a primeira receita assada, chega junto com esse passo, e o forno não deveria atrasá-lo muito. |
| Estrelas | nenhuma (aparece com o moinho) | O moinho já pede 126 estrelas; o forno é melhoria dele, como os passos do moinho. |
| Passos | 1 | O forno só existe ou não; não tem níveis de visual. |
| Receitas de forno | pudim, bolo, torta de morango, bolo de festa | A sugestão do próprio item; o queijo continua sem forno. |

## Como ficou
- **Regras:** `Recipe.baked` marca as 4 receitas de forno. `UpgradeTrack.OVEN` (um passo, precisa do moinho) guarda `FarmUpgrades.oven`; `FarmRules.hasOven`, `needsOven` e `ovenBaking` completam. `canGrind` recusa uma receita de forno sem forno.
- **Descobrir antes do forno:** uma mistura que é receita de forno, sem forno, devolve `MixResult.NeedsOven`: a receita fica descoberta, nada sai do celeiro nem entra na fila ("Descoberta! Receita nova: Pudim. Ela precisa do forno a lenha para assar: nada foi gasto."). Assim ninguém perde uma descoberta por não ter o forno.
- **Mesma fila do moinho:** o forno usa a fila e os lugares do moinho (o cartão do moinho mostra "Assando: Pudim" e o botão **Assar**). Não mexe no save; separar as filas é possível depois, se fizer falta.
- **Cena:** o forno é um objeto de 1 tile (`FarmMap.OVEN`, área (-3, 0)), à direita do moinho, na frente do lago e antes da árvore da casa, sem cobrir nada (o `FarmLookTest` confere quadradinho por quadradinho em todos os níveis e tamanhos). O fogo acende e pisca enquanto algo assa (parado com as animações desligadas); as pás do moinho só giram para o que é moído. Um toque no forno abre o cartão do moinho.
- **Pedidos:** os vizinhos só pedem o que é assado depois do forno.
- **Camionete:** o forno não conta para o visual da camionete (o menor nível de todas as melhorias), para quem já tinha tudo não ver a camionete voltar ao começo.
- **Saves antigos:** nada muda no formato (`oven` ausente vale 0). As receitas já descobertas continuam descobertas e só esperam o forno; o que já estava na fila termina normalmente (teste com um save v3 em JSON).
- **Testes:** `FarmOvenTest` (regras, mistura, pedidos, fogo, camionete, lugar, save antigo), `FarmOvenUiTest` (cartão do moinho, compra do forno, Assar, toque no forno, descoberta sem forno) e os testes de área e de visual com o forno.
