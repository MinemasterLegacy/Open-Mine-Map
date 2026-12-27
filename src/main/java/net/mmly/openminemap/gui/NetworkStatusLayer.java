package net.mmly.openminemap.gui;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.network.NetworkState;
import org.jspecify.annotations.NonNull;

public class NetworkStatusLayer extends AbstractWidget {
    public NetworkStatusLayer() {
        super(0, 0, 26, 26, Component.nullToEmpty(""));
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        if (this.isHovered()) context.requestCursor(CursorTypes.POINTING_HAND);
    }

    public boolean shouldBeVisible() {
        return !Minecraft.getInstance().isLocalServer() && ConfigOption.SHOW_CONNECTION_STATUS.getAsBooleanFromValues(ConfigOption.Values.SHOW_HIDE);
    }

    protected void drawWidget() {
        if (!shouldBeVisible()) return;
        int winWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        UGraphics.fillZone(winWidth - 26, 0, 26, 26, MapScreen.backingColor);
        //if (MapScreen.semiTransparentUi) UContext.setTextureAlpha(UContext.SEMI_TRANSPARENT_UI_ALPHA);
        if (isHovered()) {
            UGraphics.drawTexture(NetworkState.getNetworkState().selectionIdentifier, winWidth - 24, 2, 22, 22, 22, 22);
            setTooltip(Tooltip.create(Component.translatable(NetworkState.getNetworkState().translationKey)));
        } else {
            setTooltip(null);
        }
        UGraphics.drawTexture(NetworkState.getNetworkState().identifier, winWidth - 23, 3, 20, 20, 20, 20);
        //UContext.resetTextureAlpha();
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }
}
