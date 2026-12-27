package net.mmly.openminemap.event;

public class CoordinateValue {

    public final String VALUE;

    CoordinateValue(String s) {
        VALUE = s;
    }

    public static CoordinateValue fromString(String s) {
        return new CoordinateValue(s);
    }

}
