package co.stellarskys.stella.api.config.ui

import co.stellarskys.stella.api.config.core.*
import co.stellarskys.stella.api.config.ui.base.Panel
import co.stellarskys.stella.api.config.ui.base.Subcategory
import co.stellarskys.stella.api.config.ui.base.Tooltip
import co.stellarskys.stella.api.config.ui.elements.*
import co.stellarskys.stella.api.horizon.animation.AnimType
import co.stellarskys.stella.api.horizon.lumina.BaseElement
import co.stellarskys.stella.api.horizon.lumina.ParentElement
import co.stellarskys.stella.api.horizon.lumina.TextHandler
import co.stellarskys.stella.api.lumina.Lumina
import co.stellarskys.stella.api.lumina.Lumina.drawLumina
import co.stellarskys.stella.api.lumina.types.GradientType
import co.stellarskys.stella.api.lumina.types.LuminaImage
import co.stellarskys.stella.api.lumina.types.LuminaSvg
import co.stellarskys.stella.api.zenith.*
import co.stellarskys.stella.hud.HUDEditor
import co.stellarskys.stella.utils.Utils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.texture.DynamicTexture
import tech.thatgravyboat.skyblockapi.platform.texture
import tech.thatgravyboat.skyblockapi.utils.text.TextProperties.stripped

internal class ConfigUI(categories: Map<String, ConfigCategory>, config: Config): Aperture("Config") {
    private val panels =  mutableListOf<Panel>()
    private val subcategoryContainers = mutableMapOf<String, Subcategory>()
    private val subcategoryRefs = mutableMapOf<String, ConfigSubcategory>()
    private val elementContainers = mutableMapOf<String, BaseElement>()
    private val elementRefs = mutableMapOf<String, ConfigElement>()
    private var needsVisibilityUpdate = false
    private val imageCacheMap = HashMap<String, LuminaImage>()
    private val revealDelegate = Utils.animate<Float>(0.0375, AnimType.EASE_OUT)
    private var reveal by revealDelegate
    private var opening = true
    private val lumina get() = Lumina.current
    private val rez get() = Zenith.Res
    private val mouse = Zenith.Mouse
    private val mx get() = mouse.rawX.toFloat() / UI_SCALE
    private val my get() = mouse.rawY.toFloat() / UI_SCALE
    private var searchQuery = ""

    private val searchHandler = TextHandler(
        textProvider = { searchQuery },
        textSetter = {
            searchQuery = it
            needsVisibilityUpdate = true
            scheduleVisibilityUpdate(config)
        },
        font = Lumina.inter,
        fontSize = 18f,
        textColor = Palette.Text.rgb,
        filter = { it.isLetterOrDigit() || it.isWhitespace() },
        maxLength = 32,
        centerIfSmall = false
    ).apply {
        this.width = 250f
        this.height = 40f
        this.textSidePadding = 10f
    }

    init {
        var sx = 20f
        categories.forEach { [title, category] ->
            val panel = buildCategory(sx, 100f, category, title, config)
            sx += panel.width + 20f
        }
    }

    override val isPausingScreen: Boolean = false

    override fun onInitialize(width: Int, height: Int) {
        reveal = 0f
        revealDelegate.snap()
        reveal = rez.windowWidth.toFloat()
        tooltip = Tooltip()
        searchQuery = ""
        super.onInitialize(width, height)
    }

    override fun onScreenClose() {
        imageCacheMap.values.forEach { it.destroy() }
        imageCacheMap.clear()
        super.onScreenClose()
    }

    override fun onResize(width: Int, height: Int) {
        reveal = rez.windowWidth.toFloat()
        revealDelegate.snap()
        super.onResize(width, height)
    }

    override fun onRender(context: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, tickDelta: Float) {
        super.onRender(context, mouseX, mouseY, tickDelta)

        context.drawLumina {
            inWindow {
                pushPop {
                    applyOpeningScissor()
                    scale(UI_SCALE, UI_SCALE)

                    drawHeader()
                    panels.forEach {
                        it.render(context, mx, my, tickDelta)
                    }

                    tooltip.render(context, mx, my, tickDelta)

                    drawSearchBar(context, tickDelta)
                    popScissor()
                }
            }
        }
    }

