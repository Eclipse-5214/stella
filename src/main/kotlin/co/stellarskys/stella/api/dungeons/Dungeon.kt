package co.stellarskys.stella.api.dungeons

import co.stellarskys.stella.annotations.Module
import co.stellarskys.stella.api.dungeons.map.Door
import co.stellarskys.stella.api.dungeons.map.Room
import co.stellarskys.stella.api.dungeons.map.WorldScanner
import co.stellarskys.stella.api.dungeons.map.tiles.DoorTile
import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.dungeons.players.PlayerManager
import co.stellarskys.stella.api.dungeons.score.DungeonScore
import co.stellarskys.stella.api.dungeons.utils.MapUtils
import co.stellarskys.stella.api.dungeons.utils.Phases
import co.stellarskys.stella.api.dungeons.utils.RoomRegistry
import co.stellarskys.stella.api.dungeons.utils.RoomType
import co.stellarskys.stella.api.zenith.player
import co.stellarskys.stella.api.zenith.world
import co.stellarskys.stella.events.EventBus
import co.stellarskys.stella.events.core.*
import co.stellarskys.stella.utils.config
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket
import net.minecraft.world.entity.ambient.Bat
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.SkullBlockEntity
import tech.thatgravyboat.skyblockapi.api.area.dungeon.DungeonAPI
import tech.thatgravyboat.skyblockapi.api.area.dungeon.DungeonFloor
import tech.thatgravyboat.skyblockapi.api.data.MayorPerks
import tech.thatgravyboat.skyblockapi.api.location.LocationAPI
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland
import tech.thatgravyboat.skyblockapi.utils.text.TextProperties.stripped
import java.awt.Color

@Module
object Dungeon {
    private const val RED_SKULL_ID = "fed95410-aba1-39df-9b95-1d4f361eb66e"
    private const val WITHER_ESSENCE_ID = "2865274b-3097-394e-8149-ec629c72d850"

    // Regex patterns for chat parsing
    private val WATCHER_PATTERN = Regex("""\[BOSS] The Watcher: That will be enough for now\.""")
    private val DUNGEON_START_PATTERN = "[NPC] Mort: Good luck."
    private val DUNGEON_COMPLETE_PATTERN = Regex("""^\s*(Master Mode)?\s?(?:The)? Catacombs - (Entrance|Floor .{1,3})$""")
    private val ROOM_SECRETS_PATTERN = Regex("""\b([0-9]|10)/([0-9]|10)\s+Secrets\b""")

    // Room and door data

    private val rooms = Array<Room?>(36) { null }
    private val doors = Array<Door?>(60) { null }
    val uniqueRooms get() = rooms.filterNotNull().distinct()
    val uniqueDoors get() = doors.filterNotNull()
    val puzzles: List<Room> get() = uniqueRooms.filter { it.type == RoomType.PUZZLE }
    val exploredRooms: List<Room> get() = uniqueRooms.filter { it.explored }

    // Dungeon state
    var bloodClear = false
    var bloodDone = false
    var complete = false
    var currentRoom: Room? = null
    var lastTile: RoomTile? = null
    var holdingLeaps = false

    // Floor info
    val floor: DungeonFloor? get() = DungeonAPI.dungeonFloor
    val floorNumber: Int? get() = floor?.floorNumber
    val inBoss: Boolean get() = DungeonAPI.inBoss
    val inDungeon: Boolean get() = LocationAPI.island == SkyBlockIsland.THE_CATACOMBS
    var hasStarted: Boolean = false

    // Shortcuts
    val players get() = PlayerManager.players.filterNotNull()
    val score get() = DungeonScore.score

    // Class Colors
    val healerColor by config.property<Color>("healerColor")
    val mageColor by config.property<Color>("mageColor")
    val berzColor by config.property<Color>("berzColor")
    val archerColor by config.property<Color>("archerColor")
    val tankColor by config.property<Color>("tankColor")

    // Secret Items
    private val secretItems = setOf(
        "Architect's First Draft",
        "Candycomb",
        "Decoy",
        "Defuse Kit",
        "Dungeon Chest Key",
        "Healing VIII Splash Potion",
        "Inflatable Jerry",
        "Revive Stone",
        "Secret Dye",
        "Spirit Leap",
        "Training Weights",
        "Trap",
        "Treasure Talisman"
    )

    private val xpTable = doubleArrayOf(
        50.0, 75.0, 110.0, 160.0, 230.0, 330.0, 470.0, 670.0, 950.0, 1340.0,
        1890.0, 2665.0, 3760.0, 5260.0, 7380.0, 10300.0, 14400.0, 20000.0,
        27600.0, 38000.0, 52500.0, 71500.0, 97000.0, 132000.0, 180000.0,
        243000.0, 328000.0, 445000.0, 600000.0, 800000.0, 1065000.0,
        1410000.0, 1900000.0, 2500000.0, 3300000.0, 4300000.0, 5600000.0,
        7200000.0, 9200000.0, 12000000.0, 15000000.0, 19000000.0,
        24000000.0, 30000000.0, 38000000.0, 48000000.0, 60000000.0,
        75000000.0, 93000000.0, 116250000.0
    )

