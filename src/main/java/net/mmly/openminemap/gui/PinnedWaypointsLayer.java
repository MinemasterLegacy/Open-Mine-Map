package net.mmly.openminemap.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.maps.OmmMap;
import net.mmly.openminemap.util.Waypoint;
import org.jspecify.annotations.NonNull;

import java.awt.*;

public class PinnedWaypointsLayer extends AbstractWidget {

    private static final Font FONT = Minecraft.getInstance().font;
    private static final int MARGIN = 2;
    private static final int HITBOX_SIZE = 20;
    private static final int WAYPOINT_RENDER_SIZE = HITBOX_SIZE - (MARGIN * 2); // how big the waypoints look
    private static Waypoint[] pinnedWaypoints;
    private static int menuSelection = -1;
    private int visibleWaypointCount = 0;
    private int maxHeight = HITBOX_SIZE;
    private int mouseY = 0;

    private int scrollOffset = 0;

    public PinnedWaypointsLayer() {
        super(0, 26, HITBOX_SIZE, HITBOX_SIZE, Component.nullToEmpty(""));
    }

    public void setRoundedHeight(int availableHeight) {
        maxHeight = Math.max(HITBOX_SIZE, availableHeight - (availableHeight % HITBOX_SIZE));
        visibleWaypointCount = Math.max(1, availableHeight / HITBOX_SIZE);
    }

    public static void resetSelection() {
        menuSelection = -1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (verticalAmount > 0) scrollOffset--;
        if (verticalAmount < 0) scrollOffset++;
        clampScroll();
        return false;
    }

    public void clampScroll() {
        scrollOffset = Math.clamp(scrollOffset, 0, Math.max(0, pinnedWaypoints.length - visibleWaypointCount));
    }

    public void drawWidget(GuiGraphicsExtractor context) {
        if (!visible) return;
        setHeight(Math.min(maxHeight, pinnedWaypoints.length * width));

        context.fill(getX(), getY(), getX() + width, getY() + height, MapScreen.backingColor);

        if (MapScreen.getRightClickMenuLocation() == null) menuSelection = -1;
        if (menuSelection > -1)
            UGraphics.drawBorder(getX() + MARGIN - 1, getY() + MARGIN - 1 + ((menuSelection - scrollOffset) * HITBOX_SIZE), WAYPOINT_RENDER_SIZE + 2, WAYPOINT_RENDER_SIZE + 2, 0xFFFFFCA8);

        if (isHovered()) {
            int selectedPosition = ((mouseY - getY()) / HITBOX_SIZE);
            int selectedWaypointId = selectedPosition + scrollOffset;
            UGraphics.drawBorder(getX() + MARGIN - 1, getY() + MARGIN - 1 + (selectedPosition * HITBOX_SIZE), WAYPOINT_RENDER_SIZE + 2, WAYPOINT_RENDER_SIZE + 2, 0xFFFFFFFF);
            if (ContextMenu.getDisplayType() == ContextMenuType.HIDDEN) {
                UGraphics.fillZone(getX() + width + 3, getY() + (selectedPosition * HITBOX_SIZE) + (HITBOX_SIZE / 2) - (FONT.lineHeight / 2) - 2, FONT.width(pinnedWaypoints[selectedWaypointId].name) + 3, FONT.lineHeight + 3, MapScreen.backingColor);
                context.text(FONT, pinnedWaypoints[selectedWaypointId].name, getX() + width + 5, getY() + (selectedPosition * HITBOX_SIZE) + (HITBOX_SIZE / 2) - (FONT.lineHeight / 2), RGBof(pinnedWaypoints[selectedWaypointId].color), true);
            }
        }

        clampScroll();
        for (int i = 0; i < Math.min(pinnedWaypoints.length, visibleWaypointCount); i++) {
            context.blit(GuiPipeline.TEXTURED, pinnedWaypoints[i + scrollOffset].identifier, getX() + MARGIN, getY() + (i * HITBOX_SIZE) + MARGIN, 0, 0, WAYPOINT_RENDER_SIZE, WAYPOINT_RENDER_SIZE, WAYPOINT_RENDER_SIZE, WAYPOINT_RENDER_SIZE);
        }

        if (visibleWaypointCount < pinnedWaypoints.length) {
            if (scrollOffset != 0) UGraphics.drawDottedHorizontalLine(getX(), getWidth(), getY(), 0xFFFFFFFF);
            if (scrollOffset != pinnedWaypoints.length - visibleWaypointCount)
                UGraphics.drawDottedHorizontalLine(getX(), getRight(), getBottom() - 1, 0xFFFFFFFF);
        }
    }

    private int RGBof(int HSB) {
        return 0xFF000000 | Color.HSBtoRGB(
                (float) ((HSB >> 16) & 0xFF) / 256,
                (float) ((HSB >> 8) & 0xFF) / 256,
                (float) (HSB & 0xFF) / 256);
    }

    public Waypoint getSelectedWaypoint() {
        return pinnedWaypoints[((mouseY - getY()) / HITBOX_SIZE) + scrollOffset];
    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled) {
        int selection = ((mouseY - getY()) / HITBOX_SIZE) + scrollOffset;
        if (ContextMenu.getDisplayType() == ContextMenuType.PINNED_WAYPOINT && MapScreen.getRightClickMenuLocation().name.equals(pinnedWaypoints[selection].name)) {
            ContextMenu.disableMenu();
        } else {
            ContextMenu.enableMenu(
                    ContextMenuType.PINNED_WAYPOINT,
                    getX() + width + MARGIN,
                    getY() + (selection - scrollOffset) * HITBOX_SIZE,
                    getSelectedWaypoint()
            );
            menuSelection = selection;


            ContextMenu.getInstance().setY(ContextMenu.getInstance().getY() - Math.max(0, ContextMenu.getInstance().getBottom() - getBottom()));
            ContextMenu.getInstance().setY(Math.max(MARGIN, ContextMenu.getInstance().getY()));
        }
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo input) {
        return input.button() == InputConstants.MOUSE_BUTTON_RIGHT || input.button() == InputConstants.MOUSE_BUTTON_LEFT;
    }

    public static void updatePinnedWaypoints() {
        int num = 0;
        for (Waypoint waypoint : OmmMap.getWaypoints()) {
            if (waypoint.pinned) num++;
        }

        pinnedWaypoints = new Waypoint[num];

        int i = 0;
        for (Waypoint waypoint : OmmMap.getWaypoints()) {
            if (waypoint.pinned) {
                pinnedWaypoints[i] = waypoint;
                i++;
            }
        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context) {
        this.mouseY = context.mouseY();
        if (this.isHovered()) context.requestCursor(CursorTypes.POINTING_HAND);
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }

}
