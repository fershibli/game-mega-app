<div align="center">

# Mili Games

**66 jogos clássicos num app Android pequeno e privado — pensado para pessoas idosas.**

Cartas (13) · Tabuleiro (15) · Quebra-cabeças (28) · Jogos de destreza (5) · Passatempos (5)

🌐 [English](README.md) · **Português** · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [日本語](README.ja.md) · [中文](README.zh-CN.md) · [العربية](README.ar.md)

[![CI](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml/badge.svg)](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/fershibli/game-mega-app?include_prereleases&sort=semver)](https://github.com/fershibli/game-mega-app/releases)
![Licença: MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-green)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![APK cerca de 4,5 MB](https://img.shields.io/badge/APK-~4%2C5%20MB-blue)
![Nenhuma permissão](https://img.shields.io/badge/permiss%C3%B5es-nenhuma-brightgreen)

<img src="docs/screenshots/readme/banner_pt.png" alt="A tela inicial, uma imagem por categoria">

</div>

> Este app foi feito para a minha mãe, que adora esses jogos. Ele é gratuito para todo mundo, para sempre:
> sem anúncios, sem cadastro, sem compras, sem internet e sem coleta de dados.

## Sumário

1. [Destaques](#destaques)
2. [Os jogos](#os-jogos)
3. [Feito para pessoas idosas](#feito-para-pessoas-idosas)
4. [Instalação](#instalação)
5. [Por que você pode confiar](#por-que-você-pode-confiar)
6. [Documentação](#documentação)
7. [Compilar a partir do código](#compilar-a-partir-do-código)
8. [Feito com ajuda de IA](#feito-com-ajuda-de-ia)
9. [Licença](#licença)

## Destaques

<table>
<tr>
<td width="300" valign="top"><img src="docs/screenshots/readme/tour_pt.webp" width="280" alt="Um passeio rápido pelas categorias, até abrir o Bichinho"></td>
<td valign="top">

- **66 jogos** em cinco categorias, a maioria com **Fácil / Médio / Difícil**.
- **Os desafios são gerados na hora** (Sudoku, Mahjong, Encanamento, Ligue as cores, Palavras cruzadas…), então nunca se repetem — e todo desafio gerado **tem solução garantida**.
- **Adversários no computador** em todos os jogos de cartas e de tabuleiro com adversário, ou **passe o celular** para jogar com outras pessoas.
- **Zoom com pinça em todos os jogos**, e zoom com um dedo no modo uma mão.
- **Salvamento automático**: se o app fechar sem querer, ele oferece continuar exatamente de onde parou (ligue **Abrir no último jogo** em Configurações para isso aparecer assim que o app abrir).
- **10 idiomas**: inglês, português do Brasil, espanhol, francês, italiano, alemão, russo, japonês, chinês simplificado e árabe — a interface *e* os dicionários das palavras cruzadas.
- **Pequeno e leve**: cerca de **4,5 MB**, Kotlin nativo + Jetpack Compose, sem motor de jogo e sem imagens — toda a arte é desenhada em código.

</td>
</tr>
</table>

## Os jogos

### 🃏 Cartas · 13

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/solitaire.png" width="140" alt="Paciência"><br><sub><b>Paciência</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/buraco.png" width="140" alt="Buraco"><br><sub><b>Buraco</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cacheta.png" width="140" alt="Cacheta"><br><sub><b>Cacheta</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/truco.png" width="140" alt="Truco"><br><sub><b>Truco</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/spider.png" width="140" alt="Paciência Spider"><br><sub><b>Paciência Spider</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/freecell.png" width="140" alt="Células livres"><br><sub><b>Células livres</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pyramid.png" width="140" alt="Pirâmide"><br><sub><b>Pirâmide</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sueca.png" width="140" alt="Sueca"><br><sub><b>Sueca</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bisca.png" width="140" alt="Bisca"><br><sub><b>Bisca</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/hearts.png" width="140" alt="Copas"><br><sub><b>Copas</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/escova.png" width="140" alt="Escova"><br><sub><b>Escova</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tranca.png" width="140" alt="Tranca"><br><sub><b>Tranca</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/canastra.png" width="140" alt="Canastra"><br><sub><b>Canastra</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### ♟️ Tabuleiro · 15

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/backgammon.png" width="140" alt="Gamão"><br><sub><b>Gamão</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/reversi.png" width="140" alt="Reversi"><br><sub><b>Reversi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/checkers.png" width="140" alt="Damas"><br><sub><b>Damas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/chess.png" width="140" alt="Xadrez"><br><sub><b>Xadrez</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/xiangqi.png" width="140" alt="Xadrez chinês"><br><sub><b>Xadrez chinês</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/janggi.png" width="140" alt="Xadrez coreano"><br><sub><b>Xadrez coreano</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/shogi.png" width="140" alt="Shogi"><br><sub><b>Shogi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/go.png" width="140" alt="Go"><br><sub><b>Go</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/gomoku.png" width="140" alt="Cinco em linha"><br><sub><b>Cinco em linha</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/fourinrow.png" width="140" alt="Quatro em linha"><br><sub><b>Quatro em linha</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/ludo.png" width="140" alt="Ludo"><br><sub><b>Ludo</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/morris.png" width="140" alt="Trilha"><br><sub><b>Trilha</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mancala.png" width="140" alt="Mancala"><br><sub><b>Mancala</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/battleship.png" width="140" alt="Batalha naval"><br><sub><b>Batalha naval</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/domino.png" width="140" alt="Dominó"><br><sub><b>Dominó</b></sub></td>
</tr>
</table>

### 🧩 Quebra-cabeças · 28

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sudoku.png" width="140" alt="Sudoku"><br><sub><b>Sudoku</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mahjong.png" width="140" alt="Mahjong"><br><sub><b>Mahjong</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossword.png" width="140" alt="Palavras cruzadas"><br><sub><b>Palavras cruzadas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pipes.png" width="140" alt="Encanamento"><br><sub><b>Encanamento</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/connect.png" width="140" alt="Ligue as cores"><br><sub><b>Ligue as cores</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dots.png" width="140" alt="Pontinhos"><br><sub><b>Pontinhos</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cube.png" width="140" alt="Cubo mágico"><br><sub><b>Cubo mágico</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/blocks.png" width="140" alt="Quebra-cabeça de blocos"><br><sub><b>Quebra-cabeça de blocos</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pairs.png" width="140" alt="Gotas de cor"><br><sub><b>Gotas de cor</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pegs.png" width="140" alt="Resta um"><br><sub><b>Resta um</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/memory.png" width="140" alt="Jogo da memória"><br><sub><b>Jogo da memória</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sequence.png" width="140" alt="Siga as cores"><br><sub><b>Siga as cores</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/nonogram.png" width="140" alt="Nonograma"><br><sub><b>Nonograma</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/kakuro.png" width="140" alt="Kakuro"><br><sub><b>Kakuro</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/killer.png" width="140" alt="Sudoku de somas"><br><sub><b>Sudoku de somas</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/wordsearch.png" width="140" alt="Caça-palavras"><br><sub><b>Caça-palavras</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/anagram.png" width="140" alt="Anagramas"><br><sub><b>Anagramas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dayword.png" width="140" alt="Palavra do dia"><br><sub><b>Palavra do dia</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/guessword.png" width="140" alt="Adivinhe a palavra"><br><sub><b>Adivinhe a palavra</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cryptogram.png" width="140" alt="Criptograma"><br><sub><b>Criptograma</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/maze.png" width="140" alt="Labirinto"><br><sub><b>Labirinto</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/lights.png" width="140" alt="Apague as luzes"><br><sub><b>Apague as luzes</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/boxes.png" width="140" alt="Empurra-caixas"><br><sub><b>Empurra-caixas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/merge.png" width="140" alt="Junta números"><br><sub><b>Junta números</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tangram.png" width="140" alt="Tangram"><br><sub><b>Tangram</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/parking.png" width="140" alt="Estacionamento"><br><sub><b>Estacionamento</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bottles.png" width="140" alt="Garrafas coloridas"><br><sub><b>Garrafas coloridas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/flags.png" width="140" alt="Bandeiras do mundo"><br><sub><b>Bandeiras do mundo</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### 🎯 Jogos de destreza · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/snake.png" width="140" alt="Cobrinha"><br><sub><b>Cobrinha</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pinball.png" width="140" alt="Pinball"><br><sub><b>Pinball</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossing.png" width="140" alt="Atravessar vias"><br><sub><b>Atravessar vias</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/waterrings.png" width="140" alt="Argolas na água"><br><sub><b>Argolas na água</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/platforms.png" width="140" alt="Pula Gatinho"><br><sub><b>Pula Gatinho</b></sub></td>
</tr>
</table>

### 🌻 Passatempos · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pet.png" width="140" alt="Bichinho"><br><sub><b>Bichinho</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/farm.png" width="140" alt="Fazenda"><br><sub><b>Fazenda</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/trail.png" width="140" alt="Trilha da vida"><br><sub><b>Trilha da vida</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/journey.png" width="140" alt="Jornada"><br><sub><b>Jornada</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/aquarium.png" width="140" alt="Aquário"><br><sub><b>Aquário</b></sub></td>
</tr>
</table>

Regras completas e dicas: **[Guia do usuário](docs/pt-BR/user-guide.md)**.

## Feito para pessoas idosas

- **Navegação bem simples**: escolha o jogo (só imagem, sem precisar ler) → a página dele, com todas as perguntas de uma vez (quem joga, a dificuldade…) e as suas últimas respostas já marcadas → **Jogar**. A engrenagem (⚙) fica sempre no mesmo canto.
- **Botões onde o polegar alcança**: quase todos os botões de ação ficam na metade de baixo da tela. O **modo canhoto** espelha tudo.
- **Modo uma mão**: a engrenagem vira uma bolinha flutuante que se recolhe na borda da tela; o zoom funciona com **toque duplo** ou **pressionar e girar**.
- **Tamanho do texto e das peças/botões ajustável** (80 % a 160 %).
- **Três modos de cor, cada um com seu modo escuro**: Normal (contraste médio), Alto contraste (contornos grossos) e Para daltônicos (paleta Okabe–Ito, formas desenhadas nas peças coloridas, baralho de quatro cores).
- Áreas de toque grandes (56 dp), letras grandes, dicas e desfazer ilimitado, e nenhum cronômetro.

Mais: **[Seção de acessibilidade do guia](docs/pt-BR/user-guide.md#acessibilidade)**.

| Início (escuro) | Alto contraste | Daltonismo + escuro | Modo uma mão |
|---|---|---|---|
| <img src="docs/screenshots/home_dark.png" width="180"> | <img src="docs/screenshots/home_high_contrast.png" width="180"> | <img src="docs/screenshots/home_colorblind_dark.png" width="180"> | <img src="docs/screenshots/home_one_hand.png" width="180"> |

| Dificuldade | Configurações (no jogo) | Continuar? | Buraco |
|---|---|---|---|
| <img src="docs/screenshots/start_mahjong.png" width="180"> | <img src="docs/screenshots/settings_in_game_pt.png" width="180"> | <img src="docs/screenshots/resume_dialog.png" width="180"> | <img src="docs/screenshots/game_buraco_pt.png" width="180"> |

Todas as imagens são geradas automaticamente a partir do código real (veja [Compilar](docs/pt-BR/building.md#capturas-de-tela)).

## Instalação

1. No celular Android, abra **[Releases](https://github.com/fershibli/game-mega-app/releases)** e baixe o `MiliGames-vX.Y.Z.apk` mais recente.
2. Abra o arquivo. Se o Android pedir, permita que o navegador/gerenciador de arquivos "instale apps desconhecidos".
3. Opcional: compare o SHA-256 do arquivo com o `SHA256SUMS.txt` da mesma versão.

Precisa de Android 7.0 ou mais novo. Passo a passo detalhado: [Guia → Instalação](docs/pt-BR/user-guide.md#instalação).

## Por que você pode confiar

| Afirmação | Como você mesmo pode conferir |
|---|---|
| Sem internet, sem rastreamento | O manifesto **não declara nenhuma permissão** ([AndroidManifest.xml](app/src/main/AndroidManifest.xml)); sem `INTERNET`, o Android bloqueia qualquer conexão. |
| Sem código escondido | 100 % código aberto; só bibliotecas oficiais AndroidX/Kotlin ([libs.versions.toml](gradle/libs.versions.toml)). Nenhum SDK de anúncios ou estatísticas. |
| O que o CI compila é o que você instala | Todo push é compilado, testado e analisado no GitHub Actions; os APKs saem com somas SHA-256. O bloco de "informações de dependências" do Google está desativado, então todo o conteúdo do APK pode ser inspecionado. |
| Funciona | Mais de 1.600 testes automáticos em toda compilação: regras, geradores (todo desafio tem solução), IA, traduções, salvamento automático e o fluxo da interface (pinça, zoom de uma mão, navegação). O lint roda tratando avisos como erros. |
| Ferramentas de build seguras | O checksum do Gradle wrapper é fixado e validado no CI; o Dependabot mantém as dependências em dia. |

Detalhes: **[Confiança, privacidade e segurança](docs/pt-BR/trust.md)** · [SECURITY.md](SECURITY.md)

## Documentação

| Idioma | Guia do usuário | Confiança e privacidade | Design técnico | Compilar e contribuir |
|---|---|---|---|---|
| English | [user-guide](docs/en/user-guide.md) | [trust](docs/en/trust.md) | [technical](docs/en/technical.md) | [building](docs/en/building.md) |
| Português | [guia](docs/pt-BR/user-guide.md) | [confiança](docs/pt-BR/trust.md) | [técnico](docs/pt-BR/technical.md) | [compilar](docs/pt-BR/building.md) |
| Español | [guía](docs/es/user-guide.md) | [confianza](docs/es/trust.md) | [técnico](docs/es/technical.md) | [compilar](docs/es/building.md) |
| Français | [guide](docs/fr/user-guide.md) | [confiance](docs/fr/trust.md) | [technique](docs/fr/technical.md) | [compiler](docs/fr/building.md) |
| Italiano | [guida](docs/it/user-guide.md) | [fiducia](docs/it/trust.md) | [tecnico](docs/it/technical.md) | [building (EN)](docs/en/building.md) |
| Deutsch | [Anleitung](docs/de/user-guide.md) | [Vertrauen](docs/de/trust.md) | [Technik](docs/de/technical.md) | [building (EN)](docs/en/building.md) |
| Русский | [руководство](docs/ru/user-guide.md) | [доверие](docs/ru/trust.md) | [техническое](docs/ru/technical.md) | [building (EN)](docs/en/building.md) |
| 日本語 | [使い方](docs/ja/user-guide.md) | [信頼](docs/ja/trust.md) | [技術設計](docs/ja/technical.md) | [building (EN)](docs/en/building.md) |
| 中文 | [用户指南](docs/zh-CN/user-guide.md) | [信任与隐私](docs/zh-CN/trust.md) | [技术设计](docs/zh-CN/technical.md) | [构建与贡献](docs/zh-CN/building.md) |
| العربية | [دليل الاستخدام](docs/ar/user-guide.md) | [الثقة والخصوصية](docs/ar/trust.md) | [التصميم التقني](docs/ar/technical.md) | [building (EN)](docs/en/building.md) |

Índice completo: [docs/README.md](docs/README.md).

## Compilar a partir do código

```bash
git clone https://github.com/fershibli/game-mega-app.git
cd game-mega-app
./gradlew testDebugUnitTest lintDebug assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Precisa de JDK 17+ e do Android SDK (API 37). Veja [docs/pt-BR/building.md](docs/pt-BR/building.md).

## Feito com ajuda de IA

Tudo neste repositório — o código, a arte (cada carta, peça, tabuleiro e ícone é desenhado em código) e esta documentação em dez idiomas — foi criado com a ajuda do **Claude**, o assistente de IA da **Anthropic**, sob a direção do mantenedor. As decisões de projeto estão explicadas em [docs/pt-BR/technical.md](docs/pt-BR/technical.md), e a bateria de testes existe justamente para que ninguém precise confiar no código "de olhos fechados".

## Licença

[MIT](LICENSE) — livre para usar, copiar, modificar e compartilhar.
