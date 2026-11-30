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
