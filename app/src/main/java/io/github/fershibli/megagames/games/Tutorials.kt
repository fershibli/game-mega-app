package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.games.aquarium.aquariumTutorial
import io.github.fershibli.megagames.games.bottles.bottlesTutorial
import io.github.fershibli.megagames.games.buraco.buracoTutorial
import io.github.fershibli.megagames.games.checkers.checkersTutorial
import io.github.fershibli.megagames.games.crossword.crosswordTutorial
import io.github.fershibli.megagames.games.journey.journeyTutorial
import io.github.fershibli.megagames.games.mahjong.mahjongTutorial
import io.github.fershibli.megagames.games.solitaire.solitaireTutorial
import io.github.fershibli.megagames.games.sudoku.sudokuTutorial
import io.github.fershibli.megagames.games.waterrings.waterRingsTutorial

/** The lesson of each game that has one: "Learn to play" then starts with it. */
fun tutorialOf(game: GameId): Tutorial? = when (game) {
    GameId.SOLITAIRE -> solitaireTutorial
    GameId.JOURNEY -> journeyTutorial
    GameId.BURACO -> buracoTutorial
    GameId.SUDOKU -> sudokuTutorial
    GameId.MAHJONG -> mahjongTutorial
    GameId.CHECKERS -> checkersTutorial
    GameId.CROSSWORD -> crosswordTutorial
    GameId.BOTTLES -> bottlesTutorial
    GameId.AQUARIUM -> aquariumTutorial
    GameId.CROSSING -> io.github.fershibli.megagames.games.crossing.crossingTutorial
    GameId.WATER_RINGS -> waterRingsTutorial
    GameId.PLATFORMS -> io.github.fershibli.megagames.games.platforms.platformsTutorial
    GameId.DOMINO -> io.github.fershibli.megagames.games.domino.dominoTutorial
    GameId.TRANCA -> io.github.fershibli.megagames.games.tranca.trancaTutorial
    GameId.CANASTRA -> io.github.fershibli.megagames.games.canastra.canastraTutorial
    GameId.FLAGS -> io.github.fershibli.megagames.games.flags.flagsTutorial
    else -> null
}
