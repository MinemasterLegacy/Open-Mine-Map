package net.mmly.openminemap.waypoint;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.draw.UGraphics;
import org.jspecify.annotations.NonNull;

import java.awt.*;

public class ColorSliderWidget extends AbstractWidget {

    private static final Identifier TEX_SPECTRUM = Identifier.fromNamespaceAndPath("openminemap", "colorspectrum.png");
    private final HsvChannel CHANNEL;

    public static final float defaultHue = 0.614F;
    public static final float defaultSaturation = 1;
    public static final float defaultValue = 0.5098F;

    public static float hue = defaultHue;
    public static float saturation = defaultSaturation;
    public static float value = defaultValue;

    public ColorSliderWidget(int x, int y, int width, int height, HsvChannel channel) {
        super(x, y, width, height, Component.nullToEmpty(""));
        this.CHANNEL = channel;
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {
        switch (CHANNEL) {
            case HUE -> {
                graphics.blit(GuiPipeline.TEXTURED, TEX_SPECTRUM, getX(), getY(), 0, 0, width, height, width, height);
                drawSelectionBox(hue);
            }
            case SATURATION -> {
                graphics.fillGradient(getX() + width, getY() + height, getX(), getY(), Color.HSBtoRGB(hue, 1, 1), 0xFFFFFFFF);
                drawSelectionBox(saturation);
            }
            case VALUE -> {
                graphics.fillGradient(getX() + width, getY() + height, getX(), getY(), Color.HSBtoRGB(hue, 1, 1), 0xFF000000);
                drawSelectionBox(value);
            }
        }
    }

    private void drawSelectionBox(float channelValue) {
        UGraphics.drawBorder(getX() - 1, (int) (getY() - 1 + ((height - 1) * channelValue)), width + 2, 3, 0xFF888888);
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }

    @Override
    protected void onDrag(@NonNull MouseButtonEvent event, double offsetX, double offsetY) {
        super.onDrag(event, offsetX, offsetY);
        switch (CHANNEL) {
            case HUE -> hue = Math.clamp((float) (event.y() - getY()) / (height - 1), 0, 1);
            case SATURATION -> saturation = Math.clamp((float) (event.y() - getY()) / (height - 1), 0, 1);
            case VALUE -> value = Math.clamp((float) (event.y() - getY()) / (height - 1), 0, 1);
        }
    }

    public static void setColor(float hue, float saturation, float value) {
        ColorSliderWidget.hue = hue;
        ColorSliderWidget.saturation = saturation;
        ColorSliderWidget.value = value;
    }

    public static void setColor(int hsb) {
        ColorSliderWidget.hue = (float) ((hsb & 0xFF0000) >> 16) / 255;
        ColorSliderWidget.saturation = (float) ((hsb & 0x00FF00) >> 8) / 255;
        ColorSliderWidget.value = (float) (hsb & 0x0000FF) / 255;
        //System.out.println(ColorSliderWidget.hue +"\t"+ ColorSliderWidget.saturation +"\t"+ ColorSliderWidget.value +"\t");
    }

}
