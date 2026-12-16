package co.stellarskys.stella.api.dungeons.utils

import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.dungeons.map.MapScanner
import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.zenith.player
import co.stellarskys.stella.api.zenith.world
import co.stellarskys.stella.events.EventBus
import co.stellarskys.stella.events.core.PacketEvent
import co.stellarskys.stella.events.core.TickEvent
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket
import net.minecraft.world.item.MapItem
import net.minecraft.world.level.saveddata.maps.MapDecoration
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes
import net.minecraft.world.level.saveddata.maps.MapItemSavedData
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

object MapUtils {
    private var mapData: MapItemSavedData? = null
    private var guessMapData: MapItemSavedData? = null
    private var coordMultiplier = 0.625
    private var calibrated = false

    val MapDecoration.mapX get() = (this.x() + 128) shr 1
    val MapDecoration.mapZ get() = (this.y() + 128) shr 1
    val MapDecoration.yaw get() = this.rot * 22.5f
    val defaultMapSize = Pair(125, 125)

    var mapCorner = Pair(5, 5)
        private set

    var mapRoomSize = 16
        private set

    var mapGapSize = 0
        private set

    fun init() {
        EventBus.on<PacketEvent.Received>(SkyBlockIsland.THE_CATACOMBS) { event->
            if (event.packet is ClientboundMapItemDataPacket && mapData == null) {
                val world = world ?: return@on
                val id = event.packet.mapId.id
                if (id and 1000 == 0) {
                    val guess = MapItem.getSavedData(event.packet.mapId, world) ?: return@on
                    if(guess.decorations.any {it.type == MapDecorationTypes.FRAME }) {
                        guessMapData = guess
                    }
                }
            }
        }

        EventBus.on<TickEvent.Client>(SkyBlockIsland.THE_CATACOMBS) {
            if (!calibrated) {
                if (mapData == null) {
                    mapData = getCurrentMapState()
                }

                calibrated = calibrateDungeonMap()
            } else if (!Dungeon.inBoss && !Dungeon.complete) {
                (mapData ?: guessMapData)?.let {
                    MapScanner.updatePlayers(it)
                    MapScanner.scan(it)
                    checkBloodDone(it)
                }
            }
        }
    }

    private fun getCurrentMapState(): MapItemSavedData? {
        val stack = player?.inventory?.getItem(8) ?: return null
        if (stack.item !is MapItem || !stack.hoverName.string.contains("Magical Map")) return null
        return MapItem.getSavedData(stack, world!!)
    }

    private fun calibrateDungeonMap(): Boolean {
        val mapState = getCurrentMapState() ?: return false
        val [startIndex, size] = findEntranceCorner(mapState.colors) ?: return false

        mapRoomSize = size
        mapGapSize = mapRoomSize + 4 // compute gap size from room width

        var x = (startIndex % 128) % mapGapSize
        var z = (startIndex / 128) % mapGapSize

        val floor = Dungeon.floorNumber?: return false
        if (floor in listOf(0, 1)) x += mapGapSize
        if (floor == 0) z += mapGapSize

        mapCorner = x to z
        coordMultiplier = mapGapSize / (RoomTile.ROOM_SIZE + 1).toDouble()

        return true
    }

    private fun findEntranceCorner(colors: ByteArray): Pair<Int, Int>? {
        for (i in colors.indices) {
            if (colors[i] != 30.toByte()) continue

            // Check horizontal 15-block chain
            if (i + 15 < colors.size && colors[i + 15] == 30.toByte()) {
                // Check vertical 15-block chain
                if (i + 128 * 15 < colors.size && colors[i + 128 * 15] == 30.toByte()) {
                    var length = 0
                    while (i + length < colors.size && colors[i + length] == 30.toByte()) {
                        length++
                    }
                    return Pair(i, length)
                }
            }
        }
        return null
    }

    private fun checkBloodDone(state: MapItemSavedData) {
        if (Dungeon.bloodClear) return

        val startX = mapCorner.first + (mapRoomSize / 2)
        val startY = mapCorner.second + (mapRoomSize / 2) + 1

        for (x in startX until 118 step (mapGapSize / 2)) {
            for (y in startY until 118 step (mapGapSize / 2)) {
                val i = x + y * 128
                if (state.colors.getOrNull(i) == null) continue

                val center = state.colors[i - 1]
                val roomColor = state.colors.getOrNull(i + 5 + 128 * 4) ?: continue

                if (roomColor != 18.toByte()) continue
                if (center != 30.toByte()) continue
                Dungeon.bloodClear = true
            }
        }
    }

    fun reset() {
        mapCorner = Pair(5, 5)
        mapRoomSize = 16
        mapGapSize = 0
        coordMultiplier = 0.625
        calibrated = false
        mapData = null
        guessMapData = null
    }
}