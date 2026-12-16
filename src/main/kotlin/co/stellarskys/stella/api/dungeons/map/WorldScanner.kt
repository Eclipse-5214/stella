package co.stellarskys.stella.api.dungeons.map

import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.dungeons.map.tiles.DoorTile
import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.dungeons.map.tiles.TileSet
import co.stellarskys.stella.api.dungeons.utils.RoomType
import co.stellarskys.stella.api.dungeons.utils.WorldUtils
import co.stellarskys.stella.api.dungeons.utils.WorldUtils.isBobby
import co.stellarskys.stella.api.dungeons.utils.WorldUtils.isLoaded
import co.stellarskys.stella.api.orbit.Orbit
import co.stellarskys.stella.events.EventBus
import co.stellarskys.stella.events.core.ChunkEvent
import co.stellarskys.stella.events.core.LocationEvent
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

object WorldScanner {
    private var pendingRooms = TileSet of 36
    private var pendingDoors = TileSet of 60
    private var pendingLinks = TileSet of 60

    fun init() {
        EventBus.on<ChunkEvent.Load>(SkyBlockIsland.THE_CATACOMBS) { event ->
            if (Dungeon.inBoss) return@on
            if (event.chunk.isBobby()) return@on
            val pos = event.chunk.pos
            sweep(pos.x, pos.z)
        }

        EventBus.on<LocationEvent.DungeonFloorChange> { event ->
            if (event.new == null) return@on
            scan()
        }
    }

    fun reset() {
        pendingRooms = TileSet of 36
        pendingDoors = TileSet of 60
        pendingLinks = TileSet of 60
    }

    private fun sweep(chunkX: Int, chunkZ: Int) {
        pendingRooms = pendingRooms.checkRooms ({it.chunkX == chunkX && it.chunkZ == chunkZ}) { addRoom(it) }
        pendingDoors = pendingDoors.checkDoors ({it.chunkX == chunkX && it.chunkZ == chunkZ}) { addDoor(it) }
        checkLinks()
    }

    private fun scan() {
        pendingRooms = pendingRooms.checkRooms ({ it.isLoaded() }) { addRoom(it) }
        pendingDoors = pendingDoors.checkDoors ({ it.isLoaded() }) { addDoor(it) }
        checkLinks()
    }

    private fun addDoor(tile: DoorTile) {
        val roof = WorldUtils.getHighestY(tile.worldX, tile.worldZ) ?: return
        if (roof >= 85 || Dungeon.doorAt(tile) != null) return
        Dungeon.addDoor(Door(tile))
    }

    private fun addRoom(tile: RoomTile) {
        val roofHeight = WorldUtils.getHighestY(tile.worldX, tile.worldZ) ?: return
        val room = Dungeon.getOrCreateRoom(tile)
        if (room.height == null) room.height = roofHeight
        room.scan()
    }

    private fun checkLinks() {
        pendingLinks.forEach { idx ->
            val tile = DoorTile(idx)
            val [aTile, bTile] = tile.rooms
            if (aTile.index in pendingRooms || bTile.index in pendingRooms) return@forEach
            if (!tile.isLoaded()) return@forEach
            pendingLinks -= idx
            checkLink(aTile, bTile, tile)
        }
    }

    private fun checkLink(aTile: RoomTile, bTile: RoomTile, tile: DoorTile) {
        val a = Dungeon.roomAt(aTile) ?: return
        val b = Dungeon.roomAt(bTile) ?: return
        if (a == b) return
        if (a.type == RoomType.ENTRANCE || b.type == RoomType.ENTRANCE) return
        val y = a.height ?: return
        val blockBelow = Orbit.getBlockStateAt(tile.worldX, y, tile.worldZ)
        val blockAbove = Orbit.getBlockStateAt(tile.worldX, y + 1, tile.worldZ)
        if (blockBelow?.isAir == true || blockAbove?.isAir == false) return
        a.consume(b)
    }

    private inline fun TileSet.checkRooms(condition: (RoomTile) -> Boolean, handle: (RoomTile) -> Unit): TileSet {
        var left = this
        forEach { idx -> val tile = RoomTile(idx); if (condition(tile)) { left -= idx; handle(tile) } }
        return left
    }

    private inline fun TileSet.checkDoors(condition: (DoorTile) -> Boolean, handle: (DoorTile) -> Unit): TileSet {
        var left = this
        forEach { idx -> val tile = DoorTile(idx); if (condition(tile)) { left -= idx; handle(tile) } }
        return left
    }
}