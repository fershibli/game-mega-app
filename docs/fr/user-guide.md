# Mili Games — Guide d’utilisation

🌐 [English](../en/user-guide.md) · [Português](../pt-BR/user-guide.md) · [Español](../es/user-guide.md) · **Français** · [Italiano](../it/user-guide.md) · [Deutsch](../de/user-guide.md) · [Русский](../ru/user-guide.md) · [日本語](../ja/user-guide.md) · [中文](../zh-CN/user-guide.md) · [العربية](../ar/user-guide.md)

Ce guide s’adresse aux joueurs et aux proches qui préparent le téléphone pour eux.

## Sommaire

1. [Installation](#installation)
2. [Se déplacer dans l’application](#se-déplacer-dans-lapplication)
3. [Jouer ensemble sur un seul téléphone](#jouer-ensemble-sur-un-seul-téléphone)
4. [Sauvegarde automatique et « continuer ? »](#sauvegarde-automatique-et--continuer--)
5. [Zoom](#zoom)
6. [Réglages](#réglages)
7. [Accessibilité](#accessibilité)
8. [Tous les jeux](#tous-les-jeux)
9. [Les jeux](#les-jeux)
   - [Sudoku](#sudoku) · [Solitaire](#solitaire) · [Buraco](#buraco) · [Backgammon](#backgammon) · [Mahjong](#mahjong)
   - [Reversi](#reversi) · [Mots croisés](#mots-croisés) · [Tuyaux](#tuyaux) · [Relie les couleurs](#relie-les-couleurs) · [Points](#points)
10. [Questions fréquentes](#questions-fréquentes)

---

## Installation

Mili Games n’est pas dans une boutique d’applications ; on l’installe depuis sa page GitHub. C’est sûr, à condition de le télécharger depuis la page officielle ci-dessous.

1. Sur le téléphone Android, ouvrez le navigateur et allez sur **https://github.com/fershibli/game-mega-app/releases**.
2. Dans la version la plus récente, touchez **`MiliGames-vX.Y.Z.apk`** pour le télécharger.
3. Ouvrez le fichier téléchargé (depuis la notification ou l’application *Fichiers / Téléchargements*).
4. Android peut indiquer que le navigateur « n’est pas autorisé à installer des applications inconnues ». Touchez **Paramètres**, activez **Autoriser cette source**, revenez et touchez **Installer**.
5. C’est prêt : l’icône **Mili Games** (une carte, un dé, une grille de sudoku et deux pions) apparaît avec vos autres applications.

**Mettre à jour :** téléchargez le nouvel APK et installez-le par-dessus l’ancien. Les réglages sont conservés.

**Vérification facultative :** chaque version contient un `SHA256SUMS.txt`. Un proche à l’aise avec l’informatique peut le comparer au fichier (`sha256sum MiliGames-*.apk`) pour s’assurer qu’il n’a pas été modifié.

Configuration requise : Android 7.0 ou plus récent, environ 5 Mo libres. L’application n’a jamais besoin d’Internet.

## Se déplacer dans l’application

À la première ouverture après une nouvelle installation (pas après une mise à jour), l’application pose quelques questions rapides, une par écran (taille du texte, main utilisée, présentation de la liste des jeux, fond clair ou sombre, difficulté). Chaque réponse s’applique tout de suite, **Passer** laisse tout tel quel, et **Réglages de départ**, à la fin des réglages, repose les questions.

Ensuite, l’application n’a que trois sortes d’écrans.

1. **Choisissez votre jeu.** Une grille d’images, deux par ligne. Chaque image *est* le jeu (une grille de sudoku, des cartes, un plateau de backgammon…), avec son nom sur une bande discrète en bas. Un nom trop long pour la bande se termine par « … » : appuyez longuement sur l’image pour lire la suite. La liste défile sans fin dans les deux sens : continuez et les jeux reviennent. Touchez une image pour la choisir.
2. **La page du jeu.** L’image du jeu avec une phrase à son sujet et **Apprendre à jouer**, qui ouvre la page complète des règles (dans les jeux qui ont une leçon, comme le Solitaire, il enseigne d’abord sur le plateau lui-même : une main montre chaque coup, puis c’est à vous d’essayer). En dessous, sur la même page, viennent les questions que le jeu propose, chacune sous forme d’une rangée de gros boutons : avec quelles règles jouer, **Comment voulez-vous jouer ?** (avec l’ordinateur, ou à plusieurs chacun son tour sur ce téléphone), la difficulté (**Facile / Moyen / Difficile** ; le puzzle de blocs a aussi **Très difficile**), **Combien à table ?**, la longueur de la série ou la limite de temps. Ce que vous avez choisi la dernière fois que vous avez joué à ce jeu est déjà sélectionné : il suffit de toucher **Jouer** pour commencer ; pour changer quelque chose, touchez d’abord un autre bouton. Un jeu auquel vous n’avez jamais joué commence à votre difficulté par défaut. **Retour** revient à la liste. Quand tout ne tient pas à l’écran, le bas de la page s’estompe avec une flèche vers le bas : faites glisser la page vers le haut pour voir la suite. La flèche disparaît une fois en bas.
3. **Le jeu.** Le nom du jeu est en haut et la **roue dentée ⚙** dans le coin supérieur droit, exactement comme sur le premier écran. Les boutons du jeu (annuler, indice…) sont en bas, près du pouce.

La **roue dentée** ouvre les réglages. Dans un jeu, les réglages affichent aussi trois gros boutons en bas :

- **Retour au jeu** — ferme les réglages.
- **Nouvelle partie** — recommence une partie du même jeu (avec confirmation).
- **Menu principal** — revient à la liste des jeux. La partie reste enregistrée : rouvrez le jeu pour reprendre là où vous vous étiez arrêté.

Le bouton ou geste **Retour** du téléphone, dans un jeu, ouvre (ou ferme) les réglages : personne ne quitte une partie par erreur.

## Jouer ensemble sur un seul téléphone

Certains jeux se jouent à plusieurs personnes assises ensemble, chacune son tour sur le même téléphone : sur la page du jeu, sous **Comment voulez-vous jouer ?**, choisissez **Chacun son tour sur ce téléphone** (sur une tablette : *Chacun son tour sur cette tablette*). Personne ne joue contre l’ordinateur, donc la difficulté n’est pas demandée. Entre deux tours, l’écran dit qui joue ; le plateau ne tourne jamais. **Annuler** reprend un coup. Jeux : Reversi, Dames, Échecs, Backgammon, Échecs chinois, Échecs coréens, Shōgi, Go, Gomoku, Quatre en ligne, Jeu du moulin, Mancala, Ludo. Au backgammon chacun lance ses dés ; le Ludo se joue de 2 à 4 personnes et demande aussi **Combien à table ?** sur la page du jeu.

Les jeux de cartes se jouent aussi de cette façon : Buraco (canasta), Cacheta (rami), Truco (bluff), Sueca (atout), Bisca (briscola), Dame de pique, Escova (scopa), Tranca (canasta) et Canasta, ainsi que Dominos, Chemin de vie et Bataille navale. Dans ces jeux, l’écran entre deux tours cache les cartes, les dominos ou les navires de chaque joueur jusqu’à ce que la personne suivante touche le bouton.

## Sauvegarde automatique et « continuer ? »

Chaque coup est enregistré immédiatement sur le téléphone. Si l’application se ferme — par erreur, à cause d’un appel, parce que la batterie est vide — à la prochaine ouverture elle va au menu principal, où la partie attend, marquée d’un ▶. Si **Ouvrir sur le dernier jeu** est activé dans Réglages (il est désactivé au départ), elle va directement à cette partie et demande :

> **Bon retour !** Vous avez une partie de *Sudoku* en cours. Voulez-vous reprendre là où vous vous étiez arrêté ou revenir au menu principal ?

- **Continuer la partie** — tout est exactement comme avant, y compris le tour de l’ordinateur s’il était en train de jouer.
- **Menu principal** — va à la liste des jeux ; la partie reste enregistrée.

Chaque jeu garde sa propre partie en cours : vous pouvez laisser un sudoku au milieu, faire un solitaire et revenir ensuite. Dans la liste, un jeu qui a une partie en cours porte une petite marque ▶ ; quand vous le touchez, l’application demande si vous voulez reprendre (**Continuer la partie**) ou recommencer (**Nouvelle partie**). Une partie terminée (gagnée ou perdue) n’est pas conservée. Une partie enregistrée pèse quelques kilo-octets : tous les jeux laissés en cours en même temps prennent moins de place qu’une photo.

## Zoom

Tous les plateaux peuvent être agrandis.

- **Zoom à deux doigts** (activé par défaut) : posez deux doigts sur le plateau et écartez-les pour agrandir, rapprochez-les pour réduire. Déplacez le plateau agrandi avec deux doigts. Un seul doigt joue toujours normalement.
- Pendant le zoom, un bouton (quatre coins) apparaît dans le coin inférieur pour **revenir à la taille normale**.
- **Un doigt peut aussi le déplacer.** Dans le Kakuro, le Sudoku des sommes et le Mahjong, qui se jouent seulement en touchant, faites glisser un doigt pour déplacer le plateau agrandi ; un simple toucher joue toujours. Dans le Nonogramme, où glisser colorie les cases, faites glisser un doigt en partant des nombres des indices ou de l’extérieur de la grille pour déplacer le plateau ; glisser sur la grille colorie toujours.
- Certains jeux s’ouvrent **déjà agrandis** quand la **Taille des pièces et des boutons** dépasse 100 % (Kakuro, Sudoku des sommes, Nonogramme et Mahjong), chacun regardant l’endroit où il vaut mieux commencer. Les trois premières fois que chacun s’ouvre ainsi, l’écran s’assombrit quelques secondes et une petite main montre comment déplacer le plateau, avec un doigt (Kakuro, Sudoku des sommes et Mahjong) ou avec deux doigts (Nonogramme) ; avec le zoom à deux doigts désactivé, la main du Nonogramme fait glisser un doigt sur les nombres des indices. Touchez l’écran pour la faire disparaître.
- En **mode une main**, deux doigts ne sont pas nécessaires ; voir plus bas. L’indication y apparaît aussi, avec un doigt.

## Réglages

| Réglage | Effet |
|---|---|
| **Langue** | English, Português, Español, Français, Italiano, Deutsch, Русский, 日本語, 中文, العربية, ou « Comme le téléphone ». Change toute l’application, y compris les mots croisés. |
| **Taille du texte** | De 80 % à 160 % de la taille normale. |
| **Taille des pièces et des boutons** | De 80 % à 160 %. Agrandit pavés numériques, claviers, cartes en main et autres commandes. Les plateaux occupent toujours l’écran ; utilisez le zoom pour les agrandir davantage. Kakuro, Sudoku des sommes, Nonogramme et Mahjong s’ouvrent déjà agrandis avec cette taille. Au Mahjong, le dessin de chaque tuile grandit aussi avec cette taille. |
| **Couleurs** | *Normal* (doux, contraste moyen) · *Contraste élevé* (couleurs vives, contours épais) · *Adapté au daltonisme* (couleurs qui restent distinctes, formes dessinées sur les pièces, jeu de cartes à quatre couleurs). |
| **Mode sombre** | Fond sombre. Chaque mode de couleur a sa propre version sombre. |
| **Zoom à deux doigts** | Active ou désactive le zoom et le déplacement à deux doigts. |
| **Mode gaucher** | Place les boutons principaux, la roue dentée et le talon du Solitaire à gauche. |
| **Mode une main** | La roue dentée devient une bulle flottante près du pouce qui, après quelques secondes, se cache à moitié dans le bord (touchez une fois pour la faire revenir, une seconde fois pour ouvrir les réglages ; faites-la glisser vers le haut ou le bas). Le zoom fonctionne avec un seul doigt : |
| ↳ *Double toucher* | Touchez deux fois pour agrandir : 2×, puis 3×, puis retour à la normale. Touchez deux fois **et glissez** pour vous déplacer. |
| ↳ *Appuyer et tourner* | Gardez le doigt appuyé jusqu’à la vibration, puis faites des cercles : dans le sens des aiguilles d’une montre pour agrandir, dans l’autre sens pour réduire. Touchez deux fois et glissez pour vous déplacer ; touchez deux fois pour revenir à la normale. |
| **Difficulté par défaut** | Le niveau choisi pour un jeu auquel vous n’avez pas encore joué ; ensuite, chaque jeu garde le dernier niveau que vous avez choisi. |
| **Afficher le nom des jeux** | Activé au départ : chaque image porte le nom du jeu sur une bande discrète en bas, et un nom trop long se termine par « … ». Désactivé : seulement les images. Activé, vous choisissez quand les noms longs défilent, comme un bandeau : |
| ↳ *En appuyant longuement* | Quand vous appuyez longuement sur le jeu (le premier choix). |
| ↳ *Quand la liste s’arrête* | Quand vous arrêtez de faire défiler la liste : les noms longs à l’écran défilent une fois, l’un après l’autre, dans l’ordre de lecture. |
| ↳ *Toujours* | Tant que la liste ne bouge pas : les noms longs à l’écran défilent à tour de rôle, un seul à la fois. Avec les animations désactivées, les noms ne défilent qu’en appuyant longuement. |
| **Ouvrir sur le dernier jeu** | Désactivé au départ. Activé : à l’ouverture, l’application revient au jeu que vous avez quitté et demande si vous voulez continuer. Désactivé : elle s’ouvre sur le menu principal. Vos parties sont enregistrées dans les deux cas et se continuent depuis la liste. |
| **À propos** | Version, déclaration de confidentialité, lien vers ce projet, **Rétablir les réglages par défaut** et, tout en bas, **Pourquoi Mili Games existe** : pourquoi l’application est et restera gratuite et sans publicité, comment elle a été faite (avec l’aide de Claude, sans aucune IA dans l’application) et un lien vers le code source. |
| **Supprimer la partie enregistrée de …** | Dernier élément des réglages, en rouge, visible seulement quand les réglages sont ouverts depuis un jeu qui a une partie enregistrée. Il demande trois fois : un avertissement que c’est irréversible (**J’ai compris** / **Annuler**), une confirmation (**Oui, supprimer** / **Non, annuler**) et une barre de 4 secondes avec **Interrompre**. Interrompre, ou quitter l’une des trois étapes, ne supprime rien ; quand la barre est pleine, seule la partie enregistrée de ce jeu est effacée et vous revenez au menu principal. |

La liste des réglages commence assez bas sur l’écran, et chaque option peut être amenée près du pouce en faisant défiler.

**Jeux dans d’autres langues.** Quelques jeux ne fonctionnent pas dans toutes les langues (un casse-tête qui échange des lettres, par exemple, a besoin d’un alphabet). Ils restent sur l’écran d’accueil ; quand vous en ouvrez un qui n’existe pas dans votre langue, Mili Games vous le dit d’abord et affiche un grand bouton pour chaque langue du jeu, plus **Annuler**. Le jeu (ses règles et ses textes) se joue alors dans la langue choisie, et le reste de l’application reste dans la vôtre. La langue choisie apparaît en premier la fois suivante, et une partie enregistrée reprend toujours dans la langue où elle a commencé.

## Accessibilité

Pensée pour les personnes âgées :

- **Grandes cibles** — les boutons font au moins 56 dp (environ 9 mm) de haut, plus que la recommandation d’Android.
- **Gros caractères par défaut**, réglables jusqu’à 160 %, en plus de la taille de police du téléphone.
- **Pas besoin de lire pour choisir un jeu**, mais chaque image a un nom lu par **TalkBack**.
- **Pensée pour le pouce** — actions en bas, inversées en mode gaucher, roue dentée flottante en mode une main.
- **Jamais la couleur seule** — en Contraste élevé et en mode Daltonisme, les pièces portent des formes (cercle, carré, triangle…), les cartes ont quatre couleurs et les contours sont plus épais.
- **Indulgente** — annulation illimitée dans la plupart des jeux, indices partout, aucun chronomètre, tuiles bloquées du Mahjong assombries, coups possibles mis en évidence au Reversi et au Backgammon.
- **Calme** — pas de sons, pas de clignotements, pas de publicité, pas de fenêtres surprises.

---

## Tous les jeux

Il y a 66 jeux, dans les mêmes groupes que sur l’écran d’accueil. Chaque nom ouvre la page Apprendre à jouer du jeu, la même que dans l’application.

- **Cartes (13) :** [Solitaire](games/solitaire.md) · [Buraco (canasta)](games/buraco.md) · [Cacheta (rami)](games/cacheta.md) · [Truco (bluff)](games/truco.md) · [Araignée](games/spider.md) · [Cellules libres](games/freecell.md) · [Pyramide](games/pyramid.md) · [Sueca (atout)](games/sueca.md) · [Bisca (briscola)](games/bisca.md) · [Dame de pique](games/hearts.md) · [Escova (scopa)](games/escova.md) · [Tranca (canasta)](games/tranca.md) · [Canasta](games/canastra.md)
- **Jeux de plateau (15) :** [Backgammon](games/backgammon.md) · [Reversi](games/reversi.md) · [Dames](games/checkers.md) · [Échecs](games/chess.md) · [Échecs chinois](games/xiangqi.md) · [Échecs coréens](games/janggi.md) · [Shōgi](games/shogi.md) · [Go](games/go.md) · [Gomoku](games/gomoku.md) · [Quatre en ligne](games/fourinrow.md) · [Ludo](games/ludo.md) · [Jeu du moulin](games/morris.md) · [Mancala](games/mancala.md) · [Bataille navale](games/battleship.md) · [Dominos](games/domino.md)
- **Casse-tête (28) :** [Sudoku](games/sudoku.md) · [Mahjong](games/mahjong.md) · [Mots croisés](games/crossword.md) · [Tuyaux](games/pipes.md) · [Relie les couleurs](games/connect.md) · [Points](games/dots.md) · [Cube magique](games/cube.md) · [Puzzle de blocs](games/blocks.md) · [Gouttes de couleur](games/pairs.md) · [Solitaire à billes](games/pegs.md) · [Jeu des paires](games/memory.md) · [Suis les couleurs](games/sequence.md) · [Nonogramme](games/nonogram.md) · [Kakuro](games/kakuro.md) · [Sudoku des sommes](games/killer.md) · [Mots mêlés](games/wordsearch.md) · [Anagrammes](games/anagram.md) · [Mot du jour](games/dayword.md) · [Devine le mot](games/guessword.md) · [Cryptogramme](games/cryptogram.md) · [Labyrinthe](games/maze.md) · [Éteins les lumières](games/lights.md) · [Pousse-caisses](games/boxes.md) · [Fusion de nombres](games/merge.md) · [Tangram](games/tangram.md) · [Parking](games/parking.md) · [Bouteilles de couleurs](games/bottles.md) · [Drapeaux du monde](games/flags.md)
- **Jeux d’adresse (5) :** [Serpent](games/snake.md) · [Flipper](games/pinball.md) · [Traverser les voies](games/crossing.md) · [Anneaux dans l’eau](games/waterrings.md) · [Saute Minou](games/platforms.md)
- **Passe-temps (5) :** [Petit compagnon](games/pet.md) · [Ferme](games/farm.md) · [Chemin de vie](games/trail.md) · [Périple](games/journey.md) · [Aquarium](games/aquarium.md)

## Les jeux

### Sudoku

**But :** remplir la grille 9×9 pour que chaque ligne, colonne et carré 3×3 contienne les chiffres de 1 à 9 une seule fois.

**Jouer :** touchez une case, puis un chiffre en bas. La gomme efface. **Notes** transforme le pavé en petits pense-bêtes (annotations au crayon) ; quand vous posez un chiffre, cette note disparaît automatiquement de la même ligne, colonne et carré. **Indice** remplit la case choisie (ou une case au hasard) avec le bon chiffre. **Annuler** revient en arrière.

Aides : la ligne, la colonne et le carré de la case choisie sont ombrés, les chiffres identiques sont mis en évidence, et le bouton d’un chiffre s’estompe quand les neuf sont posés.

| Niveau | Chiffres de départ | Erreurs en rouge |
|---|---|---|
| Facile | 40 | oui |
| Moyen | 32 | oui |
| Difficile | 26 | seulement les conflits de règles |

Chaque grille est générée à neuf et a exactement **une** solution.

### Solitaire

**But :** Klondike — monter toutes les cartes sur les quatre piles du haut, de l’As au Roi, une pile par couleur.

**Jouer :** il suffit de **toucher une carte**. Elle va au meilleur endroit : sur une pile du haut si possible, sinon sur une colonne (couleurs alternées, valeur inférieure d’un cran), sinon dans une colonne vide (Rois seulement). Si elle ne peut pas bouger, elle clignote en rouge. Toucher une carte retournée au milieu d’une colonne la déplace avec celles qui sont dessus. Touchez le **talon** (en haut à droite, ou à gauche en mode gaucher) pour piocher ; quand il est vide, touchez-le pour retourner la défausse. **Indice** entoure un coup utile ; **Terminer** apparaît quand toutes les cartes sont retournées et finit la partie pour vous.

| Niveau | Pioche | Tours de talon |
|---|---|---|
| Facile | 1 carte | illimités |
| Moyen | 3 cartes | illimités |
| Difficile | 3 cartes | 3 |

### Buraco

Le Buraco brésilien à deux (vous contre l’ordinateur) ou à quatre en équipes (vous et un partenaire ordinateur contre deux ordinateurs), ou chacun son tour sur un seul téléphone. Règles complètes, le jeu à quatre et conseils : [Buraco](games/buraco.md).

**Cartes :** deux jeux de 52 cartes (104 cartes). **Tous les 2 sont des jokers.**

**Distribution :** 11 cartes chacun ; deux paquets supplémentaires de 11 cartes, les **morts**, attendent sur le côté ; une carte commence la **défausse**.

**Votre tour :**

1. **Piochez** une carte **ou prenez toute la défausse** (boutons en bas, ou touchez la pioche/la défausse).
2. Si vous voulez, **posez des suites** : sélectionnez au moins 3 cartes **de la même couleur qui se suivent** (ex. 5♥ 6♥ 7♥) et appuyez sur **Nouvelle suite**. L’As peut être bas (A-2-3) ou haut (D-R-A). Une suite peut contenir **un** joker ; un 2 de la même couleur à sa place (A-2-3♥) compte comme une carte normale.
3. Si vous voulez, **ajoutez des cartes** à vos suites : sélectionnez-les et **touchez la suite**.
4. **Défaussez** une carte (sélectionnez-la, appuyez sur **Défausser**). C’est au tour de l’ordinateur.

**Canasta :** une suite de 7 cartes ou plus. **Propre** (sans joker) : bordure dorée, 200 points ; **sale** (avec joker) : bordure argentée, 100 points.

**Mort :** la première fois que votre main est vide, vous ramassez un mort et continuez à jouer.

**Terminer (« bater ») :** vous ne pouvez vider votre main qu’après avoir ramassé votre mort (ou s’il n’en reste plus) **et** avec au moins une **canasta propre**. L’application explique quand un coup est interdit et pourquoi (« gardez une carte à défausser », « il faut une canasta propre »).

**Fin et décompte :** la partie se termine quand quelqu’un termine ou quand la pioche est épuisée.

| Élément | Points |
|---|---|
| As dans une suite | 15 |
| 2 | 10 |
| 8, 9, 10, V, D, R | 10 |
| 3 à 7 | 5 |
| Canasta propre | +200 |
| Canasta sale | +100 |
| Terminer | +100 |
| Cartes restant en main | moins leur valeur |
| N’avoir jamais ramassé de mort | −100 |

**Annuler** reprend tout ce que vous avez posé depuis votre pioche. Niveaux de l’ordinateur : *Facile* joue sans trop réfléchir ; *Moyen* prend la défausse quand elle est utile, protège ses jokers et évite de défausser des cartes qui prolongent vos suites ; *Difficile* évalue en plus toute la défausse, garde propres ses canastas propres et se souvient de ce que vous avez ramassé.

### Backgammon

**But :** faire le tour du plateau avec vos 15 pions clairs jusqu’à votre jan intérieur (cases 1–6, en bas à droite) puis les sortir tous avant l’ordinateur (pions foncés).

**Chacun son tour sur ce téléphone :** deux personnes peuvent aussi jouer l’une contre l’autre, sans l’ordinateur. Le plateau ne tourne jamais et l’écran dit à qui c’est le tour. Chacun lance ses propres dés.

Le plateau est le plateau traditionnel, **horizontal** : cases 13→24 en haut, 12→1 en bas (votre jan intérieur en bas à droite), la **barre** au milieu et le **plateau de sortie** à droite (le vôtre en bas). Pincez pour zoomer et vous déplacer sur le plateau. **Pivoter** met le plateau debout, sur tout l’écran et avec des pions plus grands : les cases 12→1 descendent alors la colonne de gauche (votre jan intérieur en bas à gauche), 13→24 celle de droite, la barre traverse le milieu et le plateau de sortie est en bas. L’application retient votre choix.

**Jouer :** touchez **Lancer les dés**. Les pions qui peuvent bouger s’allument en **jaune** ; touchez-en un et ses destinations possibles s’allument en **vert** ; touchez la destination. Si un pion n’a qu’une destination possible, il y va directement. Quand tous les dés sont utilisés, touchez **Terminé**. **Annuler** recommence votre tour. Pour sortir un pion, touchez le plateau de sortie.

Toutes les règles habituelles s’appliquent : il faut utiliser les deux dés si possible (le plus grand si un seul peut être joué), les doubles se jouent quatre fois, un pion adverse seul peut être frappé et part sur la barre, et les pions sur la barre doivent rentrer d’abord. La victoire est un *gammon* (double) si le perdant n’a sorti aucun pion, et un *backgammon* (triple) s’il lui reste un pion sur la barre ou dans le jan du gagnant. Il n’y a pas de videau.

Niveaux de l’ordinateur : *Facile* joue souvent un coup au hasard ; *Moyen* évalue tous les coups possibles (course, cases sûres, pions exposés, blocages, ancres) ; *Difficile* anticipe en plus un lancer, en faisant la moyenne des 21 réponses possibles.

### Mahjong

**But :** retirer toutes les tuiles par paires identiques.

Une tuile est **libre** quand aucune tuile n’est posée dessus et que son côté gauche **ou** droit est dégagé. Touchez deux tuiles libres identiques pour les retirer. Deux **fleurs** quelconques forment une paire, de même que deux **saisons**. Chaque tuile de famille porte dans son coin un petit chiffre occidental (ou E/S/W/N pour les vents) : inutile de lire le chinois.

En Facile et Moyen, les tuiles **qui ne sont pas libres sont assombries**. **Indice** entoure une paire, **Annuler** remet la dernière paire, **Mélanger** redistribue les tuiles restantes quand vous êtes bloqué.

| Niveau | Tuiles | Mélanges |
|---|---|---|
| Facile | 48 (tour) | illimités |
| Moyen | 96 (forteresse) | 3 |
| Difficile | 144 (tortue classique) | 1 |

Chaque donne est construite pour **toujours avoir une solution**.

### Reversi

**But :** avoir plus de pions que l’ordinateur quand le plateau est plein. Vous jouez les pions foncés et commencez.

Posez un pion de façon à encadrer en ligne droite un ou plusieurs pions de l’ordinateur entre votre nouveau pion et un autre des vôtres : ils changent de couleur. Les coups possibles sont indiqués par de petits points ; le dernier coup de l’ordinateur porte un point rouge. Si quelqu’un ne peut pas jouer, il passe (l’application le signale).

**Indice** marque un bon coup. **Annuler** reprend votre dernier coup. Niveaux : profondeur 1 avec erreurs aléatoires / recherche de profondeur 3 / recherche de profondeur 6 qui joue parfaitement les 12 derniers coups.

### Mots croisés

Une **nouvelle grille est générée** à chaque partie à partir d’un dictionnaire de mots courants avec des définitions simples, dans la langue de l’application.

**Jouer :** touchez une case pour choisir son mot ; touchez à nouveau la même case pour passer d’horizontal à vertical. La définition s’affiche en bas, entre ◀ et ▶ (mot précédent / suivant). Écrivez avec les lettres du bas : après chaque lettre le curseur avance. La gomme efface une lettre. **Indice** remplit la case choisie.

Les accents sont ignorés comme dans les grilles imprimées (É = E, Ç = C, Œ = OE…) ; l’espagnol garde le Ñ, l’allemand écrit Ä Ö Ü ß en AE OE UE SS et le russe écrit Ё en Е. En chinois, chaque case contient un caractère ; en japonais, un katakana, les petits kana étant écrits en taille normale (ッ → ツ).

| Niveau | Grille | Saisie | Erreurs en rouge |
|---|---|---|---|
| Facile | 9×9 (8×8 en chinois et en japonais), ~7 mots (~6) | réserve de lettres (celles du mot + 2) | oui |
| Moyen | 11×11 (10×10), ~11 mots (~9) | clavier complet dans la disposition de la langue (AZERTY en français ; chinois et japonais : réserve + 5) | oui |
| Difficile | 13×13 (12×12), ~16 mots (~12) | clavier complet (chinois et japonais : réserve + 8) | non |

### Tuyaux

**But :** tourner les pièces pour que l’eau de la source ronde au centre arrive dans **toutes** les pièces, sans aucun tuyau dirigé vers un mur ou un côté fermé.

Touchez une pièce pour la tourner d’un quart de tour dans le sens des aiguilles d’une montre. Les pièces avec de l’eau deviennent bleues ; les extrémités sont de petits réservoirs qui se remplissent. **Indice** remet une mauvaise pièce en place. **Annuler** annule les rotations. Grille : 5×5 / 7×7 / 9×9. Le réseau est un « arbre » de tuyaux aléatoire, sans boucle, qui a toujours une solution.

### Relie les couleurs

**But :** tracer des lignes qui relient chaque paire de points de même couleur. Les lignes ne peuvent pas se croiser.

Posez le doigt sur un point et tracez à travers les cases (haut, bas, gauche, droite). Passer sur une autre ligne la coupe. Commencez sur une ligne pour la raccourcir. **Indice** trace une ligne correcte ; **Effacer** supprime toutes les lignes.

| Niveau | Plateau | Couleurs | Pour gagner |
|---|---|---|---|
| Facile | 5×5 | 4 | relier toutes les couleurs |
| Moyen | 7×7 | 6 | relier toutes les couleurs et remplir toutes les cases |
| Difficile | 9×9 | 8 | relier toutes les couleurs et remplir toutes les cases |

Les grilles sont générées en découpant un chemin aléatoire qui couvre tout le plateau : chacune peut être entièrement remplie.

### Points

**But :** atteindre les objectifs affichés en haut (par exemple ramasser 15 rouges, 15 bleus et 15 verts) avant d’épuiser vos coups.

Glissez le doigt sur des **points voisins de la même couleur** (haut, bas, gauche, droite ; au moins deux). Quand vous levez le doigt, ils disparaissent et de nouveaux points tombent d’en haut. **Fermez un carré** (revenez sur un point déjà dans votre ligne) pour effacer **tous les points de cette couleur** — le plateau s’illumine quand vous avez un carré. Les coups passent au rouge quand il en reste 3 ou moins. Facile : 6×6, 4 couleurs, 22 coups. Moyen : 7×7, 5 couleurs, 20 coups. Difficile : 8×8, 5 couleurs, 18 coups, quatre objectifs.

---

## Questions fréquentes

**Utilise-t-elle les données mobiles ou le Wi-Fi ?** Non. L’application n’a aucune autorisation Internet ; Android bloque toute connexion.

**Collecte-t-elle des données ?** Non. Les réglages et la partie en cours sont enregistrés uniquement sur le téléphone, dans l’espace privé de l’application. La sauvegarde d’Android (si vous l’avez activée) peut les copier sur *votre* compte Google.

**Pourquoi n’est-elle pas sur le Play Store ?** Peut-être plus tard. Pour l’instant, les versions sont publiées sur GitHub avec des sommes de contrôle.

**Le texte est trop petit / trop grand.** Réglages → Taille → Taille du texte. La taille de police du téléphone est aussi respectée.

**Puis-je jouer à deux jeux en même temps ?** Oui. Chaque jeu garde sa propre partie en cours : vous pouvez laisser un Sudoku en plein milieu, jouer au Solitaire et revenir au Sudoku. Seule une nouvelle partie du même jeu remplace celle qui était enregistrée.

**L’ordinateur triche-t-il ?** Non. Il ne voit que ce qu’une personne verrait (sa propre main, la table, la défausse) et utilise les mêmes dés et mélanges. Son code est ouvert : voir [technical.md](technical.md#adversaires-de-lordinateur).

**J’ai trouvé un problème ou j’ai une idée.** Ouvrez une issue : https://github.com/fershibli/game-mega-app/issues
