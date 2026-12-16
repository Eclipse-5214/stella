package co.stellarskys.stella.api.dungeons.map.tiles

@JvmInline
value class TileSet(val bits: Long) {
    val done get() = bits == 0L
    val size get() = bits.countOneBits()

    fun isPending(index: Int): Boolean = (bits and (1L shl index)) != 0L
    fun remove(index: Int): TileSet = TileSet(bits and (1L shl index).inv())

    operator fun minus(index: Int): TileSet = remove(index)
    operator fun contains(index: Int): Boolean = isPending(index)

    inline fun forEach(action: (Int) -> Unit) {
        var remaining = bits
        while (remaining != 0L) {
            val index = remaining.countTrailingZeroBits()
            remaining = remaining and (remaining - 1)
            action(index)
        }
    }

    companion object {
        infix fun of(size: Int): TileSet {
            require(size in 0..63) { "Too big: Set must be 63 or smaller in size" }
            return TileSet((1L shl size) - 1)
        }
    }
}