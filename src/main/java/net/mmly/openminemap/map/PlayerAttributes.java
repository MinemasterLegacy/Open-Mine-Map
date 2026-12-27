package net.mmly.openminemap.map;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.projection.CoordinateValueError;
import net.mmly.openminemap.projection.Direction;
import net.mmly.openminemap.projection.Projection;

public class PlayerAttributes {
    public static double longitude = 0;
    public static double latitude = 0;
    public static double yaw = 0;
    public static double geoYaw = 0;
    public static double altitude = 0;
    private static boolean isValidPosition = true;
    private static Identifier skinTexture = Identifier.fromNamespaceAndPath("openminemap", "skinbackup.png");

    //private static MinecraftClient mClient = MinecraftClient.getInstance();

    public static void updatePlayerAttributes() {

        if (Minecraft.getInstance().player == null) {
            OpenMineMap.LOGGER.error("Failed to update client player attributes: Client player is null!");
            return;
        }

        skinTexture = Minecraft.getInstance().player.getSkin().body().texturePath();

        yaw = Minecraft.getInstance().player.getYRot() % 360;
        if (yaw < 0) yaw = yaw + 360;
        geoYaw = Direction.getGeoAzimuth(Minecraft.getInstance().player); //yaw value for use with geo-based elements, like the compass and direction indicators
        //geoYaw can be NaN

        try {
            if (Minecraft.getInstance().player != null) {
                double[] c = Projection.to_geo(Minecraft.getInstance().player.getX(), Minecraft.getInstance().player.getZ());
                longitude = c[1];
                latitude = c[0];
                altitude = Minecraft.getInstance().player.getY();
                isValidPosition = !Double.isNaN(longitude) && !Double.isNaN(latitude);
            }
            return;
        } catch (CoordinateValueError ignored) {
        }

        longitude = Double.NaN;
        latitude = Double.NaN;
        altitude = Double.NaN;
        isValidPosition = false;
    }

    public static double getLongitude() {
        return longitude;
    }

    public static double getLatitude() {
        return latitude;
    }

    public static double getAltitude() {
        return altitude;
    }

    public static boolean positionIsValid() {
        return isValidPosition;
    }

    public static double getGeoYaw() {
        return geoYaw;
    }

    @SuppressWarnings("unused")
    public static double getYaw() {
        return yaw;
    }

    public static Identifier getSkinTexture() {
        return skinTexture;
    }
}
