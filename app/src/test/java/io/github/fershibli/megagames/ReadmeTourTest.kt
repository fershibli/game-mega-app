package io.github.fershibli.megagames

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameCategory
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.pet.PET_WORLD_KEY
import io.github.fershibli.megagames.games.pet.PetRules
import io.github.fershibli.megagames.games.pet.PetWorld
import io.github.fershibli.megagames.games.pet.Species
import io.github.fershibli.megagames.ui.components.TopBar
import io.github.fershibli.megagames.ui.screens.GameChoices
import io.github.fershibli.megagames.ui.screens.HomeScreen
import io.github.fershibli.megagames.ui.screens.StartScreen
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import io.github.fershibli.megagames.ui.theme.localized
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Frames for the animated tour in the README: the home screen scrolling through the five categories, then the Pet
 * friend start page and its room.
 * scripts/readme_images.py turns them into docs/screenshots/readme/tour*.gif.
 *
 * Opt-in, like the other screenshots: ./gradlew :app:testDebugUnitTest -Pscreenshots=true --tests '*ReadmeTourTest*'
 * The frames go to app/build/readme-tour/ and are not committed.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReadmeTourTest {
    private companion object {
        /** How far the home screen moves between two pictures, in pixels. */
        const val STEP = 60f
    }

    @get:Rule val rule = createComposeRule()

    @Before
    fun onlyWhenRequested() = Assume.assumeTrue(System.getProperty("screenshots") == "true")

    private val out = File("build/readme-tour").apply { mkdirs() }

    private fun settings(lang: String) = if (lang == "pt") Settings(language = AppLanguage.PORTUGUESE) else Settings()

    private fun show(settings: Settings, content: @Composable () -> Unit) {
        rule.setContent {
            MegaGamesTheme(settings) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) { content() }
            }
        }
        rule.waitForIdle()
    }

    private fun save(name: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /**
     * The home screen scrolled from the Cards heading down to Pastimes, a little at a time: one picture per step, and
     * a text file with, for each step, where the headings are and, once it shows, where the Pet friend card is (pixels).
     * It stops when Pastimes, the last category, is where Cards was at the start.
     */
    private fun scrollHome(lang: String) {
        val pastimesLabel = RuntimeEnvironment.getApplication().localized(settings(lang).language).getString(GameCategory.PASTIMES.label)
        show(settings(lang)) { HomeScreen({}, {}) }
        val grid = rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy))
        val lines = StringBuilder()
        var petSeen = false
        var firstTop = Float.MAX_VALUE
        var frame = 0
        while (frame < 400) {
            val headings = rule.onAllNodes(isHeading()).fetchSemanticsNodes().map { it.boundsInRoot.top.toInt() }.sorted()
            val labels = rule.onAllNodes(isHeading()).fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }
                .map { it.config.getOrNull(SemanticsProperties.Text)?.joinToString("") ?: "" }
            // The first game card below the Pastimes heading (the last category) is Pet friend.
            val pastimes = rule.onAllNodes(isHeading()).fetchSemanticsNodes()
                .firstOrNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString("") == pastimesLabel }?.boundsInRoot?.top
            val pet = if (pastimes == null) null else rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().map { it.boundsInRoot }
                .filter { it.top > pastimes }.minWithOrNull(compareBy({ it.top }, { it.left }))
            lines.append("$frame|" + headings.zip(labels).joinToString(";") { "${it.first}:${it.second}" })
            if (pet != null) lines.append("|pet=${pet.left.toInt()},${pet.top.toInt()},${pet.right.toInt()},${pet.bottom.toInt()}")
            lines.append("\n")
            save("home_${lang}_%03d".format(frame))
            // Stop once the Pastimes heading reaches where Cards started (it is the last category).
            if (frame > 0 && pastimes != null && pastimes <= firstTop) { petSeen = pet != null; break }
            if (frame == 0) firstTop = headings.first().toFloat()
            grid.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, STEP) }
            rule.waitForIdle()
            frame++
        }
        File(out, "home_$lang.txt").writeText(lines.toString())
        check(petSeen) { "Pet friend never came into view" }
    }

    private fun petStart(lang: String) {
        show(settings(lang)) { StartScreen(GameId.PET, GameChoices(), {}, {}, {}, {}) }
        save("start_pet_$lang")
    }

    private fun petRoom(lang: String) {
        WorldStore(RuntimeEnvironment.getApplication()).run {
            save(PET_WORLD_KEY, PetWorld.serializer(), PetRules.adopt(PetWorld(), Species.CAT, if (lang == "pt") "Sol" else "Sunny", System.currentTimeMillis()))
            flush()
        }
        show(settings(lang)) {
            Column(Modifier.fillMaxSize()) {
                TopBar(stringResource(GameId.PET.title), {})
                Box(Modifier.weight(1f)) { GameContent(GameId.PET, GameHost(GameId.PET, Difficulty.EASY, null, null, null) {}) }
            }
        }
        rule.waitUntil(60_000) { rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).fetchSemanticsNodes().isEmpty() }
        rule.waitForIdle()
        save("game_pet_$lang")
    }

    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi") fun homeEnglish() = scrollHome("en")
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi") fun homePortuguese() = scrollHome("pt")
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi") fun petStartEnglish() = petStart("en")
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi") fun petStartPortuguese() = petStart("pt")
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi") fun petRoomEnglish() = petRoom("en")
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi") fun petRoomPortuguese() = petRoom("pt")
}
