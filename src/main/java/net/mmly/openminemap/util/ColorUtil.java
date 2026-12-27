package net.mmly.openminemap.util;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Util;
import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.waypoint.WaypointScreen;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

public class ColorUtil {

    private static int pathInt = 0;

    /// Input values range 0-255
    public static int argb(int alpha, int red, int green, int blue) {
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    /// Returns as \[alpha, red, green, blue\] ranging 0-255
    public static int[] decompose(int argb) {
        return new int[]{
                (argb & 0xFF000000) >>> 24,
                (argb & 0x00FF0000) >>> 16,
                (argb & 0x0000FF00) >>> 8,
                argb & 0x000000FF
        };
    }

    /// Ranges from 0 (no change) to 1 (full white). Alpha is not affected.
    @SuppressWarnings("unused")
    public static int lighten(int argb, float percent) {
        int[] channels = decompose(argb);
        percent = Math.clamp(percent, 0, 1);
        return argb(
                channels[0],
                (channels[1] + ((int) ((255 - channels[1]) * percent))),
                (channels[2] + ((int) ((255 - channels[2]) * percent))),
                (channels[3] + ((int) ((255 - channels[3]) * percent)))
        );
    }

    /// Ranges from 0 (no change) to 1 (full black). Alpha is not affected.
    public static int darken(int argb, double percent) {
        int[] channels = decompose(argb);
        percent = -1 * (Math.clamp(percent, 0, 1) - 1);
        return argb(
                channels[0],
                ((int) (channels[1] * percent)),
                ((int) (channels[2] * percent)),
                ((int) (channels[3] * percent))
        );
    }

    /// Alpha should be a value in the range of 0-255
    public static int setAlpha(int alpha, int argb) {
        alpha = Math.clamp(alpha, 0, 255);
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }

    public static int average(int argb1, int argb2) {
        int[] color1 = decompose(argb1);
        int[] color2 = decompose(argb2);

        return argb(
                (color1[0] + color2[0]) / 2,
                (color1[1] + color2[1]) / 2,
                (color1[2] + color2[2]) / 2,
                (color1[3] + color2[3]) / 2
        );

    }

    /// Same as ::hsl
    /// Alpha: 0-255
    /// Hue: 0-360
    /// Saturation: 0-1
    /// Brightness: 0-1
    public static int hsb(int alpha, int hue, float saturation, float brightness) {
        return setAlpha(alpha, Color.HSBtoRGB((float) hue / 360, saturation, brightness));
    }

    /// Same as ::hsb
    /// Alpha: 0-255
    /// Hue: 0-360
    /// Saturation: 0-1
    /// Brightness: 0-1
    public static int hsl(int alpha, int hue, float saturation, float brightness) {
        return hsb(alpha, hue, saturation, brightness);
    }

    /// Alpha: 0-255
    /// Hue: 0-360
    /// Saturation: 0-1
    /// Value: 0-1
    @SuppressWarnings("unused")
    public static int hsv(int alpha, int hue, float saturation, float value) {
        float light = value * (1 - saturation / 2);
        return hsb(
                alpha,
                hue,
                light % 1 == 0 ? 0 : (value - light) / Math.min(light, 1 - light),
                light
        );
    }

    @SuppressWarnings("unused")
    private static int oppositeColorOf(int argb) {
        int blue = argb & 0x000000FF;
        int green = (argb >> 8) & 0x000000FF;
        int red = (argb >> 16) & 0x000000FF;
        int alpha = (argb >> 24) & 0x000000FF;

        return (alpha << 24) | (Math.abs(red - 256) << 16) | (Math.abs(green - 256) << 8) | Math.abs(blue - 256);
    }

    public static int getCurrentRainbowColor() {
        return hsl(255, (int) ((Util.getEpochMillis() >>> 6) % 360), 0.95f, 0.75f);
    }

    public static Identifier getColoredIdentifier(Identifier identifier, int colorHSV) {
        Minecraft client = Minecraft.getInstance();

        int value = colorHSV & 0x0000FF;
        int saturation = (colorHSV >> 8) & 0x0000FF;
        int hue = (colorHSV >> 16) & 0x0000FF;

        try {
            Optional<Resource> resource = client.getResourceManager().getResource(identifier);
            if (resource.isEmpty()) {
                OpenMineMap.LOGGER.warn("Unable to colorize image: Image resource is empty");
                return identifier;
            }
            BufferedImage image = ImageIO.read(resource.get().open());
            WaypointScreen.colorize(image, (float) hue / 256, (float) saturation / 256, (float) value / 256);

            ByteArrayOutputStream os = new ByteArrayOutputStream();
            ImageIO.write(image, "png", os);
            InputStream is = new ByteArrayInputStream(os.toByteArray());
            NativeImage nImage = NativeImage.read(is);

            Identifier wayIdent = Identifier.fromNamespaceAndPath("openminemap", "recolored-texture-" + pathInt);
            TextureResources resources = TextureProvider2d.INSTANCE.createTexture(new TextureContents(nImage, null), wayIdent);
            Minecraft.getInstance().getTextureManager().registerProvider(wayIdent, new ExternalTextureProvider(resources));
            pathInt++;

            is.close();
            //nImage.close();
            os.close();

            return wayIdent;

        } catch (IOException | IllegalArgumentException e) {
            return identifier;
        }

    }

}
