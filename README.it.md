<div align="center">

# Mili Games

**66 giochi classici in una piccola app Android che rispetta la tua privacy, pensata per le persone anziane.**

Carte (13) · Giochi da tavolo (15) · Rompicapo (28) · Giochi di abilità (5) · Passatempi (5)

🌐 [English](README.md) · [Português](README.pt-BR.md) · [Español](README.es.md) · [Français](README.fr.md) · **Italiano** · [Deutsch](README.de.md) · [Русский](README.ru.md) · [日本語](README.ja.md) · [中文](README.zh-CN.md) · [العربية](README.ar.md)

[![CI](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml/badge.svg)](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/fershibli/game-mega-app?include_prereleases&sort=semver)](https://github.com/fershibli/game-mega-app/releases)
![Licenza: MIT](https://img.shields.io/badge/licenza-MIT-green)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![APK circa 4,5 MB](https://img.shields.io/badge/APK-~4%2C5%20MB-blue)
![Nessuna autorizzazione](https://img.shields.io/badge/autorizzazioni-nessuna-brightgreen)

<img src="docs/screenshots/readme/banner.png" alt="La schermata iniziale, un’immagine per categoria">

</div>

> Ho creato questa app per mia madre, che adora questi giochi. È gratuita per tutti, per sempre:
> niente pubblicità, niente account, niente acquisti nell’app, nessun accesso a internet, nessun dato raccolto.

## Indice

1. [In evidenza](#in-evidenza)
2. [I giochi](#i-giochi)
3. [Pensata per le persone anziane](#pensata-per-le-persone-anziane)
4. [Installazione](#installazione)
5. [Perché puoi fidarti](#perché-puoi-fidarti)
6. [Documentazione](#documentazione)
7. [Compilare dal codice sorgente](#compilare-dal-codice-sorgente)
8. [Realizzata con l’aiuto dell’IA](#realizzata-con-laiuto-dellia)
9. [Licenza](#licenza)

## In evidenza

<table>
<tr>
<td width="300" valign="top"><img src="docs/screenshots/readme/tour.webp" width="280" alt="Un breve giro tra le categorie, fino ad aprire Cucciolo"></td>
<td valign="top">

- **66 giochi** in cinque categorie, quasi tutti con i livelli **Facile / Medio / Difficile**.
- **I rompicapi vengono creati sul momento** (Sudoku, Mahjong, Tubi, Unisci i colori, Cruciverba…), quindi non si ripetono mai, e ognuno di essi **si può sempre risolvere**.
- **Avversari al computer** in tutti i giochi di carte e da tavolo con avversari, oppure **passatevi il telefono** per giocare con altre persone.
- **Zoom con due dita in ogni gioco**, più lo zoom con un dito solo nella modalità una mano.
- **Salvataggio automatico**: se chiudi l’app per sbaglio, ti propone di riprendere esattamente da dove avevi lasciato (attiva **Apri sull’ultimo gioco** in Impostazioni per vederlo appena apri l’app).
- **10 lingue**: inglese, portoghese (Brasile), spagnolo, francese, italiano, tedesco, russo, giapponese, cinese semplificato e arabo. Sono tradotti sia l’app *sia* i dizionari dei cruciverba.
- **Piccola e leggera**: circa **4,5 MB**, scritta in Kotlin nativo con Jetpack Compose, senza motore di gioco e senza immagini: tutta la grafica è disegnata dal codice.

</td>
</tr>
</table>

## I giochi

### 🃏 Carte · 13

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/solitaire.png" width="140" alt="Solitario"><br><sub><b>Solitario</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/buraco.png" width="140" alt="Buraco (canasta)"><br><sub><b>Buraco (canasta)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cacheta.png" width="140" alt="Cacheta (ramino)"><br><sub><b>Cacheta (ramino)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/truco.png" width="140" alt="Truco brasiliano"><br><sub><b>Truco brasiliano</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/spider.png" width="140" alt="Spider"><br><sub><b>Spider</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/freecell.png" width="140" alt="Celle libere"><br><sub><b>Celle libere</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pyramid.png" width="140" alt="Piramide"><br><sub><b>Piramide</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sueca.png" width="140" alt="Sueca (briscola a coppie)"><br><sub><b>Sueca (briscola a coppie)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bisca.png" width="140" alt="Briscola"><br><sub><b>Briscola</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/hearts.png" width="140" alt="Cuori"><br><sub><b>Cuori</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/escova.png" width="140" alt="Scopa a 15"><br><sub><b>Scopa a 15</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tranca.png" width="140" alt="Tranca (canasta)"><br><sub><b>Tranca (canasta)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/canastra.png" width="140" alt="Canasta"><br><sub><b>Canasta</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### ♟️ Giochi da tavolo · 15

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/backgammon.png" width="140" alt="Backgammon"><br><sub><b>Backgammon</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/reversi.png" width="140" alt="Reversi"><br><sub><b>Reversi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/checkers.png" width="140" alt="Dama"><br><sub><b>Dama</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/chess.png" width="140" alt="Scacchi"><br><sub><b>Scacchi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/xiangqi.png" width="140" alt="Scacchi cinesi"><br><sub><b>Scacchi cinesi</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/janggi.png" width="140" alt="Scacchi coreani"><br><sub><b>Scacchi coreani</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/shogi.png" width="140" alt="Shogi"><br><sub><b>Shogi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/go.png" width="140" alt="Go"><br><sub><b>Go</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/gomoku.png" width="140" alt="Gomoku"><br><sub><b>Gomoku</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/fourinrow.png" width="140" alt="Quattro in fila"><br><sub><b>Quattro in fila</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/ludo.png" width="140" alt="Ludo"><br><sub><b>Ludo</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/morris.png" width="140" alt="Mulino"><br><sub><b>Mulino</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mancala.png" width="140" alt="Mancala"><br><sub><b>Mancala</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/battleship.png" width="140" alt="Battaglia navale"><br><sub><b>Battaglia navale</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/domino.png" width="140" alt="Domino"><br><sub><b>Domino</b></sub></td>
</tr>
</table>

### 🧩 Rompicapo · 28

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sudoku.png" width="140" alt="Sudoku"><br><sub><b>Sudoku</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mahjong.png" width="140" alt="Mahjong"><br><sub><b>Mahjong</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossword.png" width="140" alt="Cruciverba"><br><sub><b>Cruciverba</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pipes.png" width="140" alt="Tubi"><br><sub><b>Tubi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/connect.png" width="140" alt="Unisci i colori"><br><sub><b>Unisci i colori</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dots.png" width="140" alt="Puntini"><br><sub><b>Puntini</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cube.png" width="140" alt="Cubo magico"><br><sub><b>Cubo magico</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/blocks.png" width="140" alt="Puzzle di blocchi"><br><sub><b>Puzzle di blocchi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pairs.png" width="140" alt="Gocce di colore"><br><sub><b>Gocce di colore</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pegs.png" width="140" alt="Solitario della Bastiglia"><br><sub><b>Solitario della Bastiglia</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/memory.png" width="140" alt="Trova le coppie"><br><sub><b>Trova le coppie</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sequence.png" width="140" alt="Segui i colori"><br><sub><b>Segui i colori</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/nonogram.png" width="140" alt="Nonogramma"><br><sub><b>Nonogramma</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/kakuro.png" width="140" alt="Kakuro"><br><sub><b>Kakuro</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/killer.png" width="140" alt="Sudoku delle somme"><br><sub><b>Sudoku delle somme</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/wordsearch.png" width="140" alt="Cerca parole"><br><sub><b>Cerca parole</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/anagram.png" width="140" alt="Anagrammi"><br><sub><b>Anagrammi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dayword.png" width="140" alt="Parola del giorno"><br><sub><b>Parola del giorno</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/guessword.png" width="140" alt="Indovina la parola"><br><sub><b>Indovina la parola</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cryptogram.png" width="140" alt="Crittogramma"><br><sub><b>Crittogramma</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/maze.png" width="140" alt="Labirinto"><br><sub><b>Labirinto</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/lights.png" width="140" alt="Spegni le luci"><br><sub><b>Spegni le luci</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/boxes.png" width="140" alt="Spingi casse"><br><sub><b>Spingi casse</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/merge.png" width="140" alt="Unisci numeri"><br><sub><b>Unisci numeri</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tangram.png" width="140" alt="Tangram"><br><sub><b>Tangram</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/parking.png" width="140" alt="Parcheggio"><br><sub><b>Parcheggio</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bottles.png" width="140" alt="Bottiglie colorate"><br><sub><b>Bottiglie colorate</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/flags.png" width="140" alt="Bandiere del mondo"><br><sub><b>Bandiere del mondo</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### 🎯 Giochi di abilità · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/snake.png" width="140" alt="Serpente"><br><sub><b>Serpente</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pinball.png" width="140" alt="Flipper"><br><sub><b>Flipper</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossing.png" width="140" alt="Attraversare le vie"><br><sub><b>Attraversare le vie</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/waterrings.png" width="140" alt="Anelli nell’acqua"><br><sub><b>Anelli nell’acqua</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/platforms.png" width="140" alt="Salta Gattino"><br><sub><b>Salta Gattino</b></sub></td>
</tr>
</table>

### 🌻 Passatempi · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pet.png" width="140" alt="Cucciolo"><br><sub><b>Cucciolo</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/farm.png" width="140" alt="Fattoria"><br><sub><b>Fattoria</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/trail.png" width="140" alt="Sentiero della vita"><br><sub><b>Sentiero della vita</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/journey.png" width="140" alt="Viaggio"><br><sub><b>Viaggio</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/aquarium.png" width="140" alt="Acquario"><br><sub><b>Acquario</b></sub></td>
</tr>
</table>

Regole complete e consigli: **[Guida per l’utente](docs/it/user-guide.md)**.

## Pensata per le persone anziane

- **Navigazione semplicissima**: scegli un gioco (solo immagini, non serve leggere) → la sua pagina, con tutte le domande insieme (chi gioca, la difficoltà...) e le tue ultime risposte già scelte → **Gioca**. L’ingranaggio (⚙) è sempre nello stesso angolo.
- **Pulsanti a portata di pollice**: quasi tutti i pulsanti si trovano nella metà bassa dello schermo. La **modalità mancini** li sposta sul lato opposto.
- **Modalità una mano**: l’ingranaggio diventa una bolla mobile che si nasconde a metà nel bordo dello schermo; lo zoom funziona con il **doppio tocco** oppure con **premi e gira**.
- **Dimensione del testo e di pezzi e pulsanti regolabile** (dall’80 % al 160 %).
- **Tre modalità di colore, ognuna con la sua versione scura**: Normale (contrasto medio), Alto contrasto (bordi spessi), Adatto ai daltonici (tavolozza Okabe–Ito, forme disegnate sui pezzi colorati, carte in quattro colori).
- Grandi zone da toccare (56 dp), caratteri grandi, suggerimenti e annullamento delle mosse senza limiti, e nessun timer da nessuna parte.

Per saperne di più: **[sezione Accessibilità della guida](docs/it/user-guide.md#accessibilità)**.

| Inizio (scuro) | Alto contrasto | Daltonici + scuro | Modalità una mano |
|---|---|---|---|
| <img src="docs/screenshots/home_dark.png" width="180"> | <img src="docs/screenshots/home_high_contrast.png" width="180"> | <img src="docs/screenshots/home_colorblind_dark.png" width="180"> | <img src="docs/screenshots/home_one_hand.png" width="180"> |

| Difficoltà | Impostazioni | Continuare? | Buraco (Português) |
|---|---|---|---|
| <img src="docs/screenshots/start_mahjong.png" width="180"> | <img src="docs/screenshots/settings.png" width="180"> | <img src="docs/screenshots/resume_dialog.png" width="180"> | <img src="docs/screenshots/game_buraco_pt.png" width="180"> |

Tutte le schermate sono generate automaticamente dal codice reale (vedi [Building](docs/en/building.md#screenshots), in inglese).

## Installazione

1. Sul telefono Android apri la pagina **[Releases](https://github.com/fershibli/game-mega-app/releases)** e scarica l’ultimo file `MiliGames-vX.Y.Z.apk`.
2. Apri il file. Se Android lo chiede, permetti al browser o all’app dei file di “installare app sconosciute”.
3. Facoltativo: confronta lo SHA-256 del file con `SHA256SUMS.txt` nella stessa release.

Serve Android 7.0 o più recente. Istruzioni passo passo con le immagini: [Guida → Installazione](docs/it/user-guide.md#installazione).

## Perché puoi fidarti

| Affermazione | Come verificarla da solo |
|---|---|
| Niente internet, nessun tracciamento | Il manifest non dichiara **nessuna autorizzazione** ([AndroidManifest.xml](app/src/main/AndroidManifest.xml)); senza `INTERNET` Android blocca ogni accesso alla rete. |
| Nessun codice nascosto | Codice sorgente aperto al 100 %; solo librerie ufficiali AndroidX/Kotlin ([libs.versions.toml](gradle/libs.versions.toml)). Nessun SDK di pubblicità o di statistiche. |
| Ricevi esattamente ciò che la CI compila | Ogni modifica viene compilata, testata e controllata con lint su GitHub Actions; gli APK vengono pubblicati con i checksum SHA-256. Il blocco “dependency info” di Google è disattivato, così il contenuto dell’APK si può ispezionare per intero. |
| Funziona | Oltre 1.600 test automatici a ogni compilazione: regole, generatori (ogni rompicapo è risolvibile), avversari al computer, traduzioni, salvataggio automatico e il percorso nell’interfaccia (zoom con due dita, zoom con una mano, navigazione). Lint tratta gli avvisi come errori. |
| Strumenti di compilazione sicuri | Il checksum del Gradle wrapper è fissato e verificato nella CI; Dependabot tiene aggiornate le dipendenze. |

Dettagli: **[Fiducia, privacy e sicurezza](docs/it/trust.md)** · [SECURITY.md](SECURITY.md)

## Documentazione

| Lingua | Guida per l’utente | Fiducia e privacy | Progettazione tecnica | Compilare e contribuire |
|---|---|---|---|---|
| English | [user-guide](docs/en/user-guide.md) | [trust](docs/en/trust.md) | [technical](docs/en/technical.md) | [building](docs/en/building.md) |
| Português | [guia](docs/pt-BR/user-guide.md) | [confiança](docs/pt-BR/trust.md) | [técnico](docs/pt-BR/technical.md) | [compilar](docs/pt-BR/building.md) |
| Español | [guía](docs/es/user-guide.md) | [confianza](docs/es/trust.md) | [técnico](docs/es/technical.md) | [compilar](docs/es/building.md) |
| Français | [guide](docs/fr/user-guide.md) | [confiance](docs/fr/trust.md) | [technique](docs/fr/technical.md) | [compiler](docs/fr/building.md) |
| Italiano | [guida](docs/it/user-guide.md) | [fiducia](docs/it/trust.md) | [tecnico](docs/it/technical.md) | [building (EN)](docs/en/building.md) |
| 中文 | [用户指南](docs/zh-CN/user-guide.md) | [信任与隐私](docs/zh-CN/trust.md) | [技术设计](docs/zh-CN/technical.md) | [构建与贡献](docs/zh-CN/building.md) |
| العربية | [دليل الاستخدام](docs/ar/user-guide.md) | [الثقة والخصوصية](docs/ar/trust.md) | [التصميم التقني](docs/ar/technical.md) | [building (EN)](docs/en/building.md) |

La pubblicazione su Google Play è descritta in [google-play.md](docs/en/google-play.md) (in inglese). Indice completo: [docs/README.md](docs/README.md).

## Compilare dal codice sorgente

```bash
git clone https://github.com/fershibli/game-mega-app.git
cd game-mega-app
./gradlew testDebugUnitTest lintDebug assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Servono JDK 17 o più recente e l’Android SDK (API 37). Vedi [docs/en/building.md](docs/en/building.md) (in inglese).

## Realizzata con l’aiuto dell’IA

Tutto ciò che si trova in questo repository (il codice, la grafica, perché ogni carta, tessera, tabellone e icona è disegnata dal codice, e questa documentazione in più lingue) è stato creato con l’aiuto di **Claude**, l’assistente di intelligenza artificiale di **Anthropic**, sotto la guida del responsabile del progetto. Le scelte di progettazione sono spiegate in [docs/it/technical.md](docs/it/technical.md), e la serie di test esiste proprio perché nessuno debba fidarsi del codice sulla parola.

## Licenza

[MIT](LICENSE): puoi usarla, copiarla, modificarla e condividerla liberamente.
