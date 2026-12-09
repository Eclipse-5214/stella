package co.stellarskys.stella.api.lumina

import co.stellarskys.stella.api.lumina.Lumina.inter
import co.stellarskys.stella.api.lumina.gui.Frame
import co.stellarskys.stella.api.lumina.gui.LuminaSubmitter
import co.stellarskys.stella.api.lumina.gui.screenRectangle
import co.stellarskys.stella.api.lumina.primitives.Entry
import co.stellarskys.stella.api.lumina.primitives.ImageEntry
import co.stellarskys.stella.api.lumina.primitives.Rect
import co.stellarskys.stella.api.lumina.primitives.ShapeEntry
import co.stellarskys.stella.api.lumina.primitives.TextEntry
import co.stellarskys.stella.api.lumina.types.Gradient
import co.stellarskys.stella.api.lumina.types.GradientType
import co.stellarskys.stella.api.lumina.types.LuminaFont
import co.stellarskys.stella.api.lumina.types.LuminaImage
import net.minecraft.client.gui.GuiGraphicsExtractor
import org.joml.Matrix3x2f
import org.joml.Vector2f
import kotlin.math.roundToInt

class LuminaCanvas(private val ctx: GuiGraphicsExtractor) {
    internal val rasterScale get() = pose.transformDirection(Vector2f(1f, 0f)).length() * frame.guiScale
    private val frame = Frame.capture(ctx)
    private val pose get() = ctx.pose()
    private var settingMask = false
    private var masking = false

    // transformations
    fun push() { pose.pushMatrix() }
    fun pop() { pose.popMatrix() }
    fun translate(x: Float, y: Float) { pose.translate(x, y) }
    fun scale(x: Float, y: Float) { pose.scale(x, y) }
    fun rotate(radians: Float) { pose.rotate(radians) }

    fun pushPop(block: ()-> Unit) {
        push(); try { block() } finally { pop() }
    }

    fun inWindow(block: LuminaCanvas.() -> Unit) = pushPop {
        scale(frame.windowToGui, frame.windowToGui)
        block()
    }

    fun vanilla(block: (GuiGraphicsExtractor) -> Unit) = pushPop { block(ctx) }

    // scissor stack
    fun pushScissor(x: Float, y: Float, w: Float, h: Float) {
        push()
        ctx.scissorStack.push(Rect(x, y, w, h).screenRectangle(pose))
    }

    fun popScissor() { ctx.scissorStack.pop(); pop() }

    // masking
    fun pushMask(define: () -> Unit) {
        if (masking || settingMask) error("Already masking!")
        settingMask = true
        define()
        settingMask = false
        masking = true
    }

    fun popMask() {
        masking = false
    }

    fun pushPopMask(define: () -> Unit, block: () -> Unit) {
        pushMask { define() }; block(); popMask()
    }

    // shapes
    fun rect(x: Float, y: Float, w: Float, h: Float, color: Int, tl: Float, tr: Float, br: Float, bl: Float) {
        addShape(x, y, w, h, tl, tr, br, bl, 0f, color)
    }

    fun rect(x: Float, y: Float, w: Float, h: Float, color: Int, radius: Float = 0f) {
        rect(x, y, w, h, color, radius, radius, radius, radius)
    }

    fun rect(x: Float, y: Float, w: Float, h: Float, color: Int, radius: Float, roundTop: Boolean) {
        if (roundTop) rect(x, y, w, h, color, radius, radius, 0f, 0f)
        else rect(x, y, w, h, color, 0f, 0f, radius, radius)
    }

    fun hollowRect(x: Float, y: Float, w: Float, h: Float, thickness: Float, color: Int, tl: Float, tr: Float, br: Float, bl: Float) {
        addShape(x, y, w, h, tl, tr, br, bl, thickness, color)
    }

    fun hollowRect(x: Float, y: Float, w: Float, h: Float, thickness: Float, color: Int, radius: Float = 0f) {
        hollowRect(x, y, w, h, thickness, color, radius, radius, radius, radius)
    }

    fun hollowRect(x: Float, y: Float, w: Float, h: Float, thickness: Float, color: Int, radius: Float, roundTop: Boolean) {
        if (roundTop) hollowRect(x, y, w, h, thickness, color, radius, radius, 0f, 0f)
        else hollowRect(x, y, w, h, thickness, color, 0f, 0f, radius, radius)
    }

    fun gradientRect(x: Float, y: Float, w: Float, h: Float, color1: Int, color2: Int, gradientType: GradientType, radius: Float = 0f) {
        addShape(x, y, w, h, radius, radius, radius, radius, 0f, 0, Gradient(color1, color2, gradientType))
    }

    fun hollowGradientRect(x: Float, y: Float, w: Float, h: Float, thickness: Float, color1: Int, color2: Int, gradientType: GradientType, radius: Float = 0f) {
        addShape(x, y, w, h, radius, radius, radius, radius, thickness, 0, Gradient(color1, color2, gradientType))
    }

    private fun addShape(x: Float, y: Float, w: Float, h: Float, tl: Float, tr: Float, br: Float, bl: Float, border: Float, color: Int, grad: Gradient? = null) {
        submit(ShapeEntry(x, y, w, h, tl, tr, br, bl, border, color, Matrix3x2f(pose), grad))
    }

    // textures
    fun image(image: LuminaImage, x: Float, y: Float, w: Float, h: Float, radius: Float = 0f) {
        addImage(image, x, y, w, h, radius = radius)
    }

    fun image(image: LuminaImage, x: Float, y: Float, w: Float, h: Float, color: Int) {
        addImage(image, x, y, w, h, color)
    }

    fun image(image: LuminaImage, textureWidth: Int, textureHeight: Int, subX: Int, subY: Int, subW: Int, subH: Int, x: Float, y: Float, w: Float, h: Float, radius: Float = 0f) {
        val u0 = subX.toFloat() / textureWidth; val v0 = subY.toFloat() / textureHeight
        val u1 = (subX + subW).toFloat() / textureWidth; val v1 = (subY + subH).toFloat() / textureHeight
        addImage(image, x, y, w, h, 0xFFFFFFFF.toInt(), radius, u0, v0, u1, v1)
    }

    private fun addImage(image: LuminaImage, x: Float, y: Float, w: Float, h: Float, color: Int = 0xFFFFFFFF.toInt(), radius: Float = 0f, u0: Float = 0f, v0: Float = 0f, u1: Float = 1f, v1: Float = 1f) {
        image.upload()
        submit(ImageEntry(image, x, y, w, h, u0, v0, u1, v1, radius, color, Matrix3x2f(pose)))
    }

    // text
    fun text(text: String, x: Float, y: Float, size: Float, color: Int, font: LuminaFont = inter) {
        if (text.isEmpty()) return
        val scale = rasterScale
        val px = (size * scale).roundToInt()
        if (px < 1) return
        val layout = font.layout(text, px)
        font.flush()
        submit(TextEntry(x, y, size, color, layout, scale, Matrix3x2f(pose)))
    }

    private fun submit(entry: Entry) {
        if (settingMask) return
        LuminaSubmitter.submit(ctx, frame, entry)
    }
}