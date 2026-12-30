package io.github.fershibli.megagames.games.flags

import io.github.fershibli.megagames.core.Difficulty
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** One flag to name: the country it belongs to ([answer]) and the names offered, in order. */
@Serializable
data class FlagQuestion(val answer: String, val options: List<String>)

/**
 * A round of the flag quiz. Countries are ISO codes ("BR"). [picked] is the name tapped for the
 * flag on screen (`null` until then); [hinted] says whether its outline is showing.
 */
@Serializable
data class FlagsState(
    val questions: List<FlagQuestion>,
    val index: Int = 0,
    val picked: String? = null,
    val hinted: Boolean = false,
    val right: Int = 0,
    val hints: Int = 0,
    /** True once the last flag was answered and Next was pressed. */
    val done: Boolean = false,
) {
    val question: FlagQuestion get() = questions[index]
    val answered: Boolean get() = picked != null
    val last: Boolean get() = index == questions.size - 1
}

/**
 * Flags of the world: a flag is shown and the player picks its country among 4, 6 or 8 names.
 * Hint shows the outline of the country, on its own, without saying where it is.
 *
 * The countries are the members of the United Nations and its two observer states (the Vatican and
 * Palestine), minus those whose flag is
 * disputed or about to change and those independent after 2000 (see scripts/flags/countries.py,
 * which builds the drawings in assets/flags/ for exactly these codes).
 */
object Flags {
    val COUNTRIES: List<String> = """
        AL DZ AD AO AG AR AM AU AT AZ BS BH BD BB BE BZ BJ BT BO BA BW BR BN BG BF BI CV KH CM CA CF TD
        CL CN CO KM CG CR CI HR CU CY CZ CD DK DJ DM DO EC EG SV GQ ER EE SZ ET FJ FI FR GA GM GE DE GH
        GR GD GT GN GW GY HT HN HU IS IN ID IQ IE IL IT JM JP JO KZ KE KI KW KG LA LV LB LS LR LY LI LT
        LU MG MW MY MV ML MT MH MR MU MX FM MC MN MA MZ MM NA NR NP NL NZ NI NE NG MK NO OM PK PW PA PG
        PY PE PH PL PT QA KR MD RO RU RW KN LC VC WS SM ST SA SN RS SC SL SG SK SI SB SO ZA ES LK SD SR
        SE CH SY TJ TH TG TO TT TN TR TM TV UG UA AE GB TZ US UY UZ VU VE VN YE ZM ZW VA PS
    """.trim().split(Regex("\\s+"))

    /** Flags that only differ in their proportions: never offered side by side. */
    val LOOKALIKES: List<Set<String>> = listOf(setOf("ID", "MC"), setOf("TD", "RO"))

    /** Flags in a game. */
    const val ROUNDS = 10

    /** Names offered for each flag. */
    fun optionsFor(d: Difficulty) = when (d) {
        Difficulty.EASY -> 4
        Difficulty.MEDIUM -> 6
        Difficulty.HARD, Difficulty.VERY_HARD -> 8
    }

    fun lookAlike(a: String, b: String) = a != b && LOOKALIKES.any { a in it && b in it }

    fun newGame(d: Difficulty, random: Random = Random.Default): FlagsState {
        val count = optionsFor(d)
        val answers = COUNTRIES.shuffled(random).take(ROUNDS)
        val questions = answers.map { answer ->
            val options = mutableListOf(answer)
            for (c in COUNTRIES.shuffled(random)) {
                if (options.size == count) break
                if (c !in options && options.none { lookAlike(it, c) }) options += c
            }
            FlagQuestion(answer, options.shuffled(random))
        }
        return FlagsState(questions)
    }

    /** The player names the flag on screen. */
    fun pick(s: FlagsState, country: String): FlagsState {
        if (s.answered || s.done || country !in s.question.options) return s
        return s.copy(picked = country, right = s.right + if (country == s.question.answer) 1 else 0)
    }

    /** Shows the outline of the country of the flag on screen (counted once per flag). */
    fun hint(s: FlagsState): FlagsState {
        if (s.answered || s.hinted || s.done) return s
        return s.copy(hinted = true, hints = s.hints + 1)
    }

    /** On to the next flag, or the end after the last one. */
    fun next(s: FlagsState): FlagsState {
        if (!s.answered || s.done) return s
        if (s.last) return s.copy(done = true)
        return s.copy(index = s.index + 1, picked = null, hinted = false)
    }

    /** A game counts as won with at least half of the flags named right. */
    fun won(s: FlagsState) = s.right * 2 >= s.questions.size
}
