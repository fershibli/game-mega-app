<div align="center">

# Mili Games

**66 klassische Spiele in einer kleinen, privaten Android-App — gemacht für ältere Menschen.**

Karten (13) · Brettspiele (15) · Rätsel (28) · Geschicklichkeitsspiele (5) · Zeitvertreib (5)

🌐 [English](README.md) · [Português](README.pt-BR.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · **Deutsch** · [Русский](README.ru.md) · [日本語](README.ja.md) · [中文](README.zh-CN.md) · [العربية](README.ar.md)

[![CI](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml/badge.svg)](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/fershibli/game-mega-app?include_prereleases&sort=semver)](https://github.com/fershibli/game-mega-app/releases)
![Lizenz: MIT](https://img.shields.io/badge/Lizenz-MIT-green)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![APK etwa 4,5 MB](https://img.shields.io/badge/APK-~4%2C5%20MB-blue)
![Keine Berechtigungen](https://img.shields.io/badge/Berechtigungen-keine-brightgreen)

<img src="docs/screenshots/readme/banner.png" alt="Der Startbildschirm, ein Bild pro Kategorie">

</div>

> Diese App habe ich für meine Mutter gemacht, die diese Spiele liebt. Sie ist für alle kostenlos, für immer:
> keine Werbung, keine Konten, keine In-App-Käufe, kein Internetzugang, keine Datensammlung.

## Inhalt

1. [Das Wichtigste](#das-wichtigste)
2. [Die Spiele](#die-spiele)
3. [Für ältere Menschen gemacht](#für-ältere-menschen-gemacht)
4. [Installation](#installation)
5. [Warum du der App vertrauen kannst](#warum-du-der-app-vertrauen-kannst)
6. [Dokumentation](#dokumentation)
7. [Aus dem Quellcode bauen](#aus-dem-quellcode-bauen)
8. [Mit Hilfe von KI entstanden](#mit-hilfe-von-ki-entstanden)
9. [Lizenz](#lizenz)

## Das Wichtigste

<table>
<tr>
<td width="300" valign="top"><img src="docs/screenshots/readme/tour.webp" width="280" alt="Ein kurzer Rundgang durch die Kategorien bis zum Öffnen von Tierfreund"></td>
<td valign="top">

- **66 Spiele** in fünf Kategorien, die meisten in **Leicht / Mittel / Schwer**.
- **Rätsel werden jedes Mal neu erzeugt** (Sudoku, Mahjong, Rohre, Farben verbinden, Kreuzworträtsel…), sie wiederholen sich also nie — und jedes erzeugte Rätsel ist **garantiert lösbar**.
- **Computergegner** in allen Karten- und Brettspielen mit Gegnern, oder ihr **gebt das Telefon weiter** und spielt mit anderen Menschen.
- **Zoomen mit zwei Fingern in jedem Spiel**, dazu Zoom mit einem Finger im Einhand-Modus.
- **Automatisches Speichern**: Wird die App aus Versehen geschlossen, bietet sie an, genau dort weiterzuspielen, wo du aufgehört hast (schalte in den Einstellungen **Mit dem letzten Spiel starten** ein, um das gleich beim Öffnen zu sehen).
- **10 Sprachen**: Englisch, Portugiesisch, Spanisch, Französisch, Italienisch, Deutsch, Russisch, Japanisch, Chinesisch und Arabisch — die Oberfläche *und* die Wörter im Kreuzworträtsel.
- **Klein und leicht**: etwa **4,5 MB**, natives Kotlin + Jetpack Compose, keine Spiele-Engine, keine Bilddateien — alle Grafiken werden im Code gezeichnet.

</td>
</tr>
</table>

## Die Spiele

### 🃏 Karten · 13

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/solitaire.png" width="140" alt="Solitär"><br><sub><b>Solitär</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/buraco.png" width="140" alt="Buraco (Canasta)"><br><sub><b>Buraco (Canasta)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cacheta.png" width="140" alt="Cacheta (Rommé)"><br><sub><b>Cacheta (Rommé)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/truco.png" width="140" alt="Truco (Bluff)"><br><sub><b>Truco (Bluff)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/spider.png" width="140" alt="Spider"><br><sub><b>Spider</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/freecell.png" width="140" alt="Freie Zellen"><br><sub><b>Freie Zellen</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pyramid.png" width="140" alt="Pyramide"><br><sub><b>Pyramide</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sueca.png" width="140" alt="Sueca (Trumpf)"><br><sub><b>Sueca (Trumpf)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bisca.png" width="140" alt="Bisca (Briscola)"><br><sub><b>Bisca (Briscola)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/hearts.png" width="140" alt="Hearts"><br><sub><b>Hearts</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/escova.png" width="140" alt="Escova (Scopa)"><br><sub><b>Escova (Scopa)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tranca.png" width="140" alt="Tranca (Canasta)"><br><sub><b>Tranca (Canasta)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/canastra.png" width="140" alt="Canasta"><br><sub><b>Canasta</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### ♟️ Brettspiele · 15

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/backgammon.png" width="140" alt="Backgammon"><br><sub><b>Backgammon</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/reversi.png" width="140" alt="Reversi"><br><sub><b>Reversi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/checkers.png" width="140" alt="Dame"><br><sub><b>Dame</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/chess.png" width="140" alt="Schach"><br><sub><b>Schach</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/xiangqi.png" width="140" alt="Chinesisches Schach"><br><sub><b>Chinesisches Schach</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/janggi.png" width="140" alt="Koreanisches Schach"><br><sub><b>Koreanisches Schach</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/shogi.png" width="140" alt="Shogi"><br><sub><b>Shogi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/go.png" width="140" alt="Go"><br><sub><b>Go</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/gomoku.png" width="140" alt="Gomoku"><br><sub><b>Gomoku</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/fourinrow.png" width="140" alt="Vier in einer Reihe"><br><sub><b>Vier in einer Reihe</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/ludo.png" width="140" alt="Ludo"><br><sub><b>Ludo</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/morris.png" width="140" alt="Mühle"><br><sub><b>Mühle</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mancala.png" width="140" alt="Mancala"><br><sub><b>Mancala</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/battleship.png" width="140" alt="Schiffe versenken"><br><sub><b>Schiffe versenken</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/domino.png" width="140" alt="Domino"><br><sub><b>Domino</b></sub></td>
</tr>
</table>

### 🧩 Rätsel · 28

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sudoku.png" width="140" alt="Sudoku"><br><sub><b>Sudoku</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mahjong.png" width="140" alt="Mahjong"><br><sub><b>Mahjong</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossword.png" width="140" alt="Kreuzworträtsel"><br><sub><b>Kreuzworträtsel</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pipes.png" width="140" alt="Rohre"><br><sub><b>Rohre</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/connect.png" width="140" alt="Farben verbinden"><br><sub><b>Farben verbinden</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dots.png" width="140" alt="Punkte"><br><sub><b>Punkte</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cube.png" width="140" alt="Zauberwürfel"><br><sub><b>Zauberwürfel</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/blocks.png" width="140" alt="Blockpuzzle"><br><sub><b>Blockpuzzle</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pairs.png" width="140" alt="Farbtropfen"><br><sub><b>Farbtropfen</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pegs.png" width="140" alt="Brett-Solitär"><br><sub><b>Brett-Solitär</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/memory.png" width="140" alt="Paare finden"><br><sub><b>Paare finden</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sequence.png" width="140" alt="Folge den Farben"><br><sub><b>Folge den Farben</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/nonogram.png" width="140" alt="Nonogramm"><br><sub><b>Nonogramm</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/kakuro.png" width="140" alt="Kakuro"><br><sub><b>Kakuro</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/killer.png" width="140" alt="Summen-Sudoku"><br><sub><b>Summen-Sudoku</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/wordsearch.png" width="140" alt="Wortsuche"><br><sub><b>Wortsuche</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/anagram.png" width="140" alt="Anagramme"><br><sub><b>Anagramme</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dayword.png" width="140" alt="Wort des Tages"><br><sub><b>Wort des Tages</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/guessword.png" width="140" alt="Errate das Wort"><br><sub><b>Errate das Wort</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cryptogram.png" width="140" alt="Kryptogramm"><br><sub><b>Kryptogramm</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/maze.png" width="140" alt="Labyrinth"><br><sub><b>Labyrinth</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/lights.png" width="140" alt="Lichter löschen"><br><sub><b>Lichter löschen</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/boxes.png" width="140" alt="Kistenschieber"><br><sub><b>Kistenschieber</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/merge.png" width="140" alt="Zahlen vereinen"><br><sub><b>Zahlen vereinen</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tangram.png" width="140" alt="Tangram"><br><sub><b>Tangram</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/parking.png" width="140" alt="Parkplatz"><br><sub><b>Parkplatz</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bottles.png" width="140" alt="Farbflaschen"><br><sub><b>Farbflaschen</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/flags.png" width="140" alt="Flaggen der Welt"><br><sub><b>Flaggen der Welt</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### 🎯 Geschicklichkeitsspiele · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/snake.png" width="140" alt="Schlange"><br><sub><b>Schlange</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pinball.png" width="140" alt="Flipper"><br><sub><b>Flipper</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossing.png" width="140" alt="Wege überqueren"><br><sub><b>Wege überqueren</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/waterrings.png" width="140" alt="Wasserringe"><br><sub><b>Wasserringe</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/platforms.png" width="140" alt="Hüpf, Kätzchen"><br><sub><b>Hüpf, Kätzchen</b></sub></td>
</tr>
</table>

### 🌻 Zeitvertreib · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pet.png" width="140" alt="Tierfreund"><br><sub><b>Tierfreund</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/farm.png" width="140" alt="Bauernhof"><br><sub><b>Bauernhof</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/trail.png" width="140" alt="Lebensweg"><br><sub><b>Lebensweg</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/journey.png" width="140" alt="Reise"><br><sub><b>Reise</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/aquarium.png" width="140" alt="Aquarium"><br><sub><b>Aquarium</b></sub></td>
</tr>
</table>

Alle Regeln und Tipps: **[Anleitung](docs/de/user-guide.md)**.

## Für ältere Menschen gemacht

- **Ganz einfache Bedienung**: Spiel wählen (nur ein Bild, kein Lesen nötig) → seine Seite, mit allen Fragen auf einmal (wer spielt, der Schwierigkeitsgrad...) und deinen letzten Antworten schon ausgewählt → **Spielen**. Das Zahnrad (⚙) ist immer in derselben Ecke.
- **Tasten dort, wo der Daumen ist**: Fast alle Tasten liegen in der unteren Hälfte des Bildschirms. Der **Linkshänder-Modus** spiegelt sie.
- **Einhand-Modus**: Das Zahnrad wird zu einer schwebenden Blase, die sich an den Bildschirmrand schmiegt; der Zoom funktioniert mit **Doppeltippen** oder **Drücken und kreisen**.
- **Einstellbare Textgröße und Größe von Spielsteinen und Tasten** (80 % bis 160 %).
- **Drei Farbmodi, jeder mit eigenem dunklen Modus**: Normal (mittlerer Kontrast), Hoher Kontrast (dicke Umrisse), Für Farbenblinde (Okabe-Ito-Farben, Formen auf farbigen Spielsteinen, Karten in vier Farben).
- Große Tippflächen (56 dp), große Schrift, Tipps und unbegrenztes Rückgängigmachen, und nirgends eine Zeitbegrenzung.

Mehr dazu: **[Abschnitt Barrierefreiheit in der Anleitung](docs/de/user-guide.md#barrierefreiheit)**.

| Start (dunkel) | Hoher Kontrast | Für Farbenblinde + dunkel | Einhand-Modus |
|---|---|---|---|
| <img src="docs/screenshots/home_dark.png" width="180"> | <img src="docs/screenshots/home_high_contrast.png" width="180"> | <img src="docs/screenshots/home_colorblind_dark.png" width="180"> | <img src="docs/screenshots/home_one_hand.png" width="180"> |

| Schwierigkeitsgrad | Einstellungen | Weiterspielen? | Buraco (Portugiesisch) |
|---|---|---|---|
| <img src="docs/screenshots/start_mahjong.png" width="180"> | <img src="docs/screenshots/settings.png" width="180"> | <img src="docs/screenshots/resume_dialog.png" width="180"> | <img src="docs/screenshots/game_buraco_pt.png" width="180"> |

Alle Bildschirmfotos werden automatisch aus dem echten Code erzeugt (siehe [Building](docs/en/building.md#screenshots), auf Englisch).

## Installation

1. Öffne auf deinem Android-Telefon die Seite **[Releases](https://github.com/fershibli/game-mega-app/releases)** und lade die neueste Datei `MiliGames-vX.Y.Z.apk` herunter.
2. Öffne die Datei. Wenn Android fragt, erlaube deinem Browser bzw. deiner Dateien-App, „unbekannte Apps zu installieren“.
3. Freiwillig: Vergleiche die SHA-256-Prüfsumme der Datei mit `SHA256SUMS.txt` aus demselben Release.

Benötigt Android 7.0 oder neuer. Schritt-für-Schritt-Anleitung mit Bildern: [Anleitung → Installation](docs/de/user-guide.md#installation).

## Warum du der App vertrauen kannst

| Aussage | So kannst du es selbst prüfen |
|---|---|
| Kein Internet, keine Überwachung | Das Manifest fordert **überhaupt keine Berechtigungen** an ([AndroidManifest.xml](app/src/main/AndroidManifest.xml)); ohne `INTERNET` sperrt Android jeden Netzwerkzugriff. |
| Kein versteckter Code | 100 % quelloffen; nur offizielle AndroidX-/Kotlin-Bibliotheken ([libs.versions.toml](gradle/libs.versions.toml)). Keine Werbe- oder Analyse-SDKs. |
| Du bekommst genau das, was CI baut | Jeder Push wird auf GitHub Actions gebaut, getestet und mit Lint geprüft; die APKs werden mit SHA-256-Prüfsummen veröffentlicht. Der „Dependency Info“-Block von Google ist abgeschaltet, sodass der Inhalt der APK vollständig prüfbar ist. |
| Es funktioniert | Über 1.600 automatische Tests bei jedem Build: Regeln, Generatoren (jedes Rätsel lösbar), Computergegner, Übersetzungen, automatisches Speichern und die Bedienung (Zoom mit zwei Fingern, Einhand-Zoom, Navigation). Lint läuft mit Warnungen als Fehler. |
| Sichere Build-Werkzeuge | Die Prüfsumme des Gradle-Wrappers ist festgelegt und wird in CI geprüft; Dependabot hält die Abhängigkeiten aktuell. |

Einzelheiten: **[Vertrauen, Datenschutz und Sicherheit](docs/de/trust.md)** · [SECURITY.md](SECURITY.md)

## Dokumentation

| Sprache | Anleitung | Vertrauen & Datenschutz | Technischer Aufbau | Bauen & Mitmachen |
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

Vollständige Übersicht: [docs/README.md](docs/README.md).

## Aus dem Quellcode bauen

```bash
git clone https://github.com/fershibli/game-mega-app.git
cd game-mega-app
./gradlew testDebugUnitTest lintDebug assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Benötigt JDK 17+ und das Android SDK (API 37). Siehe [docs/en/building.md](docs/en/building.md) (auf Englisch).

## Mit Hilfe von KI entstanden

Alles in diesem Repository — der Code, die Grafiken (jede Karte, jeder Stein, jedes Spielbrett und jedes Symbol wird im Code gezeichnet) und diese Dokumentation in zehn Sprachen — wurde mit Hilfe von **Claude** erstellt, dem KI-Assistenten von **Anthropic**, unter der Leitung des Maintainers. Die Entwurfsentscheidungen sind in [docs/de/technical.md](docs/de/technical.md) erklärt, und die Testsuite gibt es, damit niemand dem Code blind vertrauen muss.

## Lizenz

[MIT](LICENSE) — frei zu benutzen, zu kopieren, zu verändern und weiterzugeben.
