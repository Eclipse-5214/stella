package co.stellarskys.stella.api.dungeons.map

import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.dungeons.map.tiles.DoorTile
import co.stellarskys.stella.api.dungeons.utils.DoorState
import co.stellarskys.stella.api.dungeons.utils.DoorType
import co.stellarskys.stella.api.dungeons.utils.RoomType
import co.stellarskys.stella.api.dungeons.utils.WorldUtils.isLoaded
import co.stellarskys.stella.api.orbit.Orbit
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.InfestedBlock

class Door(val tile: DoorTile) {
    var opened: Boolean = false
    var type: DoorType = DoorType.NORMAL
    var state = DoorState.UNDISCOVERED

    val fairy get() = tile.rooms.toList().any {
        Dungeon.roomAt(it)?.let { r -> r.type == RoomType.FAIRY && !r.explored } == true
    }

    init { checkType() }

    fun setType(type: DoorType): Door {
        this.type = type
        return this
    }

    fun setState(state: DoorState): Door {
        this.state = state
        return this
    }

    fun setOpen(opened: Boolean): Door {
        this.opened = opened
        return this
    }

    fun check() {
        if (fairy) return
        if (!tile.isLoaded()) return
        opened = Orbit.getBlockStateAt(tile.worldX, tile.worldY, tile.worldZ)?.isAir ?: false
    }

    private fun checkType() {
        if (!tile.isLoaded()) return
        val state = Orbit.getBlockStateAt(tile.worldX, tile.worldY, tile.worldZ) ?: return
        if (state.isAir || state.`is`(Blocks.BARRIER)) return

        type = when {
            state.block is InfestedBlock -> DoorType.ENTRANCE
            state.`is`(Blocks.COAL_BLOCK) -> DoorType.WITHER
            state.`is`(Blocks.DYED_TERRACOTTA.red)-> DoorType.BLOOD
            else -> DoorType.NORMAL
        }

        opened = false
    }
}