package net.mmly.openminemap.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.draw.Justify;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.map.PlayerAttributes;
import net.mmly.openminemap.projection.CoordinateValueError;
import net.mmly.openminemap.projection.Projection;
import net.mmly.openminemap.util.UnitConvert;
import org.jspecify.annotations.NonNull;

public class CoordinateInfoLayer extends AbstractWidget {

    private static final String NULL_COORDINATE_STRING = "-.-";
    private static final String MAX_LENGTH_COORDINATE_STRING = "-99.99999°, -999.99999°";
    private static final String MAX_LENGTH_DISTORTION_STRING = "9.9999 ±9.9999°";
    private static final int LINE_HEIGHT = 16;
    private static final int MIN_WIDTH = 24;
    private static final int TEXT_MARGIN = 4;
    private static final boolean MOUSE_COORDS = true;
    private static final boolean PLAYER_COORDS = true;
    private final boolean DISTORTION;

    public CoordinateInfoLayer() {
        super(0, 0, 0, 0, Component.nullToEmpty(""));
        setWidth(getMaxWidth(Minecraft.getInstance().font));
        DISTORTION = ConfigOption.DISTORTION_DISPLAY.getAsBooleanFromValues(ConfigOption.Values.ON_OFF);
        setHeight(
                (MOUSE_COORDS ? LINE_HEIGHT : 0) +
                        (PLAYER_COORDS ? LINE_HEIGHT : 0) +
                        (DISTORTION ? LINE_HEIGHT : 0)
        );
    }

    private int getMaxWidth(Font textRenderer) {
        return Math.max(
                Math.max(
                        Math.max(
                                MOUSE_COORDS ? textRenderer.width(Component.translatable("omm.fullscreen.mouse-coordinates-label").getString() + MAX_LENGTH_COORDINATE_STRING) : 0,
                                PLAYER_COORDS ? textRenderer.width(Component.translatable("omm.fullscreen.player-coordinates-label").getString() + MAX_LENGTH_COORDINATE_STRING) : 0
                        ),
                        DISTORTION ? textRenderer.width(Component.translatable("omm.fullscreen.distortion-label").getString() + MAX_LENGTH_DISTORTION_STRING) : 0
                ),
                MIN_WIDTH
        ) + 2 * TEXT_MARGIN;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context) {
        setY(context.guiHeight()
                - (DISTORTION ? LINE_HEIGHT : 0)
                - (PLAYER_COORDS ? LINE_HEIGHT : 0)
                - (MOUSE_COORDS ? LINE_HEIGHT : 0)
        );
    }

    public void drawWidget(int windowHeight) {
        String mouseDisplayLong = NULL_COORDINATE_STRING;
        String mouseDisplayLat = NULL_COORDINATE_STRING;
        String playerDisplayLat = NULL_COORDINATE_STRING;
        String playerDisplayLon = NULL_COORDINATE_STRING;
        String distortionBaseDisplay = NULL_COORDINATE_STRING;
        String distortionMarginDisplay = NULL_COORDINATE_STRING;
        // ±

        if (MapScreen.map.mouseInBounds()) {
            mouseDisplayLong = UnitConvert.floorToPlace(MapScreen.map.getMouseLong(), 5);
            mouseDisplayLat = UnitConvert.floorToPlace(MapScreen.map.getMouseLat(), 5);
        }
        if (PlayerAttributes.positionIsValid()) {
            double lon = PlayerAttributes.getLongitude();
            double lat = PlayerAttributes.getLatitude();
            playerDisplayLon = UnitConvert.floorToPlace(lon, 5);
            playerDisplayLat = UnitConvert.floorToPlace(lat, 5);
            try {
                double[] distortion = Projection.getDistortion(lon, lat);
                if (distortion[0] >= 10) distortionBaseDisplay = ">10.0";
                else distortionBaseDisplay = UnitConvert.floorToPlace(distortion[0], 4);
                if (distortion[1] >= 10) distortionMarginDisplay = ">10.0";
                else distortionMarginDisplay = UnitConvert.floorToPlace(distortion[1], 4);
            } catch (CoordinateValueError ignored) {
            }
        } else {
            MapScreen.map.setFollowPlayer(false);
        }

        int lineNum = 0;
        if (DISTORTION) {
            drawTextLine(
                    Minecraft.getInstance().font,
                    Component.translatable("omm.fullscreen.distortion-label").getString() + distortionBaseDisplay + " ±" + distortionMarginDisplay + "°",
                    ++lineNum,
                    windowHeight);
        }
        if (PLAYER_COORDS) {
            drawTextLine(
                    Minecraft.getInstance().font,
                    Component.translatable("omm.fullscreen.player-coordinates-label").getString() + playerDisplayLat + "°, " + playerDisplayLon + "°",
                    ++lineNum,
                    windowHeight);
        }
        if (MOUSE_COORDS) {
            drawTextLine(
                    Minecraft.getInstance().font,
                    Component.translatable("omm.fullscreen.mouse-coordinates-label").getString() + mouseDisplayLat + "°, " + mouseDisplayLong + "°",
                    ++lineNum,
                    windowHeight);
        }

    }

    private void drawTextLine(Font renderer, String text, int num, int windowHeight) {
        UGraphics.fillZone(0, windowHeight - num * LINE_HEIGHT, TEXT_MARGIN * 2 + renderer.width(Component.nullToEmpty(text)), LINE_HEIGHT, MapScreen.backingColor);
        UGraphics.drawJustifiedText(Component.nullToEmpty(text), Justify.LEFT, TEXT_MARGIN, TEXT_MARGIN + windowHeight - num * LINE_HEIGHT, MapScreen.getPlainTextColor(), true);
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }
}
