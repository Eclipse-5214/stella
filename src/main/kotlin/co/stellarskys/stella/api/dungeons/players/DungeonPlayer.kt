package co.stellarskys.stella.api.dungeons.players

import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.dungeons.map.MapScanner.RoomClearInfo
import co.stellarskys.stella.api.dungeons.map.Room
import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.dungeons.utils.Checkmark
import co.stellarskys.stella.api.dungeons.utils.DungeonClass
import co.stellarskys.stella.api.zenith.client
import co.stellarskys.stella.api.zenith.world
import net.minecraft.client.player.AbstractClientPlayer
import java.util.*

class DungeonPlayer(val name: String) {
    private var cachedUuid: UUID? = null

    var pos = PlayerPosition()
    var deaths = 0
    var minRooms = 0
    var maxRooms = 0
    var dclass = DungeonClass.UNKNOWN
    val alive get() = dclass != DungeonClass.DEAD

    init { cachedUuid = entity?.uuid }

    val entity: AbstractClientPlayer? get() = world?.players()
        ?.find { it.gameProfile.name == name }

    val uuid: UUID? get() = entity?.uuid?.also { cachedUuid = it } ?: cachedUuid

    var inRender = false
    var currRoom: Room? = null
        private set(value) {
            if (field == value) return
            field?.players?.remove(this)
            value?.players?.add(this)
            field = value
        }

    val clearedRooms = mutableMapOf(
        Checkmark.WHITE to mutableMapOf<String, RoomClearInfo>(),
        Checkmark.GREEN to mutableMapOf<String, RoomClearInfo>()
    )

    fun tick() {
        val e = entity
        val ping = e?.let { client.connection?.getPlayerInfo(it.uuid) } != null
        if (e == null || !ping) { inRender = false; return }
        inRender = true
        moveTo(e.x, e.z, e.yRot)
    }

    fun moveTo(x: Double, z: Double, yaw: Float) {
        pos.updatePosition(x, z, yaw + 180f)
        currRoom = Dungeon.roomAt(RoomTile.fromWorld(x.toInt(), z.toInt()))
    }

    fun getGreenChecks() = clearedRooms[Checkmark.GREEN] ?: mutableMapOf()
    fun getWhiteChecks() = clearedRooms[Checkmark.WHITE] ?: mutableMapOf()
}
