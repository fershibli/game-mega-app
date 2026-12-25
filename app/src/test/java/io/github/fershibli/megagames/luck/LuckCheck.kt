package io.github.fershibli.megagames.luck

import org.junit.Assert.fail

/**
 * Luck checks: a game's dealer or shuffler is played many times with fixed seeds, without the
 * screen, and the numbers that make the game feel fair (how often each piece comes, how often a
 * deal leaves no move, the usual score) must stay inside the bands its test expects. A change
 * that moves one of them far, on purpose or by accident, fails the test with every number and its
 * band listed, so the person who changed it can see what moved and either fix it or move the band
 * in the same PR, saying why.
 *
 * Seeds are fixed, so a run is exact and repeats on every machine: a band is not a tolerance for
 * chance, it is how far the game may drift before someone has to look.
 *
 * To check another game, play it in a test with fixed seeds, collect its numbers in a [LuckCheck]
 * and call [LuckCheck.verify]. See BlocksLuckTest for an example.
 */
class LuckCheck(private val title: String) {
    private class Line(val name: String, val value: Double, val range: ClosedFloatingPointRange<Double>, val why: String) {
        val ok get() = value in range
    }

    private val lines = mutableListOf<Line>()

    /** Expects [value] in [range]; [why] says in a few words what a value outside it would mean for the player. */
    fun expect(name: String, value: Double, range: ClosedFloatingPointRange<Double>, why: String) {
        lines += Line(name, value, range, why)
    }

    fun expect(name: String, value: Int, range: IntRange, why: String) =
        expect(name, value.toDouble(), range.first.toDouble()..range.last.toDouble(), why)

    /** The numbers as a table, the ones outside their band marked. */
    fun table(): String = buildString {
        appendLine("Luck check: $title")
        for (l in lines) {
            val mark = if (l.ok) "  " else "✗ "
            appendLine("$mark${l.name}: ${fmt(l.value)} (expected ${fmt(l.range.start)} to ${fmt(l.range.endInclusive)})" + if (l.ok) "" else " - ${l.why}")
        }
    }

    /** Prints every number, and fails listing the ones outside their band. */
    fun verify() {
        val text = table()
        println(text)
        if (lines.any { !it.ok }) fail(text)
    }

    private fun fmt(v: Double) = if (v == Math.floor(v) && kotlin.math.abs(v) < 1e9) v.toLong().toString() else "%.3f".format(java.util.Locale.ROOT, v)

    companion object {
        fun median(values: List<Int>): Double = values.sorted().let { s -> if (s.isEmpty()) 0.0 else if (s.size % 2 == 1) s[s.size / 2].toDouble() else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0 }

        /** The value below which [p] (0 to 1) of [values] fall. */
        fun percentile(values: List<Int>, p: Double): Double = values.sorted().let { s -> if (s.isEmpty()) 0.0 else s[((s.size - 1) * p).toInt()].toDouble() }

        fun share(part: Int, whole: Int): Double = if (whole == 0) 0.0 else part.toDouble() / whole
    }
}
