package co.stellarskys.stella.api.lumina.gui

import co.stellarskys.stella.api.lumina.mesh.QuadMesh
import co.stellarskys.stella.api.lumina.mesh.ShapeMesh
import co.stellarskys.stella.api.lumina.primitives.*
import co.stellarskys.stella.api.lumina.types.LuminaTexture
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup

object LuminaSubmitter {
    fun submit(context: GuiGraphicsExtractor, frame: Frame, entry: Entry) {
        val scissor = context.scissorStack.peek()
        val bounds = bounds(frame, entry, scissor) ?: return

        when (entry) {
            is ShapeEntry -> {
                LuminaElementState(LuminaPipelines.SHAPE, TextureSetup.noTexture(), scissor, bounds, entry.clips) {
                    ShapeMesh.drawShape(it, entry, frame.guiScale)
                }.submit(context)
            }
            is ImageEntry -> {
                val texture = entry.image.textureSetup() ?: return
                LuminaElementState(LuminaPipelines.TEXTURE, texture, scissor, bounds, entry.clips) {
                    QuadMesh.drawImage(it, entry)
                }.submit(context)
            }
            is TextEntry -> {
                for (page in entry.layout.glyphs.keys) {
                    val texture = page.image.textureSetup() ?: continue
                    LuminaElementState(LuminaPipelines.TEXTURE, texture, scissor, bounds, entry.clips) {
                        QuadMesh.drawText(it, entry, page, frame.guiScale)
                    }.submit(context)
                }
            }
        }
    }

    private fun bounds(frame: Frame, entry: Entry, scissor: ScreenRectangle?): ScreenRectangle? {
        val rect = entry.box.screenRectangle(entry.transform, 1)
        val visible = rect.intersection(frame.screen)?.let{ if (scissor == null) it else scissor.intersection(it) }
        return visible?.takeIf { it.width() > 0 && it.height() > 0 }
    }

    private fun LuminaTexture.textureSetup(): TextureSetup? {
        val view = textureView ?: return null
        return TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(filterMode))
    }
}