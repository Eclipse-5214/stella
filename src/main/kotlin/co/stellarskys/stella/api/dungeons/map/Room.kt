package co.stellarskys.stella.api.dungeons.map

import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.dungeons.players.DungeonPlayer
import co.stellarskys.stella.api.dungeons.utils.*
import co.stellarskys.stella.api.dungeons.utils.WorldUtils.isLoaded
import co.stellarskys.stella.api.dungeons.utils.WorldUtils.rotate
import co.stellarskys.stella.api.dungeons.utils.WorldUtils.unrotate
import co.stellarskys.stella.api.handlers.Chronos
import co.stellarskys.stella.api.orbit.Orbit
import co.stellarskys.stella.events.EventBus
import co.stellarskys.stella.events.core.DungeonEvent
import net.minecraft.core.BlockPos
import net.minecraft.core.Vec3i
import net.minecraft.world.level.block.Blocks
import kotlin.properties.Delegates

class Room(
    initialComponent: RoomTile,
    var height: Int? = null
) {
    private val seenTiles = mutableListOf<RoomTile>()
    private val scanned = HashSet<RoomTile>()
    private var lastUpdatedSize = 0
    private val rot get() = rotation ?: 0
    private val cx get() = corner?.x ?: 0
    private val cz get() = corner?.z ?: 0

    val tiles: List<RoomTile> field = mutableListOf<RoomTile>()
    val visibleTiles: List<RoomTile> get() = if (explored) tiles else seenTiles
    val predictedTypes = mutableListOf<RoomType>()
    var known1x1 = false

    var roomData: RoomMetadata? = null
    var explored = false
    val players: MutableSet<DungeonPlayer> = mutableSetOf()
    var checkmark by Delegates.observable(Checkmark.UNDISCOVERED) { _, oldValue, newValue ->
        if (oldValue == newValue || name == "Unknown") return@observable
        val roomPlayers = players.toList()

        EventBus.post(DungeonEvent.Room.StateChange(this, oldValue, newValue, roomPlayers))
        if (newValue == Checkmark.WHITE) EventBus.post(DungeonEvent.Room.Cleared(this))
        if (newValue == Checkmark.GREEN) EventBus.post(DungeonEvent.Room.FullCleared(this))
    }

    var name: String? = null
    var corner: BlockPos? = null
    var rotation: Int? = null
    var type: RoomType = RoomType.UNKNOWN
    var shape: RoomShape = RoomShape.UNKNOWN
    var id: Int = -1

    var secrets: Int = 0
    var secretsFound: Int = 0
    var crypts: Int = 0

    var clearTime = Chronos.zero

    val isVisible get() = explored || checkmark == Checkmark.UNEXPLORED
    val shouldPredict get() = known1x1 && predictedTypes.isNotEmpty() && checkmark == Checkmark.UNEXPLORED

    init {
        tiles += initialComponent
        update()
    }

    fun scan() = apply {
        if (roomData != null) return@apply
        for (tile in tiles) {
            val x = tile.worldX
            val z = tile.worldZ
            if (!tile.isLoaded() || !scanned.add(tile)) continue
            if (height == null) height = WorldUtils.getHighestY(x, z)
            RoomRegistry.getByCore(WorldUtils.getCore(x, z))?.let {
                loadFromData(it)
                return@apply
            }
        }
    }

    fun addSeen(tile: RoomTile) {
        if (tile in seenTiles) return
        seenTiles.add(tile)
    }

    fun claim(tile: RoomTile, update: Boolean = true) {
        if (tile !in tiles) tiles += tile
        Dungeon.claimRoom(tile, this)
        if(update) update()
    }

    fun consume(other: Room) {
        for (tile in other.tiles) claim(tile, false)
        update()
    }

    fun loadFromMapColor(color: Byte): Room {
        type = RoomType.fromByte(color.toInt())
        when (type) {
            RoomType.BLOOD -> RoomRegistry.getAll().find { it.name == "Blood" }?.let { loadFromData(it) }
            RoomType.ENTRANCE -> RoomRegistry.getAll().find { it.name == "Entrance" }?.let { loadFromData(it) }
            else -> {}
        }
        return this
    }

    fun check() {
        if (rotation != null) return
        findRotation()
    }

    fun getRoomCoord(pos: BlockPos) = pos.subtract(Vec3i(cx, 0,cz)).rotate(rot)
    fun getRealCoord(local: BlockPos) = local.unrotate(rot).offset(Vec3i(cx, 0, cz))

    private fun update() {
        if (tiles.size == lastUpdatedSize) return
        tiles.sortWith(compareBy({ it.x }, { it.z }))

        scan()
        shape = RoomShape.from(tiles)
        corner = null
        rotation = null
    }

    private fun loadFromData(data: RoomMetadata) {
        roomData = data
        name = data.name
        id = data.roomID
        type = RoomType.fromString(data.type)
        secrets = data.secrets; crypts = data.crypts
        if (type == RoomType.ENTRANCE) {
            explored = true
            checkmark = Checkmark.NONE
        }
    }

    private fun findRotation() {
        val h = height ?: return
        if (rotation != null || (shape == RoomShape.ONE_BY_FOUR && tiles.size < 4)) return

        if (type == RoomType.FAIRY) {
            rotation = 0
            val tile = tiles.first()
            corner = BlockPos(tile.worldX - HALF, h, tile.worldZ - HALF)
            return
        }

        val minX = tiles.minOf { it.x }
        val maxX = tiles.maxOf { it.x }
        val minZ = tiles.minOf { it.z }
        val maxZ = tiles.maxOf { it.z }

        for(tile in tiles) {
            offset.indices.firstOrNull { i ->
                val isX = if (i == 0 || i == 3) tile.x == minX else tile.x == maxX
                val isZ = if (i == 0 || i == 1) tile.z == minZ else tile.z == maxZ
                if (!isX || !isZ) return@firstOrNull false
                val nx = tile.worldX + offset[i].first
                val nz = tile.worldZ + offset[i].second
                WorldUtils.isChunkLoaded(nx, nz) && Orbit.getBlockStateAt(nx, h, nz)?.`is`(Blocks.DYED_TERRACOTTA.blue) == true
            }?.let { i ->
                rotation = i * 90
                corner = BlockPos(tile.worldX + offset[i].first, h, tile.worldZ + offset[i].second)
                return
            }
        }
    }

    companion object {
        private const val HALF = RoomTile.ROOM_SIZE / 2
        private val offset = arrayOf(Pair(-HALF, -HALF), Pair(HALF, -HALF), Pair(HALF, HALF), Pair(-HALF, HALF))
    }
}