package net.mmly.openminemap.config;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.util.ConfigFile;
import org.jspecify.annotations.NonNull;

public class ChoiceNumberWidget extends EditBox implements ConfigChoice {

    private final Component placeholder;
    private final Font textRenderer;
    private AnchorWidget anchor;

    public ChoiceNumberWidget(Font textRenderer) {
        super(textRenderer, 0, -100, 20, 20, Component.empty());
        this.setMaxLength(50);
        this.setValue(ConfigOption.SNAP_ANGLE.getAsString());
        setTooltip(Tooltip.create(Component.translatable(ConfigOption.SNAP_ANGLE.tooltip)));
        this.setEditable(true);
        this.placeholder = Component.translatable(ConfigOption.SNAP_ANGLE.message);
        this.textRenderer = textRenderer;
        this.moveCursorToStart(false);
    }

    @Override
    public void setAnchor(AnchorWidget anchor) {
        this.anchor = anchor;
    }

    @Override
    public void writeParameterToFile() {
        String snapAngle;
        try {
            snapAngle = Double.toString(Double.parseDouble(getValue())); //will ensure that the snap angle is a number
        } catch (NumberFormatException e) {
            snapAngle = "";
        }
        ConfigFile.writeParameter(ConfigOption.SNAP_ANGLE, snapAngle);
    }

    @Override
    public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {
        if (!anchor.drawNow) return;
        this.setX(anchor.getX());
        this.setY(anchor.getY());
        this.width = anchor.getWidth();
        super.extractWidgetRenderState(graphics);
        if (getValue().isEmpty() && !isFocused()) {
            graphics.text(textRenderer, placeholder, getX() + 4, getY() + 6, 0xFF404040);
        }
    }
}
