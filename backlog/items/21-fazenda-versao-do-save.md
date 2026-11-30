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
