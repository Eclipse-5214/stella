package co.stellarskys.stella.api.horizon.lumina

import co.stellarskys.stella.api.lumina.Lumina
import co.stellarskys.stella.api.lumina.types.LuminaFont
import net.minecraft.client.gui.GuiGraphicsExtractor

class TextBox(
    x: Float, y: Float, w: Float, h: Float,
    initialText: String,
    var color: Int = 0xAA111111.toInt(),
    var textColor: Int = 0xFFFFFFFF.toInt(),
    var font: LuminaFont = Lumina.inter,
    var fontSize: Float = 18f,
    var radius: Float = 4f,
    var borderColor: Int = 0xFF333333.toInt(),
    var focusColor: Int = 0xFF5555FF.toInt(),
    var borderWidth: Float = 2f,
    var maxLength: Int = 32,
    var filter: (Char) -> Boolean = { true },
    val onType: (String) -> Unit
) : BaseElement() {
    private var padding = borderWidth + 6f // Doubled from 3f
    var currentText = initialText

    init {
        this.x = x
        this.y = y
        this.width = w
        this.height = h.coerceAtLeast(fontSize + padding * 2f)
    }

    private val handler = TextHandler(
        textProvider = { currentText },
        textSetter = {
            currentText = it
            onType(it)
        },
        font = font,
        fontSize = fontSize,
        textColor = textColor,
        filter = filter,
        maxLength = maxLength
    ).apply {
        this.parent = this@TextBox
        this.width = w // Set width to the FULL box width
        this.height = this@TextBox.height // Set height to the FULL box height
        this.x = 0f // Start at 0 relative to parent
        this.y = 0f // Start at 0 relative to parent
        this.padding = 0f // Disable internal handler padding since we handle it here
        this.textSidePadding = this@TextBox.padding // Add a new variable for internal text offset
    }

    override fun render(context: GuiGraphicsExtractor, mouseX: Float, mouseY: Float, delta: Float) {
        lumina.push()
        lumina.translate(x, y)
        lumina.rect(0f, 0f, width, height, color, radius)

        if (borderWidth > 0f) {
            val currentStrokeColor = if (handler.isFocused) focusColor else borderColor
            lumina.hollowRect(0f, 0f, width, height, borderWidth, currentStrokeColor, radius)
        }

        handler.render(context, mouseX, mouseY, delta)
        lumina.pop()
    }

    fun setText(newText: String) { currentText = newText; handler.onExternalTextUpdate() }
    var isFocused: Boolean by handler::isFocused

    override fun mouseClicked(mouseX: Float, mouseY: Float, button: Int) = handler.mouseClicked(mouseX, mouseY, button)
    override fun mouseReleased(mouseX: Float, mouseY: Float, button: Int) = handler.mouseReleased(mouseX, mouseY, button)
    override fun charTyped(char: Char) = handler.charTyped(char)
    override fun keyPressed(keyCode: Int, modifiers: Int) = handler.keyPressed(keyCode, modifiers)
}