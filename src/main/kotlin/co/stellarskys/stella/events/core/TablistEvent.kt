package co.stellarskys.stella.events.core

import co.stellarskys.stella.api.events.Event
import net.minecraft.network.chat.Component

sealed class TablistEvent {
    class Change(
        val old: List<List<String>>,
        val new: List<List<Component>>,
    ) : Event()
}