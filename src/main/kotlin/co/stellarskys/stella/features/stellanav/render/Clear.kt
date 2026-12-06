package co.stellarskys.stella.features.stellanav.render

import co.stellarskys.stella.api.dungeons.Dungeon
import co.stellarskys.stella.api.dungeons.map.Room
import co.stellarskys.stella.api.dungeons.players.DungeonPlayerManager
import co.stellarskys.stella.api.dungeons.utils.Checkmark
import co.stellarskys.stella.api.dungeons.utils.DoorState
import co.stellarskys.stella.api.dungeons.utils.DoorType
import co.stellarskys.stella.api.dungeons.utils.RoomType
import co.stellarskys.stella.api.zenith.player
import co.stellarskys.stella.features.stellanav.Map
import co.stellarskys.stella.utils.Utils.darken
import co.stellarskys.stella.utils.render.Render2D
import co.stellarskys.stella.utils.render.Render2D.width
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.resources.Identifier
import tech.thatgravyboat.skyblockapi.platform.pushPop
import java.awt.Color

object Clear {
    private const val ROOM = 18
    private const val GAP = 4
    private const val SPACING = ROOM + GAP
    private const val HALF = ROOM / 2

    private val DISCOVERED = Color(65, 65, 65, 255)

    private val RoomType.isPuzzle get() = this in setOf(RoomType.PUZZLE, RoomType.TRAP, RoomType.YELLOW)
    private val RoomType.isNormal get() = this == RoomType.NORMAL || this == RoomType.RARE

    fun renderMap(context: GuiGraphicsExtractor) {
        val matrix = context.pose()
        val floor = Dungeon.floorNumber ?: 7
        val scale = floorScale(floor)
        val offset = if (floor == 1) 10.6f else 0f

        context.pushPop {
            matrix.translate(5f + offset, 5f)
            matrix.scale(scale, scale)
            renderRooms(context)
            renderCheckmarks(context)
            renderLabels(context)
            renderPlayers(context)
        }
    }

    private fun renderRooms(context: GuiGraphicsExtractor) {
        /*
        if(!Map.hiddenRooms) Dungeon.discoveredRooms.values.forEach {
            Render2D.drawRect(context, it.x * SPACING, it.z * SPACING, ROOM, ROOM, DISCOVERED)
        }
         */

        Dungeon.uniqueRooms.forEach { room ->
            if (!room.isVisible && !Map.hiddenRooms) return@forEach
            var baseColor = room.type.color ?: return@forEach
            if (room.checkmark == Checkmark.UNEXPLORED && !Map.hiddenRooms) baseColor = DISCOVERED
            if(room.shouldPredict && Map.roomPrediction && !Map.hiddenRooms) renderRoom(context, room)
            else renderRoom(context, room, if (!room.explored) baseColor.darken(Map.tint) else baseColor)
        }

        Dungeon.uniqueDoors.forEach { door ->
            if (door.state != DoorState.DISCOVERED && !Map.hiddenRooms) return@forEach
            val vert = door.rotation == 0
            val (cx, cz) = door.getComp()
            val finalColor = (if (door.opened) DoorType.NORMAL else door.type).color.let { if (door.state != DoorState.DISCOVERED) it.darken(Map.tint) else it }
            Render2D.drawRect(context, (cx / 2 * SPACING) + if (vert) 6 else 18, (cz / 2 * SPACING) + if (vert) 18 else 6, if (vert) 6 else 4, if (vert) 4 else 6, finalColor)
        }
    }

    private fun renderRoom(context: GuiGraphicsExtractor, room: Room, color: Color) {
        val comps = if (Map.hiddenRooms) room.components else room.visibleComponents
        for ((x, z) in comps) {
            val px = x * SPACING
            val pz = z * SPACING
            Render2D.drawRect(context, px, pz, ROOM, ROOM, color)
            if ((x + 1 to z) in comps) Render2D.drawRect(context, px + ROOM, pz, GAP, ROOM, color)
            if ((x to z + 1) in comps) Render2D.drawRect(context, px, pz + ROOM, ROOM, GAP, color)
        }

        if (room.shape == "2x2" && comps.size == 4) {
            val minX = comps.minOf { it.first }
            val minZ = comps.minOf { it.second }
            Render2D.drawRect(context, minX * SPACING + ROOM, minZ * SPACING + ROOM, GAP, GAP, color)
        }
    }

