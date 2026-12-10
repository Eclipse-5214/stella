package co.stellarskys.stella.api.lumina.gui

import co.stellarskys.stella.api.lumina.primitives.Rect
import co.stellarskys.stella.api.zenith.Zenith
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import org.joml.Matrix3x2fc
import kotlin.math.ceil
import kotlin.math.floor

data class Frame(val guiScale: Float, val windowToGui: Float, val screen: ScreenRectangle) {
    companion object {
        fun capture(ctx: GuiGraphicsExtractor): Frame {
            val fbw = Zenith.Res.viewportWidth.toFloat()
            val ww = Zenith.Res.windowWidth.toFloat()
            val guiScale = Zenith.window.guiScale.toFloat()
            val windowToGui =  if (ww == 0f) 1f else fbw / (ww * guiScale)
            val screen = ScreenRectangle(0, 0, ctx.guiWidth(), ctx.guiHeight())
            return Frame(guiScale, windowToGui, screen)
        }
    }
}

internal fun Rect.screenRectangle(pose: Matrix3x2fc, pad: Int = 0): ScreenRectangle {
    val [bx0, by0, bx1, by1] = bounds(pose)
    val x0 = floor(bx0).toInt() - pad; val y0 = floor(by0).toInt() - pad
    val x1 = ceil(bx1).toInt() + pad; val y1 = ceil(by1).toInt() + pad
    return ScreenRectangle(x0, y0, x1 - x0, y1 - y0)
}