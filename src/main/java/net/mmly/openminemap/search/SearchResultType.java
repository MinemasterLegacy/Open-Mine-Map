package net.mmly.openminemap.search;

public enum SearchResultType {
    COORDINATES,
    WAYPOINT,
    PLAYER,
    LOCATION,
    SEARCH,
    SEARCH_LOCAL;

    public boolean isSearchType() {
        return this == SEARCH || this == SEARCH_LOCAL;
    }
}
