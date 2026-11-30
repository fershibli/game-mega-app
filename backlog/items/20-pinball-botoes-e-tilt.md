# 20 — Pinball: botões maiores, sem pausa e com Tilt

**Issue:** [#110](https://github.com/fershibli/game-mega-app/issues/110). **Área:** jogo (Pinball). **Independente** dos demais.

**Status:** em andamento (branch `feat/pinball-buttons`).

## Problema
- Erra-se com facilidade o toque nos botões de seta (flippers).
- O botão de pausa é grande demais e ocupa onde as setas deveriam estar: dá para tocar nele sem querer.
- O botão de pausa não é tão necessário.
- Se a bola trava em algum lugar, não há botão de tilt.

## Solução combinada
- **Aumentar a área de toque** dos botões de seta e **movê-los para baixo**.
- **Remover o botão de pausa.** As configurações já fazem esse papel, então é preciso **garantir que o jogo pause enquanto as configurações estão abertas**, como é esperado em todos os jogos.
- **Botão "Tilt" entre as setas**: dispara um efeito de tilt tremido, em **ângulo aleatório entre 0 e 180**. O jogador pode aumentar um pouco a intensidade com **até 3 toques seguidos** (quanto mais rápido o toque, mais intenso).
  - A intensidade exata e a janela entre toques ficam **a definir**. Sugestão: o próximo toque conta como "seguido" até meio segundo depois do anterior, e a força cresce em passos pequenos.
- **Cuidado:** a área de toque do Tilt **não pode acionar** os botões de seta.

### Extra (sugestão visual da issue)
- Setas em formato de **bala de munição comum vista em 2D** (também comum em marcador de página): arredondar ao máximo o topo e a base do lado para onde a seta aponta e deixar **reto o lado oposto**.
- Se fizer isso, o botão **Tilt é quadrado**.
- Manter a **margem visual** entre os botões e os limites da tela (como hoje), sem reduzir a área de toque pedida.

## Pronto quando
- [ ] Setas maiores, embaixo, sem o botão de pausa no lugar delas.
- [ ] Sem botão de pausa; abrir as configurações pausa o jogo e fechar volta (teste).
- [ ] Botão Tilt entre as setas, com ângulo aleatório (0 a 180) e até 3 toques seguidos com mais força; tocar nele nunca aciona uma seta e vice-versa.
- [ ] O Tilt não quebra o salva-bola, a pontuação nem o salvamento.
- [ ] Respeita o movimento reduzido (`currentMotion`); texto "Tilt" nos 10 idiomas; "Aprenda a jogar" atualizado.
- [ ] Capturas novas em claro, escuro e árabe (RTL).

## Testes esperados
- `PinballTest`: o tilt muda a velocidade da bola (ângulo entre 0 e 180, com semente fixa) e a intensidade cresce até o 3º toque seguido.
- `PinballUiTest`: os três botões têm áreas separadas; as configurações pausam o jogo.

## Arquivos prováveis
- `games/pinball/PinballGame.kt` (`FlipperButton`, a barra de botões e o botão de pausa, hoje `pinball_pause`)
- `games/pinball/PinballEngine.kt` (o impulso do tilt)
- `res/values*/strings_pinball*.xml` e `docs/<lang>/games/pinball.md`