    /** Initializes all dungeon systems and event listeners */
    init {
        EventBus.on<LocationEvent.AreaChange>(SkyBlockIsland.THE_CATACOMBS) {
            floor?.let { EventBus.post(DungeonEvent.Enter(it)) }
        }

        EventBus.on<LocationEvent.IslandChange> { reset() }

        EventBus.on<ChatEvent.Receive>(SkyBlockIsland.THE_CATACOMBS) { event ->
            val msg = event.stripped
            if (msg == DUNGEON_START_PATTERN) floor?.let {
                hasStarted = true
                EventBus.post(DungeonEvent.Start(it))
            }
            if (WATCHER_PATTERN.containsMatchIn(msg)) bloodDone = true
            if (DUNGEON_COMPLETE_PATTERN.containsMatchIn(msg)) {
                complete = true
                floor?.let { EventBus.post(DungeonEvent.End(it)) }
            }
        }

        EventBus.on<ChatEvent.ActionBar>(SkyBlockIsland.THE_CATACOMBS) { event ->
            val room = currentRoom ?: return@on
            event matches ROOM_SECRETS_PATTERN run {
                val [found, total] = it.destructured
                val secrets = found.toInt()
                val max = total.toInt()
                if (secrets != room.secretsFound) room.secretsFound = secrets
                if (max != room.secrets) room.secrets = max
            }
        }

        EventBus.on<PacketEvent.Received>(SkyBlockIsland.THE_CATACOMBS) { event ->
            if (event.packet !is ClientboundTakeItemEntityPacket) return@on
            val world = world ?: return@on
            val entity = world.getEntity(event.packet.itemId) as? ItemEntity ?: return@on
            val name = entity.item.displayName.stripped.drop(1).dropLast(1)
            if (secretItems.contains(name)) EventBus.post(DungeonEvent.Secrets.Item(event.packet.itemId, entity))
        }

        EventBus.on<PacketEvent.Sent>(SkyBlockIsland.THE_CATACOMBS) { event ->
            if (event.packet !is ServerboundUseItemOnPacket) return@on
            val pos = event.packet.hitResult.blockPos
            val world = world ?: return@on
            val blockState = world.getBlockState(pos)

            when (blockState.block) {
                Blocks.CHEST, Blocks.TRAPPED_CHEST -> EventBus.post(DungeonEvent.Secrets.Chest(blockState, pos))
                Blocks.LEVER -> EventBus.post(DungeonEvent.Secrets.Misc(DungeonEvent.Secrets.Type.LEVER, pos))
                else -> {
                    val entity = world.getBlockEntity(pos) ?: return@on
                    if (entity is SkullBlockEntity) {
                        val id = entity.ownerProfile?.partialProfile()?.id?.toString() ?: return@on
                        when (id) {
                            WITHER_ESSENCE_ID -> EventBus.post(DungeonEvent.Secrets.Essence(entity, pos))
                            RED_SKULL_ID -> EventBus.post(DungeonEvent.Secrets.Misc(DungeonEvent.Secrets.Type.RED_SKULL, pos))
                        }
                    }
                }
            }
        }

        EventBus.on<TickEvent.Client>(SkyBlockIsland.THE_CATACOMBS) {
            updateHeldItem()
            if (inBoss) return@on
            uniqueRooms.forEach { it.check() }
            uniqueDoors.forEach { it.check() }

            val player = player ?: return@on
            val tile = RoomTile.fromWorld(player.blockX, player.blockZ) ?: return@on
            val prevRoom = roomAt(lastTile)
            val currRoom = roomAt(tile)
            currentRoom = currRoom
            lastTile = tile

            if (prevRoom == null || currRoom == null || prevRoom == currRoom) return@on
            EventBus.post(DungeonEvent.Room.Change(prevRoom, currRoom))
        }

        EventBus.on<EntityEvent.Death>(SkyBlockIsland.THE_CATACOMBS) { event ->
            val entity = event.entity
            if (entity !is Bat) return@on
            if (entity.maxHealth != if(MayorPerks.DOUBLE_MOBS_HP.active) 200f else 100f) return@on
            val pos = entity.blockPosition()
            EventBus.post(DungeonEvent.Secrets.Bat(pos, entity))
        }

        RoomRegistry.loadFromRemote()
        WorldScanner.init()
        PlayerManager.init()
        DungeonScore.init()
        MapUtils.init()
        Phases.init()
    }

    /** Clears all dungeon state */
    fun reset() {
        rooms.fill(null)
        doors.fill(null)
        currentRoom = null
        lastTile = null
        bloodClear = false
        bloodDone = false
        complete = false
        hasStarted = false
        holdingLeaps = false
        WorldScanner.reset()
        PlayerManager.reset()
        DungeonScore.reset()
        MapUtils.reset()
        Phases.reset()
    }

    fun roomAt(tile: RoomTile?) = tile?.index?.let { rooms[it] }
    fun doorAt(tile: DoorTile?) = tile?.index?.let { doors[it] }

    fun getOrCreateRoom(tile: RoomTile) = rooms[tile.index] ?: Room(tile).also { rooms[tile.index] = it }
    fun claimRoom(tile: RoomTile, room: Room) { rooms[tile.index] = room }
    fun addDoor(door: Door) { doors[door.tile.index] = door}

    fun calculateDungeonLevel(xp: Double): Double {
        if (xp <= 0) return 0.0
        var r = xp
        for (i in xpTable.indices) {
            if (r < xpTable[i]) return i + (r / xpTable[i])
            r -= xpTable[i]
        }
        return 50.0 + (r / 200_000_000.0)
    }

    private fun updateHeldItem() {
        val item = player?.mainHandItem ?: return
        holdingLeaps = "leap" in item.hoverName.stripped.lowercase()
    }
}