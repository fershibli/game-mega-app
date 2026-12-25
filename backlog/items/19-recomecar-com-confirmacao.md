# 19 — Recomeçar com confirmação nos jogos com tempo

**Issue:** [#109](https://github.com/fershibli/game-mega-app/issues/109). **Área:** todos os jogos com "recomeçar" e timer. **Depende de:** [18](18-timer-so-apos-carregar.md) (mesmo código do relógio: os dois **não** andam em paralelo).

## Problema
1. No Estacionamento, ao tocar em recomeçar, o timer não reiniciou. Pode ser o esperado, mas mostra outro problema.
2. O jogo volta ao estado inicial **sem confirmação**: um toque acidental estraga a partida de quem não queria recomeçar.

Vale para **todo jogo que tem "recomeçar" e timer**, não só para o Estacionamento.

## Solução combinada
Ao tocar em recomeçar, **pausar o timer** e mostrar um modal de confirmação com três botões:
- **reiniciar posições e timer**
- **reiniciar posições**
- **voltar**

Ao fechar o modal (qualquer botão), o timer **volta a correr**, tenha sido reiniciado ou não.

## Notas técnicas
- O botão "Recomeçar" é de cada jogo (hoje, por exemplo, `parking_restart` em `ParkingGame.kt`, que chama `Parking.restart`), mas o timer é do `GameScreen.kt`. O modal precisa de uma forma comum de pausar e reiniciar o timer, para não repetir em cada jogo. Use o `BigDialog` existente, e não um diálogo novo (regra de [código](../../rules/03-codigo.md)).
- Em jogos **sem** limite de tempo, o modal só pergunta se quer recomeçar (reiniciar / voltar). Isso é sugestão, a confirmar com a dona do produto.
- Textos novos nos 10 idiomas e "Aprenda a jogar" revisado, se citar o recomeçar.

## Pronto quando
- [ ] Tocar em recomeçar nunca apaga a partida sem confirmação.
- [ ] Com o modal aberto, o timer está parado; ao fechar, volta a correr.
- [ ] "Reiniciar posições e timer" volta o tempo ao limite escolhido.
- [ ] "Reiniciar posições" mantém o tempo que restava.
- [ ] "Voltar" não muda nada.
- [ ] Vale em todos os jogos com recomeçar e timer (levantar a lista no começo do PR).
- [ ] Botões grandes e textos nos 10 idiomas; capturas do modal em claro e escuro.

## Testes esperados
- Teste de tela: recomeçar abre o modal; cada botão faz o que diz; o tempo não desce com o modal aberto.
- Teste de que "voltar" preserva as posições.

## Arquivos prováveis
- `ui/screens/GameScreen.kt` (pausa e reinício do timer)
- `games/parking/ParkingGame.kt`, `ParkingEngine.kt` e os outros jogos com recomeçar (`tangram`, `pegs`, `lights`, `boxes`, `backgammon`, `eastern` e o que o levantamento achar)
- `res/values*/strings*.xml` e `docs/<lang>/games/*.md`
