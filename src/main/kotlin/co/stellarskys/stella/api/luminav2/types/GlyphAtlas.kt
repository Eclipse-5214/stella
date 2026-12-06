package co.stellarskys.stella.api.luminav2.types

import co.stellarskys.stella.api.luminav2.types.LuminaFont.FontConfig
import com.mojang.blaze3d.platform.NativeImage
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min

class GlyphAtlas(val config: FontConfig) {
    private val pages = mutableListOf<Page>()
    private var destroyed = false

    data class PackedGlyph(
        val x: Int, val y: Int,
        val width: Int, val height: Int,
    )

    data class Region(
        val page: Page,
        val slot: PackedGlyph,
        val u0: Float, val v0: Float,
        val u1: Float, val v1: Float
    )

    class ShelfPacker(val atlasWidth: Int, val atlasHeight: Int, val padding: Int = 1, val wasteThreshold: Double = 0.7) {
        private val shelves = mutableListOf<Shelf>()
        private var nextY = 0

        data class Shelf(val height: Int, val y: Int, var cursorX: Int)

        fun place(width: Int, height: Int): PackedGlyph? {
            val pWidth = width + padding; val pHeight = height + padding
            val glyph = placeOnShelf(pWidth, pHeight)
                ?: addShelf(pWidth, pHeight)
                ?: placeOnShelf(pWidth, pHeight, strict = false)

            return glyph?.copy(width = width, height = height)
        }

        private fun placeOnShelf(width: Int, height: Int, strict: Boolean = true): PackedGlyph? {
            val best = shelves.filter { it.accepts(width, height, strict) }.minByOrNull { it.height }
            return best?.let { PackedGlyph(it.cursorX, it.y, width, height).also { _ -> it.cursorX += width } }
        }

        private fun addShelf(width: Int, height: Int): PackedGlyph? {
            if (nextY + height > atlasHeight || width > atlasWidth) return null
            return PackedGlyph(0, nextY, width, height).also {
                shelves += Shelf(height, nextY, width)
                nextY += height
            }
        }

        private fun Shelf.accepts(glyphW: Int, glyphH: Int, strict: Boolean): Boolean {
            if (this.height < glyphH) return false
            if (this.cursorX + glyphW > atlasWidth) return false
            if (this.height * wasteThreshold > glyphH && strict) return false
            return true
        }
    }

    class Page(config: FontConfig) {
        private val packer = ShelfPacker(config.atlasWidth, config.atlasHeight, config.padding, config.wasteThreshold)
        private val native = NativeImage(config.atlasWidth, config.atlasHeight, true)

        val image = LuminaImage(native, config.filterMode, borrowing = true)

        private var dirtyMinY = Int.MAX_VALUE
        private var dirtyMaxY = Int.MIN_VALUE

        private var destroyed = false

        fun add(width: Int, height: Int, pitch: Int, pixels: ByteBuffer): PackedGlyph? {
            check(!destroyed) { "Already destroyed" }
            require(pitch >= width) { "Pitch must be at least width ($pitch)." }
            val slot = packer.place(width, height) ?: return null

            dirtyMinY = min(dirtyMinY, slot.y)
            dirtyMaxY = max(dirtyMaxY, slot.y + slot.height)

            for (y in 0 until slot.height) {
                for (x in 0 until slot.width) {
                    val alpha = pixels.get(y * pitch + x).toInt() and 0xFF
                    val pixel = (alpha shl 24) or 0x00FFFFFF
                    native.setPixel(slot.x + x, slot.y + y, pixel)
                }
            }

            return slot
        }

        fun flush() {
            if (dirtyMaxY <= dirtyMinY) return
            image.update(dirtyMinY, dirtyMaxY)

            dirtyMinY = Int.MAX_VALUE
            dirtyMaxY = Int.MIN_VALUE
        }

        fun destroy() {
            if (destroyed) return
            destroyed = true
            image.destroy()
            native.close()
        }
    }

    fun add(width: Int, height: Int, pitch: Int, pixels: ByteBuffer): Pair<Page, PackedGlyph>? {
        if (width + config.padding > config.atlasWidth || height + config.padding > config.atlasHeight ) return null
        return pages.lastOrNull()?.tryAdd(width, height, pitch, pixels) ?: newPage().tryAdd(width, height, pitch, pixels)
    }

    fun flushAll() {
        for (page in pages) {
            page.flush()
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        pages.forEach { it.destroy() }
    }

    private fun newPage() = Page(config).also { pages.add(it) }

    private fun Page.tryAdd(width: Int, height: Int, pitch: Int, pixels: ByteBuffer): Pair<Page, PackedGlyph>? =
        add(width, height, pitch, pixels)?.let { this to it }
}