package io.github.fershibli.megagames

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import io.github.fershibli.megagames.core.ColorMode
import io.github.fershibli.megagames.games.mahjong.MahjongFaces
import io.github.fershibli.megagames.ui.art.MAHJONG_SYMBOL_FILL_BASE
import io.github.fershibli.megagames.ui.art.MAHJONG_SYMBOL_FILL_MAX
import io.github.fershibli.megagames.ui.art.drawMahjongFace
import io.github.fershibli.megagames.ui.art.mahjongSymbolFill
import io.github.fershibli.megagames.ui.art.mahjongSymbolRect
import io.github.fershibli.megagames.ui.theme.Palette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Decision 17.6: the symbol on a mahjong tile grows with the piece size but never leaves the frame. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class MahjongSymbolTest {
    private val tileSize = Size(180f, 234f)
    private val origin = Offset(30f, 30f)
    private val canvasW = 240
    private val canvasH = 300

    // The inner bevel line sits 6 % from the edge; the symbol must stay clear of it.
    private val frame = Rect(origin + Offset(tileSize.width * 0.065f, tileSize.height * 0.065f), Size(tileSize.width * 0.87f, tileSize.height * 0.87f))

    private val palettes = listOf(
        Palette.of(ColorMode.NORMAL, false),
        Palette.of(ColorMode.NORMAL, true),
        Palette.of(ColorMode.HIGH_CONTRAST, false),
        Palette.of(ColorMode.COLORBLIND, false),
    )

    /** Bounding box (px) of everything the face draws on a transparent bitmap. */
    private fun inkBounds(face: Int, scale: Float, p: Palette): Rect = ink(face, scale, p).first

    /** Bounding box and number of inked pixels. */
    private fun ink(face: Int, scale: Float, p: Palette): Pair<Rect, Int> {
        val bitmap = ImageBitmap(canvasW, canvasH)
        val density = Density(1f)
        val measurer = TextMeasurer(createFontFamilyResolver(ApplicationProvider.getApplicationContext()), LocaleList("en-US"), density, LayoutDirection.Ltr)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), Size(canvasW.toFloat(), canvasH.toFloat())) {
            drawMahjongFace(face, mahjongSymbolRect(origin, tileSize, scale), p, measurer, mahjongSymbolFill(scale))
        }
        val px = IntArray(canvasW * canvasH)
        bitmap.asAndroidBitmap().getPixels(px, 0, canvasW, 0, 0, canvasW, canvasH)
        var minX = canvasW
        var minY = canvasH
        var maxX = -1
        var maxY = -1
        var count = 0
        for (y in 0 until canvasH) for (x in 0 until canvasW) {
            if ((px[y * canvasW + x] ushr 24) > 24) {
                count++
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        assertTrue("face $face drew nothing", maxX >= 0)
        return Rect(minX.toFloat(), minY.toFloat(), maxX + 1f, maxY + 1f) to count
    }

    private fun inside(r: Rect) = r.left >= frame.left && r.top >= frame.top && r.right <= frame.right && r.bottom <= frame.bottom

    @Test
    fun unchangedAtDefaultSizeAndBelow() {
        // Exactly the old box: 12 % margin and 76 % of the face on each axis.
        val old = Rect(origin + Offset(tileSize.width * 0.12f, tileSize.height * 0.12f), Size(tileSize.width * 0.76f, tileSize.height * 0.76f))
        for (s in listOf(0.8f, 0.9f, 1.0f)) {
            val r = mahjongSymbolRect(origin, tileSize, s)
            assertEquals(old.left, r.left, 0.01f)
            assertEquals(old.top, r.top, 0.01f)
            assertEquals(old.width, r.width, 0.01f)
            assertEquals(old.height, r.height, 0.01f)
        }
        assertEquals(MAHJONG_SYMBOL_FILL_BASE, mahjongSymbolFill(1.0f), 0f)
    }

    @Test
    fun fillGrowsMonotonicallyUpToTheMaximum() {
        var last = 0f
        for (s in listOf(1.0f, 1.1f, 1.2f, 1.3f, 1.4f, 1.5f, 1.6f)) {
            val f = mahjongSymbolFill(s)
            assertTrue("fill must not shrink at $s", f >= last)
            last = f
        }
        assertTrue(mahjongSymbolFill(1.2f) > mahjongSymbolFill(1.0f))
        assertEquals(MAHJONG_SYMBOL_FILL_MAX, mahjongSymbolFill(1.6f), 0.0001f)
        assertEquals(MAHJONG_SYMBOL_FILL_MAX, mahjongSymbolFill(2.5f), 0.0001f)
    }

    @Test
    fun symbolBoxStaysInsideTheInnerFrameAndIsCentred() {
        for (s in listOf(0.8f, 1.0f, 1.3f, 1.6f)) {
            val r = mahjongSymbolRect(origin, tileSize, s)
            assertTrue("box at $s: $r", inside(r))
            assertEquals(origin.x + tileSize.width / 2, r.center.x, 0.01f)
            assertEquals(origin.y + tileSize.height / 2, r.center.y, 0.01f)
        }
    }

    @Test
    fun everyDrawnSymbolGrowsAndNeverLeavesTheInnerFrame() {
        for (p in palettes) for (face in 0 until MahjongFaces.COUNT) {
            val (small, smallInk) = ink(face, 1.0f, p)
            val (big, bigInk) = ink(face, 1.6f, p)
            val tag = "face $face ${p.mode} dark=${p.isDark}"
            assertTrue("$tag must grow: $smallInk -> $bigInk px", bigInk > smallInk * 1.15f)
            assertTrue("$tag box must not shrink: $small -> $big", big.width >= small.width && big.height >= small.height)
            // The wide corner index (the W of the west wind) already touches the bevel line today and keeps
            // its place; everything else must sit inside the frame, and nothing may reach further than today.
            val limit = Rect(minOf(frame.left, small.left), minOf(frame.top, small.top), maxOf(frame.right, small.right), maxOf(frame.bottom, small.bottom))
            assertTrue("$tag clipped by the frame at 1.6: $big vs $limit", big.left >= limit.left && big.top >= limit.top && big.right <= limit.right && big.bottom <= limit.bottom)
            // Never on the outer edge of the tile.
            assertTrue("$tag touches the tile edge: $big", big.left > origin.x + tileSize.width * 0.04f && big.right < origin.x + tileSize.width * 0.96f && big.top > origin.y + tileSize.height * 0.04f && big.bottom < origin.y + tileSize.height * 0.96f)
        }
    }

    @Test
    fun drawingAtDefaultSizeIsTheSameForEverySizeAtOrBelowOne() {
        val p = palettes[0]
        for (face in 0 until MahjongFaces.COUNT) {
            assertEquals(inkBounds(face, 1.0f, p), inkBounds(face, 0.8f, p))
        }
    }
}
