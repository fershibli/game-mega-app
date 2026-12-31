package io.github.fershibli.megagames.core

import kotlinx.serialization.Serializable
import androidx.annotation.StringRes
import io.github.fershibli.megagames.R

/**
 * Difficulty chosen before each game. Every game interprets it in its own way. Most games offer
 * the three [STANDARD] levels; a game that also offers [VERY_HARD] says so in [GameId.levels], and
 * the other games never receive it (their rules treat it as [HARD]).
 */
enum class Difficulty(@StringRes val label: Int) {
    EASY(R.string.difficulty_easy),
    MEDIUM(R.string.difficulty_medium),
    HARD(R.string.difficulty_hard),
    VERY_HARD(R.string.difficulty_very_hard),
    ;

    companion object {
        /** The levels every game offers, and the only ones the settings offer as a default. */
        val STANDARD: List<Difficulty> = listOf(EASY, MEDIUM, HARD)
    }
}

/** Groups shown on the home screen, in this order. */
enum class GameCategory(@StringRes val label: Int) {
    CARDS(R.string.category_cards),
    BOARD(R.string.category_board),
    PUZZLES(R.string.category_puzzles),
    CALM_ACTION(R.string.category_calm_action),
    PASTIMES(R.string.category_pastimes),
}

/**
 * A set of rules a game can be played with (regional rules of checkers, cacheta, truco...).
 * The [key] is persisted in save files and in the remembered choice, so it must never change.
 * A variant without [takeTurns] (a replay of famous games) is never offered to people taking turns.
 */
data class GameVariant(val key: String, @StringRes val name: Int, @StringRes val description: Int, val takeTurns: Boolean = true)

/**
 * A number of seats a game can be played with, and an optional note about it ("in pairs").
 * Against the computer, the other seats are computer players; taking turns, they are people.
 * [teams] splits the seats into that many teams (0 = the game's usual way), so the same number
 * of seats can be offered both in pairs and each for themselves.
 */
data class TableSize(val seats: Int, @StringRes val note: Int? = null, val teams: Int = 0)

/**
 * How a game is set up before it starts: against the computer or [together] (people taking
 * turns on this device), and with how many [seats] at the table (0 = the game's usual number), split into how many
 * [teams] (0 = the game's usual way).
 *
 * Against the computer a game can be one of a match of [bestOf] games (3 or 5; [wins] and
 * [losses] so far are kept with each game so a resumed match goes on), and a game played alone
 * can be against the clock: [minutes] to finish it (0 = no limit).
 */
@Serializable
data class PlaySetup(
    val together: Boolean = false,
    val seats: Int = 0,
    val teams: Int = 0,
    val bestOf: Int = 1,
    val wins: Int = 0,
    val losses: Int = 0,
    val minutes: Int = 0,
) {
    /** Games to win to take the match. */
    val toWin get() = bestOf / 2 + 1
    val matchOver get() = wins >= toWin || losses >= toWin
}

/** Matches of 3 or 5 are offered in games played against someone. */
val GameId.offersMatches get() = takeTurns

/** A time limit is offered in games played alone that have levels (puzzles, solitaires...). */
val GameId.offersTimeLimit get() = hasDifficulty && !takeTurns && category != GameCategory.CALM_ACTION && category != GameCategory.PASTIMES

/** The match lengths and time limits (minutes; 0 = none) offered. */
val MATCH_LENGTHS = listOf(1, 3, 5)
val TIME_LIMITS = listOf(0, 5, 10, 20, 30)

/**
 * Every game shipped in the app. The [key] is persisted in save files, so it must never change
 * once released. A game with [variants] asks which rules to use before the difficulty (the last
 * choice comes preselected); a game without [hasDifficulty] (a pet, a farm) starts right away.
 * [takeTurns] adds "take turns on this phone" to the difficulty list, and more than one entry in
 * [tables] asks how many sit at the table.
 * A game that cannot be played in every language (a cryptogram needs an alphabet) lists the
 * [languages] it can use, for example `languages = setOf(AppLanguage.ENGLISH, AppLanguage.SPANISH)`;
 * `null` means every language. It is still listed, and asks which language to play in when the
 * app language is not one of them.
 */