    private fun buildCategory(x: Float, y: Float, category: ConfigCategory, title: String, config: Config): Panel {
        val panel = Panel(x, y, title)

        var sy = 40f
        category.subcategories.forEach { (key, subcategory) ->
            val sub = buildSubcategory(0f, sy, panel, subcategory, config)
            sy += sub.height
            updateUI(config)
        }

        panel.update()
        panels.add(panel)
        return panel
    }

    private fun buildSubcategory(x: Float, y: Float, panel: Panel, subcategory: ConfigSubcategory, config: Config): Subcategory {
        val sub = Subcategory(x, y, subcategory)

        var ey = Subcategory.HEIGHT
        subcategory.elements.entries.forEachIndexed { index, (key, element) ->
            val component = when (element) {
                is Button -> ButtonUI(0f, ey,element)
                is ColorPicker -> ColorPickerUI(0f, ey, element)
                is Dropdown -> DropdownUI(0f, ey, element)
                is Keybind -> KeybindUI(0f, ey, element)
                is Slider -> SliderUI(0f, ey, element)
                is StepSlider -> StepSliderUI(0f, ey, element)
                is TextInput -> TextInputUI(0f, ey, element)
                is TextParagraph -> TextParagraphUI(0f, ey, element)
                is Toggle -> ToggleUI(0f, ey, element)
                else -> null
            }

            if (component == null) return@forEachIndexed

            component.parent = sub
            sub.elements.add(component)

            elementContainers[element.configName] = component
            elementRefs[element.configName] = element

            needsVisibilityUpdate = true
            scheduleVisibilityUpdate(config)

            ey += component.height
        }

        sub.parent = panel
        sub.update()
        panel.elements.add(sub)
        subcategoryContainers[subcategory.name] = sub
        subcategoryRefs[subcategory.name] = subcategory
        return sub
    }

    fun updateUI(config: Config) {
        needsVisibilityUpdate = true
        scheduleVisibilityUpdate(config)
    }

    private fun scheduleVisibilityUpdate(config: Config) {
        if (!needsVisibilityUpdate) return

        elementContainers.keys.forEach { key ->
            updateElementVisibility(key, config)
        }

        subcategoryContainers.keys.forEach { key->
            updateSubcategoryVisibility(key, config)
        }

        for (panel in panels) {
            panel.update()
            for(element in panel.elements) (element as? ParentElement)?.update()
        }

        needsVisibilityUpdate = false
    }

    private fun updateElementVisibility(configKey: String, config: Config) {
        val container = elementContainers[configKey] ?: return
        val element = elementRefs[configKey] ?: return
        val predicateVisible = element.isVisible(config)
        val searchVisible = if (searchQuery.isEmpty()) {
            true
        } else {
            element.name.contains(searchQuery, ignoreCase = true) || element.description.contains(searchQuery, ignoreCase = true)
        }

        container.setVisibility(predicateVisible && searchVisible)
    }

    private fun updateSubcategoryVisibility(configKey: String, config: Config) {
        val container = subcategoryContainers[configKey] ?: return
        val element = subcategoryRefs[configKey] ?: return
        val predicateVisible = element.isVisible(config)
        val searchVisible = if (searchQuery.isEmpty()) {
            true
        } else {
            element.name.contains(searchQuery, ignoreCase = true) || element.description.contains(searchQuery, ignoreCase = true)
                    || element.elements.any { it.value.name.contains(searchQuery, ignoreCase = true) || it.value.description.contains(searchQuery, ignoreCase = true) }
        }

        container.setVisibility(predicateVisible && searchVisible)
    }

    fun drawHeader() {
        val swx = (rez.windowWidth / UI_SCALE) / 2
        lumina.pushPop {
            lumina.translate(swx - 100f, 20f)
            lumina.rect(0f, 0f, 200f, 60f, Palette.Crust.rgb, 30f)
            drawPlayer(20f, 5f, 50f, 50f,  6f)
            lumina.text(player?.name?.stripped ?: "",80f, 10f, 20f, Palette.Text.rgb)
            lumina.text("Stella User",80f, 34f, 16f, Palette.Subtext1.rgb)
            lumina.hollowGradientRect(0f, 0f, 200f, 60f, 2f, Palette.Purple.rgb, Palette.Mauve.rgb, GradientType.TopLeftToBottomRight, 30f)
        }
    }