    private fun renderRoom(context: GuiGraphicsExtractor, room: Room) {
        val colors = room.predictedTypes.mapNotNull { it.color }
        val (gx, gz) = room.visibleComponents[0]
        val px = gx * SPACING
        val pz = gz * SPACING
        val border = Map.predBdWidth

        Render2D.drawRect(context, px, pz, ROOM, ROOM, DISCOVERED)
        if (colors.isEmpty()) return

        when (colors.size) {
            1 -> {
                val c = colors[0]
                Render2D.drawRect(context, px, pz, ROOM, border, c)
                Render2D.drawRect(context, px, pz + ROOM - border, ROOM, border, c)
                Render2D.drawRect(context, px, pz + border, border, ROOM - border * 2, c)
                Render2D.drawRect(context, px + ROOM - border, pz + border, border, ROOM - border * 2, c)
            }
            2 -> {
                val (c1, c2) = colors
                Render2D.drawRect(context, px, pz, ROOM - border, border, c1)
                Render2D.drawRect(context, px, pz + border, border, ROOM - border, c1)
                Render2D.drawRect(context, px + ROOM - border, pz, border, ROOM, c2)
                Render2D.drawRect(context, px + border, pz + ROOM - border, ROOM - border, border, c2)
            }
            else -> {
                val (c1, c2, c3) = colors
                val s = ROOM / 3
                Render2D.drawRect(context, px + ROOM - border, pz + s, border, 2 * s, c2)
                Render2D.drawRect(context, px + s, pz + ROOM - border, ROOM - s, border, c2)
                Render2D.drawRect(context, px, pz + ROOM - border, s, border, c3)
                Render2D.drawRect(context, px, pz, border, ROOM, c3)
                Render2D.drawRect(context, px, pz, ROOM, border, c1)
                Render2D.drawRect(context, px + ROOM - border, pz, border, s, c1)
            }
        }
    }

    private fun renderCheckmarks(context: GuiGraphicsExtractor) {
        val scale = Map.checkmarkScale

        Dungeon.uniqueRooms.forEach { room ->
            if (!room.isVisible || room.type == RoomType.ENTRANCE) return@forEach

            if (room.roomData?.prince == true && Map.showPrince && (Map.hiddenRooms || room.explored)) {
                val (x, y) = room.getAnchorPos(Anchor.LAST)
                val dx = x.toFloat() * SPACING + ROOM - 8f
                val dy = y.toFloat() * SPACING + ROOM - 5f
                Map.PRINCE_CROWN?.let { drawIcon(context, dx, dy, 0.6f, it, 9, 6, 0f) }
            }

            val show = when {
                room.shouldPredict -> !Map.roomPrediction || !Map.hideQuestion
                room.checkmark == Checkmark.UNEXPLORED -> !Map.hiddenRooms
                Map.replaceText && room.checkmark == Checkmark.GREEN -> true
                room.type.isNormal && room.secrets > 0 -> Map.roomCheck
                room.type.isPuzzle -> Map.puzzleCheck
                else -> true
            }
            if (!show) return@forEach
            val tex = room.checkmark.texture ?: return@forEach
            val anchor = Anchor.fromInt(Map.checkAnchor)
            val coords = room.getAnchorPos(anchor)
            val cx = coords.first.toFloat() * SPACING + HALF
            val cz = coords.second.toFloat() * SPACING + HALF

            drawIcon(context, cx, cz, scale, tex, 12, 12, -6f)
        }
    }

    private fun drawIcon(context: GuiGraphicsExtractor, x: Float, y: Float, scale: Float, tex: Identifier, w: Int, h: Int, off: Float) {
        context.pushPop {
            context.pose().translate(x, y)
            context.pose().scale(scale, scale)
            Render2D.drawImage(context, tex, off.toInt(), off.toInt(), w, h)
        }
    }

