package io.github.fershibli.megagames

import io.github.fershibli.megagames.core.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The README in every language shows every game of the catalog, once, with a picture that exists. */
class ReadmeTest {
    private val root = File("..").canonicalFile
    private val readmes = root.listFiles { f -> f.name.matches(Regex("README(\\.[A-Za-z-]+)?\\.md")) }!!.sortedBy { it.name }
    private val picture = Regex("docs/screenshots/readme/games/([a-z]+)\\.png")

    @Test
    fun everyLanguageHasAReadme() = assertEquals(10, readmes.size)

    @Test
    fun everyGameIsInTheGridOnce() {
        val keys = GameId.entries.map { it.key }.sorted()
        for (readme in readmes) {
            val shown = picture.findAll(readme.readText()).map { it.groupValues[1] }.toList()
            assertEquals("Games in ${readme.name}", keys, shown.sorted())
        }
    }

    @Test
    fun everyPictureExists() {
        for (readme in readmes) {
            Regex("docs/screenshots/[A-Za-z0-9_/.-]+\\.(png|webp)").findAll(readme.readText()).forEach {
                assertTrue("${readme.name} shows ${it.value}, which is missing", File(root, it.value).isFile)
            }
        }
    }
}
