@file:Suppress("UNUSED")

package co.stellarskys.stella.events.core

import co.stellarskys.stella.api.events.Event
import net.minecraft.network.protocol.Packet

abstract class PacketEvent {
    class Received(
        val packet: Packet<*>
    ) : Event(cancelable = true)

    class ReceivedPost(
        val packet: Packet<*>
    ) : Event()

    class Sent(
        val packet: Packet<*>
    ) : Event()
    
    class SentPost(
        val packet: Packet<*>
    ) : Event()
}