    private fun renderLabels(context: GuiGraphicsExtractor) {
        Dungeon.uniqueRooms.forEach { room ->
            if (!room.explored && !Map.hiddenRooms) return@forEach
            if (!room.type.isNormal && !room.type.isPuzzle) return@forEach
            if (Map.replaceText && room.checkmark == Checkmark.GREEN) return@forEach
            val posGroups = mutableMapOf<Pair<Double, Double>, MutableList<Pair<String, Float>>>()
            val isNormal = room.type.isNormal

            if (if (isNormal) Map.roomName else Map.puzzleName) {
                val anchor = Anchor.fromInt(Map.nameAnchor)
                val pos = room.getAnchorPos(anchor)
                room.name?.split(" ")?.forEach {
                    posGroups.getOrPut(pos) { mutableListOf() }.add(it to 0.75f * Map.nameScale)
                }
            }

            if (room.secrets != 0 && (if (isNormal) Map.roomSecrets else Map.puzzleSecrets)) {
                val anchor = Anchor.fromInt(Map.secretsAnchor)
                val pos = room.getAnchorPos(anchor)
                val count = if (room.checkmark == Checkmark.GREEN) room.secrets else room.secretsFound
                posGroups.getOrPut(pos) { mutableListOf() }.add("$count/${room.secrets}" to 0.75f * Map.secretScale)
            }

            posGroups.forEach { (coords, lines) ->
                val x = (coords.first * SPACING + HALF).toFloat()
                val y = (coords.second * SPACING + HALF).toFloat()
                renderStack(context, lines, x, y, room.checkmark.colorCode)
            }
        }
    }

    private fun renderStack(context: GuiGraphicsExtractor, lines: List<Pair<String, Float>>, x: Float, y: Float, color: String) {
        val visualHeight = lines.sumOf { (it.second * 9).toDouble() }.toFloat()
        var currentY = -visualHeight / 2f
        lines.forEach { (text, scale) ->
            val tw = text.width()
            context.pushPop {
                context.pose().translate(x, y + currentY)
                context.pose().scale(scale, scale)
                context.pose().translate(-tw / 2f, 0f)
                MapRenderer.drawShadowedText(context, text, 0, 0, scale)
                Render2D.drawString(context, color + text, 0, 0)
            }
            currentY += scale * 9f
        }
    }

    private fun renderPlayers(context: GuiGraphicsExtractor) {
        if (Dungeon.inBoss) return
        val me = player ?: return

        DungeonPlayerManager.players.forEach { p ->
            if (p == null || (!p.alive && p.name != me.name.string)) return@forEach

            val pos = if (Map.smoothMovement) p.pos.getLerped() else p.pos.raw
            val ix = pos?.iconX ?: return@forEach
            val iz = pos.iconZ ?: return@forEach
            val rot = pos.yaw?.toFloat() ?: 0f

            MapRenderer.renderPlayerIcon(context, p, ix / 125.0 * 128.0, iz / 125.0 * 128.0, rot)
        }
    }

    private fun Room.center(): Pair<Double, Double> {
        val comps = if (Map.hiddenRooms) components else visibleComponents
        val xs = comps.map { it.first }
        val zs = comps.map { it.second }
        val minX = xs.min()
        val maxX = xs.max()
        val minZ = zs.min()
        val maxZ = zs.max()

        var cz = (minZ + maxZ) / 2.0
        if (shape == "L") {
            val top = comps.count { it.second == minZ }
            cz += if (top == 2) -(maxZ - minZ) / 2.0 else (maxZ - minZ) / 2.0
        }

        return ((minX + maxX) / 2.0) to cz
    }

    private fun Room.getAnchorPos(anchor: Anchor): Pair<Double, Double> {
        val comps = if (Map.hiddenRooms) components else visibleComponents
        val sorted = comps.sortedWith(compareBy({ it.second }, { it.first })).map { it.toDouble()}
        val size = sorted.size

        return when (anchor) {
            Anchor.FIRST -> sorted.first()
            Anchor.MIDDLE -> if (size > 1) sorted[1] else sorted.first()
            Anchor.LAST -> sorted.last()
            Anchor.CENTER -> {
                val isIrregular = shape in setOf("L", "1x2")
                if (isIrregular && Map.prioMiddle) if (size > 1) sorted[1] else sorted.first()
                else this.center()
            }
        }
    }

    private fun floorScale(floor: Int) = if (floor == 0) 1.5f else if (floor <= 3) 1.2f else 1f
    private fun Pair<Int, Int>.toDouble() = Pair(first.toDouble(), second.toDouble())

    enum class Anchor(val id: Int) {
        FIRST(0), MIDDLE(1), LAST(2), CENTER(3);
        companion object {
            fun fromInt(value: Int) = entries.find { it.id == value } ?: FIRST
        }
    }
}
