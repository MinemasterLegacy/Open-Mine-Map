package net.mmly.openminemap.enums;

public enum OverlayVisibility {
    ALL(3),
    LOCAL(2),
    SELF(1),
    NONE(0);

    public final int ID;
    public final String AS_STRING;
    private static final OverlayVisibility defaultEnum = ALL;

    OverlayVisibility(int id) {
        this.ID = id;
        this.AS_STRING = this.toString().toLowerCase();
    }

    public static OverlayVisibility fromString(String s) {
        for (OverlayVisibility enu : OverlayVisibility.values()) {
            if (enu.AS_STRING.equals(s.toLowerCase())) return enu;
        }
        return defaultEnum;
    }

}
