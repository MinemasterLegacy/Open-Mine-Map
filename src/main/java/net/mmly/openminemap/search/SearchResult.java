package net.mmly.openminemap.search;

import net.mmly.openminemap.gui.MapScreen;
import net.mmly.openminemap.util.NamedLocation;

public class SearchResult {

    public final SearchResultType resultType;
    public final double longitude;
    public final double latitude;
    public final String name;
    public final String context;
    public final double zoom;
    public final boolean historic;
    public final double[] bounds; //y1, y2, x1, x2

    public SearchResult(SearchResultType resultType, double latitude, double longitude, String name, String context, double zoom, boolean historic, double[] bounds) {
        this.resultType = resultType;
        this.longitude = longitude;
        this.latitude = latitude;
        this.name = name;
        this.context = context;
        this.zoom = zoom;
        this.historic = historic;
        this.bounds = bounds;
    }

    public SearchResult(SearchResultType type, double latitude, double longitude, boolean historic, String name, String context, double[] bounds) {
        this(type, latitude, longitude, name, context, -1, historic, bounds);
    }

    public SearchResult(SearchResultType type, double latitude, double longitude, boolean historic, String name, String context) {
        this(type, latitude, longitude, name, context, -1, historic, null);
    }

    public SearchResult(SearchResultType type, double latitude, double longitude, boolean historic, String name, String context, double zoom) {
        this(type, latitude, longitude, name, context, zoom, historic, null);
    }

    public SearchResult(SearchResultType type, double latitude, double longitude, boolean historic, String name) {
        this(type, latitude, longitude, name, "", -1, historic, null);
    }

    public static SearchResult historic(String term, boolean bounded) {
        return new SearchResult(bounded ? SearchResultType.SEARCH_LOCAL : SearchResultType.SEARCH, 0, 0, true, term);
    }

    public NamedLocation asLocation() {
        return new NamedLocation(name, latitude, longitude, -1);
    }

    public void focusOnMapViaSearchMenu() {
        MapScreen.followPlayer(false);

        if (bounds != null) {
            MapScreen.map.goAndZoomToBounds(bounds, true);
            return;
        }

        MapScreen.map.setMapLatLong(latitude, longitude);
        MapScreen.map.setMapCenterX(MapScreen.map.getMapCenterX() - ((double) SearchBoxLayer.getInstance().getRight() / 2));

        if (zoom > 0) {
            MapScreen.map.setMapZoom(zoom);
        }
        MapScreen.map.clampZoom();
    }
}
