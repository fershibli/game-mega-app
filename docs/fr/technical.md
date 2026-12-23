# Conception technique

🌐 [English](../en/technical.md) · [Português](../pt-BR/technical.md) · [Español](../es/technical.md) · **Français** · [Italiano](../it/technical.md) · [Deutsch](../de/technical.md) · [Русский](../ru/technical.md) · [日本語](../ja/technical.md) · [中文](../zh-CN/technical.md) · [العربية](../ar/technical.md)

## Sommaire

1. [Choix de la technologie](#choix-de-la-technologie)
2. [Architecture](#architecture)
3. [Structure du projet](#structure-du-projet)
4. [Navigation, configuration au premier lancement et réglages](#navigation-configuration-au-premier-lancement-et-réglages)
5. [Sauvegarde des parties en cours et des mondes durables](#sauvegarde-des-parties-en-cours-et-des-mondes-durables)
6. [Temps d’attente, animations et vibration](#temps-dattente-animations-et-vibration)
7. [Zoom et gestes à une main](#zoom-et-gestes-à-une-main)
8. [Des illustrations sans images](#des-illustrations-sans-images)
9. [Apprendre à jouer et les leçons](#apprendre-à-jouer-et-les-leçons)
10. [Chacun son tour sur un seul téléphone](#chacun-son-tour-sur-un-seul-téléphone)
11. [Générateurs de grilles](#générateurs-de-grilles)
12. [Adversaires de l’ordinateur](#adversaires-de-lordinateur)
13. [Internationalisation](#internationalisation)
14. [Tests](#tests)

## Choix de la technologie

La demande était : « React Native si possible, mais choisis ce qui est le plus léger en taille, en mémoire et en processeur ; Android uniquement ». Les options ont été comparées :

| | React Native (Hermes) | Flutter | **Kotlin + Jetpack Compose** |
|---|---|---|---|
| APK final de cette application | ~15–25 Mo (moteur JS + cœur RN par ABI) | ~8–12 Mo (moteur par ABI) | **~4,5 Mo** avec les 57 jeux (mesuré) |
| Environnement supplémentaire en mémoire | moteur JS + pont | VM Dart + Skia/Impeller | aucun (s’exécute sur ART) |
| Dessiner des plateaux / zoom à deux doigts | nécessite des bibliothèques en plus (Skia, gesture handler, reanimated) | intégré | intégré (`Canvas`, entrées tactiles) |
| Accessibilité native d’Android (TalkBack, taille de police) | via un pont | implémentation propre | directe |

*Les tailles pour React Native et Flutter sont des valeurs typiques pour de petites applications ; seule la taille avec Compose a été mesurée sur ce projet. La première version, avec 11 jeux, pesait environ 1,3 Mo.*

**Décision :** **Kotlin + Jetpack Compose** natif, une seule activité, sans moteur de jeu ni images. Compose fait partie des bibliothèques de la plateforme Android (AndroidX) : l’APK ne contient que ce qui est réellement utilisé après la réduction par R8.

D’autres choix gardent l’application petite et vérifiable :

- Pas de bibliothèque de navigation : la navigation est une petite interface scellée (`Screen`).
- Pas de DataStore/Room : les réglages et les choix mémorisés utilisent `SharedPreferences` ; chaque partie en cours et chaque monde durable est un fichier JSON écrit de façon atomique.
- Pas de police d’icônes ni d’images : les icônes et toutes les illustrations des jeux sont dessinées avec `DrawScope`, y compris les scènes en pixel art.
- Aucune permission et pas d’internet : l’application ne peut rien envoyer nulle part.
- Android 7.0 minimum (API 24), pour les anciens téléphones dont héritent souvent les personnes âgées.

## Architecture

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

Chaque jeu est découpé en :

- un **moteur** (`<Game>Engine.kt`) — Kotlin pur, sans dépendance à Android, état immuable `@Serializable`, déterministe et entièrement couvert par des tests unitaires ;
- un **écran** (`<Game>Game.kt`) — interface Compose qui dessine l’état dans un `Canvas` et transforme les touchers en appels au moteur ;
- souvent ses **illustrations** (`<Game>Art.kt`) — le code de dessin, séparé de l’écran.

Les adversaires de l’ordinateur et les générateurs lourds s’exécutent sur `Dispatchers.Default` pour que l’écran ne se fige jamais, et l’ordinateur montre ses coups pas à pas.

## Structure du projet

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

Éléments partagés : `cards/` (jeu de cartes, dessin des cartes, places autour d’une table, aides pour les solitaires), `tricks/` (jeux de levées : Sueca, Bisca, Cœurs), `words/` (`WordKit` : dictionnaires et claviers des jeux de mots), `numbers/` (pavé numérique et logique des sommes du Kakuro et du Sudoku des sommes), `arcade/` (démarrage et pause des jeux en mouvement, et meilleur score de chaque niveau) et `eastern/` (un seul moteur pour les Échecs chinois, les Échecs coréens et le Shōgi).

## Navigation, configuration au premier lancement et réglages

- La **navigation** est une `sealed interface Screen`. Du menu jusqu’à un jeu, il y a une seule page, `Start` (`StartScreen`) : Apprendre à jouer et toutes les questions que le jeu propose (les règles, avec l’ordinateur ou chacun son tour, la difficulté, combien à table, la longueur de la série et la limite de temps), chacune sous forme d’une rangée de grandes options avec les dernières réponses choisies (`ChoiceStore`, qui garde aussi le niveau de chaque jeu), si bien que **Jouer** lance le jeu. Un jeu ne montre que les questions qu’il propose. Le bouton Retour du téléphone revient à la liste et, dans un jeu, ouvre/ferme les réglages de la partie : on ne quitte donc jamais un jeu par erreur.
- **Configuration au premier lancement** : après une nouvelle installation, `SetupScreen` pose quelques questions, une par écran (taille du texte, main, présentation de la liste des jeux, clair ou sombre, difficulté). Chaque réponse est enregistrée aussitôt comme réglage. `skipSetupForExistingUser` s’exécute une seule fois : une personne qui met à jour depuis une version sans cette configuration (un réglage enregistré, une partie en cours ou un monde déjà sur le téléphone) ne la voit jamais.
- Les **réglages** sont une `data class` immuable enregistrée dans `SharedPreferences` à chaque changement et transmise à toute l’interface par des `CompositionLocal`s. Les valeurs inconnues reviennent à la valeur par défaut : les anciens fichiers de réglages continuent de se charger.
- Les **choix mémorisés** (`ChoiceStore`) ne sont pas des réglages : les règles, la façon de jouer, les places, la longueur de la série et la limite de temps choisies la dernière fois pour chaque jeu (présélectionnées, pour qu’un seul toucher lance le jeu), la langue choisie pour un jeu qui n’est pas disponible dans la langue de l’application, le nombre de fois où chaque aide au zoom a été montrée, et l’ordre de l’écran d’accueil (« Derniers joués en premier », conservé à la fois pour la liste par groupes et pour la liste unique).
- **Séries et horloge** : `PlaySetup` porte `bestOf` (1, 3 ou 5) pour les jeux contre l’ordinateur, avec les victoires et défaites jusque-là, et `minutes` (0, 5, 10, 20 ou 30) pour les jeux à niveaux joués seul. `GameHost.ready` indique quand un jeu est construit et affiché : l’horloge ne démarre qu’à ce moment-là, car construire une grande grille peut prendre un instant.
- L’activité gère elle-même les changements de configuration (`android:configChanges`) : faire pivoter, plier l’appareil ou changer le mode sombre ne recrée jamais l’écran et ne perd jamais l’état.

## Sauvegarde des parties en cours et des mondes durables

- **Une partie en cours par jeu** (`SaveStore`) : chaque jeu est enregistré dans `files/saves/<key>.json`, si bien que laisser un sudoku pour un solitaire ne fait rien perdre. Une sauvegarde contient la clé du jeu, le niveau, les règles, le `PlaySetup`, la langue d’un jeu fixé sur une langue, les secondes restantes à l’horloge et l’état propre du jeu en JSON. Un petit fichier `last` indique quel jeu a été enregistré en dernier.
- **Sauvegarde automatique** : `LoadGame` place l’état d’un jeu dans un `MutableState` et l’observe avec `snapshotFlow` ; chaque nouvel état passe par `GameHost.save` jusqu’à `SaveStore`, qui écrit sur un unique fil d’arrière-plan, *la dernière écriture l’emporte* (une écriture plus ancienne encore en file d’attente cède la place), via un fichier temporaire + renommage : un plantage ne laisse jamais un fichier à moitié écrit. `GameHost.finish()` supprime la sauvegarde, pour qu’une partie terminée ne soit plus proposée ; `GameHost.discard()` la supprime définitivement, et aucun coup tardif ni aucun tic de l’horloge ne peut la faire revenir.
- **Anciennes sauvegardes** : le JSON est lu avec `ignoreUnknownKeys`, les nouveaux champs ont toujours une valeur par défaut, et les clés enregistrées (`GameId.key`, noms d’enum, clés de variantes) ne changent jamais. Jusqu’à la version 2.0, l’application gardait un unique `current_game.json` ; au premier démarrage d’une version plus récente, il devient la sauvegarde de ce jeu. Une sauvegarde impossible à décoder est ignorée et une nouvelle partie est générée.
- **« Continuer ? »** : lors d’un démarrage à froid, seulement si le réglage `openLastGame` est activé (désactivé par défaut), `MegaGamesApp` ouvre le dernier jeu enregistré avec la question ; sinon elle ouvre l’écran d’accueil, où chaque jeu qui a une sauvegarde porte une marque ▶ et demande « continuer la partie ou nouvelle partie ? ».
- **Mondes durables** (`WorldStore`, `files/worlds/<key>.json`) : le Petit compagnon, la Ferme et le Périple gardent leur monde à part des parties en cours, si bien qu’un nouveau sudoku n’efface jamais le compagnon, et plusieurs autres jeux (Serpent, Puzzle de blocs, Fusion de nombres, Jeu des paires…) y gardent aussi leur meilleur score par niveau. Le monde de la Ferme porte une `version`, et `FarmRules.migrate` met les anciennes fermes à jour.
- Une sauvegarde fait quelques kilo-octets de texte (`SaveSizeTest`).

## Temps d’attente, animations et vibration

- Le **Temps d’attente** (`Pace` : Rapide ×0,6, Normal ×1, Calme ×2) met à l’échelle toutes les pauses : les tours de l’ordinateur, la pause avant que les éléments du joueur suivant apparaissent, la durée d’affichage d’un message. Le code n’appelle jamais un `delay` fixe ; il lit `currentPace` dans la composition et appelle `pace.wait(ms)` dans les effets.
- Les **Animations** (`Motion` : Désactivées, Douces, Complètes) mettent à l’échelle tous les mouvements : `motion.spec(ms)` donne un `snap()` instantané quand les animations sont désactivées et une transition plus lente quand elles sont douces ; `motion.swing(x)` réduit les rebonds et les secousses.
- La **Vibration** (`Haptics`) a trois groupes qu’on peut désactiver séparément (coups sur un plateau, boutons, fin d’une partie). Elle utilise le retour haptique de la vue, qui ne demande aucune permission et suit le réglage « vibrer au toucher » du téléphone.

## Zoom et gestes à une main

`ZoomableBoard` enveloppe tous les plateaux. Il écoute la passe **Initial** des événements tactiles, avant que le jeu ne les voie :

- Deux doigts ou plus (si le *zoom à deux doigts* est activé) → zoom autour du centre des doigts et déplacement, jusqu’à 4× ; ces événements sont consommés pour que le jeu ne reçoive jamais un toucher parasite.
- Un doigt → transmis tel quel ; les jeux utilisent des coordonnées locales normales car le plateau est transformé par `graphicsLayer` (Compose convertit automatiquement les coordonnées du toucher).
- Une main, *double toucher* : le second toucher d’un double toucher est consommé ; toucher = palier de zoom (1× → 2× → 3× → 1×), toucher et glisser = déplacement.
- Une main, *appuyer et tourner* : après le délai d’appui long (avec vibration), l’angle du doigt autour du point d’appui pilote un zoom exponentiel (sens horaire = agrandir). Le double toucher revient à la normale ; double toucher et glisser déplace.
- **Déplacement à un doigt** (`OneFingerPan`) : les jeux qui se jouent uniquement par touchers (Kakuro, Sudoku des sommes, Mahjong) laissent un doigt déplacer le plateau agrandi ; le Nonogramme, où glisser colorie, ne déplace le plateau qu’avec un glissement qui commence hors de sa zone de jeu.
- **Ouverture déjà agrandie** : avec la *taille des pièces et des boutons* au-dessus de 100 %, ces quatre jeux s’ouvrent déjà agrandis, en regardant le meilleur endroit pour commencer (`ZoomAnchor`). Les 3 premières fois que chacun le fait, `ZoomHint` assombrit le plateau et une petite main montre le glissement qui le déplace.

Le déplacement est limité pour que le plateau ne sorte jamais de l’écran, et un bouton de retour apparaît pendant le zoom.

## Des illustrations sans images

Toutes les illustrations sont dessinées à l’exécution avec `DrawScope` de Compose : elles restent nettes à tous les niveaux de zoom et changent de couleur d’elles-mêmes dans chacune des six palettes.

- **Relief** : `raisedBlock()` dessine des couches latérales empilées du clair au foncé et une face en dégradé (tuiles de mahjong, dés) ; `glossyDisc()` dessine une ombre, un dégradé radial, une arête et un reflet (pions de dames, disques de reversi, points) ; les cartes ont une ombre douce en plusieurs couches.
- **Cartes** : les couleurs sont des tracés vectoriels ; les valeurs sont grandes dans les deux coins supérieurs pour rester lisibles quand les cartes se chevauchent ; les figures ont une couronne ; la palette daltonisme utilise un jeu à quatre couleurs ; le français utilise R/D/V pour Roi/Dame/Valet.
- **Mahjong** : ronds, bambous (avec l’oiseau traditionnel sur le 1), caractères (chiffres chinois + 萬), vents, dragons, fleurs et saisons, plus un index occidental dans le coin.
- **Pixel art** (`ui/art/PixelArt.kt`) : la Ferme, le Chemin de vie, le Parking, le Périple, le Petit compagnon et la table du Flipper sont de petites images écrites dans le code sous forme de lignes de caractères, compactées dans un `IntArray` de segments (colonne, ligne, longueur, couleur) et dessinées sur des pixels entiers. Une grille isométrique 2:1 place les cases de la ferme, et `PixelColors` adapte à chaque palette les couleurs chaleureuses partagées.
- **Vignettes de l’accueil** : l’image de chaque jeu sur l’écran d’accueil est dessinée par `Thumbnails.kt`, avec un nom lu par TalkBack.
- **Palettes** : Normal, Contraste élevé et Adapté au daltonisme (Okabe–Ito), chacune claire et sombre. Dans les palettes accessibles, chaque pièce colorée porte aussi une forme (`drawSymbol`).

## Apprendre à jouer et les leçons

- **Apprendre à jouer** affiche la page du jeu tirée de la documentation : la tâche Gradle `HowToPages` copie `docs/<lang>/games/<game>.md` dans les assets de l’application, si bien que la page dans l’application et la page sur GitHub sont le même fichier. `HowTo.clean` laisse de côté la barre des langues, les images et les balises HTML d’habillage, et `Markdown.kt` dessine le petit sous-ensemble utilisé par les pages (titres, paragraphes, listes, tableaux, gras). Une langue sans la page revient à l’anglais.
- **Leçons** (`Tutorial`) : une position préparée pour la leçon plus quelques étapes, chacune disant une chose sur un endroit du plateau. Une étape est `READ` (elle le montre seulement), `SHOW` (une main joue le coup) ou `TRY` (seul cet endroit répond au toucher). Le jeu indique à la leçon où se trouvent ses endroits et comment les jouer via `TutorialGuide`, si bien que la leçon se déroule sur l’écran même du jeu. Jeux avec une leçon : Solitaire, Sudoku, Buraco, Mahjong et le Périple (`games/Tutorials.kt`) ; chaque nouveau jeu arrive avec la sienne.

## Chacun son tour sur un seul téléphone

- Un jeu avec `takeTurns` ajoute « Chacun son tour sur ce téléphone » à l’écran du mode de jeu ; `tables` liste les nombres de places avec lesquels il peut se jouer (`TableSize`, avec un nombre d’équipes, pour que les mêmes 4 ou 6 places puissent être proposées par deux, par trois ou chacun pour soi).
- `Handoff` couvre l’écran entre les tours. Tant que sa phase n’est pas `PLAYING`, le jeu cache tout ce qui est privé à un joueur (cartes en main, navires, un chevalet). L’écran de couverture montre qui joue ensuite ; un toucher assombrit la scène, passe du côté de la table de ce joueur, attend (selon le temps d’attente) puis montre ses éléments. Le plateau ne tourne jamais.
- Un jeu joué entre personnes se termine par `GameOutcome(shared = true)` : personne n’a gagné contre le téléphone, la fin affiche donc « Fin de la partie » et qui a gagné.

## Générateurs de grilles

| Jeu | Méthode | Garantie (testée) |
|---|---|---|
| Sudoku | Grille complète aléatoire par retour arrière ; retrait des chiffres dans un ordre aléatoire, chaque retrait n’étant conservé que si un compteur de solutions (retour arrière par la case la plus contrainte, arrêt à 2) trouve encore exactement une solution. | Solution unique ; nombre d’indices par niveau |
| Sudoku des sommes | Un sudoku complet aléatoire, des cages aléatoires qui grandissent case par case ; un solveur qui raisonne comme une personne (avec les techniques du niveau) coupe la cage là où il bloque et recommence. | Résolu par la seule logique, donc exactement une solution |
| Kakuro | Une disposition symétrique aléatoire avec des suites de 2 cases jusqu’au maximum du niveau, un remplissage aléatoire (retour arrière), les sommes lues à partir de lui ; tant que la logique ne peut pas trancher chaque case, un chiffre non tranché est changé. | Résolu par la seule logique, donc exactement une solution |
| Nonogramme | Images faites à la main (ou motif symétrique aléatoire), conservées seulement si regarder une ligne à la fois suffit toujours pour trouver une autre case. | Image unique, jamais besoin de deviner |
| Mahjong | Dispositions fixes (tour 48, forteresse 96, tortue 144 redressée). Les faces sont attribuées en *simulant la partie à l’envers* : on retire à plusieurs reprises deux positions libres à ce moment et on leur donne une paire identique. Mélanger refait la même chose avec les tuiles restantes. | Chaque donne et chaque mélange ont une solution |
| Cellules libres | Donnes aléatoires vérifiées par un solveur « meilleur d’abord » : Facile se gagne avec deux cellules libres, Moyen en demande trois, Difficile les quatre. Le même solveur donne les indices. | Chaque donne peut être gagnée |
| Pousse-caisses | Les caisses partent de leurs emplacements et sont éloignées par des mouvements aléatoires à rebours ; un solveur en largeur trouve le plus petit nombre de poussées. | Chaque pièce a une solution |
| Parking | Véhicules aléatoires autour de la voiture rouge ; parmi toutes les dispositions qu’ils peuvent atteindre, le départ en est une dont le plus petit nombre de coups pour sortir tombe dans la fourchette du niveau. | Résoluble, avec un plus petit nombre de coups connu |
| Bouteilles de couleurs | Les couleurs du niveau sont mélangées dans des bouteilles pleines, plus deux vides ; un solveur en profondeur (qui retient les états de l’étagère) ne garde que les étagères qu’il sait trier et refuse les bouteilles qui commencent d’une seule couleur ou avec une longue suite. Le même solveur donne les indices. Ensuite, un joueur qui verse sans réfléchir à l’avance joue l’étagère 16 fois, toujours avec les mêmes graines : Facile garde les étagères que ce joueur gagne de 7 à 12 fois, Moyen de 2 à 6 et Difficile au plus une fois, donc chaque niveau demande plus de réflexion. Les bouteilles plus hautes (moyennes, et grands tubes jusqu’à 12 couches) ont moins de couleurs pour que la recherche reste rapide. | Chaque étagère peut être triée |
| Éteins les lumières | Touchers aléatoires à partir d’un plateau éteint ; le solveur traite la grille comme un système d’équations (élimination de Gauss). | Résoluble ; l’indice suit la solution la plus courte |
| Labyrinthe | Un labyrinthe parfait creusé par un parcours en profondeur (retour arrière récursif). | Toutes les cases sont accessibles ; un seul chemin jusqu’à la maison |
| Tuyaux | Arbre couvrant aléatoire qui pousse depuis la source centrale (Prim aléatoire, en évitant les croisements à 4 sorties), puis chaque pièce tournée au hasard. | Connexe, sans boucle, résoluble ; jamais déjà résolu |
| Relie les couleurs | Un chemin hamiltonien (serpentin) rendu aléatoire par des milliers de mouvements « backbite », puis découpé en tronçons colorés de 3 cases ou plus dont les extrémités ne se touchent pas. | Résoluble avec tout le plateau rempli |
| Mots croisés | Mots adaptés au niveau et non utilisés dans les dernières parties (d’abord un mot long au hasard, puis un ordre presque aléatoire), placés uniquement là où ils croisent des lettres existantes, sans jamais toucher d’autres mots de côté ; meilleure de 60 tentatives au plus ; numérotés comme une grille imprimée. | Aucun conflit de lettres ; nombre de mots visé par niveau |
| Points | Couleurs aléatoires ; remplissage après la gravité ; le plateau est mélangé s’il n’y a aucun coup. | Il existe toujours un coup |
| Jeux de cartes | Mélange équitable d’un ou deux jeux (`kotlin.random`). | — |

## Adversaires de l’ordinateur

Comme demandé, un moteur existant a d’abord été envisagé :

- **GNU Backgammon** est le moteur de backgammon open source de référence, mais il est écrit en C sous GPL et aurait dû être compilé avec le NDK pour chaque type de processeur, ajoutant des mégaoctets et imposant la GPL à toute l’application.
- Pour le **Buraco**, il n’existe aucun moteur open source établi (seulement des projets personnels et des discussions de forum).

Les adversaires ont donc été écrits spécialement pour cette application, en Kotlin pur. **L’ordinateur ne regarde jamais les informations cachées** : aux jeux de cartes, il ne voit que sa propre main et ce qui a été joué sur la table, et quand il doit deviner, il imagine des donnes possibles des cartes qu’il n’a pas vues.

**Reversi** — minimax avec élagage alpha-bêta. Évaluation : table de poids par case (coins +100, cases voisines des coins −20/−50), mobilité, et nombre de pions en fin de partie. Facile : profondeur 1 avec 35 % de coups au hasard. Moyen : profondeur 3 (8 en fin de partie). Difficile : profondeur 6, et recherche complète des 12 dernières cases vides (fin de partie parfaite).

**Backgammon** — génération complète des coups (rentrée depuis la barre, prise, sortie avec la règle du dé supérieur, règle « utiliser les deux dés / le plus grand ») sur une vue relative à chaque camp. Évaluation : écart de compte de points (pips), cases faites pondérées par leur importance, longueur du blocage, ancres, exposition des pions isolés estimée par le nombre des 36 lancers qui les touchent, pions sur la barre, et une évaluation de course séparée quand le contact est rompu. Facile : joue au hasard 45 % du temps. Moyen : meilleure évaluation après son propre coup. Difficile : retient les 5 meilleurs candidats et anticipe un lancer, en faisant la moyenne de la meilleure réponse adverse sur les 21 lancers possibles (expectimax).

**Buraco** — joueur heuristique : décide s’il prend la défausse (carte du dessus utilisable tout de suite, valeur de toute la défausse), pose d’abord les suites naturelles, ajoute des cartes aux suites existantes, place les jokers selon le niveau (Difficile garde propres les canastas propres) et défausse la carte à la plus faible « valeur de conservation » (voisines en main, place dans ses suites) augmentée d’un « coût de danger » pour les cartes qui prolongeraient vos suites ou correspondent à des cartes que vous avez ramassées.

Les autres adversaires, en bref :

| Jeux | Méthode |
|---|---|
| Échecs ; Échecs chinois, Échecs coréens, Shōgi (`eastern/`) | Alpha-bêta (negamax) avec approfondissement itératif dans un budget de temps, captures d’abord (victime la plus précieuse, attaquant le moins précieux), coups killer et une recherche de quiescence sur les captures. Facile anticipe un coup avec du bruit ; Moyen quelques coups ; Difficile aussi loin que le temps le permet. |
| Dames, Jeu du moulin, Mancala, Quatre en ligne | Negamax avec alpha-bêta et approfondissement itératif ; Quatre en ligne utilise des bitboards et une table de transposition. |
| Gomoku | Chaque fenêtre de cinq cases est notée de façon incrémentale ; les quatre sont toujours complétés ou bloqués ; Moyen et Difficile cherchent avec alpha-bêta parmi les cases les plus prometteuses, et Difficile cherche aussi une victoire par une série de quatre. |
| Go | Facile joue presque au hasard mais prend les pierres en atari ; Moyen et Difficile lancent une recherche arborescente Monte-Carlo légère (UCT) dans un budget de temps. Aucun niveau ne remplit ses propres yeux. |
| Ludo | Tous les niveaux jouent un coup gagnant ; ensuite Facile joue au hasard, Moyen de façon gloutonne, et Difficile anticipe un lancer (expectimax). |
| Truco | Imagine de nombreuses donnes des cartes non vues, les joue jusqu’au bout avec une stratégie raisonnable et compte sa « chance de gagner » ; à partir de là, il demande truco, accepte, relance et bluffe parfois. |
| Sueca, Bisca, Cœurs, Escova, Cacheta | Sens des cartes écrit à la main (prendre des points à peu de frais, charger la levée sûre d’un partenaire, garder atouts et as) ; en Difficile, la Sueca et la Bisca essaient aussi chaque carte contre des donnes imaginées. |
| Bataille navale | Facile ne touche les navires que par hasard ; Moyen cherche au hasard puis achève un navire touché ; Difficile vise en plus là où les navires encore à flot ont le plus de place. |

### Benchmarks

Ordinateur contre ordinateur, produit par `AiBenchmarkTest` (facultatif) :

| Jeu | Difficile vs Facile | Moyen vs Facile | Difficile vs Moyen |
|---|---|---|---|
| Buraco (100 parties) | 92 % de victoires, +903 pts en moyenne | 92 %, +925 pts | 52 %, +77 pts |
| Backgammon (60 parties) | 98 % | 100 % | 48 % |
| Reversi (20 parties) | 100 % | 95 % | 95 % |

Moyen et Difficile sont proches quand deux ordinateurs jouent au Backgammon ou au Buraco — tous deux sont bien plus forts que Facile. Face à des personnes, les connaissances supplémentaires du niveau Difficile (anticipation au Backgammon, mémoire de vos ramassages et défausses défensives au Buraco) comptent davantage que face à un autre programme. `EasternBenchmarkTest` fait de même pour les Échecs chinois, les Échecs coréens et le Shōgi.

## Internationalisation

- **10 langues** : les textes de l’interface sont dans `res/values/strings.xml` (anglais) et dans `values-pt`, `values-es`, `values-fr`, `values-it`, `values-de`, `values-ru`, `values-ja`, `values-zh` et `values-ar`. Lint échoue si une traduction manque, et `TranslationsTest` vérifie les marqueurs.
- Le changement de langue dans l’application enveloppe l’arbre Compose dans un contexte créé avec `createConfigurationContext` : cela fonctionne sur toutes les versions d’Android sans AppCompat. Sur Android 13+, les langues apparaissent aussi dans les réglages de langue par application du système (`locales_config.xml`).
- Seules ces dix langues sont empaquetées (`localeFilters`), et le découpage par langue est désactivé pour les app bundles : changer de langue ne nécessite jamais de téléchargement.
- L’**arabe** se lit de droite à gauche : les écrans sont inversés en miroir, tandis que les plateaux de jeu gardent leur propre disposition. Une rangée avec des côtés physiques (les batteurs du Flipper) est forcée de gauche à droite.
- **Jeux limités à certaines langues** : un jeu liste ses `languages` (le Cryptogramme a besoin d’un alphabet, il n’existe donc ni en chinois ni en japonais). Il apparaît quand même sur l’écran d’accueil ; dans une autre langue, `GameLanguages` demande dans quelle langue jouer, retient le choix et fixe la partie enregistrée sur cette langue.
- Les **jeux de mots** partagent `WordKit` : les dictionnaires dans `assets/crossword/<lang>.txt` (`ANSWER|clue|level`, plus de mille mots par langue, vérifiés par `scripts/check_dictionary.py` et `DictionarySizeTest`) et les claviers (QWERTY, espagnol avec Ñ, AZERTY, QWERTZ, ЙЦУКЕН). Les réponses sont normalisées (majuscules, sans accents, Ñ conservé en espagnol et Й en russe, Œ → OE, Ä Ö Ü ß allemands → AE OE UE SS, Ё russe → Е ; le japonais passe en katakana, petits kana en taille normale) ; l’arabe retire les harakat et écrit أ إ آ comme ا, et sa grille est affichée en miroir pour que les mots horizontaux se lisent de droite à gauche ; en chinois et en japonais, chaque caractère occupe une case et les lettres se choisissent dans une réserve.

## Tests

Plus de 1 200 tests dans environ 130 classes de test, exécutés à chaque pull request avec `./gradlew lintDebug testDebugUnitTest` (lint traite les avertissements comme des erreurs).

| Tests | Ce qu’ils couvrent |
|---|---|
| `<Game>Test` (un ou plusieurs par jeu : `SudokuEngineTest`, `ChessTest`, `FarmTest`, `PinballTest`…) et `PuzzleGeneratorsTest` | Règles, garanties des générateurs (solution unique ou toujours résoluble), rapidité et justesse de l’IA, compatibilité des sauvegardes |
| `<Game>UiTest` (Robolectric) | L’écran de chaque jeu : touchers, tours, dialogues, coups de l’ordinateur, chacun son tour |
| `AppFlowTest`, `SetupTest`, `OpenLastGameTest`, `DeleteSaveTest`, `MatchAndClockTest`, `ClockAndRestartUiTest` | Enregistrement et relecture, sauvegarde corrompue, persistance des réglages, configuration au premier lancement, « continuer ? », séries et horloge |
| `ZoomableBoardPanTest`, `OneFingerPanUiTest`, `ZoomOpeningUiTest` | Zoom à deux doigts, zoom à une main, déplacement à un doigt et plateaux qui s’ouvrent déjà agrandis |
| `TutorialTest`, `HowToTest` | Chaque leçon se joue jusqu’au bout ; chaque page Apprendre à jouer existe dans les 10 langues |
| `TranslationsTest`, `DictionarySizeTest`, `GameLanguagesTest`, `LanguageFallbackTest` | Toutes les clés traduites, marqueurs identiques, tailles des dictionnaires, jeux limités à certaines langues |
| `SaveSizeTest`, `PixelArtTest`, `CatalogTest` | Tailles des sauvegardes, images en pixels, liste des jeux |
| `ScreenshotTest` (facultatif : `./gradlew screenshots`) | Dessine tous les écrans et jeux dans `docs/screenshots` |
| `AiBenchmarkTest`, `EasternBenchmarkTest` (facultatif) | Les tableaux de benchmarks ci-dessus |
| `PlayAssetsTest` (facultatif) | Les visuels pour Google Play |