    fun drawSearchBar(context: GuiGraphicsExtractor, delta: Float) {
        val swx = (rez.windowWidth / UI_SCALE) / 2
        val bx = swx - 150f
        val by = (rez.windowHeight / UI_SCALE) - 100f

        lumina.pushPop {
            lumina.translate(bx, by)
            lumina.rect(0f, 0f, 250f, 40f, Palette.Crust.rgb, 8f)
            lumina.hollowGradientRect(
                0f, 0f, 250f, 40f, 2f,
                Palette.Purple.rgb, Palette.Mauve.rgb,
                GradientType.LeftToRight, 8f
            )

            if (searchQuery.isEmpty() && !searchHandler.isFocused) lumina.text("Search settings...", 10f, 11f, 18f, Palette.Overlay0.rgb)

            lumina.translate(260f, 0f)
            lumina.rect(0f, 0f, 40f, 40f, Palette.Crust.rgb, 8f)
            lumina.hollowGradientRect(
                0f, 0f, 40f, 40f, 2f,
                Palette.Purple.rgb, Palette.Mauve.rgb,
                GradientType.LeftToRight, 8f
            )

            lumina.image(pencilImage, 2.5f, 2.5f, 35f, 35f, Palette.Text.rgb)
        }

        searchHandler.x = bx
        searchHandler.y = by
        searchHandler.render(context, mx, my, delta)
    }

    fun editHudHovered(): Boolean {
        val swx = (rez.windowWidth / UI_SCALE) / 2
        val bx = swx - 150f + 260
        val by = (rez.windowHeight / UI_SCALE) - 100f
        return mx > bx && mx < bx + 40 && my > by && my < by + 40
    }

    fun drawPlayer(x: Float, y: Float, width: Float, height: Float, radius: Float) {
        val skin = player?.skin?.texture ?: return
        imageCacheMap.getOrPut(skin.path) {
            val nativeImage = (textureManager.getTexture(skin) as? DynamicTexture)?.pixels ?: return
            LuminaImage(nativeImage, borrowing = true)
        }.let { id ->
            lumina.image(id, 64, 64, 8, 8, 8, 8, x, y, width, height, radius)
            lumina.image(id, 64, 64, 40, 8, 8, 8, x, y, width, height, radius)
        }
    }

    private fun applyOpeningScissor() {
        if (opening && revealDelegate.done()) {
            opening = false
        }

        val sw = rez.windowWidth.toFloat()
        val sh = rez.windowHeight.toFloat()

        val halfW = reveal / 2f
        val cx = sw / 2f

        val x = cx - halfW
        val width = reveal

        lumina.pushScissor(x, 0f, width, sh)
    }


    override fun onMouseClick(button: Int, x: Double, y: Double, modifiers: Int): Boolean {
        if (searchHandler.mouseClicked(mx, my, button)) return true

        if (editHudHovered()) {
            gui.setScreen(HUDEditor())
            return true
        }

        for (panel in panels) panel.mouseClicked(mx, my, button)
        return super.onMouseClick(button, x, y, modifiers)
    }

    override fun onMouseScroll(x: Double, y: Double, amount: Double, horizontalAmount: Double): Boolean {
        for (panel in panels) panel.mouseScrolled(mx, my, amount.toFloat(), horizontalAmount.toFloat())
        return super.onMouseScroll(x, y, amount, horizontalAmount)
    }

    override fun onMouseRelease(button: Int, x: Double, y: Double, modifiers: Int): Boolean {
        searchHandler.mouseReleased(mx, my, button)
        for (panel in panels) panel.mouseReleased(mx, my, button)
        return super.onMouseRelease(button, x, y, modifiers)
    }

    override fun onKeyPress(key: Int, scanCode: Int, modifiers: Int): Boolean {
        if (searchHandler.isFocused && searchHandler.keyPressed(key, modifiers)) return true
        if (panels.any { it.keyPressed(key, modifiers) }) return true
        return super.onKeyPress(key, scanCode, modifiers)
    }

    override fun onCharTyped(char: Char): Boolean {
        if (searchHandler.isFocused && searchHandler.charTyped(char)) return true
        if (panels.any { it.charTyped(char) }) return true
        return super.onCharTyped(char)
    }

    companion object {
        val caretImage = LuminaSvg.fromResource("logos/dropdown.svg")
        val pencilImage = LuminaSvg.fromResource("logos/edit_locations.svg")
        val UI_SCALE get() = minOf(Zenith.Res.windowWidth.toFloat() / 1920f, Zenith.Res.windowHeight.toFloat() / 1080f).coerceAtLeast(0.5f)

        lateinit var tooltip: Tooltip
            private set
    }
}