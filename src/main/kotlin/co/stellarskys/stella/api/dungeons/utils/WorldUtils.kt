package co.stellarskys.stella.api.dungeons.utils

import co.stellarskys.stella.api.dungeons.map.tiles.DoorTile
import co.stellarskys.stella.api.dungeons.map.tiles.RoomTile
import co.stellarskys.stella.api.orbit.Orbit
import co.stellarskys.stella.api.zenith.world
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.chunk.ChunkAccess
import net.minecraft.world.level.levelgen.Heightmap

object WorldUtils {
    val blacklist = setOf(5, 54, 146)

    fun isChunkLoaded(x: Int, z: Int): Boolean {
        val chunkX = x shr 4
        val chunkZ = z shr 4
        return chunkLoaded(chunkX, chunkZ)
    }

    fun getCore(x: Int, z: Int): Int {
        val sb = StringBuilder(150)
        val height = (getHighestY(x, z)?: 140).coerceIn(11..140)

        sb.append(CharArray(140 - height) { '0' })
        var bedrock = 0

        for (y in height downTo 12) {
            val id = Orbit.checkIfAir(x, y, z)

            if (id == 0 && bedrock >= 2 && y < 69) {
                sb.append(CharArray(y - 11) { '0' })
                break
            }

            if (id == 7) {
                bedrock++
            } else {
                bedrock = 0
                if (id in blacklist) continue
            }
            sb.append(id)
        }
        return sb.toString().hashCode()
    }

    fun getHighestY(x: Int, z: Int): Int? {
        val level = world?: return null
        val pos = BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z)
        while (pos.y >= 0) {
            val state = level.getBlockState(pos)
            if (!state.isAir && !state.`is`(Blocks.GOLD_BLOCK)) return pos.y
            pos.move(Direction.DOWN)
        }
        return null
    }

    private fun chunkLoaded(chunkX: Int, chunkZ: Int): Boolean {
        val level = world ?: return false
        return level.chunkSource.hasChunk(chunkX, chunkZ) && !level.getChunk(chunkX, chunkZ).isBobby()
    }

    fun ChunkAccess.isBobby() = javaClass.simpleName == "FakeChunk"

    fun BlockPos.rotate(rotation: Int): BlockPos =
        when ((rotation % 360 + 360) % 360) {
            0 -> BlockPos(x, y, z)
            90 -> BlockPos(z, y, -x)
            180 -> BlockPos(-x, y, -z)
            270 -> BlockPos(-z, y, x)
            else -> this
        }

    fun BlockPos.unrotate(rotation: Int): BlockPos =
        rotate(360 - rotation)

    fun RoomTile.isLoaded() = chunkLoaded(chunkX, chunkZ)
    fun DoorTile.isLoaded() = chunkLoaded(chunkX, chunkZ)
}