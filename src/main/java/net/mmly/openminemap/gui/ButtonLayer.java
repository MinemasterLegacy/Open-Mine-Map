package net.mmly.openminemap.gui;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.config.ConfigScreen;
import net.mmly.openminemap.config.MapConfigScreen;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ButtonFunction;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.hud.HudMap;
import net.mmly.openminemap.raster.CreateRasterScreen;
import net.mmly.openminemap.raster.ViewSetRastersScreen;
import net.mmly.openminemap.util.ConfigFile;
import net.mmly.openminemap.waypoint.WaypointScreen;
import org.jspecify.annotations.NonNull;

import java.util.Objects;
import java.util.function.BooleanSupplier;

public class ButtonLayer extends AbstractWidget {

    public static final int BUTTON_SIZE = 20;
    public static final int BUTTON_MARGIN = 4;
    public static boolean texturedButtons = ConfigOption.BUTTON_STYLE.getAsBooleanFromValues(ConfigOption.Values.BUTTON_STYLES);
    private final ButtonFunction FUNCTION;
    private final BooleanSupplier DISABLE_CONDITION;

    public ButtonLayer(ButtonFunction f) {
        this(0, 0, f);
    }

    public ButtonLayer(int x, int y, ButtonFunction f) {
        this(x, y, f, null);
    }

    public ButtonLayer(int x, int y, ButtonFunction f, BooleanSupplier disableCondition) {
        super(x, y, BUTTON_SIZE, BUTTON_SIZE, Component.empty());
        FUNCTION = f;
        this.DISABLE_CONDITION = Objects.requireNonNullElseGet(disableCondition, () -> () -> false);
    }

    public void drawWidget() {
        if (MapScreen.semiTransparentUi && !isHovered()) UGraphics.setTextureAlpha(UGraphics.SEMI_TRANSPARENT_UI_ALPHA);
        if (!texturedButtons) {
            UGraphics.drawButtonOnWidget(this, DISABLE_CONDITION.getAsBoolean(), isHovered());
            UGraphics.drawTexture(FUNCTION.getShadowTexture(), getX() + 1, getY() + 1, BUTTON_SIZE, BUTTON_SIZE);
        }
        UGraphics.drawTexture(
                FUNCTION.getIdentifier(DISABLE_CONDITION.getAsBoolean(), isHovered()),
                getX(),
                getY(),
                BUTTON_SIZE,
                BUTTON_SIZE
        );
        UGraphics.resetTextureAlpha();
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        if (this.isHovered())
            context.requestCursor(!DISABLE_CONDITION.getAsBoolean() ? CursorTypes.POINTING_HAND : CursorTypes.NOT_ALLOWED);
    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled) {
        ContextMenu.disableMenu();
        switch (FUNCTION) {
            case ZOOM_IN -> MapScreen.zoomIn();
            case ZOOM_OUT -> MapScreen.zoomOut();
            case RESET -> MapScreen.resetMap();
            case FOLLOW -> MapScreen.followPlayer(true);
            case CONFIG -> Minecraft.getInstance().gui.setScreen(new ConfigScreen());
            case EXIT -> exitCurrentScreen();
            case WAYPOINTS -> Minecraft.getInstance().gui.setScreen(new WaypointScreen());
            case CHECKMARK -> saveChangesAndExit();
            case RESET_CONFIG -> resetConfig();
            case RASTER -> Minecraft.getInstance().gui.setScreen(new ViewSetRastersScreen(true));
            case ADD -> {
            } //unused
            case ADD_RASTER -> CreateRasterScreen.getInstance().addRasterField();
            case REMOVE_RASTER -> CreateRasterScreen.getInstance().removeRasterField();
        }
    }

    private void exitCurrentScreen() {
        if (Minecraft.getInstance().gui.screen() == null) {
            OpenMineMap.LOGGER.error("Could not exit screen: Client screen is null!");
            return;
        }
        Minecraft.getInstance().gui.screen().onClose();
    }

    private void saveChangesAndExit() {
        if (Minecraft.getInstance().gui.screen() instanceof ConfigScreen) {
            ConfigScreen.getInstance().saveChanges();
            Minecraft.getInstance().gui.setScreen(
                    new MapScreen()
            );
            MapScreen.updateAltScreenMap(ConfigScreen.getInstance());
        } else if (Minecraft.getInstance().gui.screen() instanceof MapConfigScreen) {
            MapConfigScreen.saveChanges();
            MapScreen.updateAltScreenMap(Minecraft.getInstance().gui.screen(), null);
            Minecraft.getInstance().gui.setScreen(null);
        }
    }

    private void resetConfig() {
        HudMap.map.setRenderPositionAndSize(
                Integer.parseInt(ConfigFile.readDefaultParameter(ConfigOption.HUD_MAP_X)),
                Integer.parseInt(ConfigFile.readDefaultParameter(ConfigOption.HUD_MAP_Y)),
                Integer.parseInt(ConfigFile.readDefaultParameter(ConfigOption.HUD_MAP_WIDTH)),
                Integer.parseInt(ConfigFile.readDefaultParameter(ConfigOption.HUD_MAP_HEIGHT))
        );
        HudMap.hudCompassX = Integer.parseInt(ConfigFile.readDefaultParameter(ConfigOption.HUD_COMPASS_X));
        HudMap.hudCompassY = Integer.parseInt(ConfigFile.readDefaultParameter(ConfigOption.HUD_COMPASS_Y));
        HudMap.hudCompassWidth = Integer.parseInt(ConfigFile.readDefaultParameter(ConfigOption.HUD_COMPASS_WIDTH));
        MapConfigScreen.updateResizePos();
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }

}
