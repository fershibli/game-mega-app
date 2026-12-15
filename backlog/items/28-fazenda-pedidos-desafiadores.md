# 28 — Fazenda: pedidos mais desafiadores

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111). **Área:** jogo (Fazenda). **Depende de:** [21](21-fazenda-versao-do-save.md), [24](24-fazenda-racao-e-receitas.md) e [26](26-fazenda-melhorias.md).

## Problema
Os pedidos ficam fáceis e repetitivos para quem já tem a fazenda grande. Hoje `newOrder` sorteia de 1 a 3 itens, em pequena quantidade, e "ignorar" (`skip`) é livre e ilimitado.

## Solução combinada
- **Pedidos de animais com afetos específicos** (por exemplo, "uma galinha com 3 corações").
- **Mecânica de ignorar pedido**, com limite: **carga de 3 ignores, recarga de 1 por hora**. A carga aparece no botão.
- **Quantidades crescem quanto mais dinheiro a pessoa tiver**, **sem nunca passar dos limites** do jogo (por exemplo, não pedir mais animais do que o máximo de animais do pasto, nem mais do que o jogador consegue ter).
- **Pedidos de produtos obtidos por receita** (veja o moinho e as receitas, itens 24 e 26).
- Os pedidos especiais da migração (item 21) continuam sem "ignorar" e fora do limite da lista.

### Pontos em aberto
- A curva exata de quantidade por dinheiro (**a definir**; sugestão: faixas de moedas, e não uma fórmula contínua, para os números ficarem fáceis de entender).
- Recompensa (moedas e estrelas ganhas) dos novos tipos de pedido.

## Pronto quando
- [ ] Surgem pedidos de animais com afeto específico, e só quando o jogador tem animais assim ou pode obtê-los.
- [ ] "Ignorar" tem carga 3 e recarrega 1 por hora (relógio injetável), mostrando a carga.
- [ ] As quantidades crescem com o dinheiro, mas respeitam todos os limites.
- [ ] Há pedidos de produtos de receita, sem revelar ingredientes de receitas não descobertas.
- [ ] Textos nos 10 idiomas; capturas dos pedidos novos.

## Testes esperados
- `FarmTest`: geração de pedidos por faixa de dinheiro; nunca passa dos limites; afeto específico; carga e recarga do "ignorar" com `FarmClock`; saves antigos sem o campo da carga.
- `FarmUiTest`: ignorar gasta uma carga e o botão fica inativo sem carga.

## Arquivos prováveis
- `games/farm/FarmEngine.kt` (`Order`, `newOrder`, `skip`, `fillOrders`, `FarmWorld`)
- `games/farm/FarmGame.kt` (`OrdersTab`)
- `res/values*/strings_farm*.xml`

## Como ficou
Sugestão para a dona do produto revisar. Os números ficam num só lugar: `FarmOrderBands` em `games/farm/FarmOrders.kt`.

| Moedas (a partir de) | Coisas diferentes | De cada (baratas / caras) | Pedido de animais | Receitas secretas |
|---|---|---|---|---|
| 0 | 1 a 3 | 1–4 / 1–2 | não | não |
| 2 500 | 1 a 3 | 2–6 / 1–3 | 1 em 6, 1 animal | sim |
| 6 000 | 2 a 3 | 3–8 / 2–4 | 1 em 5, até 2 | sim |
| 15 000 | 2 a 3 | 4–10 / 2–5 | 1 em 4, até 2 | sim |
| 40 000 | 3 | 5–12 / 3–6 | 1 em 4, até 3 | sim |

- **Faixas de moedas**, não fórmula. A primeira faixa é exatamente o pedido de antes (mesmos sorteios), então uma fazenda nova começa igual. "Caras" são as coisas de 20 moedas ou mais, como já era.
- **Limites:** nenhum pedido passa do que a fazenda faz de uma vez (`FarmRules.orderLimit`): uma colheita de todos os canteiros, uma coleta dos animais daquele tipo, a fila inteira do moinho, uma lata cheia de iscas (mais a rede) para os peixes. Nunca fica abaixo do que a primeira faixa já pedia.
- **Pedidos de animais:** só de tipos que a fazenda tem e já conquistou (e sem pedido especial esperando), até o que tem mais os cercados livres, nunca mais que o máximo do cercado. Pedem pelo menos 2 corações e no máximo um a mais que o animal mais querido daquele tipo (os carinhos e os dias chegam lá). Entregar vende os animais como o pedido especial: saem os menos queridos que têm os corações, o que estava pronto vai para o celeiro e os cercados ficam livres. Pagam, por animal, o preço dele × 1,5 + ¼ do preço por coração pedido (galinha com 3 corações: 90 moedas) e uma estrela. Ocupam um lugar normal na lista e têm **Outro pedido**.
- **Receitas secretas:** a partir da segunda faixa, os pedidos podem pedir o que fazem as receitas secretas já descobertas (com o moinho), nunca uma não descoberta; pagam como qualquer item (valor × 1,5 + 5) e uma estrela.
- **Recompensa:** continua uma estrela por pedido, também nos novos tipos, para não acelerar a progressão do item 22.
- **Outro pedido:** carga de 3 (`FarmRules.SKIPS`), uma volta a cada 60 minutos (`SKIP_MINUTES`), pelo `FarmClock`. O botão mostra a carga ("Outro pedido (2/3)") e fica desligado sem carga; enquanto uma carga está a caminho, uma linha acima dos pedidos diz quando ela volta. Saves antigos não têm os campos `skips` e `skipSince` e começam cheios, sem mudar `SAVE_VERSION` (os valores padrão bastam). Os pedidos especiais da migração seguem sem "ignorar" e fora do limite.

**Balanceamento** (`FarmBalanceTest`): o jogador simulado agora faz carinho nos animais e troca os pedidos de animais que ainda não consegue entregar, enquanto há carga. A faixa de 2 500 moedas foi escolhida para a fazenda pequena não sentir diferença (com 300 moedas o moinho da jogadora ávida ia para o dia 2). Antes e depois:

| Marco | Ávida: antes | depois | Sem parar: antes | depois | Calma: antes | depois |
|---|---|---|---|---|---|---|
| Moinho | dia 1, 17h20 | dia 1, 17h40 | dia 1, 21h30 | dia 2, 11h52 | dia 3, 10h | dia 3, 11h |
| Lago | dia 3, 10h40 | dia 3, 14h40 | dia 2, 17h42 | dia 5, 7h | dia 5, 20h | dia 6, 15h |
| Rede do lago | dia 6, 7h15 | dia 6, 18h10 | dia 4, 5h04 | dia 7, 20h22 | dia 10, 19h | dia 11, 10h |

Quem joga sem parar junta moedas muito depressa, e é para essa fazenda grande que os pedidos ficaram mais difíceis.

Testes: `FarmTest` (faixas, limites, afeto específico, venda dos animais, receitas só descobertas, carga e recarga com o relógio, pedidos especiais fora do limite, save antigo sem a carga) e `FarmUiTest` (Outro pedido gasta uma carga e desliga sem carga; um pedido de galinha com 3 corações vende a galinha).
