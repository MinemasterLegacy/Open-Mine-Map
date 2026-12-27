package net.mmly.openminemap.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.maps.OmmMap;
import org.joml.Matrix3x2fStack;

public class DirectionIndicator { //todo this does not need to be a class

    private static final Identifier TEX_INDICATOR = Identifier.fromNamespaceAndPath("openminemap", "rotatabledirectionindicator.png");
    private static final Identifier TEX_PLAYER_INDICATOR = Identifier.fromNamespaceAndPath("openminemap", "rotatabledirectionedplayer.png");

    public static void draw(GuiGraphicsExtractor context, double rotation, int x, int y, boolean indicatorOnly) {
        int size = OmmMap.PLAYERSIZE * 3;
        Matrix3x2fStack matrices = context.pose();

        matrices.pushMatrix();
        matrices.rotateAbout((float) Math.toRadians(rotation), x + (float) size / 2, y + (float) size / 2);
        context.blit(GuiPipeline.TEXTURED, indicatorOnly ? TEX_PLAYER_INDICATOR : TEX_INDICATOR, x, y, 0, 0, size, size, size, size);

        matrices.popMatrix();
    }
}
