package co.stellarskys.stella.api.luminav2.types

import co.stellarskys.stella.Stella
import co.stellarskys.stella.api.zenith.Zenith
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import net.minecraft.resources.Identifier

//? if > 26.1 {
 /*import com.mojang.blaze3d.GpuFormat
*///? } else {
import com.mojang.blaze3d.textures.TextureFormat
//? }


open class LuminaImage(val native: NativeImage, val filterMode: FilterMode = FilterMode.NEAREST, val borrowing: Boolean = false) {
    private var uploaded = false
    private var destroyed = false

    val width = native.width
    val height = native.height

    var texture: GpuTexture? = null
    var textureView: GpuTextureView? = null

    fun upload() {
        if (uploaded) return
        if (destroyed) throw IllegalStateException("Texture is dead, necromancy is not supported :(")

        val device = RenderSystem.getDevice()
        val usage = GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING
        val tex = device.createTexture({ "lumina_image" }, usage, /*? if > 26.1 {*/ /*GpuFormat.RGBA8_UNORM*//*?} else {*/TextureFormat.RGBA8 /*?}*/, width, height, 1, 1)

        textureView = device.createTextureView(tex)
        texture = tex

        device.createCommandEncoder().writeToTexture(tex, native)
        if(!borrowing) native.close()
        uploaded = true
    }

    fun destroy() {
        if (!uploaded) {
            if(!borrowing) native.close()
            destroyed = true
            return
        }

        texture?.close(); texture = null
        textureView?.close(); textureView = null
        uploaded = false
        destroyed = true
    }

    fun update(minY: Int, maxY: Int) {
        require(minY in 0..height && maxY in 0..height) { "bad dirty range $minY..$maxY for height $height" }
        if(maxY <= minY) return

        if (!uploaded) { upload(); return }
        if (!borrowing) throw IllegalStateException("Native image is already Closed! Construct with borrowing = true to update")

        val tex = texture ?: error("uploaded but no texture")

        val bytesPerPixel = native.format().components()
        val rowBytes = width * bytesPerPixel

        val offset = minY * rowBytes
        val length = (maxY - minY) * rowBytes
        val rows = native.pixelBytes.slice(offset, length)

        RenderSystem.getDevice().createCommandEncoder().writeToTexture(
            tex, rows,
            0, 0,
            0, minY,
            width, maxY - minY
        )
    }

    companion object {
        fun fromResource(path: String, filterMode: FilterMode = FilterMode.NEAREST): LuminaImage = fromResource(Identifier.fromNamespaceAndPath(Stella.NAMESPACE, path), filterMode)
        fun fromResource(resource: Identifier, filterMode: FilterMode = FilterMode.NEAREST): LuminaImage {
            val stream = Zenith.resourceManager.getResource(resource)
                .orElseThrow { RuntimeException("Image not found: $resource") }
                .open()

            return LuminaImage(NativeImage.read(stream), filterMode)
        }

        fun fromBytes(bytes: ByteArray, filterMode: FilterMode = FilterMode.NEAREST): LuminaImage = LuminaImage(NativeImage.read(bytes), filterMode)
    }
}