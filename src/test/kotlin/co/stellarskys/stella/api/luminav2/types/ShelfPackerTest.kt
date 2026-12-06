package co.stellarskys.stella.api.luminav2.types

import co.stellarskys.stella.api.luminav2.types.GlyphAtlas.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShelfPackerTest {
    @Test
    fun `returns real size not padded size`() {
        val packer = ShelfPacker(64, 64, 3)
        val glyph = packer.place(10, 12)

        assertNotNull(glyph)
        assertEquals(10, glyph.width)
        assertEquals(12, glyph.height)
    }

    @Test
    fun `too big returns null`() {
        val packer = ShelfPacker(64, 64, 3)
        val wideGlyph = packer.place(65, 10)
        val tallGlyph = packer.place(10, 65)

        assertNull(wideGlyph)
        assertNull(tallGlyph)
    }

    @Test
    fun `full returns null`() {
        val packer = ShelfPacker(32, 32, 0)
        val glyphs = generateSequence { packer.place(8, 8) }.toList()

        assertEquals(16, glyphs.size)
    }

    @Test
    fun `none oob`() {
        val packer = ShelfPacker(64, 32, 3)
        val rng = Random(42)
        val glyphs = generateSequence { packer.place(rng.nextInt(4, 30), rng.nextInt(4, 30)) }.toList()

        for ((x, y, width, height) in glyphs) {
            assertTrue { x >= 0 && x + width <= packer.atlasWidth && y >= 0 && y + height <= packer.atlasHeight }
        }
    }

    @Test
    fun `none overlap`() {
        val packer = ShelfPacker(32, 64, 3)
        val rng = Random(42)
        val glyphs = generateSequence { packer.place(rng.nextInt(4, 30), rng.nextInt(4, 30)) }.toList()

        for ([i, glyph1] in glyphs.withIndex()) {
            val (x1, y1, w1, h1) = glyph1
            glyphs.drop(i + 1).forEach { glyph2 ->
                val (x2, y2, w2, h2) = glyph2

                val overlapH = x1 < x2 + w2 && x2 < x1 + w1
                val overlapV = y1 < y2 + h2 && y2 < y1 + h1

                val padOverlapH = x1 < x2 + w2 + packer.padding && x2 < x1 + w1 + packer.padding
                val padOverlapV = y1 < y2 + h2 + packer.padding && y2 < y1 + h1 + packer.padding

                assertFalse("$glyph1 overlaps $glyph2") { (overlapH && overlapV) || (padOverlapH && padOverlapV) }
            }
        }
    }
}