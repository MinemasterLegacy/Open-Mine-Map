package net.mmly.openminemap.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.raster.ViewSetRastersScreen;
import org.jspecify.annotations.NonNull;

public class RasterConfigWidget extends Button implements ConfigChoice {

    private AnchorWidget anchor;

    public RasterConfigWidget(net.minecraft.network.chat.Component message) {
        super(0, -100, 200, 20, message, _ -> {
        }, Button.DEFAULT_NARRATION);
        this.setTooltip(Tooltip.create(net.minecraft.network.chat.Component.translatable(ConfigOption.TILE_MAP_URL.tooltip)));
    }

    @Override
    public void setAnchor(AnchorWidget anchor) {
        this.anchor = anchor;
    }

    public void writeParameterToFile() {
    }

    @Override
    protected void extractContents(@NonNull GuiGraphicsExtractor graphics) {
        if (!anchor.drawNow) {
            return;
        }
        this.setX(anchor.getX());
        this.setY(anchor.getY());
        this.width = anchor.getWidth();
        this.extractDefaultSprite(graphics);
        this.extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled) {
        Minecraft.getInstance().gui.setScreen(
                new ViewSetRastersScreen(true)
        );
    }
}
