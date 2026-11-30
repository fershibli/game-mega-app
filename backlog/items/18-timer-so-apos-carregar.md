# 18 — Timer só começa depois que o jogo carrega

**Issue:** [#108](https://github.com/fershibli/game-mega-app/issues/108) (bug). **Área:** todos os jogos com tempo.

## Problema
No Estacionamento, difícil, com timer de 5 minutos, o jogo demorou para carregar (memória e processamento limitados) e o timer já estava correndo. O tempo desceu enquanto o jogo ainda não estava disponível. O problema provavelmente afeta todos os jogos com limite de tempo, não só o Estacionamento.

## Solução combinada
O timer só dispara depois que o carregamento do jogo termina. Enquanto o jogo carrega, o tempo fica parado.

## Notas técnicas
- O relógio vive em `ui/screens/GameScreen.kt` (`secondsLeft` e o `LaunchedEffect` que o desconta). Hoje ele só espera `showSettings`, `outcome` e `askResume`; não sabe se o jogo dentro de `GameContent` já terminou de carregar (o `LoadGame` cria o jogo fora da thread principal).
- É preciso um sinal de "pronto" que o jogo avise ao `GameScreen` (por exemplo um estado ou callback no `LoadGame`/`GameHost`), valendo para todos os jogos com tempo. Prefira uma solução única no `GameScreen`, e não um ajuste em cada jogo.
- **Relação com a decisão aberta 17.2** ([item 17](17-decisoes.md)): guardar ou não o tempo restante ao continuar uma partida salva. Este item **não** decide isso; só garante que o tempo não corre durante o carregamento. Se a dona do produto responder 17.2, o ponto de "pronto" definido aqui é o mesmo em que o tempo guardado passa a valer.

## Pronto quando
- [ ] Com carregamento lento, o tempo mostrado no início da partida é o limite escolhido inteiro (por exemplo 5:00).
- [ ] O timer começa a descer só quando o jogo está visível e jogável.
- [ ] Vale para todos os jogos com limite de tempo, e não só para o Estacionamento.
- [ ] O comportamento atual de pausa (configurações abertas, app em segundo plano, fim de jogo, pergunta de continuar) continua igual.
- [ ] Sem mudança no formato salvo.

## Testes esperados
- Teste de tela (`ParkingUiTest` ou um teste do `GameScreen`) com um jogo de carregamento artificialmente lento: o tempo não muda até o jogo aparecer. Use `rule.waitUntil` (veja as armadilhas no [hand-off](../HANDOFF.md)) e o relógio de teste.
- Teste de que, depois de carregar, o tempo desce normalmente.

## Arquivos prováveis
- `app/src/main/java/io/github/fershibli/megagames/ui/screens/GameScreen.kt` (o relógio)
- `LoadGame` e `GameHost` (sinal de "pronto")
- `games/parking/ParkingGame.kt` e os outros jogos com tempo, só se precisarem avisar o sinal

## Ordem
Faça **antes do [19](19-recomecar-com-confirmacao.md)** (mesmo código do relógio). Os dois **não** andam em paralelo.
