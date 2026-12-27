package net.mmly.openminemap.waypoint;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public class WaypointIconSelectButton extends AbstractWidget {

    String type;
    final int typeId;

    public WaypointIconSelectButton(int type) {
        super(0, 0, 7, 11, Component.nullToEmpty(""));
        if (type == -1) this.type = "left";
        if (type == 1) this.type = "right";
        typeId = type;
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {
        if (isHovered()) {
            graphics.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath("openminemap", "arrowselect/" + type + "selected.png"), getX(), getY(), 0, 0, width, height, 7, 11);
        } else {
            graphics.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath("openminemap", "arrowselect/" + type + ".png"), getX(), getY(), 0, 0, width, height, 7, 11);
        }
        if (this.isHovered()) graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    public void onClick() {
        WaypointScreen.instance.styleSelection = WaypointStyle.getByOrdinal(WaypointScreen.instance.styleSelection.ordinal() + typeId);
    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled) {
        onClick();
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {

    }
}