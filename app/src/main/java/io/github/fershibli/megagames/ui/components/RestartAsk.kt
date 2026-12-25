package io.github.fershibli.megagames.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How a game asks to start over: it hands over what restarting does (put the pieces back) and
 * the game screen shows the confirmation, pausing the clock meanwhile and, for a game against the
 * clock, offering to reset the time too. A tap on "Restart" must never wipe the board by itself.
 * Without a game screen around (a game drawn alone) the restart simply happens.
 */
val LocalAskRestart = staticCompositionLocalOf<(() -> Unit) -> Unit> { { restart -> restart() } }
