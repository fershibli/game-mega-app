# Design técnico

🌐 [English](../en/technical.md) · **Português** · [Español](../es/technical.md) · [Français](../fr/technical.md) · [Italiano](../it/technical.md) · [Deutsch](../de/technical.md) · [Русский](../ru/technical.md) · [日本語](../ja/technical.md) · [中文](../zh-CN/technical.md) · [العربية](../ar/technical.md)

## Sumário

1. [Escolha da tecnologia](#escolha-da-tecnologia)
2. [Arquitetura](#arquitetura)
3. [Estrutura do projeto](#estrutura-do-projeto)
4. [Navegação, configuração inicial e configurações](#navegação-configuração-inicial-e-configurações)
5. [Salvamento: partidas em andamento e mundos que continuam](#salvamento-partidas-em-andamento-e-mundos-que-continuam)
6. [Tempo de espera, animações e vibração](#tempo-de-espera-animações-e-vibração)
7. [Zoom e gestos de uma mão](#zoom-e-gestos-de-uma-mão)
8. [Arte sem imagens](#arte-sem-imagens)
9. [Aprenda a jogar e as lições](#aprenda-a-jogar-e-as-lições)
10. [Revezando no mesmo celular](#revezando-no-mesmo-celular)
11. [Geradores de desafios](#geradores-de-desafios)
12. [Adversários do computador](#adversários-do-computador)
13. [Internacionalização](#internacionalização)
14. [Testes](#testes)

## Escolha da tecnologia

O pedido foi "React Native se possível, mas escolha o que for mais leve em tamanho, RAM e processamento; só Android". As opções foram comparadas:

| | React Native (Hermes) | Flutter | **Kotlin + Jetpack Compose** |
|---|---|---|---|
| APK final deste app | ~15–25 MB (motor JS + núcleo RN por ABI) | ~8–12 MB (motor por ABI) | **~4,5 MB** com os 57 jogos (medido) |
| Runtime extra na memória | motor JS + ponte | VM Dart + Skia/Impeller | nenhum (roda no ART) |
| Desenhar tabuleiros / zoom com pinça | exige bibliotecas extras (Skia, gesture handler, reanimated) | embutido | embutido (`Canvas`, entrada de toque) |
| Acessibilidade nativa do Android (TalkBack, tamanho de fonte) | através de uma ponte | implementação própria | direta |

*Os tamanhos de React Native e Flutter são valores típicos para apps pequenos; só o tamanho com Compose foi medido neste projeto. A primeira versão, com 11 jogos, tinha cerca de 1,3 MB.*

**Decisão:** **Kotlin + Jetpack Compose** nativo, uma única activity, sem motor de jogo e sem imagens. O Compose faz parte das bibliotecas da plataforma Android (AndroidX), então o APK só leva as partes realmente usadas depois da redução do R8.

Outras escolhas que mantêm o app pequeno e auditável:

- Sem biblioteca de navegação: a navegação é uma pequena interface selada (`Screen`).
- Sem DataStore/Room: as configurações e as escolhas lembradas usam `SharedPreferences`; cada partida em andamento e cada mundo que continua é um arquivo JSON gravado de forma atômica.
- Sem fontes de ícones/imagens: ícones e toda a arte dos jogos são desenhados com `DrawScope`, inclusive as cenas em pixel art.
- Sem permissões e sem internet: o app não consegue mandar nada para lugar nenhum.
- Android mínimo 7.0 (API 24), para funcionar nos celulares antigos que muitas vezes ficam com as pessoas idosas.

## Arquitetura

```
MainActivity
 └─ MegaGamesApp (state machine, see "Navigation")
     ├─ MegaGamesTheme ── palette (6 variants), language, text and piece size, settings as CompositionLocals
     ├─ SetupScreen (first run) / HomeScreen / SettingsScreen
     ├─ IntroScreen → VariantScreen → ModeScreen → DifficultyScreen → TableScreen
     ├─ HowToScreen (Learn to play page) / TutorialScreen (lesson on the game's own board)
     └─ GameScreen ── TopBar + gear, in-game settings, "continue?", restart and end-of-game dialogs
          └─ GameContent(game) ── one composable per game
               └─ LoadGame(host, serializer, create)   ← restores or generates the state, autosaves every change
                    └─ GameLayout(status, ZoomableBoard(board), controls)
```

Cada jogo é dividido em:

- um **motor** (`<Game>Engine.kt`): Kotlin puro, sem dependência do Android, estado `@Serializable` imutável, determinístico e todo coberto por testes unitários;
- uma **tela** (`<Game>Game.kt`): interface em Compose que desenha o estado num `Canvas` e transforma toques em chamadas ao motor;
- muitas vezes a sua **arte** (`<Game>Art.kt`): o código de desenho, separado da tela.

Os adversários do computador e os geradores mais pesados rodam em `Dispatchers.Default`, então a interface nunca trava, e o computador mostra as jogadas passo a passo.

## Estrutura do projeto

```
app/src/main/java/io/github/fershibli/megagames/
├── MainActivity.kt
├── core/
│   ├── Model.kt          GameId (every game, its category, variants, tables, levels), Difficulty, PlaySetup
│   ├── Settings.kt       Settings, SettingsStore, ChoiceStore (remembered choices, home order), AppLanguage
│   ├── SaveStore.kt      SavedGame, SaveStore (one game in progress per game), GameHost
│   ├── WorldStore.kt     lasting state of the pastimes and the best scores
│   ├── Tutorial.kt       the lesson model;  HowTo.kt  the Learn to play pages
│   └── GameLanguages.kt  games that cannot be played in every language
├── ui/
│   ├── MegaGamesApp.kt   navigation
│   ├── theme/            Palette.kt (6 palettes), Theme.kt, Pacing.kt (waits and animations), Haptics.kt
│   ├── components/       buttons, top bar, gear, ZoomableBoard, zoom hint, GameLayout, Handoff, TutorialGuide, Markdown
│   ├── art/              cards, suits, mahjong tiles, 3D blocks, glossy discs, PixelArt.kt, home thumbnails
│   └── screens/          Setup, Home, Intro, Variant, Mode, Difficulty, Table, HowTo, Tutorial, Settings, Game
└── games/
    ├── GameContent.kt    GameId → screen;  Tutorials.kt  GameId → lesson
    ├── <game>/           one folder per game (57)
    └── cards/ tricks/ words/ numbers/ arcade/ eastern/   pieces shared by several games
app/src/main/assets/
├── crossword/   <lang>.txt for the 10 languages   (ANSWER|clue|level)
├── cryptogram/  <lang>.txt for the 8 languages with an alphabet
└── chess/       famous.pgn   (the famous games replayed in Chess)
app/src/main/res/values*/        strings in 10 languages
docs/<lang>/games/<game>.md       the Learn to play pages (copied into the app at build time)
app/src/test/                     unit, UI-flow, translation, screenshot and benchmark tests
```

Peças compartilhadas: `cards/` (baralho, desenho das cartas, lugares ao redor da mesa, ajudas das paciências), `tricks/` (jogos de vazas: Sueca, Bisca, Copas), `words/` (`WordKit`: dicionários e teclados dos jogos de palavras), `numbers/` (teclado numérico e a lógica de somas do Kakuro e do Sudoku de somas), `arcade/` (começar e pausar os jogos em movimento, e o recorde de cada nível) e `eastern/` (um único motor para Xadrez chinês, Xadrez coreano e Shogi).

## Navegação, configuração inicial e configurações

- A **navegação** é uma `sealed interface Screen`. Do menu até um jogo há uma página só, `Start` (`StartScreen`): Aprenda a jogar e todas as perguntas que o jogo tem (as regras, com o computador ou revezando celular, a dificuldade, quantos à mesa, a duração da partida e o tempo limite), cada uma numa fileira de opções grandes com as últimas respostas marcadas (`ChoiceStore`, que também guarda o nível de cada jogo), então **Jogar** começa o jogo. Um jogo mostra apenas as perguntas que tem. O botão Voltar do celular volta para a lista e, dentro de um jogo, abre e fecha as configurações do jogo, então ninguém sai de uma partida sem querer.
- **Configuração inicial**: numa instalação nova, a `SetupScreen` faz algumas perguntas, uma por tela (tamanho do texto, mão, como os jogos aparecem na lista, claro ou escuro, dificuldade). Cada resposta é salva na hora como configuração. `skipSetupForExistingUser` roda uma vez: quem atualiza de uma versão sem essa configuração (com uma configuração salva, uma partida em andamento ou um mundo já no celular) nunca a vê.
- As **configurações** são uma `data class` imutável, salva em `SharedPreferences` a cada mudança e entregue a toda a interface por `CompositionLocal`s. Valores desconhecidos voltam ao padrão, então arquivos de configurações antigos continuam carregando.
- As **escolhas lembradas** (`ChoiceStore`) não são configurações: as regras, o jeito de jogar, os lugares, a duração da partida e o tempo limite escolhidos da última vez em cada jogo (já marcados, para que um toque comece o jogo), o idioma escolhido para um jogo que não existe no idioma do app, quantas vezes cada dica de zoom apareceu e a ordem da tela inicial ("Últimos jogados primeiro", guardada tanto para a lista por grupos quanto para a lista única).
- **Partidas e relógio**: `PlaySetup` leva `bestOf` (1, 3 ou 5) para os jogos contra o computador, com as vitórias e derrotas até o momento, e `minutes` (0, 5, 10, 20 ou 30) para os jogos de uma pessoa só com níveis. `GameHost.ready` avisa quando o jogo está montado e na tela: só então o relógio começa, porque montar um desafio grande pode levar um instante.
- A activity cuida sozinha das mudanças de configuração (`android:configChanges`), então girar, dobrar ou trocar o modo escuro nunca recria a tela nem perde o estado.

## Salvamento: partidas em andamento e mundos que continuam

- **Uma partida em andamento por jogo** (`SaveStore`): cada jogo é salvo em `files/saves/<key>.json`, então trocar um sudoku por uma paciência não perde nada. Um salvamento guarda a chave do jogo, o nível, as regras, o `PlaySetup`, o idioma de um jogo preso a um idioma, os segundos que faltam no relógio e o estado do próprio jogo em JSON. Um pequeno arquivo `last` diz qual jogo foi salvo por último.
- **Salvamento automático**: `LoadGame` guarda o estado do jogo num `MutableState` e o observa com `snapshotFlow`; cada novo estado passa por `GameHost.save` até o `SaveStore`, que grava numa única thread em segundo plano, *a gravação mais nova vence* (uma gravação mais antiga ainda na fila é descartada), por meio de um arquivo temporário + renomeação, então uma falha nunca deixa meio arquivo. `GameHost.finish()` apaga o salvamento, para que jogos terminados não sejam oferecidos de novo; `GameHost.discard()` o apaga de vez, e nenhuma jogada atrasada nem tique do relógio consegue trazê-lo de volta.
- **Salvamentos antigos**: o JSON é lido com `ignoreUnknownKeys`, campos novos sempre têm valor padrão, e as chaves salvas (`GameId.key`, nomes de enum, chaves de variante) nunca mudam. Até a versão 2.0 o app guardava um único `current_game.json`; na primeira abertura de uma versão mais nova, ele vira o salvamento daquele jogo. Um salvamento que não pode ser lido é ignorado e um jogo novo é gerado.
- **"Continuar?"**: ao abrir o app do zero, só quando a configuração `openLastGame` ("Abrir no último jogo") está ligada (vem desligada), o `MegaGamesApp` abre o último jogo salvo com a pergunta; senão, abre no menu principal, onde cada jogo com salvamento tem a marca ▶ e pergunta "continuar ou novo jogo?".
- **Mundos que continuam** (`WorldStore`, `files/worlds/<key>.json`): o Bichinho, a Fazenda e a Jornada guardam o seu mundo separado das partidas em andamento, então um sudoku novo nunca apaga o bichinho, e vários outros jogos (Cobrinha, Quebra-cabeça de blocos, Junta números, Jogo da memória…) também guardam ali o recorde de cada nível. O mundo da Fazenda tem uma `version`, e `FarmRules.migrate` atualiza fazendas mais antigas.
- Um salvamento tem poucos kilobytes de texto (`SaveSizeTest`).

## Tempo de espera, animações e vibração

- O **tempo de espera** (`Pace`: Rápido ×0,6, Normal ×1, Calmo ×2) ajusta todas as pausas: as vezes do computador, a pausa antes de aparecerem as coisas do próximo jogador, quanto tempo uma mensagem fica na tela. O código nunca chama um `delay` fixo; ele lê `currentPace` na composição e chama `pace.wait(ms)` nos efeitos.
- As **animações** (`Motion`: Desligadas, Suaves, Completas) ajustam todos os movimentos: `motion.spec(ms)` devolve um `snap()` instantâneo quando as animações estão desligadas e uma transição mais lenta quando estão suaves; `motion.swing(x)` diminui pulos e tremidas.
- Os **despejos das Garrafas coloridas** seguem uma mecânica dos fluidos simples (`BottlesFlow.kt`), calculada a partir do progresso da animação, então um quadro não guarda estado nem aloca memória: a garrafa gira num ritmo constante e o que fica acima da boca escorre, saindo pela lei do vertedouro (vazão ∝ altura^3/2, na velocidade crítica); o jato cai numa parábola e afina pela continuidade (largura ∝ √(vazão / velocidade)); cada superfície balança como um oscilador amortecido na frequência do primeiro modo de onda (ω² = g·k·tanh(k·profundidade)), empurrada pela aceleração da garrafa e pelo jato que cai. O jato da esponja usa as mesmas quedas e termina em gotas.
- A **vibração** (`Haptics`) tem três grupos que podem ser desligados separadamente (nos jogos, botões e menus, fim de jogo). Ela usa o retorno tátil da própria view, que não precisa de permissão e segue o "vibrar ao tocar" do celular.

## Zoom e gestos de uma mão

O `ZoomableBoard` envolve todos os tabuleiros. Ele escuta a passagem **Initial** dos toques, antes que o jogo veja os eventos:

- Dois dedos ou mais (com o *zoom com pinça* ligado) → zoom em volta do centro dos dedos e movimento, até 4×; esses eventos são consumidos, então o jogo nunca recebe um toque perdido.
- Um dedo → passa sem mudança; os jogos usam coordenadas locais normais porque o tabuleiro é transformado com `graphicsLayer` (o Compose converte as coordenadas do toque automaticamente).
- *Toque duplo* com uma mão: o segundo toque de um toque duplo é consumido; tocar = um passo de zoom (1× → 2× → 3× → 1×), tocar e arrastar = mover.
- *Pressionar e girar* com uma mão: depois do tempo de toque longo (com vibração), o ângulo do dedo em volta do ponto pressionado controla um zoom exponencial (sentido horário = aproximar). O toque duplo volta ao normal, e tocar duas vezes e arrastar move.
- **Mover com um dedo** (`OneFingerPan`): jogos jogados só com toques (Kakuro, Sudoku de somas, Mahjong) deixam um dedo mover o tabuleiro ampliado; no Nonograma, em que arrastar pinta, o tabuleiro só se move com um arrasto que começa fora da área de jogo.
- **Abrir já ampliado**: com o *tamanho das peças e botões* acima de 100 %, esses quatro jogos já abrem ampliados, olhando para o melhor lugar para começar (`ZoomAnchor`). Nas 3 primeiras vezes em que cada um faz isso, o `ZoomHint` escurece o tabuleiro e uma pequena mão mostra o arrasto que o move.

Os deslocamentos são limitados para que o tabuleiro nunca saia da tela, e um botão para voltar ao tamanho normal aparece enquanto há zoom.

## Arte sem imagens

Toda a arte é desenhada na hora com o `DrawScope` do Compose, então fica nítida em qualquer zoom e muda de cor sozinha em cada uma das seis paletas:

- **Profundidade**: `raisedBlock()` desenha camadas laterais empilhadas, do claro para o escuro, mais uma face com gradiente (peças de mahjong, dados); `glossyDisc()` desenha uma sombra, um gradiente radial, uma borda e um brilho (damas, discos do reversi, pontinhos); as cartas ganham uma sombra suave em várias camadas.
- **Cartas**: os símbolos dos naipes são caminhos vetoriais; os valores são grandes nos dois cantos de cima, para que cartas sobrepostas continuem legíveis; as figuras ganham uma coroa; a paleta para daltônicos usa um baralho de quatro cores; o francês usa R/D/V para Rei/Dama/Valete.
- **Mahjong**: círculos, bambus (com o pássaro tradicional no 1), caracteres (numerais chineses + 萬), ventos, dragões, flores e estações, mais um índice ocidental no canto.
- **Pixel art** (`ui/art/PixelArt.kt`): a Fazenda, a Trilha da vida, o Estacionamento, a Jornada, o Bichinho e a mesa do Pinball são pequenos desenhos escritos como linhas de caracteres no código, compactados num `IntArray` de trechos (coluna, linha, comprimento, cor) e desenhados em pixels inteiros. Uma grade isométrica 2:1 posiciona os quadrados da fazenda, e `PixelColors` adapta as cores aconchegantes compartilhadas a cada paleta.
- **Miniaturas do menu**: a imagem de cada jogo na tela inicial é desenhada por `Thumbnails.kt`, com um nome falado para o TalkBack.
- **Paletas**: Normal, Alto contraste e Para daltônicos (Okabe–Ito), cada uma clara e escura. Nas paletas acessíveis, cada peça colorida também leva uma forma (`drawSymbol`).

## Aprenda a jogar e as lições

- **Aprenda a jogar** mostra a página do jogo na documentação: a tarefa do Gradle `HowToPages` copia `docs/<lang>/games/<game>.md` para os assets do app, então a página no app e a página no GitHub são o mesmo arquivo. `HowTo.clean` deixa de fora a barra de idiomas, as imagens e os envoltórios em HTML, e `Markdown.kt` desenha o pequeno subconjunto que as páginas usam (títulos, parágrafos, listas, tabelas, negrito). Um idioma sem a página usa a página em inglês.
- **Lições** (`Tutorial`): uma posição preparada para a lição mais alguns passos, cada um dizendo uma coisa sobre um lugar do tabuleiro. Um passo é `READ` (só aponta), `SHOW` (uma mão faz a jogada) ou `TRY` (só aquele lugar responde ao toque). O jogo diz à lição onde ficam os seus lugares e como jogá-los por meio do `TutorialGuide`, então a lição roda na própria tela do jogo. Jogos com lição: Paciência, Sudoku, Buraco, Mahjong e a Jornada (`games/Tutorials.kt`); todo jogo novo chega com uma.

## Revezando no mesmo celular

- Um jogo com `takeTurns` acrescenta "Revezando celular" à tela do modo; `tables` lista os lugares com que ele pode ser jogado (`TableSize`, com um número de times, para que os mesmos 4 ou 6 lugares possam ser oferecidos em duplas, trios ou cada um por si).
- O `Handoff` cobre a tela entre as vezes. Enquanto a sua fase não é `PLAYING`, o jogo esconde tudo o que é particular de um jogador (cartas na mão, navios, um suporte de letras). A cobertura mostra quem joga em seguida; um toque escurece a cena, passa para o lado da mesa daquele jogador, espera (seguindo o tempo de espera) e então mostra as coisas dele. O tabuleiro nunca gira.
- Um jogo disputado só por pessoas termina com `GameOutcome(shared = true)`: ninguém ganhou do celular, então o final diz "Fim da partida" e quem ganhou.

## Geradores de desafios

| Jogo | Método | Garantia (testada) |
|---|---|---|
| Sudoku | Grade completa aleatória por retrocesso; remove pistas em ordem aleatória, mantendo cada remoção só se um contador de soluções (retrocesso pela casa mais restrita, para em 2) ainda encontrar exatamente uma solução. | Solução única; número de pistas por nível |
| Sudoku de somas | Um sudoku completo aleatório e gaiolas aleatórias que crescem casa a casa; um resolvedor que raciocina como uma pessoa (com as técnicas do nível) divide a gaiola onde trava e tenta de novo. | Resolvido só com lógica, então exatamente uma solução |
| Kakuro | Um desenho simétrico aleatório com sequências de 2 até o máximo do nível, um preenchimento aleatório (retrocesso), somas lidas dele; enquanto a lógica não decide todas as casas, um dígito ainda indefinido é trocado. | Resolvido só com lógica, então exatamente uma solução |
| Nonograma | Desenhos feitos à mão (ou um padrão simétrico aleatório), mantidos só quando olhar uma linha de cada vez sempre basta para descobrir mais uma casa. | Desenho único, nunca precisa de chute |
| Mahjong | Formações fixas (torre 48, fortaleza 96, tartaruga 144 em pé). As faces são distribuídas *simulando o jogo de trás para frente*: tira repetidamente duas posições livres e dá a elas um par igual. Embaralhar repete isso com as peças que sobraram. | Toda distribuição e todo embaralhamento têm solução |
| Células livres | Distribuições aleatórias conferidas por um resolvedor de melhor-primeiro: o Fácil se ganha com duas células livres, o Médio precisa de três e o Difícil das quatro. O mesmo resolvedor dá as dicas. | Toda distribuição pode ser ganha |
| Empurra-caixas | As caixas começam nos seus lugares e são puxadas para longe por movimentos aleatórios de trás para frente; um resolvedor em largura acha o menor número de empurrões. | Toda sala tem solução |
| Estacionamento | Veículos aleatórios em volta do carro vermelho; de todas as arrumações que eles conseguem alcançar, o começo é uma cujo menor número de movimentos até a saída cai na faixa do nível. | Tem solução, com um menor número de movimentos conhecido |
| Garrafas coloridas | As cores do nível são embaralhadas em garrafas cheias, mais duas vazias; um solucionador em profundidade (que lembra os estados da prateleira) só aceita prateleiras que consegue ordenar e recusa garrafas que começam com uma cor só ou uma sequência longa. Toda prateleira precisa ter pelo menos duas saídas (caminhos que começam com despejos diferentes). A Dica guarda no estado o caminho inteiro que achou (pela busca em feixe abaixo, ou pelo solucionador) e avança nele enquanto o jogador despeja seus passos, então seguir todas as Dicas sempre termina a prateleira; qualquer outro despejo descarta o caminho e a próxima Dica calcula um novo. Depois, um jogador que despeja sem pensar adiante joga a prateleira 16 vezes, sempre com as mesmas sementes: o Fácil fica com prateleiras que ele vence de 7 a 12 vezes, o Médio de 2 a 6 e o Difícil no máximo uma, então cada nível pede mais planejamento. Garrafas mais altas (médias, e tubos altos de até 12 camadas) usam menos cores para a busca continuar rápida. O mínimo mostrado ao lado dos movimentos vem de uma busca em feixe que guarda, depois de cada despejo, os 120 arranjos com menos trechos de cor e para no primeiro resolvido; é uma estimativa (nunca maior que o caminho do solucionador), então o jogador pode bater e fazer um recorde. | Toda prateleira tem solução |
| Apague as luzes | Toques aleatórios a partir de um tabuleiro apagado; o resolvedor trata a grade como um sistema de equações (eliminação de Gauss). | Tem solução; a dica segue a solução mais curta |
| Labirinto | Um labirinto perfeito escavado por um passeio em profundidade (retrocesso recursivo). | Toda casa é alcançável; um único caminho até a casinha |
| Encanamento | Árvore geradora aleatória crescendo a partir da fonte central (Prim aleatório, evitando cruzamentos de 4 saídas); depois cada peça é girada aleatoriamente. | Conectado, sem ciclos, tem solução; nunca começa resolvido |
| Ligue as cores | Um caminho hamiltoniano (serpentina) embaralhado por milhares de movimentos "backbite" e cortado em trechos coloridos de ≥3 casas, com pontas não vizinhas. | Tem solução preenchendo o tabuleiro inteiro |
| Palavras cruzadas | Palavras adequadas ao nível e não usadas nos últimos jogos (uma palavra longa aleatória primeiro, depois uma ordem quase toda embaralhada) colocadas só onde cruzam letras existentes, nunca encostando de lado em outras palavras; a melhor de até 60 tentativas; numeradas como uma cruzadinha impressa. | Sem conflito de letras; quantidade-alvo de palavras por nível |
| Pontinhos | Cores aleatórias; reposição depois da gravidade; o tabuleiro é embaralhado se não houver jogada. | Sempre existe uma jogada |
| Jogos de cartas | Embaralhamento justo de um ou dois baralhos (`kotlin.random`). | — |

## Adversários do computador

Primeiro foi considerado um motor pronto, como pedido:

- O **GNU Backgammon** é o motor de gamão de código aberto de referência, mas é escrito em C sob a GPL e teria de ser compilado com o NDK para cada tipo de processador, somando megabytes e obrigando o app inteiro a ficar sob a GPL.
- Para o **Buraco**, não existe nenhum motor de código aberto consolidado (só projetos amadores e discussões em fóruns).

Por isso os adversários foram escritos especificamente para este app, em Kotlin puro. **O computador nunca olha informação escondida**: nos jogos de cartas ele vê só a própria mão e o que foi jogado na mesa e, quando precisa adivinhar, imagina distribuições possíveis das cartas que não viu.

**Reversi**: minimax com poda alfa-beta. Avaliação: uma tabela de pesos por posição (cantos +100, as casas vizinhas aos cantos −20/−50), mobilidade e contagem de discos perto do fim. Fácil: profundidade 1 com 35 % de jogadas aleatórias. Médio: profundidade 3 (8 no final). Difícil: profundidade 6 e busca completa das últimas 12 casas vazias (final perfeito).

**Gamão**: geração completa de jogadas (entrar pela barra, bater, retirar com a regra do dado maior, regra de "usar os dois dados / o dado maior") numa visão relativa ao lado. Avaliação: diferença de contagem de pontos (pips), pontos feitos ponderados pela importância, tamanho do bloqueio, âncoras, exposição das peças sozinhas estimada pelo número das 36 jogadas de dados que acertam cada uma, peças na barra e uma avaliação de corrida separada quando o contato acaba. Fácil: joga ao acaso 45 % das vezes. Médio: a melhor avaliação depois da própria jogada. Difícil: pega as 5 melhores candidatas e olha um lance de dados à frente, tirando a média da melhor resposta do adversário nas 21 jogadas de dados possíveis (expectimax).

**Buraco**: jogador heurístico: decide se pega o lixo (carta de cima usável na hora, valor do lixo inteiro), baixa primeiro as sequências naturais, acrescenta cartas às sequências que já existem, coloca os curingas conforme o nível (o Difícil mantém limpas as canastras limpas) e descarta a carta com o menor "valor de guardar" (vizinhas na mão, encaixe nas próprias sequências) mais um custo de "perigo" para cartas que aumentariam as suas sequências ou combinariam com cartas que você pegou.

Os outros adversários, em resumo:

| Jogos | Método |
|---|---|
| Xadrez; Xadrez chinês, Xadrez coreano, Shogi (`eastern/`) | Alfa-beta (negamax) com aprofundamento iterativo dentro de um tempo limite, capturas primeiro (vítima mais valiosa, atacante menos valioso), jogadas killer e uma busca de quiescência nas capturas. O Fácil olha uma jogada à frente com ruído; o Médio, algumas jogadas; o Difícil, o mais fundo que o tempo deixar. |
| Damas, Trilha, Mancala, Quatro em linha | Negamax com alfa-beta e aprofundamento iterativo; o Quatro em linha usa bitboards e uma tabela de transposição. |
| Cinco em linha | Cada janela de cinco casas pontuada de forma incremental; quatro em linha são sempre completados ou bloqueados; o Médio e o Difícil buscam com alfa-beta nas casas que parecem melhores, e o Difícil também procura uma vitória por uma série de quatros. |
| Go | O Fácil joga quase ao acaso, mas captura pedras em atari; o Médio e o Difícil rodam uma busca em árvore de Monte Carlo leve (UCT) dentro de um tempo limite. Nenhum nível preenche os próprios olhos. |
| Ludo | Todo nível faz uma jogada que ganha; depois o Fácil joga ao acaso, o Médio de forma gulosa e o Difícil olha um lance de dado à frente (expectimax). |
| Truco | Imagina muitas distribuições das cartas que não viu, joga cada uma até o fim com uma política sensata e calcula a sua "chance de ganhar"; a partir dela pede truco, aceita, aumenta e às vezes blefa. |
| Sueca, Bisca, Copas, Escova, Cacheta | Bom senso de cartas escrito à mão (fazer pontos gastando pouco, carregar uma vaza certa do parceiro, guardar trunfos e ases); a Sueca e a Bisca no Difícil também testam cada carta contra distribuições imaginadas. |
| Batalha naval | O Fácil só acerta navios por sorte; o Médio caça ao acaso e depois termina um navio que acertou; o Difícil também mira onde os navios que ainda flutuam cabem melhor. |

### Benchmarks

Computador contra computador, gerado pelo `AiBenchmarkTest` (opcional):

| Jogo | Difícil vs Fácil | Médio vs Fácil | Difícil vs Médio |
|---|---|---|---|
| Buraco (100 partidas) | 92 % de vitórias, +903 pts em média | 92 %, +925 pts | 52 %, +77 pts |
| Gamão (60 partidas) | 98 % | 100 % | 48 % |
| Reversi (20 partidas) | 100 % | 95 % | 95 % |

Médio e Difícil ficam próximos quando dois computadores jogam Gamão ou Buraco, e os dois são muito mais fortes que o Fácil. Contra pessoas, o conhecimento extra do Difícil (previsão no Gamão, memória do que você pegou e descartes defensivos no Buraco) pesa mais do que contra outro programa. O `EasternBenchmarkTest` faz o mesmo para Xadrez chinês, Xadrez coreano e Shogi.

## Internacionalização

- **10 idiomas**: os textos da interface ficam em `res/values/strings.xml` (inglês) e em `values-pt`, `values-es`, `values-fr`, `values-it`, `values-de`, `values-ru`, `values-ja`, `values-zh` e `values-ar`. O lint falha se faltar uma tradução, e o `TranslationsTest` confere os marcadores.
- A troca de idioma dentro do app envolve a árvore do Compose num contexto criado com `createConfigurationContext`, então funciona em qualquer versão do Android sem AppCompat. No Android 13+ os idiomas também aparecem nas configurações de idioma por app do sistema (`locales_config.xml`).
- Só esses dez idiomas são empacotados (`localeFilters`), e a divisão por idioma está desativada para app bundles, então trocar de idioma nunca exige download.
- O **árabe** se lê da direita para a esquerda: as telas são espelhadas, enquanto os tabuleiros mantêm o próprio desenho. Uma linha com lados físicos (as palhetas do Pinball) é forçada da esquerda para a direita.
- **Jogos limitados a alguns idiomas**: um jogo lista os seus `languages` (o Criptograma precisa de um alfabeto, então não tem chinês nem japonês). Ele continua aparecendo na tela inicial; em outro idioma, `GameLanguages` pergunta em que idioma jogar, lembra a escolha e prende a partida salva a ela.
- Os **jogos de palavras** compartilham o `WordKit`: dicionários em `assets/crossword/<lang>.txt` (`RESPOSTA|dica|nível`, mais de mil palavras por idioma, conferidos por `scripts/check_dictionary.py` e pelo `DictionarySizeTest`) e os teclados (QWERTY, espanhol com Ñ, AZERTY, QWERTZ, ЙЦУКЕН). As respostas são normalizadas (maiúsculas, sem acentos, Ñ mantido no espanhol e Й no russo, Œ → OE, Ä Ö Ü ß do alemão → AE OE UE SS, Ё do russo → Е; o japonês vira katakana, com kana pequenos em tamanho normal); o árabe tira os harakat e escreve أ إ آ como ا, e a sua grade aparece espelhada para que as palavras na horizontal se leiam da direita para a esquerda; em chinês e japonês, cada caractere é uma casa e as letras são escolhidas de um banco.

## Testes

Mais de 1.200 testes em cerca de 130 classes de teste, rodados em todo pull request com `./gradlew lintDebug testDebugUnitTest` (o lint trata avisos como erros).

| Testes | O que cobrem |
|---|---|
| `<Game>Test` (um ou mais por jogo: `SudokuEngineTest`, `ChessTest`, `FarmTest`, `PinballTest`…) e `PuzzleGeneratorsTest` | Regras, garantias dos geradores (solução única ou sempre com solução), velocidade e correção da IA, compatibilidade dos salvamentos |
| `<Game>UiTest` (Robolectric) | A tela de cada jogo: toques, vezes, diálogos, as jogadas do computador, revezando celular |
| `AppFlowTest`, `SetupTest`, `OpenLastGameTest`, `DeleteSaveTest`, `MatchAndClockTest`, `ClockAndRestartUiTest` | Ida e volta do salvamento automático, salvamento corrompido, persistência das configurações, a configuração inicial, "continuar?", partidas e relógio |
| `ZoomableBoardPanTest`, `OneFingerPanUiTest`, `ZoomOpeningUiTest` | Pinça, zoom com uma mão, mover com um dedo e tabuleiros que abrem ampliados |
| `TutorialTest`, `HowToTest` | Toda lição vai até o fim; toda página de Aprenda a jogar existe nos 10 idiomas |
| `TranslationsTest`, `DictionarySizeTest`, `GameLanguagesTest`, `LanguageFallbackTest` | Toda chave traduzida, marcadores idênticos, tamanho dos dicionários, jogos limitados a alguns idiomas |
| `SaveSizeTest`, `PixelArtTest`, `CatalogTest` | Tamanho dos salvamentos, desenhos em pixel, a lista de jogos |
| `ScreenshotTest` (opcional: `./gradlew screenshots`) | Desenha todas as telas e jogos em `docs/screenshots` |
| `AiBenchmarkTest`, `EasternBenchmarkTest` (opcionais) | As tabelas de benchmark acima |
| `PlayAssetsTest` (opcional) | As imagens do Google Play |
