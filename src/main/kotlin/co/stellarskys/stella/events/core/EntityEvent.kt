package co.stellarskys.stella.events.core

import co.stellarskys.stella.api.events.Event
import net.minecraft.world.entity.Entity

sealed class EntityEvent {
    class Death(
        val entity: Entity
    ) : Event()
}