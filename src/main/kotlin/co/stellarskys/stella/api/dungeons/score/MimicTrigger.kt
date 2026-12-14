package co.stellarskys.stella.api.dungeons.score

import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.handlers.Spark
import co.stellarskys.stella.events.EventBus
import co.stellarskys.stella.events.core.ChatEvent
import co.stellarskys.stella.events.core.DungeonEvent
import co.stellarskys.stella.events.core.EntityEvent
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.monster.zombie.Zombie
import tech.thatgravyboat.skyblockapi.api.location.SkyBlockIsland

/**
 * Tracks whether the Mimic miniboss has been killed in F6/F7.
 * Updates via chat messages or entity death detection.
 */
object MimicTrigger {
    var mimicDead by Spark(false)
    var princeDead by Spark(false)
    var batDead by Spark(false)

    val mimicMessages = listOf("mimic dead", "mimic dead!", "mimic killed", "mimic killed!")
    val princeMessages = listOf("prince dead", "prince dead!", "prince killed", "prince killed!")
    val batMessages = listOf("bat dead", "bat dead!", "bat killed", "bat killed!")

    fun init() {
        EventBus.on<ChatEvent.Channel.Party>(SkyBlockIsland.THE_CATACOMBS) { event ->
            if (Dungeon.floor == null) return@on

            if (princeMessages.any { event.contents.lowercase().contains(it) }) {
                princeDead = true
                return@on
            }

            if (batMessages.any { event.contents.lowercase().contains(it) }) {
                batDead = true
                return@on
            }

            if (Dungeon.floorNumber in 6..7) {
                if (mimicMessages.any { event.contents.lowercase().contains(it) }) mimicDead = true
            }
        }

        EventBus.on<ChatEvent.Receive>(SkyBlockIsland.THE_CATACOMBS) { event ->
            if (event.stripped.lowercase() == "a prince falls. +1 bonus score") {
                princeDead = true
                EventBus.post(DungeonEvent.Score.PrinceDead())
                return@on
            }

            if (event.stripped.lowercase() == "a bat has been slain. +1 bonus score") {
                batDead = true
                EventBus.post(DungeonEvent.Score.BatDead())
                return@on
            }
        }

        EventBus.on<EntityEvent.Death>(SkyBlockIsland.THE_CATACOMBS) { event ->
            if (Dungeon.floorNumber !in listOf(6, 7) || mimicDead || Dungeon.inBoss) return@on
            val entity = event.entity as? Zombie ?: return@on
            if (!entity.isBaby || entity.hasItemInSlot(EquipmentSlot.HEAD)) return@on
            mimicDead = true
            EventBus.post(DungeonEvent.Score.MimicDead())
        }
    }

    fun reset() {
        mimicDead = false
        princeDead = false
        batDead = false
    }
}