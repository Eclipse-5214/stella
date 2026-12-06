package co.stellarskys.stella.events.core

import co.stellarskys.stella.api.events.Event
import net.minecraft.world.item.ItemStack

sealed class PlayerEvent {
    class HotbarChange(
        val slot: Int,
        val item: ItemStack
    ) : Event()

    class DropItem(
        val slot: Int,
        val all: Boolean
    ) : Event(true)
}