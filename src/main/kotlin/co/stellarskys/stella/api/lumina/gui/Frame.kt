package co.stellarskys.stella.api.lumina.gui

import co.stellarskys.stella.api.lumina.primitives.Rect
import co.stellarskys.stella.api.zenith.Zenith
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import org.joml.Matrix3x2fc
import org.joml.Vector2f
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
    val corners = listOf(Vector2f(x, y), Vector2f(x + w, y), Vector2f(x + w, y + h), Vector2f(x, y + h)).map { pose.transformPosition(it) }
    val x1 = floor(corners.minOf { it.x }).toInt() - pad
    val y1 = floor(corners.minOf { it.y }).toInt() - pad
    val x2 = ceil(corners.maxOf { it.x }).toInt() + pad
    val y2 = ceil(corners.maxOf { it.y }).toInt() + pad
    return ScreenRectangle(x1, y1, x2 - x1, y2 - y1)
}