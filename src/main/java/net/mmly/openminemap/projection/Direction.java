package net.mmly.openminemap.projection;

import net.minecraft.world.entity.Entity;

public class Direction {

    public static double getGeoAzimuth(Entity entity) {
        if (entity == null) return 0;
        return getGeoAzimuth(entity.getX(), entity.getZ(), entity.getYRot());
    }

    public static double getGeoAzimuth(double mX, double mZ, double mAngle) {
        double x2 = mX - 1E-5F * Math.sin(Math.toRadians(mAngle));
        double y2 = mZ + 1E-5F * Math.cos(Math.toRadians(mAngle));
        double[] geo1;
        double[] geo2;
        try {
            geo1 = Projection.to_geo(mX, mZ);
            geo2 = Projection.to_geo(x2, y2);
        } catch (CoordinateValueError e) {
            return Double.NaN;
        }
        geo1[0] = Math.toRadians(geo1[0]);
        geo1[1] = Math.toRadians(geo1[1]);
        geo2[0] = Math.toRadians(geo2[0]);
        geo2[1] = Math.toRadians(geo2[1]);
        double lon = geo2[1] - geo1[1];
        double lat = geo2[0] - geo1[0];
        double a = Math.toDegrees(Math.atan2(lat, lon * Math.cos(geo1[0])));
        a = 90 - a;
        if (a < 0) {
            a += 360;
        }
        return a;
    }
}
