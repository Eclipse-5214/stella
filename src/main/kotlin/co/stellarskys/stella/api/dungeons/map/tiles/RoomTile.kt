package co.stellarskys.stella.api.dungeons.map.tiles

@JvmInline
value class RoomTile(val index: Int) {
    val x get() = index % 6
    val z get() = index / 6
    val gridX get() = x * 2
    val gridZ get() = z * 2
    val worldX get() = ORIGIN + ROOM_SIZE / 2 + x * (ROOM_SIZE + 1)
    val worldZ get() = ORIGIN + ROOM_SIZE / 2 + z * (ROOM_SIZE + 1)
    val chunkX get() = worldX shr 4
    val chunkZ get() = worldZ shr 4

    companion object {
        const val ORIGIN = -200
        const val ROOM_SIZE = 31
        const val END = ORIGIN + 5 * (ROOM_SIZE + 1) + ROOM_SIZE - 1

        fun at(x: Int, z: Int): RoomTile? = if (x in 0 until 6 && z in 0 until 6) RoomTile(z * 6 + x) else null
        fun fromWorld(wx: Int, wz: Int): RoomTile? = at((wx - ORIGIN).floorDiv(ROOM_SIZE + 1), (wz - ORIGIN).floorDiv(ROOM_SIZE + 1))
    }
}