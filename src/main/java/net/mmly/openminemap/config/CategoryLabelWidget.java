package net.mmly.openminemap.config;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.draw.Justify;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.gui.AnchorWidget;
import org.jspecify.annotations.NonNull;

public class CategoryLabelWidget extends StringWidget implements ConfigChoice {

    private AnchorWidget anchor;

    public CategoryLabelWidget(Component message, Font textRenderer) {
        super(0, -100, 200, 20, message, textRenderer);
    }

    @Override
    public void setAnchor(AnchorWidget anchor) {
        this.anchor = anchor;
    }

    @Override
    public void writeParameterToFile() {
        //nothing
    }

    @Override
    public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {
        if (!anchor.drawNow) return;
        setY(anchor.getY());
        setX(anchor.getX());
        setWidth(anchor.getWidth());
        UGraphics.drawJustifiedText(this.getMessage(), Justify.CENTER, getX() + (width / 2), getY() + 8, 0xFFFFFFFF, true);
    }
}
