package co.stellarskys.stella.api.dungeons.players

import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.dungeons.utils.MapUtils
import co.stellarskys.stella.utils.Utils

class PlayerPosition {
    private val now get() = System.nanoTime() * 1e-6

    var raw: PosData? = null
        private set

    private var last: PosData? = null

    fun updatePosition(realX: Double, realZ: Double, yaw: Float) {
        last = raw
        raw = PosData(realX, realZ, yaw.toDouble(), now)
    }

    fun getLerped(): PosData? {
        val [cRealX, cRealZ, cYaw, ct] = raw ?: return null
        val [lRealX, lRealZ, lYaw, lt] = last ?: return raw
        val f = ((now - ct) / (ct - lt)).coerceIn(0.0, 1.0)

        return PosData(
            Utils.lerp(f, lRealX, cRealX),
            Utils.lerp(f, lRealZ, cRealZ),
            Utils.lerpAngle(f, lYaw, cYaw),
            -1.0
        )
    }

    data class PosData(val realX: Double, val realZ: Double, val yaw: Double, val time: Double) {
        val iconX = Utils.mapRange(realX, RoomTile.ORIGIN.toDouble(), RoomTile.END.toDouble(), 0.0, MapUtils.defaultMapSize.first.toDouble())
        val iconZ = Utils.mapRange(realZ, RoomTile.ORIGIN.toDouble(), RoomTile.END.toDouble(), 0.0, MapUtils.defaultMapSize.second.toDouble())
    }
}