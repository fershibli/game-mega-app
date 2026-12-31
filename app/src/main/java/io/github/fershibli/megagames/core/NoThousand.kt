package io.github.fershibli.megagames.core

/**
 * [n], or the next number above it when [n] has "1000" in it: the app never shows that number
 * (rules/02), so a score that would land on one steps over it.
 */
fun skipThousand(n: Int): Int {
    var x = n
    while (x.toString().contains("1000")) x++
    return x
}