enum class GameId(
    val key: String,
    @StringRes val title: Int,
    @StringRes val howTo: Int,
    val category: GameCategory,
    val variants: List<GameVariant> = emptyList(),
    val hasDifficulty: Boolean = true,
    val takeTurns: Boolean = false,
    val tables: List<TableSize> = emptyList(),
    val languages: Set<AppLanguage>? = null,
    /** Levels offered before a game, in order. */
    val levels: List<Difficulty> = Difficulty.STANDARD,
) {
    SUDOKU("sudoku", R.string.game_sudoku, R.string.howto_sudoku, GameCategory.PUZZLES),
    SOLITAIRE("solitaire", R.string.game_solitaire, R.string.howto_solitaire, GameCategory.CARDS, io.github.fershibli.megagames.games.solitaire.SolitaireStyles.VARIANTS),
    BURACO("buraco", R.string.game_buraco, R.string.howto_buraco, GameCategory.CARDS, takeTurns = true, tables = listOf(
        TableSize(2), TableSize(3, R.string.buraco_table_alone, 3), TableSize(4, R.string.buraco_table_pairs, 2),
        TableSize(4, R.string.buraco_table_alone, 4), TableSize(6, R.string.buraco_table_three_pairs, 3),
        TableSize(6, R.string.buraco_table_trios, 2),
    )),
    BACKGAMMON("backgammon", R.string.game_backgammon, R.string.howto_backgammon, GameCategory.BOARD, takeTurns = true),
    MAHJONG("mahjong", R.string.game_mahjong, R.string.howto_mahjong, GameCategory.PUZZLES),
    REVERSI("reversi", R.string.game_reversi, R.string.howto_reversi, GameCategory.BOARD, takeTurns = true),
    CROSSWORD("crossword", R.string.game_crossword, R.string.howto_crossword, GameCategory.PUZZLES),
    PIPES("pipes", R.string.game_pipes, R.string.howto_pipes, GameCategory.PUZZLES),
    CONNECT("connect", R.string.game_connect, R.string.howto_connect, GameCategory.PUZZLES),
    DOTS("dots", R.string.game_dots, R.string.howto_dots, GameCategory.PUZZLES, io.github.fershibli.megagames.games.dots.Dots.VARIANTS),
    CHECKERS("checkers", R.string.game_checkers, R.string.howto_checkers, GameCategory.BOARD, io.github.fershibli.megagames.games.checkers.CheckersRules.VARIANTS, takeTurns = true),
    CHESS("chess", R.string.game_chess, R.string.howto_chess, GameCategory.BOARD, listOf(GameVariant("standard", R.string.chess_variant_standard, R.string.chess_variant_standard_desc), GameVariant("famous", R.string.chess_variant_famous, R.string.chess_variant_famous_desc, takeTurns = false)), takeTurns = true),
    PET("pet", R.string.game_pet, R.string.howto_pet, GameCategory.PASTIMES, hasDifficulty = false),
    CACHETA("cacheta", R.string.game_cacheta, R.string.howto_cacheta, GameCategory.CARDS, listOf(GameVariant("classic", R.string.cacheta_variant_classic, R.string.cacheta_variant_classic_desc), GameVariant("wild", R.string.cacheta_variant_wild, R.string.cacheta_variant_wild_desc), GameVariant("pife", R.string.cacheta_variant_pife, R.string.cacheta_variant_pife_desc)), takeTurns = true, tables = listOf(TableSize(2), TableSize(3), TableSize(4))),
    TRUCO("truco", R.string.game_truco, R.string.howto_truco, GameCategory.CARDS, listOf(GameVariant("paulista", R.string.truco_variant_paulista, R.string.truco_variant_paulista_desc), GameVariant("mineiro", R.string.truco_variant_mineiro, R.string.truco_variant_mineiro_desc)), takeTurns = true, tables = listOf(TableSize(2), TableSize(4, R.string.truco_table_pairs))),
    CUBE("cube", R.string.game_cube, R.string.howto_cube, GameCategory.PUZZLES, listOf(GameVariant("2", R.string.cube_variant_2, R.string.cube_variant_2_desc), GameVariant("3", R.string.cube_variant_3, R.string.cube_variant_3_desc), GameVariant("4", R.string.cube_variant_4, R.string.cube_variant_4_desc), GameVariant("5", R.string.cube_variant_5, R.string.cube_variant_5_desc))),
    BLOCKS("blocks", R.string.game_blocks, R.string.howto_blocks, GameCategory.PUZZLES, levels = Difficulty.entries),
    PAIRS("pairs", R.string.game_pairs, R.string.howto_pairs, GameCategory.PUZZLES),
    SNAKE("snake", R.string.game_snake, R.string.howto_snake, GameCategory.CALM_ACTION),
    XIANGQI("xiangqi", R.string.game_xiangqi, R.string.howto_xiangqi, GameCategory.BOARD, takeTurns = true),
    JANGGI("janggi", R.string.game_janggi, R.string.howto_janggi, GameCategory.BOARD, takeTurns = true),
    SHOGI("shogi", R.string.game_shogi, R.string.howto_shogi, GameCategory.BOARD, listOf(GameVariant("standard", R.string.shogi_variant_standard, R.string.shogi_variant_standard_desc), GameVariant("mini", R.string.shogi_variant_mini, R.string.shogi_variant_mini_desc)), takeTurns = true),
    PEGS("pegs", R.string.game_pegs, R.string.howto_pegs, GameCategory.PUZZLES, listOf(GameVariant("english", R.string.pegs_variant_english, R.string.pegs_variant_english_desc), GameVariant("french", R.string.pegs_variant_french, R.string.pegs_variant_french_desc))),
    MEMORY("memory", R.string.game_memory, R.string.howto_memory, GameCategory.PUZZLES, listOf(GameVariant("cards", R.string.memory_variant_cards, R.string.memory_variant_cards_desc), GameVariant("fruits", R.string.memory_variant_fruits, R.string.memory_variant_fruits_desc), GameVariant("symbols", R.string.memory_variant_symbols, R.string.memory_variant_symbols_desc), GameVariant("animals", R.string.memory_variant_animals, R.string.memory_variant_animals_desc))),
    SEQUENCE("sequence", R.string.game_sequence, R.string.howto_sequence, GameCategory.PUZZLES),
    NONOGRAM("nonogram", R.string.game_nonogram, R.string.howto_nonogram, GameCategory.PUZZLES),
    KAKURO("kakuro", R.string.game_kakuro, R.string.howto_kakuro, GameCategory.PUZZLES),
    KILLER("killer", R.string.game_killer, R.string.howto_killer, GameCategory.PUZZLES),
    SPIDER("spider", R.string.game_spider, R.string.howto_spider, GameCategory.CARDS, io.github.fershibli.megagames.games.spider.SpiderRules.VARIANTS, hasDifficulty = false),
    FREECELL("freecell", R.string.game_freecell, R.string.howto_freecell, GameCategory.CARDS),
    PYRAMID("pyramid", R.string.game_pyramid, R.string.howto_pyramid, GameCategory.CARDS),
    WORDSEARCH("wordsearch", R.string.game_wordsearch, R.string.howto_wordsearch, GameCategory.PUZZLES),
    ANAGRAM("anagram", R.string.game_anagram, R.string.howto_anagram, GameCategory.PUZZLES),
    DAYWORD("dayword", R.string.game_dayword, R.string.howto_dayword, GameCategory.PUZZLES),
    GO("go", R.string.game_go, R.string.howto_go, GameCategory.BOARD, io.github.fershibli.megagames.games.go.Go.VARIANTS, takeTurns = true),
    GOMOKU("gomoku", R.string.game_gomoku, R.string.howto_gomoku, GameCategory.BOARD, takeTurns = true),
    FOURINROW("fourinrow", R.string.game_fourinrow, R.string.howto_fourinrow, GameCategory.BOARD, takeTurns = true),
    LUDO("ludo", R.string.game_ludo, R.string.howto_ludo, GameCategory.BOARD, io.github.fershibli.megagames.games.ludo.LudoRules.VARIANTS, takeTurns = true, tables = listOf(TableSize(2), TableSize(3), TableSize(4))),
    MORRIS("morris", R.string.game_morris, R.string.howto_morris, GameCategory.BOARD, io.github.fershibli.megagames.games.morris.MorrisRules.VARIANTS, takeTurns = true),
    MANCALA("mancala", R.string.game_mancala, R.string.howto_mancala, GameCategory.BOARD, io.github.fershibli.megagames.games.mancala.MancalaRules.VARIANTS, takeTurns = true),
    GUESSWORD("guessword", R.string.game_guessword, R.string.howto_guessword, GameCategory.PUZZLES),
    CRYPTOGRAM("cryptogram", R.string.game_cryptogram, R.string.howto_cryptogram, GameCategory.PUZZLES, languages = setOf(AppLanguage.ENGLISH, AppLanguage.PORTUGUESE, AppLanguage.SPANISH, AppLanguage.FRENCH, AppLanguage.ITALIAN, AppLanguage.GERMAN, AppLanguage.RUSSIAN, AppLanguage.ARABIC)),
    MAZE("maze", R.string.game_maze, R.string.howto_maze, GameCategory.PUZZLES),
    LIGHTS("lights", R.string.game_lights, R.string.howto_lights, GameCategory.PUZZLES),
    BOXES("boxes", R.string.game_boxes, R.string.howto_boxes, GameCategory.PUZZLES),
    MERGE("merge", R.string.game_merge, R.string.howto_merge, GameCategory.PUZZLES),
    TANGRAM("tangram", R.string.game_tangram, R.string.howto_tangram, GameCategory.PUZZLES),
    SUECA("sueca", R.string.game_sueca, R.string.howto_sueca, GameCategory.CARDS, takeTurns = true),
    BISCA("bisca", R.string.game_bisca, R.string.howto_bisca, GameCategory.CARDS, takeTurns = true, tables = listOf(TableSize(2), TableSize(4, R.string.bisca_table_pairs))),
    HEARTS("hearts", R.string.game_hearts, R.string.howto_hearts, GameCategory.CARDS, takeTurns = true),
    ESCOVA("escova", R.string.game_escova, R.string.howto_escova, GameCategory.CARDS, takeTurns = true, tables = listOf(TableSize(2), TableSize(4, R.string.escova_table_pairs))),
    FARM("farm", R.string.game_farm, R.string.howto_farm, GameCategory.PASTIMES, hasDifficulty = false),
    PINBALL("pinball", R.string.game_pinball, R.string.howto_pinball, GameCategory.CALM_ACTION),
    TRAIL("trail", R.string.game_trail, R.string.howto_trail, GameCategory.PASTIMES, takeTurns = true, tables = listOf(TableSize(2), TableSize(3), TableSize(4))),
    PARKING("parking", R.string.game_parking, R.string.howto_parking, GameCategory.PUZZLES),
    JOURNEY("journey", R.string.game_journey, R.string.howto_journey, GameCategory.PASTIMES, hasDifficulty = false),
    BATTLESHIP("battleship", R.string.game_battleship, R.string.howto_battleship, GameCategory.BOARD, takeTurns = true),
    BOTTLES("bottles", R.string.game_bottles, R.string.howto_bottles, GameCategory.PUZZLES, io.github.fershibli.megagames.games.bottles.Bottles.VARIANTS),
    AQUARIUM("aquarium", R.string.game_aquarium, R.string.howto_aquarium, GameCategory.PASTIMES, hasDifficulty = false),
    CROSSING("crossing", R.string.game_crossing, R.string.howto_crossing, GameCategory.CALM_ACTION, io.github.fershibli.megagames.games.crossing.Crossing.VARIANTS),
    WATER_RINGS("waterrings", R.string.game_waterrings, R.string.howto_waterrings, GameCategory.CALM_ACTION, io.github.fershibli.megagames.games.waterrings.TiltMode.VARIANTS),
    PLATFORMS("platforms", R.string.game_platforms, R.string.howto_platforms, GameCategory.CALM_ACTION),
    DOMINO("domino", R.string.game_domino, R.string.howto_domino, GameCategory.BOARD, takeTurns = true, tables = listOf(TableSize(2), TableSize(4, R.string.domino_table_pairs))),
    TRANCA("tranca", R.string.game_tranca, R.string.howto_tranca, GameCategory.CARDS, takeTurns = true, tables = listOf(TableSize(2), TableSize(4, R.string.buraco_table_pairs, 2))),
    CANASTRA("canastra", R.string.game_canastra, R.string.howto_canastra, GameCategory.CARDS, io.github.fershibli.megagames.games.canastra.Canastra.VARIANTS, takeTurns = true, tables = listOf(TableSize(2), TableSize(4, R.string.buraco_table_pairs, 2))),
    ;

    fun variant(key: String?): GameVariant? = variants.firstOrNull { it.key == key } ?: variants.firstOrNull()

    /** True when the game can be played in [language] ([AppLanguage.SYSTEM] is resolved first). */
    fun supports(language: AppLanguage): Boolean = GameLanguages.supports(languages, language)

    companion object {
        fun fromKey(key: String): GameId? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Result reported by a game when it ends. [detail] is an already localized, optional line.
 * [shared] is a game played by people taking turns: nobody "won against the phone", so the end
 * shows "End of the game" and [detail] says who won. [draw] is a game against the computer that
 * nobody won: it is not counted as a loss in a match and does not end with "Game over".
 */
data class GameOutcome(val won: Boolean, val detail: String? = null, val shared: Boolean = false, val draw: Boolean = false)
