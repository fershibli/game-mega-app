package io.github.fershibli.megagames.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Ways out of a game that a game's own dialogs can offer, such as when no move is left: a new
 * game of the same game choosing its options again ([newOptions], `null` when it has none to
 * choose) and the main menu ([mainMenu]). The game screen provides them; a game drawn alone (in a
 * test or a lesson) has none, and its dialogs leave those buttons out.
 */
class GameExits(val newOptions: (() -> Unit)?, val mainMenu: () -> Unit)

val LocalGameExits = staticCompositionLocalOf<GameExits?> { null }
