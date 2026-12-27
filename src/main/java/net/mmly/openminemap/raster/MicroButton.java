package net.mmly.openminemap.raster;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.mmly.openminemap.config.ConfigScreen;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ButtonState;
import net.mmly.openminemap.gui.ButtonLayer;
import net.mmly.openminemap.util.ColorUtil;
import net.mmly.openminemap.util.RasterProvider;
import org.jspecify.annotations.NonNull;

public class MicroButton extends AbstractWidget {

    public final MicroButtonFunction buttonFunction;
    private RasterLayerWidget parentWidget;
    public final LayerType layerType;
    private boolean apiKeyNeeded = false;
    private boolean disabled = false;

    private static final int DELETE_HOLD_DURATION_MS = 1000;
    private long deleteStartTime = -1;

    public MicroButton(int x, int y, MicroButtonFunction function, LayerType layerType) {
        super(x, y, 12, 12, Component.nullToEmpty(""));
        this.buttonFunction = function;
        this.layerType = layerType;
    }

    private void checkDisabled() {
        if (buttonFunction == MicroButtonFunction.UP) {
            disabled = RasterProvider.isTopOverlay(parentWidget.raster);
        }
        if (buttonFunction == MicroButtonFunction.DOWN) {
            disabled = RasterProvider.isBottomOverlay(parentWidget.raster);
        }
    }

    public void setParentWidget(RasterLayerWidget parentWidget) {
        this.parentWidget = parentWidget;
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        if (this.isHovered()) {
            context.requestCursor(disabled ? CursorTypes.POINTING_HAND : CursorTypes.NOT_ALLOWED);
        }
    }

    public void draw(int mouseX, int mouseY) {
        checkDisabled();
        if (!ButtonLayer.texturedButtons) UGraphics.drawButtonOnWidget(this, disabled, isMouseOver(mouseX, mouseY));
        UGraphics.drawTexture(
                buttonFunction.getTexture(disabled ? ButtonState.LOCKED : isMouseOver(mouseX, mouseY) ? ButtonState.HOVER : ButtonState.DEFAULT),
                getX(), getY(), width, height, 12, 12);

        if (apiKeyNeeded) {
            drawFlash();
            if (parentWidget.isHovered()) UGraphics.getContext().setTooltipForNextFrame(
                    Minecraft.getInstance().font,
                    Component.translatable("omm.raster.requires-api-key"),
                    mouseX,
                    mouseY
            );
        } else if (buttonFunction == MicroButtonFunction.DELETE) {
            if (isMouseOver(mouseX, mouseY)) UGraphics.getContext().setTooltipForNextFrame(
                    Minecraft.getInstance().font,
                    Component.translatable("omm.raster.hold-to-delete"),
                    mouseX,
                    mouseY
            );
            if (deleteStartTime != -1) parentWidget.setDeleteProgressPercent(deleteProgressPercent());
            if (!isMouseOver(mouseX, mouseY)) stopDeleteTimer(mouseX, mouseY);
        }
        if (isMouseOver(mouseX, mouseY))
            UGraphics.setCursorContext(disabled ? CursorTypes.NOT_ALLOWED : CursorTypes.POINTING_HAND);
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {

    }

    public void setApiKeyNeeded(boolean apiKeyNeeded) {
        this.apiKeyNeeded = apiKeyNeeded;
    }

    private void drawFlash() {
        int alpha = Math.abs(((int) (Util.getEpochMillis() >>> 3) % 256) - 128);
        int color = ColorUtil.setAlpha(alpha, 0xFFFFFFFF);
        if (ButtonLayer.texturedButtons) {
            UGraphics.fillZone(getX() + 1, getY(), getWidth() - 2, getHeight(), color);
            UGraphics.fillZone(getX(), getY() + 1, 1, getHeight() - 2, color);
            UGraphics.fillZone(getRight() - 1, getY() + 1, 1, getHeight() - 2, color);
        } else {
            UGraphics.fillWidget(this, color);
        }

    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled
    ) {
        if (disabled) return;
        Minecraft client = Minecraft.getInstance();
        switch (buttonFunction) {
            case EDIT: {
                switch (layerType) {
                    case null -> {
                        CreateRasterScreen.layerType = parentWidget.raster.layerType;
                        client.gui.setScreen(new CreateRasterScreen(parentWidget.raster));
                    }
                    case BASE -> client.gui.setScreen(new BaseRasterScreen(true));
                    case LOCAL_GEN -> {
                        client.gui.setScreen(new ConfigScreen());
                        ConfigScreen.getInstance().scrollToOverlay();
                    }
                    case OVERLAY -> client.gui.setScreen(new CreateRasterScreen(parentWidget.raster));
                }
                break;
            }
            case UP: {
                RasterProvider.moveForward(parentWidget.raster);
                //((ViewSetRastersScreen) MinecraftClient.getInstance().currentScreen).reloadRasterList();
                Minecraft.getInstance().gui.setScreen(new ViewSetRastersScreen(false));
                break;
            }
            case DOWN: {
                RasterProvider.moveBackwards(parentWidget.raster);
                //((ViewSetRastersScreen) MinecraftClient.getInstance().currentScreen).reloadRasterList();
                Minecraft.getInstance().gui.setScreen(new ViewSetRastersScreen(false));
                break;
            }
            case VISIBILITY: {
                RasterProvider.setVisibilityOf(parentWidget.raster, !RasterProvider.getVisibilityOf(parentWidget.raster));
                break;
            }
            case REMOVE: {
                RasterProvider.popOverlay(parentWidget.raster);
                Minecraft.getInstance().gui.setScreen(new ViewSetRastersScreen(false));
                break;
            }
            case INFO: {
                CreateRasterScreen.layerType = (Minecraft.getInstance().gui.screen() instanceof BaseRasterScreen ? LayerType.BASE : LayerType.OVERLAY);
                Minecraft.getInstance().gui.setScreen(new CreateRasterScreen(parentWidget.raster));
                break;
            }
            case DELETE: {
                startDeleteTimer();
                break;
            }
        }
    }

    private void startDeleteTimer() {
        deleteStartTime = Util.getEpochMillis();
    }

    private float deleteProgressPercent() {
        return Math.min(1f, (float) (Util.getEpochMillis() - deleteStartTime) / DELETE_HOLD_DURATION_MS);
    }

    private void stopDeleteTimer(double mouseX, double mouseY) {
        if (isMouseOver(mouseX, mouseY) && deleteProgressPercent() == 1f) {
            RasterProvider.deleteCustomRaster(parentWidget.raster);
            if (Minecraft.getInstance().gui.screen() instanceof BaseRasterScreen)
                Minecraft.getInstance().gui.setScreen(new BaseRasterScreen(false));
            if (Minecraft.getInstance().gui.screen() instanceof OverlayRasterScreen)
                Minecraft.getInstance().gui.setScreen(new OverlayRasterScreen(false));
        }
        parentWidget.setDeleteProgressPercent(0f);
        deleteStartTime = -1;
    }

    @Override
    public void onRelease(@NonNull MouseButtonEvent event) {
        super.onRelease(event);
        stopDeleteTimer(event.x(), event.y());
    }
}
