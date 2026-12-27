package net.mmly.openminemap.search;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.gui.ButtonLayer;
import net.mmly.openminemap.gui.MapScreen;
import net.mmly.openminemap.util.ColorUtil;
import org.jspecify.annotations.NonNull;

public class SearchButtonLayer extends AbstractWidget {
    public SearchButtonLayer(int x, int y) {
        super(x, y, 20, 20, Component.nullToEmpty(""));
    }

    private static final Identifier TEX_DEFAULT = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/default/search.png");
    private static final Identifier TEX_HIGHLIGHTED = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/hover/search.png");
    private static final Identifier TEX_DISABLED = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/locked/search.png");
    private static final Identifier TEX_GEN = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/generated/search.png");
    private static final Identifier TEX_GEN_SHADOW = ColorUtil.getColoredIdentifier(TEX_GEN, 0x00003e);
    private static final Identifier TEX_GEN_DARK = ColorUtil.getColoredIdentifier(TEX_GEN, 0x00007f);

    public void drawWidget() {
        if (!ButtonLayer.texturedButtons) {
            UGraphics.drawButtonOnWidget(this, MapScreen.searchMenuEnabled() && !isHovered(), isHovered());
            UGraphics.drawTexture(TEX_GEN_SHADOW, getX() + 1, getY() + 1, getWidth(), getHeight());
        }
        UGraphics.drawTexture(getIdentifier(MapScreen.searchMenuEnabled(), isHovered()), getX(), getY(), getWidth(), getHeight());
    }

    @Override
    public void setFocused(boolean focused) {
        //if (focused) MapScreen.semiTransparentUi = true;
        super.setFocused(focused);
    }

    private Identifier getIdentifier(boolean disabled, boolean highlighted) {
        if (!ButtonLayer.texturedButtons) {
            if (highlighted) return TEX_GEN;
            if (disabled) return TEX_GEN_DARK;
            return TEX_GEN;
        }
        if (highlighted) return TEX_HIGHLIGHTED;
        if (disabled) return TEX_DISABLED;
        return TEX_DEFAULT;
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        if (this.isHovered()) {
            context.requestCursor(CursorTypes.POINTING_HAND);
        }
    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled) {
        MapScreen.toggleSearchMenu(!MapScreen.searchMenuEnabled());
        if (MapScreen.searchMenuEnabled()) MapScreen.getInstance().jumpToSearchBox();
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent event) {
        MapScreen.getInstance().jumpToSearchBox(event);
        return true;
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {

    }
}
