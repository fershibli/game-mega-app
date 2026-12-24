# 34 — Jogo de ritmo: notas que descem até as teclas

**Origem:** pedido de quem decide o produto (24/12/2026): "um jogo que seja algo entre Piano Tiles e Guitar Hero. Só que a gente não tem música, né? Eu acho que isso tem que entrar como uma coisa a se pensar, a decidir no futuro. Se a gente vai buscar músicas que já existem e são de uso livre, ou se a gente vai criar utilizando IA também." **Área:** jogo novo (ação calma, item 12) + som. **Depende de:** 01 (pixel art, feito) e das decisões 17.16 e 17.17. **Status:** aguardando decisão.

Os dois nomes citados são só a referência do gênero. O jogo é original: nada de nome, visual, personagens, instrumentos de plástico ou faixas desses jogos (regra de [`02-produto`](../../rules/02-produto.md)). Nome provisório: **Teclas no ritmo** (decisão 17.17).

## Problema
O app não tem nenhum jogo de música, e jogos de ritmo são populares entre quem gosta de tocar ou cantarolar. Mas o gênero, como costuma ser feito, vai contra o app: pede reflexo rápido, castiga quem erra (a música para, a barra de vida acaba) e depende de música, que o app não tem. O Mili Games hoje não toca **nenhum** som (`docs/*/trust.md` diz "não há imagens, sons, fontes nem bibliotecas nativas"; o guia diz "Tranquilo: sem sons"). Este seria o primeiro jogo com som.

## A ideia em uma frase
Uma música toca; notas grandes descem devagar por 2 a 4 faixas até uma fileira de teclas embaixo, e a pessoa toca a tecla quando a nota chega. Errar não para nada: a nota passa, a música continua e o jogo só conta o que deu certo.

## O que fazer (jogo)
- **Tela:** faixas verticais que terminam numa fileira de teclas grandes perto do polegar (`ActionBar` fica livre; as teclas são o controle). Cada faixa tem **cor e símbolo próprios** (cor nunca é a única pista). Cada tecla ocupa a largura da faixa, com altura de pelo menos 56 dp.
- **Visual em pixel art, original.** Sugestão para decidir: um xilofone de madeira com as teclas coloridas, e as notas descendo como gotas de luz ou folhinhas. Nada de braço de guitarra nem de teclas pretas e brancas que imitem outro jogo.
- **Mira generosa:** a nota vale se a pessoa tocar dentro de uma janela de tempo larga. Retorno com palavras gentis ("Na hora!", "Boa!"); uma nota perdida só passa, sem texto vermelho, sem som de erro.
- **Sem fim de jogo por erro:** a música sempre vai até o fim. No fim, de 1 a 3 estrelas pela porcentagem de notas acertadas e o recorde por música (`Records` / `KeepBest`).
- **Nunca o número 1000 na tela:** mostrar "acertou 87 de 120 notas" e as estrelas, não uma pontuação que cresce sem limite. As músicas são curtas, então a contagem fica bem abaixo.
- **Modo "As notas esperam"** (sugestão): a nota para na tecla até a pessoa tocar, e a música espera junto. Serve para aprender a música e para quem não quer pressa nenhuma. Pode ser a resposta para o Movimento desligado (abaixo).
- **Começa pausado** e pausa sozinho ao sair do app ou abrir as configurações (`rememberRunning`), como os outros jogos de ação calma.
- **Lição interativa** e "Aprenda a jogar" nos 10 idiomas, como todo jogo novo ([`07-pronto`](../../rules/07-pronto.md)).

## Dificuldades (padrão dos outros jogos)
Os três níveis de sempre (`Difficulty.STANDARD`), escolhidos na página do jogo, mais a escolha da música como uma pergunta a mais (como as variantes de outros jogos).

| Nível | Faixas | Velocidade das notas | Janela de acerto | Notas |
|---|---|---|---|---|
| Fácil | 2 | bem lenta | bem larga | só toques simples, uma nota por vez, só nos tempos fortes da música |
| Médio | 3 | lenta | larga | mais notas da melodia, ainda uma por vez |
| Difícil | 4 | média (nunca rápida) | normal | a melodia quase inteira; notas para segurar e, raramente, duas ao mesmo tempo |

Os números exatos ficam num lugar só, para quem decide o produto revisar no PR. A mesma música serve para os três níveis: o nível escolhe quantas notas da música viram nota na tela.

