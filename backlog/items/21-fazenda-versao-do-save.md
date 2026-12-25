# 21 — Fazenda: versão do save e migração

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111) (Fazenda: jogabilidade estendida), "Ponto de Atenção 1". **Área:** jogo (Fazenda) + salvamento. **Prioridade:** alta. **É pré-requisito dos itens 22 a 29.**

A issue #111 é grande e foi dividida em vários itens (21 a 29), a pedido do autor, que pediu para priorizar os pontos mais urgentes. Este é o primeiro.

## Ordem sugerida dos itens da Fazenda
1. **21 e 22 primeiro** (os mais urgentes).
2. Depois **23 e 25** (independentes entre si).
3. Então **26**.
4. Por fim **24, 27, 28 e 29**.

Veja as dependências na tabela do [backlog](../specs.md).

## Problema
As mudanças da #111 (conquistas novas, mais estrelas, receitas, melhorias, pedidos) deixam o save atual incompatível. É preciso reconhecer um save antigo e adaptá-lo **sem a pessoa sentir que perdeu algo**.

## Solução combinada
- Criar uma **variável de versão do save** em `FarmWorld`. **A ausência dela vale como v0** (todo save atual).
- O algoritmo de portabilidade (v0 para a versão nova):
  - **mantém o estado atual da fazenda**: se a pessoa já plantou algo que agora exigiria mais conquistas, continua plantado (e colhível), e o mesmo vale para animais, moinho, lago, moedas e celeiro;
  - **não mantém as conquistas em nível de funcionalidade**: o que as conquistas liberam passa a seguir as novas regras (o que já está em campo permanece, mas novos plantios e compras seguem as novas conquistas);
  - **limpa os pedidos**, porque as conquistas mudam;
  - para **animais que a pessoa tem e ainda não conquistou**, mostra **pedidos especiais separados** daqueles animais, **na quantidade** que ela tem e **nos afetos** que ela tem. Esses pedidos:
    - **não têm a opção "ignorar"**;
    - ficam **fora do limite** da lista de pedidos (são itens independentes);
    - usam **cor de cartão diferente** dos pedidos comuns.
- Quando o pedido especial é entregue, o animal passa a contar como conquistado (a forma exata fica **a definir** com a dona do produto; estrelas nunca são gastas, veja o item 22).
- Saves já na versão nova não mudam.

## Regra de projeto proposta
O autor propôs que **adaptar o save vire regra do projeto**: o código evolui e diverge dos saves, então sempre buscar soluções como esta, que priorizam a jogabilidade e o funcionamento, sem parecer que houve uma cisão nem que a pessoa foi prejudicada. Fica registrada como decisão **17.11** em [`17-decisoes.md`](17-decisoes.md) (aguardando a dona do produto), sem mudar `rules/` por enquanto.

## Pronto quando
- [ ] `FarmWorld` tem versão; sem o campo, lê como v0; o campo novo nunca quebra a leitura do formato antigo.
- [ ] Um save v0 abre na versão nova: moedas, celeiro, canteiros plantados, animais, moinho e lago continuam como estavam.
- [ ] As conquistas antigas não valem como funcionalidade; os pedidos antigos somem.
- [ ] Animais não conquistados geram pedidos especiais (quantidade e afeto atuais, sem "ignorar", fora do limite, cor diferente).
- [ ] Textos novos nos 10 idiomas; capturas dos pedidos especiais em claro e escuro.
- [ ] `SaveSizeTest` continua passando.

## Testes esperados
- `FarmTest`: migração de um save v0 (JSON de exemplo, sem o campo de versão) mantém o estado; limpa pedidos; cria os pedidos especiais; a migração é idempotente (rodar duas vezes dá o mesmo).
- `FarmUiTest`: os pedidos especiais aparecem com cor diferente e sem "ignorar".

## Arquivos prováveis
- `games/farm/FarmEngine.kt` (`FarmWorld`, `FarmRules.fillOrders`/`newOrder`, a migração)
- `games/farm/FarmGame.kt` (`OrdersTab`, cartão do pedido especial)
- `core/WorldStore.kt` (leitura do mundo, se a versão for lida ali)
- `res/values*/strings_farm*.xml`

## Como ficou
- `FarmWorld.version` (sem o campo, vale 0) e `FarmRules.SAVE_VERSION = 1`. `FarmRules.migrate(world, agora)` leva um save v0 à versão 1 uma só vez; rodar de novo não muda nada. O jogo grava o resultado logo ao abrir.
- **Mantido:** moedas, estrelas, celeiro, canteiros (mesmo com planta que agora pede mais estrelas: ela cresce e é colhida, só não dá para plantar de novo), animais, moinho com a fila, lago, iscas e rede.
- **Corações:** cada animal continua com os corações que tinha (os carinhos contados são convertidos para a regra nova do item 22).
- **Conquistas:** o que liberam segue a tabela nova. O que já está de pé fica e aparece nas Conquistas como **Já está na sua fazenda**; o trigo continua liberado enquanto houver moinho.
- **Pedidos:** os antigos somem e vêm três novos, da tabela nova.
- **Pedidos especiais:** um por tipo de animal que a fazenda tem e ainda não conquistou, com a quantidade que tem e os corações que todos eles têm (o menor deles). Ficam antes dos pedidos comuns, fora do limite de três, num cartão amarelo (a cor de destaque do tema, também no escuro e no alto contraste) com o rótulo **Pedido especial** e a frase "Ao entregar, estes animais vão para o comprador.". Não têm **Outro pedido**.
- **Entregar um pedido especial** (corrigido a pedido da dona do produto, que esperava que o animal saísse): **entregar vende os animais que o pedido lista**. O botão diz **Vender**. Os animais daquele tipo e quantidade saem da fazenda (os cercados ficam livres); antes, o que cada um já tinha pronto vai para o celeiro, para nada se perder; só então pagam-se as moedas (como um pedido comum daquela quantidade do produto do animal, valor × 1,5 + 5, como em `newOrder`) e **uma estrela**. Se há mais animais do tipo do que o pedido lista (comprou-se outro depois), saem os de menos corações, e ficam os mais queridos. Nada mais se perde. Os animais só saem por este pedido, então a fazenda sempre tem o que ele lista; se um dia não tiver, o botão fica desligado e nada é vendido nem pago (sem pagamento proporcional, por ser o caso mais simples e justo). Não pede confirmação: o cartão e o botão já dizem que vende, e vender produtos no celeiro também não pergunta (a confirmação existe só onde o gesto pode deixar a fazenda travada, como comprar um canteiro). Não libera a compra de mais animais daquele tipo antes das estrelas (as estrelas seguem sendo a única regra de liberação); com as estrelas, o cercado livre permite comprar de novo. O pedido fica até ser entregue, mesmo que as estrelas cheguem antes.
- Testes: `FarmTest` (um save v0 em JSON, sem o campo de versão; estado mantido, pedidos limpos, pedidos especiais, idempotência) e `FarmSpecialOrderUiTest` (cartões de outra cor, sem "Outro pedido", entregar vende os animais e libera os cercados).
