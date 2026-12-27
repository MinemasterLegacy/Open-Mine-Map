package net.mmly.openminemap.config;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.enums.ResizeDirection;
import net.mmly.openminemap.hud.HudMap;
import org.jspecify.annotations.NonNull;

public class ResizeElement extends AbstractWidget {

    private final Identifier TEX;
    private final ResizeDirection DIRECTION;
    private double moveRemainder;

    public ResizeElement(ResizeDirection direction) {
        super(0, 0, 0, 0, Component.empty());
        this.DIRECTION = direction;
        this.TEX = direction.TEXTURE;
        setWidth(direction.width());
        setHeight(direction.height());
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        if (isHovered()) context.requestCursor(DIRECTION.isVertical() ? CursorTypes.RESIZE_NS : CursorTypes.RESIZE_EW);
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }

    @Override
    protected void onDrag(@NonNull MouseButtonEvent event, double offsetX, double offsetY) {
        if (DIRECTION.isHorizontal()) {
            switch (DIRECTION) {
                case ResizeDirection.RIGHT_MAP: {
                    int change = (int) (offsetX + moveRemainder);
                    HudMap.map.setWidthFromRight(HudMap.map.getRenderAreaWidth() + change, HudMap.MIN_SIZE);
                    MapConfigScreen.updateResizePos();
                    break;
                }
                case ResizeDirection.LEFT_MAP: {
                    int change = (int) (offsetX + moveRemainder);
                    HudMap.map.setWidthFromLeft(HudMap.map.getRenderAreaWidth() - change, HudMap.MIN_SIZE);
                    MapConfigScreen.updateResizePos();
                    break;
                }
                case ResizeDirection.LEFT_COMPASS: {
                    int change = (int) (offsetX + moveRemainder);
                    if (HudMap.hudCompassWidth - change < HudMap.MIN_SIZE) {
                        HudMap.hudCompassX = HudMap.hudCompassX + HudMap.hudCompassWidth - HudMap.MIN_SIZE;
                        HudMap.hudCompassWidth = HudMap.MIN_SIZE;
                    } else {
                        HudMap.hudCompassX += change;
                        HudMap.hudCompassWidth -= change;
                    }
                    MapConfigScreen.updateResizePos();
                    break;
                }
                case ResizeDirection.RIGHT_COMPASS: {
                    int change = (int) (offsetX + moveRemainder);
                    if (HudMap.hudCompassWidth + change < HudMap.MIN_SIZE) HudMap.hudCompassWidth = HudMap.MIN_SIZE;
                    else HudMap.hudCompassWidth += change;
                    MapConfigScreen.updateResizePos();
                    break;
                }
            }
            moveRemainder = (offsetX + moveRemainder) % 1;
        } else /*(plane == ResizePlane.VERTICAL)*/ {
            switch (DIRECTION) {
                case ResizeDirection.UP_MAP: {
                    int change = (int) (offsetY + moveRemainder);
                    HudMap.map.setHeightFromTop(HudMap.map.getRenderAreaHeight() - change, HudMap.MIN_SIZE);
                    MapConfigScreen.updateResizePos();
                    break;
                }
                case ResizeDirection.DOWN_MAP: {
                    int change = (int) (offsetY + moveRemainder);
                    HudMap.map.setHeightFromBottom(HudMap.map.getRenderAreaHeight() + change, HudMap.MIN_SIZE);
                    MapConfigScreen.updateResizePos();
                    break;
                }
            }
            moveRemainder = (offsetY + moveRemainder) % 1;
        }
    }

    public void drawWidget(GuiGraphicsExtractor context) {
        context.blit(GuiPipeline.TEXTURED, TEX, getX(), getY(), 0, 0, getWidth(), getHeight(), getWidth(), getHeight());
    }
}