## Acessibilidade e configurações
- **Ritmo:** a configuração de Ritmo (`currentPace`) deixa a música e as notas mais lentas no ritmo calmo (tocar a música um pouco mais devagar, sem mudar o tom, ou escolher um andamento menor). Nenhum `delay` fixo.
- **Movimento desligado** (`currentMotion`): notas descendo são movimento. Proposta: com o Movimento desligado, o jogo abre no modo "As notas esperam", e a próxima tecla só acende no lugar, sem deslizar. Decidir no PR.
- **Sem som ou sem ouvir bem:** o jogo tem que funcionar só pela visão. Uma marcação visual do tempo (um ponto que pulsa no compasso) e a vibração no tempo forte (grupo "jogadas" da vibração) ajudam quem tem audição reduzida ou está com o celular no silencioso.
- **Atraso do som:** cada celular (e cada fone Bluetooth) toca o som com um atraso diferente. Vai precisar de um ajuste simples ("Tocar 5 notas para acertar o tempo") e de uma margem a mais quando há fone Bluetooth. O relógio do jogo segue o relógio do áudio, não o da tela.
- **Mão escolhida** nas configurações, os 4 modos de cor (claro, escuro, alto contraste e daltonismo), `contentDescription` e `testTag` em toda tecla, árabe sem inverter as faixas de lado físico.
- **Letra e peças:** a altura das teclas segue a escala de peças (`pieceScale`).

## O som no app (decisão 17.17)
O primeiro som do app muda promessas que hoje estão escritas:
- Um ajuste novo em Configurações (ligar ou desligar o som e o volume), e a decisão de o som começar ligado só neste jogo ou no app inteiro.
- `docs/*/trust.md`, o guia (`user-guide.md`) e os textos da loja dizem que o app não tem sons nem bibliotecas nativas. Precisam mudar no mesmo PR, nos 10 idiomas, de forma honesta ("só o jogo de ritmo toca som, e só quando a pessoa joga").
- O app não usa internet, então as músicas vão dentro do app. Isso pesa no tamanho do download conforme a opção de música (abaixo).
- Para não ter biblioteca nativa, tocar o som com o que o Android já tem (`AudioTrack` ou `SoundPool`, em Kotlin).

## De onde vêm as músicas (decisão em aberto, 17.16)
Nada foi decidido. Qualquer opção precisa de duas coisas: **o som** (a gravação ou a síntese que a pessoa ouve) e **o mapa de notas** (em que momento cada nota desce, e em que faixa). O mapa é trabalho à parte em todas as opções, a não ser quando a música nasce de uma partitura.

### A. Músicas que já existem e são de uso livre
Gravações em domínio público, CC0 ou CC-BY (com crédito ao autor), de acervos como Musopen, Free Music Archive, Wikimedia Commons, OpenGameArt e Incompetech (este é CC-BY 4.0).
- **Prós:** soa como música de verdade, tocada por gente; dá para escolher músicas conhecidas e queridas pelo público do app (clássicos, valsas, cantigas, choro antigo); custo zero.
- **Contras:** cada gravação é um arquivo grande (de 1 a 3 MB por música; dez músicas podem triplicar o tamanho do app, hoje por volta de 8 MB); o mapa de notas tem que ser feito à mão ou com detecção de batida, música por música; pouca escolha de gravações boas com licença limpa.
- **Riscos:**
  - **Composição em domínio público não torna a gravação livre.** Uma sinfonia de Beethoven é livre; a gravação de uma orquestra de hoje, não. Precisa da licença da **gravação** (CC0, CC-BY ou gravação em domínio público), guardada no repositório junto com o arquivo.
  - Arranjos e edições recentes de obras antigas também têm direito autoral.
  - Domínio público muda de país para país (no Brasil, 70 anos depois da morte do autor; nos EUA, obras publicadas antes de 1931 em 2026). O app sai no mundo todo, então a obra precisa ser livre nos lugares onde ele é publicado.
  - Licenças "NC" (não comercial) e "ND" (sem alterações) são ambíguas para um app na loja, mesmo grátis: evitar.
  - CC-BY exige crédito visível no app (uma tela de créditos) e na loja.
  - Evitar hinos e músicas com regras de uso próprias (o Hino Nacional tem lei de uso).

