package co.stellarskys.stella.api.lumina.types

import co.stellarskys.stella.Stella
import co.stellarskys.stella.api.zenith.resourceManager
import com.mojang.blaze3d.textures.FilterMode
import net.minecraft.client.gui.font.providers.FreeTypeUtil
import net.minecraft.resources.Identifier
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.freetype.FT_Face
import org.lwjgl.util.freetype.FreeType
import java.nio.ByteBuffer
import kotlin.math.round

class LuminaFont(data: ByteArray, val config: FontConfig) {
    private val loadFlags = /*? if < 26.3 {*/ FreeType.FT_FT_LOAD_TARGET_LIGHT /*?} else {*/ /*FreeType.FT_LOAD_TARGET_LIGHT *//*?}*/
    private val buffer: ByteBuffer = MemoryUtil.memAlloc(data.size).put(data).flip()
    private val glyphIndices = HashMap<Int, Int>()
    private val glyphs = HashMap<Long, CachedGlyph>()
    private val advances = HashMap<Long, Float>()
    private val metrics = HashMap<Int, LineMetrics>()
    private val atlas = GlyphAtlas(config)
    private val face: FT_Face

    private val layouts = object : LinkedHashMap<LayoutKey, TextLayout>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LayoutKey, TextLayout>?): Boolean = size > MAX_LAYOUTS
    }

    private var destroyed = false
    private var currentSize = -1

    data class FontConfig(
        val atlasWidth: Int, val atlasHeight: Int,
        val padding: Int, val wasteThreshold: Double,
        val filterMode: FilterMode = FilterMode.LINEAR
    ) {
        companion object {
            val DEFAULT = FontConfig(1024, 1024, 1, 0.7)
        }
    }

    data class TextLayout(val glyphs: Map<GlyphAtlas.Page, List<GlyphQuad>>, val width: Float)
    private data class LayoutKey(val text: String, val px: Int)

    data class GlyphQuad(
        val page: GlyphAtlas.Page,
        val x0: Float, val y0: Float, val x1: Float, val y1: Float,
        val u0: Float, val v0: Float, val u1: Float, val v1: Float
    )

    data class CachedGlyph(val region: GlyphAtlas.Region?, val left: Int, val top: Int)
    data class LineMetrics(val ascender: Float, val descender: Float, val height: Float, val topBaseline: Float) {
        companion object {
            fun fromFace(face: FT_Face, px: Int): LineMetrics {
                val metrics = face.size()?.metrics() ?: error("size metrics not found")
                val ascender = face.ascender().toFloat()
                val descender = face.descender().toFloat()
                val height = face.height().toFloat()

                val gap = height - (ascender - descender)
                val frac = (ascender + gap) / (ascender + gap - descender)

                val topBaseline = round(px * frac)

                return LineMetrics(
                    metrics.ascender() / 64f,
                    metrics.descender() / 64f,
                    metrics.height() / 64f, topBaseline
                )
            }
        }
    }

    init {
        synchronized(FreeTypeUtil.LIBRARY_LOCK) {
            MemoryStack.stackPush().use { stack ->
                val pointer = stack.mallocPointer(1)
                var created: FT_Face? = null

                try {
                    FreeType.FT_New_Memory_Face(FreeTypeUtil.getLibrary(), buffer, 0, pointer).checkError("new face")
                    created = FT_Face.create(pointer.get(0))
                    FreeType.FT_Select_Charmap(created, FreeType.FT_ENCODING_UNICODE).checkError("char map")
                    face = created
                } catch (e: Throwable) {
                    created?.let { FreeType.FT_Done_Face(it) }
                    MemoryUtil.memFree(buffer)
                    throw e
                }
            }
        }
    }

    fun layout(text: String, px: Int): TextLayout {
        check(!destroyed) { "Already destroyed" }
        val clampedPx = px.coerceAtLeast(1)
        return layouts.getOrPut(LayoutKey(text, clampedPx)) {
            val quads = mutableListOf<GlyphQuad>()
            val baseline = lineMetrics(clampedPx).topBaseline
            val width = forEachGlyph(text, clampedPx) { cp, penX ->
                val (region, left, top) = getGlyph(cp, clampedPx)
                if (region == null) return@forEachGlyph
                with(region) {
                    val x0 = penX + left
                    val y0 = baseline - top
                    val x1 = x0 + slot.width
                    val y1 = y0 + slot.height

                    quads += GlyphQuad(page, x0, y0, x1, y1, u0, v0, u1, v1)
                }
            }
            TextLayout(quads.groupBy { it.page }, width)
        }
    }


    fun textWidth(text: String, px: Int): Float {
        check(!destroyed) { "Already destroyed" }
        val clampedPx = px.coerceAtLeast(1)
        return forEachGlyph(text, clampedPx) { _, _ -> }
    }

    fun flush() = atlas.flushAll()

    fun destroy() {
        if (destroyed) return
        destroyed = true

        layouts.clear()
        atlas.destroy()
        synchronized(FreeTypeUtil.LIBRARY_LOCK) { FreeType.FT_Done_Face(face) }
        MemoryUtil.memFree(buffer)
    }

    private fun rasterize(glyphIndex: Int, px: Int): CachedGlyph {
        synchronized(FreeTypeUtil.LIBRARY_LOCK) {
            setSize(px)
            FreeType.FT_Load_Glyph(face, glyphIndex, loadFlags).checkError("load glyph")
            val slot = face.glyph() ?: error("no glyph slot")
            FreeType.FT_Render_Glyph(slot, FreeType.FT_RENDER_MODE_LIGHT).checkError("render glyph")

            val bmp = slot.bitmap()
            val width = bmp.width()
            val rows = bmp.rows()
            val pitch = bmp.pitch()

            val left = slot.bitmap_left()
            val top = slot.bitmap_top()

            advances[glyphKey(glyphIndex, px)] = slot.advance().x() / 64f

            if (width == 0 || rows == 0) return CachedGlyph(null, left, top)

            val pixels = bmp.buffer(pitch * rows) ?: error("FreeType returned a ${width}x$rows bitmap with no buffer (glyph $glyphIndex, ${px}px)")
            val [page, packed] = atlas.add(width, rows, pitch, pixels) ?: return CachedGlyph(null, left, top).also {
                Stella.LOGGER.warn("Lumina: glyph $glyphIndex at ${px}px is ${width}x$rows, larger than an atlas page")
            }

            val u0 = packed.x / config.atlasWidth.toFloat()
            val v0 = packed.y / config.atlasHeight.toFloat()
            val u1 = (packed.x + packed.width) / config.atlasWidth.toFloat()
            val v1 = (packed.y + packed.height) / config.atlasHeight.toFloat()

            return CachedGlyph(GlyphAtlas.Region(page, packed, u0, v0, u1, v1), left, top)
        }
    }

    private fun advance(codePoint: Int, px: Int): Float {
        val glyphIndex = charIndex(codePoint)
        return advances.getOrPut(glyphKey(glyphIndex, px)) {
            synchronized(FreeTypeUtil.LIBRARY_LOCK) {
                setSize(px)
                FreeType.FT_Load_Glyph(face, glyphIndex, loadFlags).checkError("load glyph")
                val slot = face.glyph() ?: error("no glyph slot")
                slot.advance().x() / 64f
            }
        }
    }

    private fun getGlyph(codepoint: Int, px: Int): CachedGlyph {
        val glyphIndex = charIndex(codepoint)
        val key = glyphKey(glyphIndex, px)
        return glyphs.getOrPut(key) { rasterize(glyphIndex, px)}
    }

    private fun lineMetrics(px: Int): LineMetrics = metrics.getOrPut(px) {
        synchronized(FreeTypeUtil.LIBRARY_LOCK) {
            setSize(px)
            LineMetrics.fromFace(face, px)
        }
    }

    private fun setSize(px: Int) {
        if (px == currentSize) return
        FreeType.FT_Set_Pixel_Sizes(face, 0, px).checkError("set size")
        currentSize = px
    }

    private fun charIndex(codepoint: Int): Int = glyphIndices.getOrPut(codepoint) { synchronized(FreeTypeUtil.LIBRARY_LOCK) {
        FreeType.FT_Get_Char_Index(face, codepoint.toLong())
    }}

    private fun glyphKey(glyphIndex: Int, px: Int): Long = (glyphIndex.toLong() shl 32) or px.toLong()

    private inline fun forEachGlyph(text: String, px: Int, action: (codepoint: Int, penX: Float) -> Unit): Float {
        var penX = 0f
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            action(cp, penX)
            penX += advance(cp, px)
            i += Character.charCount(cp)
        }
        return penX
    }

    private fun Int.checkError(type: String) {
        if (this == 0) return
        val reason = FreeType.FT_Error_String(this) ?: "code $this"
        error("FreeType error: $reason ($type)")
    }

    companion object {
        private const val MAX_LAYOUTS = 1024

        fun fromResource(path: String, config: FontConfig = FontConfig.DEFAULT): LuminaFont = fromResource(Identifier.fromNamespaceAndPath(Stella.NAMESPACE, path), config)
        fun fromResource(resource: Identifier, config: FontConfig = FontConfig.DEFAULT): LuminaFont =
            resourceManager.getResource(resource)
                .orElseThrow { RuntimeException("Font not found: $resource") }
                .open()
                .use { LuminaFont(it.readBytes(), config) }

        fun fromBytes(bytes: ByteArray, config: FontConfig = FontConfig.DEFAULT): LuminaFont = LuminaFont(bytes, config)
    }
}