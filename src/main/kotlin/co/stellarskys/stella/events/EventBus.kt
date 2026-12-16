package co.stellarskys.stella.events

import co.stellarskys.stella.Stella
import co.stellarskys.stella.annotations.Module
import co.stellarskys.stella.api.events.Event
import co.stellarskys.stella.api.events.EventBus
import co.stellarskys.stella.api.events.EventHandle
import co.stellarskys.stella.api.handlers.Chronos
import co.stellarskys.stella.api.zenith.client
import co.stellarskys.stella.api.zenith.player
import co.stellarskys.stella.api.zenith.world
import co.stellarskys.stella.events.core.*
import co.stellarskys.stella.managers.EventBusManager
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.common.ClientboundPingPacket
import net.minecraft.resources.Identifier
import tech.thatgravyboat.skyblockapi.api.area.dungeon.DungeonFloor
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockArea
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

@Module
object EventBus : EventBus() {
    private val STELLA_HUDS = Identifier.fromNamespaceAndPath(Stella.NAMESPACE, "stella_hud")

    init {
        ClientTickEvents.START_CLIENT_TICK.register {
            post(TickEvent.Client())
            Chronos.Tick.pulse()
        }

        ClientChunkEvents.CHUNK_LOAD.register { level, chunk ->
            post(ChunkEvent.Load(level, chunk))
        }

        ClientReceiveMessageEvents.ALLOW_GAME.register { message, isActionBar ->
            if (isActionBar) !post(ChatEvent.ActionBar(message))
            else !post(ChatEvent.Receive(message)) and (ChatEvent.Channel.match(message)?.let { !post(it) } ?: true)
        }

        ClientReceiveMessageEvents.MODIFY_GAME.register { message, isActionBar ->
            val event = if (isActionBar) ChatEvent.Modify.ActionBar(message) else ChatEvent.Modify.Receive(message)
            post(event); event.getResult()
        }

        ClientPlayConnectionEvents.JOIN.register { _, _, _ ->
            post(ServerEvent.Connect())
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            post(ServerEvent.Disconnect())
        }

        ClientLifecycleEvents.CLIENT_STARTED.register { _ ->
            post(GameEvent.Start())
        }

        ClientLifecycleEvents.CLIENT_STOPPING.register { _ ->
            post(GameEvent.Stop())
        }

        ScreenEvents.BEFORE_INIT.register { _, screen, _, _ ->
            ScreenMouseEvents.allowMouseClick(screen).register { _, click ->
               !post(GuiEvent.Click(click.x, click.y, click.button(), true, screen))
            }

            ScreenMouseEvents.allowMouseRelease(screen).register { _, click ->
               !post(GuiEvent.Click(click.x, click.y, click.button(), false, screen))
            }

            ScreenKeyboardEvents.allowKeyPress(screen).register { _, keyInput ->
               !post(GuiEvent.Key( keyInput.key, keyInput.key, screen))
            }
        }

        ScreenEvents.BEFORE_INIT.register { _, screen, _, _ ->
            post(GuiEvent.Open(screen))
        }

        LevelRenderEvents.COLLECT_SUBMITS.register { context ->
            post(WorldRenderEvent.Extract(context.poseStack(), context.submitNodeCollector()))
        }

        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register { context, outlineRenderState ->
            !post(WorldRenderEvent.BlockOutline(context.poseStack(), context.submitNodeCollector(),outlineRenderState.pos(), outlineRenderState.shape))
        }

        LevelRenderEvents.END_MAIN.register { _ ->
           post(WorldRenderEvent.Last())
           Stella.DELTA.updateDelta()
        }

        HudElementRegistry.attachElementBefore(VanillaHudElements.SLEEP, STELLA_HUDS) { context /*? if < 26.4 >> ' ->'*/, _ ->
            if (client.gameRenderer.gameRenderState().guiRenderState.isHudHidden || world == null || player == null) return@attachElementBefore
            post(GuiEvent.RenderHUD(context))
        }
    }

    fun onPacketReceived(packet: Packet<*>): Boolean {
        if (packet is ClientboundPingPacket && packet.id != 0) {
            post(TickEvent.Server())
            Chronos.Server.pulse()
        }
        return post(PacketEvent.Received(packet))
    }

    inline fun <reified T : Event> on(
        vararg scope: Any,
        skyblockOnly: Boolean = false,
        priority: Int = 0,
        noinline handler: (T) -> Unit
    ): EventHandle<T> { // partition scopes into sets
        val islands = mutableSetOf<SkyBlockIsland>()
        val areas = mutableSetOf<SkyBlockArea>()
        val floors = mutableSetOf<DungeonFloor>()

        scope.forEach {
            when (it) {
                is SkyBlockIsland -> islands += it
                is SkyBlockArea -> areas += it
                is DungeonFloor -> floors += it
                else -> throw IllegalArgumentException(
                    "Unsupported scope type: ${it::class.simpleName}. "
                            + "Must be SkyBlockIsland, SkyBlockArea, or DungeonFloor."
                )
            }
        }

        val handle = on<T>(priority, handler = handler, register = false)
            EventBusManager.trackConditionalEvent(
                islands = islands.ifEmpty { null },
                areas = areas.ifEmpty { null },
                floors = floors.ifEmpty { null },
                skyblockOnly = skyblockOnly,
                handle = handle
            )
        return handle
    }

    override fun onHandleError(event: Event, e: Exception) {
        Stella.LOGGER.error("Error posting event ${event.javaClass.simpleName}:", e)
    }
}