### B. Músicas criadas com IA
Ferramentas que geram a música inteira a partir de um texto (Suno, Udio, Stable Audio, Google Lyria e outras) ou modelos abertos rodando no computador.
- **Prós:** quantas músicas quiser, no estilo e no andamento que o jogo precisa (calmo, previsível); dá para pedir faixas sem letra; rápido de produzir.
- **Contras:** os mesmos arquivos grandes da opção A e o mesmo trabalho de mapa de notas; o resultado varia muito e precisa de curadoria; as músicas não são conhecidas, e o público do app talvez goste mais de reconhecer a melodia.
- **Riscos:**
  - **Termos de cada ferramenta.** No Suno (consultado em 24/12/2026), só quem assina um plano pago (Pro ou Premier) quando cria a música é o dono e pode usar comercialmente; no plano grátis o dono é o Suno e o uso é só pessoal, e os termos e os limites de download mudaram em setembro de 2026. O Udio desligou os downloads depois do acordo com a Universal (fim de 2025). Modelos abertos têm licenças próprias (alguns proíbem uso comercial). Conferir os termos na data do uso, e guardar uma cópia com cada música.
  - **Direito autoral incerto:** no Brasil e nos EUA, obra feita só por máquina, sem autor humano, tende a não ter direito autoral. O app pode usar, mas não pode impedir que outros copiem; e há ações judiciais de gravadoras contra empresas de IA, com acordos recentes que mudaram regras de uso.
  - A IA pode gerar algo parecido demais com uma música famosa, e uma reclamação na loja derruba o app inteiro. Cada faixa precisa ser ouvida com esse cuidado.
  - Lojas e o público podem pedir que conteúdo feito com IA seja identificado; vale decidir como o app fala disso.

### C. Melodias geradas pelo próprio app (procedural)
O app compõe a música enquanto o jogo roda, a partir de regras (escala, acordes, padrões de ritmo) e de uma semente, e toca com um sintetizador feito em código.
- **Prós:** nenhum risco de direito autoral; nenhum arquivo de som (fica fiel ao "tudo feito por código" do app); músicas infinitas e diferentes a cada partida; mapa de notas exato, porque a nota e o som nascem juntos; andamento ajustável ao Ritmo sem distorcer.
- **Contras:** dá trabalho fazer soar bonito e não repetitivo; o som sintetizado pode lembrar "musiquinha de celular antigo"; ninguém reconhece a melodia.
- **Riscos:** ficar monótono e o jogo perder a graça; o sintetizador em Kotlin precisa ser leve para não esquentar o celular.

### D. Partituras em domínio público tocadas pelo app
Um meio-termo entre A e C: melodias conhecidas e livres (Bach, Mozart, Beethoven, Strauss, cantigas tradicionais, Chiquinha Gonzaga, Ernesto Nazareth) transcritas para um arquivo pequeno de notas (como um MIDI), e o próprio app toca com o sintetizador.
- **Prós:** músicas que o público reconhece; sem problema de gravação, porque o app faz o som; arquivos de poucos KB; o mapa de notas sai da partitura, inclusive a versão mais simples para o Fácil.
- **Contras:** o som também é sintetizado; transcrever cada música dá trabalho.
- **Riscos:** usar a obra original ou uma edição em domínio público (como as do IMSLP), nunca um arranjo recente; conferir o domínio público no Brasil, nos EUA e na Europa.

### E. Compor ou encomendar
O Fernando, a Isa ou um músico contratado compõem as faixas. Com músico de fora, um contrato curto de cessão de direitos.
- **Prós:** música própria e com a cara do app; direitos claros.
- **Contras:** custo ou tempo; poucas músicas no começo.
- **Riscos:** sem contrato escrito, os direitos ficam com quem compôs.

### Combinações
As opções não se excluem. Exemplo: começar com D (melodias conhecidas, leves e sem risco) e C (modo infinito), e acrescentar faixas de A, B ou E depois, se fizer falta.

## Etapas sugeridas (depois das decisões)
Cada etapa é um PR próprio para a `stag`, uma de cada vez, sem empilhar.
1. **Motor do jogo:** faixas, notas, janela de acerto, níveis, modo "As notas esperam", relógio pelo áudio e ajuste de atraso, com uma música de teste simples. Lição interativa, textos nos 10 idiomas, capturas.
2. **Som no app:** ajuste de som nas configurações e as mudanças em `trust.md`, no guia e nos textos da loja.
3. **Músicas:** o primeiro lote, na opção escolhida, com a licença de cada uma guardada no repositório e a tela de créditos se houver CC-BY.

## Pronto quando
- [ ] Decisões 17.16 (origem das músicas) e 17.17 (nome, visual e som no app) respondidas por quem decide o produto.
- [ ] Jogo funciona nos três níveis, nos 4 modos de cor, com a mão escolhida, com som desligado e com o Movimento desligado.
- [ ] Nenhuma nota perdida para a música ou tira algo da pessoa; nada de 1000 na tela.
- [ ] Cada música com a origem e a licença registradas no repositório.
- [ ] Documentação de confiança e textos da loja atualizados sobre o som, nos 10 idiomas.
- [ ] Lição interativa, "Aprenda a jogar", capturas e testes de regras.
