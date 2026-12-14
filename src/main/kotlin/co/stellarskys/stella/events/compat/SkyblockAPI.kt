package co.stellarskys.stella.events.compat

import co.stellarskys.stella.annotations.Module
import co.stellarskys.stella.events.EventBus
import co.stellarskys.stella.events.core.*
import net.hypixel.data.type.GameType
import tech.thatgravyboat.skyblockapi.api.SkyBlockAPI
import tech.thatgravyboat.skyblockapi.api.events.base.Subscription
import tech.thatgravyboat.skyblockapi.api.events.dungeon.DungeonEnterEvent
import tech.thatgravyboat.skyblockapi.api.events.dungeon.DungeonKeyPickedUpEvent
import tech.thatgravyboat.skyblockapi.api.events.hypixel.ServerChangeEvent
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardTitleUpdateEvent
import tech.thatgravyboat.skyblockapi.api.events.info.ScoreboardUpdateEvent
import tech.thatgravyboat.skyblockapi.api.events.info.TabListChangeEvent
import tech.thatgravyboat.skyblockapi.api.events.location.AreaChangeEvent
import tech.thatgravyboat.skyblockapi.api.events.location.IslandChangeEvent
import tech.thatgravyboat.skyblockapi.api.events.screen.PlayerHotbarChangeEvent
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

/**
 * Handles and converts SkyblockAPI events to our own.
 */
@Module
object SkyblockAPI {
    init {
        SkyBlockAPI.eventBus.register(this)
    }

    @Subscription
    private fun onTabListUpdate(event: TabListChangeEvent) {
        EventBus.post(TablistEvent.Change(event.old, event.new))
    }

    @Subscription
    private fun onScoreboardTitleUpdate(event: ScoreboardTitleUpdateEvent) {
        EventBus.post(ScoreboardEvent.UpdateTitle(event.old, event.new))
    }

    @Subscription
    private fun onScoreboardChange(event: ScoreboardUpdateEvent) {
        EventBus.post(ScoreboardEvent.Update(event.old, event.new, event.newComponents))
    }

    @Subscription
    private fun onPlayerHotbarUpdate(event: PlayerHotbarChangeEvent) {
        EventBus.post(PlayerEvent.HotbarChange(event.slotIndex, event.item))
    }

    @Subscription
    private fun onAriaChange(event: AreaChangeEvent) {
        EventBus.post(LocationEvent.AreaChange(event.old, event.new))
    }

    @Subscription
    private fun onIslandChange(event: IslandChangeEvent) {
        EventBus.post(LocationEvent.IslandChange(event.old, event.new))
        if (event.old == SkyBlockIsland.THE_CATACOMBS) EventBus.post(LocationEvent.DungeonFloorChange(null))
    }

    @Subscription
    private fun onServerChange(event: ServerChangeEvent) {
        val isOnSkyBlock = event.type == GameType.SKYBLOCK
        if (isOnSkyBlock) EventBus.post(LocationEvent.SkyblockJoin())
        else EventBus.post(LocationEvent.SkyblockLeave())
    }

    @Subscription
    private fun onDungeonEnter(event: DungeonEnterEvent) {
        EventBus.post(LocationEvent.DungeonFloorChange(event.floor))
    }

    @Subscription
    private fun onKeyPickup(event: DungeonKeyPickedUpEvent) {
        EventBus.post(DungeonEvent.KeyPickUp(event.key))
    }
}