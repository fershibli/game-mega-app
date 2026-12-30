<div align="center">

# Mili Games

**66 jeux classiques dans une petite application Android respectueuse de la vie privée, pensée pour les personnes âgées.**

Cartes (13) · Jeux de plateau (15) · Casse-tête (28) · Jeux d’adresse (5) · Passe-temps (5)

🌐 [English](README.md) · [Português](README.pt-BR.md) · [Español](README.es.md) · **Français** · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [日本語](README.ja.md) · [中文](README.zh-CN.md) · [العربية](README.ar.md)

[![CI](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml/badge.svg)](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/fershibli/game-mega-app?include_prereleases&sort=semver)](https://github.com/fershibli/game-mega-app/releases)
![Licence : MIT](https://img.shields.io/badge/licence-MIT-green)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![APK environ 4,5 Mo](https://img.shields.io/badge/APK-~4%2C5%20Mo-blue)
![Aucune autorisation](https://img.shields.io/badge/autorisations-aucune-brightgreen)

<img src="docs/screenshots/readme/banner.png" alt="L’écran d’accueil, une image par catégorie">

</div>

> Cette application a été faite pour ma mère, qui adore ces jeux. Elle est gratuite pour tout le monde, pour toujours :
> pas de publicité, pas de compte, pas d’achat, pas d’accès à Internet, aucune collecte de données.

## Sommaire

1. [Points forts](#points-forts)
2. [Les jeux](#les-jeux)
3. [Pensée pour les personnes âgées](#pensée-pour-les-personnes-âgées)
4. [Installation](#installation)
5. [Pourquoi vous pouvez lui faire confiance](#pourquoi-vous-pouvez-lui-faire-confiance)
6. [Documentation](#documentation)
7. [Compiler depuis les sources](#compiler-depuis-les-sources)
8. [Réalisée avec l’aide d’une IA](#réalisée-avec-laide-dune-ia)
9. [Licence](#licence)

## Points forts

<table>
<tr>
<td width="300" valign="top"><img src="docs/screenshots/readme/tour.webp" width="280" alt="Une courte visite des catégories, jusqu’à l’ouverture de Petit compagnon"></td>
<td valign="top">

- **66 jeux** en cinq catégories, la plupart en **Facile / Moyen / Difficile**.
- **Les grilles sont générées à la volée** (Sudoku, Mahjong, Tuyaux, Relie les couleurs, Mots croisés…) : elles ne se répètent jamais, et chacune **a une solution garantie**.
- **Des adversaires à l’ordinateur** dans tous les jeux de cartes et de plateau à plusieurs, ou **passez-vous le téléphone** pour jouer avec d’autres personnes.
- **Zoom à deux doigts dans tous les jeux**, et zoom à un doigt en mode une main.
- **Sauvegarde automatique** : si l’application se ferme par accident, elle propose de reprendre exactement là où vous en étiez (activez **Ouvrir sur le dernier jeu** dans Réglages pour le voir dès l’ouverture).
- **10 langues** : anglais, portugais du Brésil, espagnol, français, italien, allemand, russe, japonais, chinois simplifié et arabe — l’interface *et* les dictionnaires des mots croisés.
- **Petite et légère** : environ **4,5 Mo**, Kotlin natif + Jetpack Compose, sans moteur de jeu ni images — tous les dessins sont réalisés par le code.

</td>
</tr>
</table>

## Les jeux

### 🃏 Cartes · 13

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/solitaire.png" width="140" alt="Solitaire"><br><sub><b>Solitaire</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/buraco.png" width="140" alt="Buraco (canasta)"><br><sub><b>Buraco (canasta)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cacheta.png" width="140" alt="Cacheta (rami)"><br><sub><b>Cacheta (rami)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/truco.png" width="140" alt="Truco (bluff)"><br><sub><b>Truco (bluff)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/spider.png" width="140" alt="Araignée"><br><sub><b>Araignée</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/freecell.png" width="140" alt="Cellules libres"><br><sub><b>Cellules libres</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pyramid.png" width="140" alt="Pyramide"><br><sub><b>Pyramide</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sueca.png" width="140" alt="Sueca (atout)"><br><sub><b>Sueca (atout)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bisca.png" width="140" alt="Bisca (briscola)"><br><sub><b>Bisca (briscola)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/hearts.png" width="140" alt="Dame de pique"><br><sub><b>Dame de pique</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/escova.png" width="140" alt="Escova (scopa)"><br><sub><b>Escova (scopa)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tranca.png" width="140" alt="Tranca (canasta)"><br><sub><b>Tranca (canasta)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/canastra.png" width="140" alt="Canasta"><br><sub><b>Canasta</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### ♟️ Jeux de plateau · 15

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/backgammon.png" width="140" alt="Backgammon"><br><sub><b>Backgammon</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/reversi.png" width="140" alt="Reversi"><br><sub><b>Reversi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/checkers.png" width="140" alt="Dames"><br><sub><b>Dames</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/chess.png" width="140" alt="Échecs"><br><sub><b>Échecs</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/xiangqi.png" width="140" alt="Échecs chinois"><br><sub><b>Échecs chinois</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/janggi.png" width="140" alt="Échecs coréens"><br><sub><b>Échecs coréens</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/shogi.png" width="140" alt="Shōgi"><br><sub><b>Shōgi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/go.png" width="140" alt="Go"><br><sub><b>Go</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/gomoku.png" width="140" alt="Gomoku"><br><sub><b>Gomoku</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/fourinrow.png" width="140" alt="Quatre en ligne"><br><sub><b>Quatre en ligne</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/ludo.png" width="140" alt="Ludo"><br><sub><b>Ludo</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/morris.png" width="140" alt="Jeu du moulin"><br><sub><b>Jeu du moulin</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mancala.png" width="140" alt="Mancala"><br><sub><b>Mancala</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/battleship.png" width="140" alt="Bataille navale"><br><sub><b>Bataille navale</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/domino.png" width="140" alt="Dominos"><br><sub><b>Dominos</b></sub></td>
</tr>
</table>

### 🧩 Casse-tête · 28

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sudoku.png" width="140" alt="Sudoku"><br><sub><b>Sudoku</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mahjong.png" width="140" alt="Mahjong"><br><sub><b>Mahjong</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossword.png" width="140" alt="Mots croisés"><br><sub><b>Mots croisés</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pipes.png" width="140" alt="Tuyaux"><br><sub><b>Tuyaux</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/connect.png" width="140" alt="Relie les couleurs"><br><sub><b>Relie les couleurs</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dots.png" width="140" alt="Points"><br><sub><b>Points</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cube.png" width="140" alt="Cube magique"><br><sub><b>Cube magique</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/blocks.png" width="140" alt="Puzzle de blocs"><br><sub><b>Puzzle de blocs</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pairs.png" width="140" alt="Gouttes de couleur"><br><sub><b>Gouttes de couleur</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pegs.png" width="140" alt="Solitaire à billes"><br><sub><b>Solitaire à billes</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/memory.png" width="140" alt="Jeu des paires"><br><sub><b>Jeu des paires</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sequence.png" width="140" alt="Suis les couleurs"><br><sub><b>Suis les couleurs</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/nonogram.png" width="140" alt="Nonogramme"><br><sub><b>Nonogramme</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/kakuro.png" width="140" alt="Kakuro"><br><sub><b>Kakuro</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/killer.png" width="140" alt="Sudoku des sommes"><br><sub><b>Sudoku des sommes</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/wordsearch.png" width="140" alt="Mots mêlés"><br><sub><b>Mots mêlés</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/anagram.png" width="140" alt="Anagrammes"><br><sub><b>Anagrammes</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dayword.png" width="140" alt="Mot du jour"><br><sub><b>Mot du jour</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/guessword.png" width="140" alt="Devine le mot"><br><sub><b>Devine le mot</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cryptogram.png" width="140" alt="Cryptogramme"><br><sub><b>Cryptogramme</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/maze.png" width="140" alt="Labyrinthe"><br><sub><b>Labyrinthe</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/lights.png" width="140" alt="Éteins les lumières"><br><sub><b>Éteins les lumières</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/boxes.png" width="140" alt="Pousse-caisses"><br><sub><b>Pousse-caisses</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/merge.png" width="140" alt="Fusion de nombres"><br><sub><b>Fusion de nombres</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tangram.png" width="140" alt="Tangram"><br><sub><b>Tangram</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/parking.png" width="140" alt="Parking"><br><sub><b>Parking</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bottles.png" width="140" alt="Bouteilles de couleurs"><br><sub><b>Bouteilles de couleurs</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/flags.png" width="140" alt="Drapeaux du monde"><br><sub><b>Drapeaux du monde</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### 🎯 Jeux d’adresse · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/snake.png" width="140" alt="Serpent"><br><sub><b>Serpent</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pinball.png" width="140" alt="Flipper"><br><sub><b>Flipper</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossing.png" width="140" alt="Traverser les voies"><br><sub><b>Traverser les voies</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/waterrings.png" width="140" alt="Anneaux dans l’eau"><br><sub><b>Anneaux dans l’eau</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/platforms.png" width="140" alt="Saute Minou"><br><sub><b>Saute Minou</b></sub></td>
</tr>
</table>

### 🌻 Passe-temps · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pet.png" width="140" alt="Petit compagnon"><br><sub><b>Petit compagnon</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/farm.png" width="140" alt="Ferme"><br><sub><b>Ferme</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/trail.png" width="140" alt="Chemin de vie"><br><sub><b>Chemin de vie</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/journey.png" width="140" alt="Périple"><br><sub><b>Périple</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/aquarium.png" width="140" alt="Aquarium"><br><sub><b>Aquarium</b></sub></td>
</tr>
</table>

Règles complètes et astuces : **[Guide d’utilisation](docs/fr/user-guide.md)**.

## Pensée pour les personnes âgées

- **Navigation très simple** : choisissez le jeu (images seulement, pas besoin de lire) → sa page, avec toutes les questions d’un coup (qui joue, la difficulté…) et vos dernières réponses déjà choisies → **Jouer**. La roue dentée (⚙) est toujours dans le même coin.
- **Boutons à portée de pouce** : presque tous les boutons d’action sont dans la moitié basse de l’écran. Le **mode gaucher** les inverse.
- **Mode une main** : la roue dentée devient une bulle flottante qui se cache dans le bord de l’écran ; le zoom fonctionne par **double toucher** ou **appuyer et tourner**.
- **Taille du texte et des pièces/boutons réglable** (de 80 % à 160 %).
- **Trois modes de couleur, chacun avec son mode sombre** : Normal (contraste moyen), Contraste élevé (contours épais) et Adapté au daltonisme (palette Okabe–Ito, formes dessinées sur les pièces colorées, jeu de cartes à quatre couleurs).
- Grandes zones tactiles (56 dp), gros caractères, indices et annulation illimitée, aucun chronomètre.

En savoir plus : **[Section accessibilité du guide](docs/fr/user-guide.md#accessibilité)**.

| Accueil (sombre) | Contraste élevé | Daltonisme + sombre | Mode une main |
|---|---|---|---|
| <img src="docs/screenshots/home_dark.png" width="180"> | <img src="docs/screenshots/home_high_contrast.png" width="180"> | <img src="docs/screenshots/home_colorblind_dark.png" width="180"> | <img src="docs/screenshots/home_one_hand.png" width="180"> |

| Difficulté | Réglages | Continuer ? | Sudoku (français, gaucher) |
|---|---|---|---|
| <img src="docs/screenshots/start_mahjong.png" width="180"> | <img src="docs/screenshots/settings.png" width="180"> | <img src="docs/screenshots/resume_dialog.png" width="180"> | <img src="docs/screenshots/game_sudoku_fr_left.png" width="180"> |

Toutes les captures sont générées automatiquement à partir du vrai code (voir [Compiler](docs/fr/building.md#captures-décran)).

## Installation

1. Sur le téléphone Android, ouvrez **[Releases](https://github.com/fershibli/game-mega-app/releases)** et téléchargez le dernier `MiliGames-vX.Y.Z.apk`.
2. Ouvrez le fichier. Si Android le demande, autorisez le navigateur ou le gestionnaire de fichiers à « installer des applications inconnues ».
3. Facultatif : comparez le SHA-256 du fichier avec le `SHA256SUMS.txt` de la même version.

Nécessite Android 7.0 ou plus récent. Pas à pas : [Guide → Installation](docs/fr/user-guide.md#installation).

## Pourquoi vous pouvez lui faire confiance

| Affirmation | Comment le vérifier vous-même |
|---|---|
| Pas d’Internet, pas de pistage | Le manifeste **ne déclare aucune autorisation** ([AndroidManifest.xml](app/src/main/AndroidManifest.xml)) ; sans `INTERNET`, Android bloque toute connexion. |
| Pas de code caché | 100 % open source ; uniquement des bibliothèques officielles AndroidX/Kotlin ([libs.versions.toml](gradle/libs.versions.toml)). Aucun SDK de publicité ou de statistiques. |
| Ce que la CI compile est ce que vous installez | Chaque push est compilé, testé et analysé sur GitHub Actions ; les APK sont publiés avec leurs sommes SHA-256. Le bloc « informations de dépendances » de Google est désactivé : tout le contenu de l’APK est inspectable. |
| Ça fonctionne | Plus de 1 600 tests automatiques à chaque compilation : règles, générateurs (chaque grille a une solution), IA, traductions, sauvegarde automatique et parcours de l’interface (zoom, mode une main, navigation). Lint traite les avertissements comme des erreurs. |
| Outils de compilation sûrs | La somme de contrôle du Gradle wrapper est figée et vérifiée en CI ; Dependabot maintient les dépendances à jour. |

Détails : **[Confiance, vie privée et sécurité](docs/fr/trust.md)** · [SECURITY.md](SECURITY.md)

## Documentation

| Langue | Guide d’utilisation | Confiance et vie privée | Conception technique | Compiler et contribuer |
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

Index complet : [docs/README.md](docs/README.md).

## Compiler depuis les sources

```bash
git clone https://github.com/fershibli/game-mega-app.git
cd game-mega-app
./gradlew testDebugUnitTest lintDebug assembleDebug
# APK : app/build/outputs/apk/debug/app-debug.apk
```

Nécessite le JDK 17+ et le SDK Android (API 37). Voir [docs/fr/building.md](docs/fr/building.md).

## Réalisée avec l’aide d’une IA

Tout ce que contient ce dépôt — le code, les illustrations (chaque carte, tuile, plateau et icône est dessiné par le code) et cette documentation en dix langues — a été créé avec l’aide de **Claude**, l’assistant d’IA d’**Anthropic**, sous la direction du mainteneur. Les choix de conception sont expliqués dans [docs/fr/technical.md](docs/fr/technical.md), et les tests existent pour que personne n’ait à croire le code sur parole.

## Licence

[MIT](LICENSE) — libre d’utiliser, copier, modifier et partager.
