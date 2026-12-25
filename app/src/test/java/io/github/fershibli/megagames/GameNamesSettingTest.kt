package io.github.fershibli.megagames

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.NameScroll
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.SettingsStore
import io.github.fershibli.megagames.ui.screens.SettingsScreen
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** "Show game names" and "When long names scroll": on, and on hold, by default; both are remembered. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class GameNamesSettingTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun namesStartOnAndScrollOnHold() {
        assertTrue(Settings().showGameNames)
        assertEquals(NameScroll.ON_HOLD, Settings().nameScroll)
    }

    @Test
    fun settingsSavedBeforeTheOptionExistedLoadWithTheDefaults() {
        // What an older version wrote: other keys, but neither "showGameNames" nor "nameScroll".
        app.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE).edit().clear()
            .putString("language", AppLanguage.ENGLISH.name)
            .putBoolean("showCategories", false)
            .commit()
        val loaded = SettingsStore(app).load()
        assertTrue(loaded.showGameNames)
        assertEquals(NameScroll.ON_HOLD, loaded.nameScroll)
        assertFalse(loaded.showCategories)
    }

    @Test
    fun bothChoicesAreRemembered() {
        for (mode in NameScroll.entries) {
            SettingsStore(app).save(Settings(showGameNames = false, nameScroll = mode))
            val loaded = SettingsStore(app).load()
            assertFalse(loaded.showGameNames)
            assertEquals(mode, loaded.nameScroll)
        }
        SettingsStore(app).save(Settings(showGameNames = true))
        assertTrue(SettingsStore(app).load().showGameNames)
    }

    @Test
    fun theSettingsScreenTurnsNamesOffAndChoosesWhenTheyScroll() {
        var settings by mutableStateOf(Settings(language = AppLanguage.ENGLISH))
        rule.setContent { MegaGamesTheme(settings) { SettingsScreen(settings, { settings = it }, {}, null) } }
        rule.onNodeWithText("When long names scroll").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("When the list stops").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(NameScroll.AFTER_SCROLL, settings.nameScroll)
        rule.onNodeWithText("Always").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(NameScroll.ALWAYS, settings.nameScroll)
        // With the names off, the choice of when they scroll is hidden, and kept for later.
        rule.onNodeWithText("Show game names").performScrollTo().performClick()
        rule.waitForIdle()
        assertFalse(settings.showGameNames)
        assertEquals(0, rule.onAllNodesWithText("When long names scroll").fetchSemanticsNodes().size)
        assertEquals(NameScroll.ALWAYS, settings.nameScroll)
        rule.onNodeWithText("Show game names").performClick()
        rule.waitForIdle()
        assertTrue(settings.showGameNames)
        rule.onNodeWithText("When long names scroll").performScrollTo().assertIsDisplayed()
    }
}
