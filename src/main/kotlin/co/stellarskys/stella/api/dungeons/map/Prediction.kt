package co.stellarskys.stella.api.dungeons.map

import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.dungeons.score.DungeonScore
import co.stellarskys.stella.api.dungeons.utils.Checkmark
import co.stellarskys.stella.api.dungeons.utils.RoomType
import net.minecraft.core.Direction

object Prediction {
    private val floorNum get() = Dungeon.floorNumber ?: 1

    private val maxCol: Int get() = when(floorNum) {
        0, 1 -> 3
        2, 3, 4, 5, 6 -> 4
        else -> 5
    }

    private val maxRow: Int get() = when(floorNum) {
        0 -> 3
        1, 2, 3, 4 -> 4
        else -> 5
    }

    fun predictRoomType(room: Room): Room {
        if (!room.known1x1) return room
        room.predictedTypes.clear()
        if (Dungeon.puzzles.count { it.explored } < DungeonScore.puzzleCount) room.predictedTypes.add(RoomType.PUZZLE)
        if (Dungeon.exploredRooms.none { it.type == RoomType.YELLOW }) room.predictedTypes.add(RoomType.YELLOW)
        if (Dungeon.exploredRooms.none { it.type == RoomType.TRAP } && floorNum >= 3) room.predictedTypes.add(RoomType.TRAP)
        return room
    }

    fun check1x1(room: Room): Boolean {
        if (room.type in RoomType.unguessable) return false
        if (room.tiles.size != 1) return false
        val tile = room.tiles[0]

        val col = maxCol
        val row = maxRow

        for (dir in Direction.Plane.HORIZONTAL) {
            val nTile = RoomTile.at(tile.x + dir.stepX, tile.z  + dir.stepZ) ?: continue
            if (nTile.x !in 0..col || nTile.z !in 0..row) continue
            val neighbor = Dungeon.roomAt(nTile) ?: return false
            if (neighbor.checkmark == Checkmark.UNDISCOVERED) return false
            if (neighbor.checkmark == Checkmark.UNEXPLORED && nTile !in neighbor.visibleTiles) return false
        }
        return true
    }
}