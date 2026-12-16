package co.stellarskys.stella.events.core

import co.stellarskys.stella.api.events.Event
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.world.level.chunk.LevelChunk

sealed class ChunkEvent {
    class Load(val world: ClientLevel, val chunk: LevelChunk): Event()
}