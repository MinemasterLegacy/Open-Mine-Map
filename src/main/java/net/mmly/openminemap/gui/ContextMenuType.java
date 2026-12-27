package net.mmly.openminemap.gui;

public enum ContextMenuType {
    HIDDEN(false),
    DEFAULT(false),
    WAYPOINT(true),
    PINNED_WAYPOINT(true),
    SCREEN_WAYPOINT(true),
    SEARCH_LOCATION(true);

    public final boolean IS_LOCATION_TYPE;

    ContextMenuType(boolean isWaypointType) {
        this.IS_LOCATION_TYPE = isWaypointType;
    }
}
