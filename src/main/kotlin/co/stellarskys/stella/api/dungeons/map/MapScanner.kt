package co.stellarskys.stella.api.dungeons.map

import co.stellarskys.stella.Stella
import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.dungeons.map.tiles.DoorTile
import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.dungeons.players.PlayerManager
import co.stellarskys.stella.api.dungeons.utils.*
import co.stellarskys.stella.api.dungeons.utils.MapUtils.mapX
import co.stellarskys.stella.api.dungeons.utils.MapUtils.mapZ
import co.stellarskys.stella.api.dungeons.utils.MapUtils.yaw
import co.stellarskys.stella.api.handlers.Chronos
import co.stellarskys.stella.mixins.accessors.AccessorMapState
import co.stellarskys.stella.utils.Utils
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes
import net.minecraft.world.level.saveddata.maps.MapItemSavedData
import kotlin.time.Duration

object MapScanner {
    data class RoomClearInfo(val time: Duration, val room: Room, val solo: Boolean)

    fun scan(state: MapItemSavedData) {
        val colors = state.colors
        for (i in 0 until 36) {
            val tile = RoomTile(i)
            val idx = pixel(tile.gridX, tile.gridZ) ?: continue
            val center = colors.getOrNull(idx - 1) ?: continue
            val rcolor = colors.getOrNull(idx + 5 + 128 * 4) ?: continue
            if (rcolor == 0.toByte()) continue
            handleRoom(tile, center, rcolor)
        }

        for (i in 0 until 60) {
            val tile = DoorTile(i)
            val idx = pixel(tile.gridX, tile.gridZ) ?: continue
            val center = colors.getOrNull(idx - 1) ?: continue
            if (center == 0.toByte()) continue
            if (isDoorPattern(colors, idx)) handleDoor(tile, center) else handleLink(tile)
        }
    }

    fun updatePlayers(state: MapItemSavedData) {
        val decorations = (state as AccessorMapState).decorations
        val others = PlayerManager.players.drop(1).filter { it?.alive == true }
        var next = 0
        for ([key, deco] in decorations) {
            val dPlayer = if (deco.type.value() == MapDecorationTypes.FRAME.value()) PlayerManager.players[0]
            else others.getOrNull(next++)
            if (dPlayer == null) { Stella.LOGGER.error("[Dungeon Map] Player not found for map decoration $key"); continue }
            if (dPlayer.inRender) continue
            val realX = mapToWorld(deco.mapX, MapUtils.mapCorner.first)
            val realZ = mapToWorld(deco.mapZ, MapUtils.mapCorner.second)
            dPlayer.moveTo(realX, realZ, deco.yaw)
        }
    }

    private fun handleRoom(tile: RoomTile, center: Byte, rcolor: Byte) {
        val room = Dungeon.getOrCreateRoom(tile)
        if (room.type == RoomType.UNKNOWN) room.loadFromMapColor(rcolor)

        if (center == 119.toByte() || rcolor == 85.toByte()) {
            room.explored = false
            room.checkmark = Checkmark.UNEXPLORED
            room.addSeen(tile)
            if (!room.known1x1) room.known1x1 = Prediction.check1x1(room)
            Prediction.predictRoomType(room)
            return
        }

        updateRoomCheckmark(room, center, rcolor)
        room.explored = true
        if (!room.known1x1) room.known1x1 = Prediction.check1x1(room)
    }

    private fun handleDoor(tile: DoorTile, center: Byte) {
        val door = Dungeon.doorAt(tile)

        val type = when (center.toInt()) {
            119 -> DoorType.WITHER
            18 -> DoorType.BLOOD
            else -> DoorType.NORMAL
        }

        if (door == null) {
            val newDoor = Door(tile).apply {
                setType(type)
                setState(DoorState.DISCOVERED)
            }
            Dungeon.addDoor(newDoor)
        } else {
            door.setState(DoorState.DISCOVERED)
            door.setOpen(center.toInt() !in setOf(119, 18))
        }
    }

    private fun handleLink(tile: DoorTile) {
        val [aTile, bTile] = tile.rooms
        val a = Dungeon.roomAt(aTile)
        val b = Dungeon.roomAt(bTile)

        when {
            a == null && b == null -> return
            a == b -> return
            a != null && b == null -> a.claim(bTile)
            b != null && a == null -> b.claim(aTile)
            a != null && b != null -> {
                if(a.type == RoomType.ENTRANCE || b.type == RoomType.ENTRANCE) return
                a.consume(b)
            }
        }
    }

    private fun updateRoomCheckmark(room: Room, center: Byte, rcolor: Byte) {
        var check: Checkmark? = null
        when {
            center == 30.toByte() && rcolor != 30.toByte() -> {
                if (room.checkmark != Checkmark.GREEN) roomCleared(room, Checkmark.GREEN)
                check = Checkmark.GREEN
            }
            center == 34.toByte() -> {
                if (room.checkmark != Checkmark.WHITE) roomCleared(room, Checkmark.WHITE)
                check = Checkmark.WHITE
            }
            rcolor == 18.toByte() && Dungeon.bloodDone -> {
                if (room.checkmark != Checkmark.WHITE) roomCleared(room, Checkmark.WHITE)
                check = Checkmark.WHITE
            }
            center == 18.toByte() && rcolor != 18.toByte() -> check = Checkmark.FAILED
            room.checkmark == Checkmark.UNEXPLORED -> {
                check = Checkmark.NONE
                room.clearTime = Chronos.now
            }
        }
        check?.let { room.checkmark = it }
    }

    private fun roomCleared(room: Room, check: Checkmark) {
        val players = room.players
        val isGreen = check == Checkmark.GREEN
        val roomKey = room.name ?: "unknown"
        if (room.clearTime == Chronos.zero) room.clearTime = Chronos.now

        players.forEach { player ->
            val alreadyCleared = player.getWhiteChecks().containsKey(roomKey) || player.getGreenChecks().containsKey(roomKey)
            val solo = players.size == 1

            if (!alreadyCleared) {
                if (solo) player.minRooms++
                player.maxRooms++
            }

            val checkmark = if (isGreen) Checkmark.GREEN else Checkmark.WHITE
            val clearedMap = player.clearedRooms[checkmark]
            clearedMap?.putIfAbsent(room.name ?: "unknown", RoomClearInfo(room.clearTime.since, room, solo))
        }
    }

    private fun pixel(gridX: Int, gridZ: Int): Int? {
        val px = MapUtils.mapCorner.first + MapUtils.mapRoomSize / 2 + gridX * (MapUtils.mapGapSize / 2)
        val pz = MapUtils.mapCorner.second + MapUtils.mapRoomSize / 2 + 1 + gridZ * (MapUtils.mapGapSize / 2)
        if (px >= 118 || pz >= 118) return null
        return px + pz * 128
    }

    private fun isDoorPattern(colors: ByteArray, idx: Int): Boolean {
        fun empty(i: Int) = (colors.getOrNull(i) ?: 0) == 0.toByte()
        return (empty(idx - 128 - 4) && empty(idx - 128 + 4)) || (empty(idx - 128 * 5) && empty(idx + 128 * 3))
    }

    private fun mapToWorld(m: Int, corner: Int): Double {
        val mapWidth = MapUtils.mapRoomSize * 6 + 20
        return Utils.mapRange(
            m.toDouble(),
            corner.toDouble(), (corner + mapWidth).toDouble(),
            RoomTile.ORIGIN.toDouble(), RoomTile.END.toDouble()
        )
    }
}