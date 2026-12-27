package net.mmly.openminemap.waypoint;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.OpenMineMapClient;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.gui.ContextMenu;
import net.mmly.openminemap.gui.ContextMenuType;
import net.mmly.openminemap.util.Waypoint;
import net.mmly.openminemap.util.WaypointFile;
import org.jspecify.annotations.NonNull;

import java.time.Duration;

public class WaypointEntryWidget extends AbstractWidget {

    private static final Font FONT = Minecraft.getInstance().font;
    private static final int SELECTION_SIZE = 14;
    private final Waypoint waypoint;

    private static final Identifier editId = Identifier.fromNamespaceAndPath("openminemap", "waypoints/gui/edit.png");
    private static final Identifier pinOnId = Identifier.fromNamespaceAndPath("openminemap", "waypoints/gui/pinon.png");
    private static final Identifier pinOffId = Identifier.fromNamespaceAndPath("openminemap", "waypoints/gui/pinoff.png");
    private static final Identifier viewOnId = Identifier.fromNamespaceAndPath("openminemap", "waypoints/gui/viewon.png");
    private static final Identifier viewOffId = Identifier.fromNamespaceAndPath("openminemap", "waypoints/gui/viewoff.png");

    private static final int selectedColor = 0xFFFFFFFF;
    private static final int idleColor = 0xFF808080;
    private static final int hoverColor = 0xFFB0B0B0;
    private static final int editingColor = 0xFFFFFCA8;

    private boolean visibleWaypoint;
    private boolean pinnedWaypoint;
    private Selection selection = Selection.NONE;

    private int mx = 0;
    private int my = 0;

    private AnchorWidget anchor;
    private int lastCheckedButton = 0;

    private static final Component[] tooltipMessages = new Component[]{
            Component.translatable("omm.waypoints.button.edit"),
            Component.translatable("omm.waypoints.button.view"),
            Component.translatable("omm.waypoints.button.pin"),
    };

    public WaypointEntryWidget(Component message, Waypoint waypoint, boolean pinned, boolean visible) {
        super(10, 0, 0, 20, message);
        this.waypoint = waypoint;
        this.visibleWaypoint = visible;
        this.pinnedWaypoint = pinned;
    }

    private void setPinned(boolean pinned) {
        if (WaypointFile.setWaypointPinned(waypoint.name, pinned)) {
            this.pinnedWaypoint = pinned;
        } else {
            OpenMineMapClient.debugMessages.add("OpenMineMap: Waypoint property change failed");
        }
    }

    public void setVisible(boolean visible) {
        if (WaypointFile.setWaypointVisibility(waypoint.name, visible)) {
            this.visibleWaypoint = visible;
        } else {
            OpenMineMapClient.debugMessages.add("OpenMineMap: Waypoint property change failed");
        }
    }

    private void editThisWaypoint() {
        WaypointScreen.getInstance().enableEditMode(waypoint);
    }

    public void setAnchor(AnchorWidget anchor) {
        this.anchor = anchor;
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo input) {
        this.lastCheckedButton = input.button();
        return lastCheckedButton == InputConstants.MOUSE_BUTTON_LEFT || lastCheckedButton == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    @Override
    public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {

        if (!anchor.drawNow) return;

        mx = graphics.mouseX();
        my = graphics.mouseY();

        setX(anchor.getX());
        setY(anchor.getY());
        setWidth(anchor.getWidth());

        int borderColor = WaypointScreen.instance.editingWaypointName.equals(waypoint.name) ? editingColor : (isFocused() ? selectedColor : (isHovered() ? hoverColor : idleColor));

        graphics.blit(GuiPipeline.TEXTURED, waypoint.identifier, getX() + 3, getY() + 3, 0, 0, SELECTION_SIZE, SELECTION_SIZE, SELECTION_SIZE, SELECTION_SIZE);

        int xMod = 0;
        selection = Selection.NONE;
        if (mx < getRight() - 51) {
            setTooltip(Tooltip.create(Component.nullToEmpty(waypoint.name)));
            setTooltipDelay(Duration.ofMillis(1000));
        }
        for (Identifier i : new Identifier[]{editId, visibleWaypoint ? viewOnId : viewOffId, pinnedWaypoint ? pinOnId : pinOffId}) {
            graphics.blit(GuiPipeline.TEXTURED, i, getX() + width - 17 - (xMod * 16), getY() + 3, 0, 0, SELECTION_SIZE, SELECTION_SIZE, SELECTION_SIZE, SELECTION_SIZE);
            if (mouseIsInSelectionArea(getX() + width - 17 - (xMod * 16), getY() + 3)) { //fixme clicking not working
                setTooltip(Tooltip.create(tooltipMessages[xMod]));
                setTooltipDelay(Duration.ZERO);
                selection = Selection.getById(xMod + 1);
                if (this.isHovered()) graphics.requestCursor(CursorTypes.POINTING_HAND);

            }
            xMod++;
        }

        if (!(
                (getY() >= ContextMenu.getInstance().getY() && getY() < ContextMenu.getInstance().getBottom()) ||
                        (getBottom() < ContextMenu.getInstance().getBottom() && getY() >= ContextMenu.getInstance().getY())
        )) {
            graphics.enableScissor(0, 0, getX() + width - 52, Minecraft.getInstance().getWindow().getGuiScaledHeight());
            graphics.text(FONT, WaypointScreen.instance.editingWaypointName.equals(waypoint.name) ? Component.translatable("omm.waypoints.editing").withStyle(ChatFormatting.BOLD) : Component.literal(waypoint.name), getX() + 23, getY() + (height / 2) - (FONT.lineHeight / 2), 0xFFFFFFFF, true);
            graphics.disableScissor();
        }

        UGraphics.drawBorder(getX(), getY(), getWidth(), getHeight(), borderColor);
        graphics.verticalLine(getX() + width - 52, getY(), getY() + height, borderColor);
        graphics.verticalLine(getX() + 19, getY(), getY() + height, borderColor);

    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput graphics) {

    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled) {

        if (lastCheckedButton == 1) {
            ContextMenu.enableMenu(
                    ContextMenuType.SCREEN_WAYPOINT,
                    getX(),
                    getY() + height,
                    this.waypoint
            );
            return;
        }

        if (selection == Selection.VIEW) {
            setVisible(!visibleWaypoint);
        }
        if (selection == Selection.PIN) {
            setPinned(!pinnedWaypoint);
        }
        if (selection == Selection.EDIT) {
            if (WaypointScreen.instance.editingWaypointName.equals(waypoint.name)) {
                WaypointScreen.instance.exitEditMode();
            } else {
                editThisWaypoint();
            }

        }
    }

    private boolean mouseIsInSelectionArea(int x, int y) {
        return mx >= x && my >= y && mx <= x + SELECTION_SIZE && my <= y + SELECTION_SIZE;
    }
}

enum Selection {
    NONE,
    EDIT,
    VIEW,
    PIN;

    public static Selection getById(int i) {
        return switch (i) {
            case 1 -> EDIT;
            case 2 -> VIEW;
            case 3 -> PIN;
            default -> NONE;
        };
    }
}