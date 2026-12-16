package co.stellarskys.stella.api.dungeons.map.tiles

@JvmInline
value class DoorTile(val index: Int) {
    private val tile get() = index * 2 + 1

    val gridX get() = tile % GRID_SIZE
    val gridZ get() = tile / GRID_SIZE
    val isVertical get() = gridZ % 2 == 1
    val worldX get() = RoomTile.ORIGIN + RoomTile.ROOM_SIZE / 2 + gridX * ((RoomTile.ROOM_SIZE + 1) / 2)
    val worldZ get() = RoomTile.ORIGIN + RoomTile.ROOM_SIZE / 2 + gridZ * ((RoomTile.ROOM_SIZE + 1) / 2)
    val worldY get() = 69
    val chunkX get() = worldX shr 4
    val chunkZ get() = worldZ shr 4

    val rooms: Pair<RoomTile, RoomTile> get() = if (isVertical) {
        RoomTile.at(gridX / 2, gridZ / 2)!! to RoomTile.at(gridX / 2, gridZ / 2 + 1)!!
    } else {
        RoomTile.at(gridX / 2, gridZ / 2)!! to RoomTile.at(gridX / 2 + 1, gridZ / 2)!!
    }

    companion object {
        const val GRID_SIZE = 11

        fun at(gridX: Int, gridZ: Int): DoorTile? {
            if ((gridX + gridZ) % 2 == 0) return null
            if (gridX !in 0 until GRID_SIZE || gridZ !in 0 until GRID_SIZE) return null
            return DoorTile((gridZ * GRID_SIZE + gridX) / 2)
        }
    }
}