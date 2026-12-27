package net.mmly.openminemap.util;

public class NamedLocation {
    public final double longitude;
    public final double latitude;
    public final String name;
    public final double angle;

    public NamedLocation(String name, double latitude, double longitude, double angle) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.angle = angle;
    }
}
