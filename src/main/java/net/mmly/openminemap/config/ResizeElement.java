package net.mmly.openminemap.config;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.enums.ResizeDirection;
import net.mmly.openminemap.hud.HudMap;
import org.jspecify.annotations.NonNull;

public class ResizeElement extends AbstractWidget {

    Identifier texture;
    ResizeDirection direction;
    double moveRemainder;

    //for parameter direction - up:0 right:1 down:2 left:3
    public ResizeElement(int x, int y, ResizeDirection direction) {
        super(x, y, 0, 0, Component.empty());
        this.direction = direction;
        this.texture = direction.identifier;
        setWidth(direction.width());
        setHeight(direction.height());
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        //context.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), 0xFF0000FF);
        if (isHovered()) context.requestCursor(direction.isVertical() ? CursorTypes.RESIZE_NS : CursorTypes.RESIZE_EW);

    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {}


    @Override
    protected void onDrag(MouseButtonEvent click, double offsetX, double offsetY) {
        if (direction.isHorizontal()) {
            switch (direction) {
                case ResizeDirection.RIGHT_MAP: {
                    int change = (int) (offsetX + moveRemainder);
                    HudMap.map.setWidthFromRight(HudMap.map.getRenderAreaWidth() + change, HudMap.MIN_SIZE);
                    MapConfigScreen.updateResizePos();
                    break;
                } case ResizeDirection.LEFT_MAP: {
                    int change = (int) (offsetX + moveRemainder);
                    HudMap.map.setWidthFromLeft(HudMap.map.getRenderAreaWidth() - change, HudMap.MIN_SIZE);
                    MapConfigScreen.updateResizePos();
                    break;
                } case ResizeDirection.LEFT_COMPASS: {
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
                } case ResizeDirection.RIGHT_COMPASS: {
                    int change = (int) (offsetX + moveRemainder);
                    if (HudMap.hudCompassWidth + change < HudMap.MIN_SIZE) HudMap.hudCompassWidth = HudMap.MIN_SIZE;
                    else HudMap.hudCompassWidth += change;
                    MapConfigScreen.updateResizePos();
                    break;
                }
            }
            moveRemainder = (offsetX + moveRemainder) % 1;
        } else /*(plane == ResizePlane.VERTICAL)*/ {
            switch (direction) {
                case ResizeDirection.UP_MAP: {
                    int change = (int) (offsetY + moveRemainder);
                    HudMap.map.setHeightFromTop(HudMap.map.getRenderAreaHeight() - change, HudMap.MIN_SIZE);
                    MapConfigScreen.updateResizePos();
                    break;
                } case ResizeDirection.DOWN_MAP: {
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
        context.blit(GuiPipeline.TEXTURED, texture, getX(), getY(), 0, 0, getWidth(), getHeight(), getWidth(), getHeight());
    }

    /*
    //unused, element position resetting is handled by MapConfigScreen.updateResizePos()
    public void resetPosition() {
        switch (direction) {
            case ResizeDirection.UP_MAP: setPosition((HudMap.hudMapX + HudMap.hudMapX2) / 2 - 10, HudMap.hudMapY - 4);
            case ResizeDirection.DOWN_MAP: setPosition((HudMap.hudMapX + HudMap.hudMapX2) / 2 - 10, HudMap.hudMapY2 - 3);
            case ResizeDirection.RIGHT_MAP: setPosition(HudMap.hudMapX2 - 3, (HudMap.hudMapY2 + HudMap.hudMapY) / 2 - 10);
            case ResizeDirection.LEFT_MAP: setPosition(HudMap.hudMapX - 4, (HudMap.hudMapY2 + HudMap.hudMapY) / 2 - 10);
            case ResizeDirection.RIGHT_COMPASS: setPosition(HudMap.hudCompassX + HudMap.hudCompassWidth - 3, HudMap.hudCompassY - 2);
            case ResizeDirection.LEFT_COMPASS: setPosition(HudMap.hudCompassX - 4, HudMap.hudCompassY - 2);
        }
    }

     */

    //code fo versions 1.1.0 and earlier (onDrag was not used)
    /*
    @Override
    public void onClick(double mouseX, double mouseY) {
        startMouseX = mouseX;
        startMouseY = mouseY;
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        switch (direction) {
            case 0: {
                if (HudMap.hudMapHeight + (int) (startMouseY - mouseY) < 20) {
                    HudMap.hudMapY = (HudMap.hudMapY + HudMap.hudMapHeight - 20);
                    HudMap.hudMapHeight = 20;
                } else {
                    HudMap.hudMapY -= (int) (startMouseY - mouseY);
                    HudMap.hudMapHeight += (int) (startMouseY - mouseY);
                }
                break;
            } case 1: {
                if (HudMap.hudMapWidth + (int) (mouseX - startMouseX) < 20) {
                    HudMap.hudMapWidth = 20;
                } else {
                    HudMap.hudMapWidth += (int) (mouseX - startMouseX);
                }
                break;
            } case 2: {
                if (HudMap.hudMapHeight + (int) (mouseY - startMouseY) < 20) {
                    HudMap.hudMapHeight = 20;
                } else {
                    HudMap.hudMapHeight += (int) (mouseY - startMouseY);
                }
                break;
            } case 3: {
                if (HudMap.hudMapWidth + (int) (startMouseX - mouseX) < 20) {
                    HudMap.hudMapX = (HudMap.hudMapX + HudMap.hudMapWidth - 20);
                    HudMap.hudMapWidth = 20;
                } else {
                    HudMap.hudMapX -= (int) (startMouseX - mouseX);
                    HudMap.hudMapWidth += (int) (startMouseX - mouseX);
                }
                break;
            } case 4: {
                if (HudMap.hudCompassWidth + (int) (startMouseX - mouseX) < 20) {
                    HudMap.hudCompassX = (HudMap.hudCompassX + HudMap.hudCompassWidth - 20);
                    HudMap.hudCompassWidth = 20;
                } else {
                    HudMap.hudCompassX -= (int) (startMouseX - mouseX);
                    HudMap.hudCompassWidth += (int) (startMouseX - mouseX);
                }
                break;
            } case 5: {
                if (HudMap.hudCompassWidth + (int) (mouseX - startMouseX) < 20) {
                    HudMap.hudCompassWidth = 20;
                } else {
                    HudMap.hudCompassWidth += (int) (mouseX - startMouseX);
                }
                break;
            }
        }
        MapConfigScreen.updateResizePos();
    }

     */
}
