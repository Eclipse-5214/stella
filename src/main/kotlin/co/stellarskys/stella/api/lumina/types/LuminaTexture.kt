package co.stellarskys.stella.api.lumina.types

import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuTextureView

interface LuminaTexture {
    val textureView: GpuTextureView?
    val filterMode: FilterMode
    fun upload() {}
    fun destroy() {}

    class Borrowed(override val filterMode: FilterMode = FilterMode.NEAREST, private val source: () -> GpuTextureView?) : LuminaTexture {
        override val textureView get() = source()
    }
}