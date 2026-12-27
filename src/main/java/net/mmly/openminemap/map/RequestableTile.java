package net.mmly.openminemap.map;

import net.mmly.openminemap.util.TileUrl;

public class RequestableTile {

    public final int x;
    public final int y;
    public final int zoom;
    public final int proximityScore; //the lower the score, the closer the tile is to the center and the more it should be prioritized
    public final TileUrl raster;

    public RequestableTile(int x, int y, int tileZoom, int proximityScore, TileUrl raster) {
        if (tileZoom > 18) {
            int scaleFactor = (int) Math.pow(2, tileZoom - 18);
            x /= scaleFactor;
            y /= scaleFactor;
            tileZoom = 18;
        }

        this.x = x;
        this.y = y;
        this.zoom = tileZoom;
        this.proximityScore = proximityScore;
        this.raster = raster;
    }

    public boolean sameTileAs(RequestableTile tile) {
        if (tile == null) return false;
        return (tile.x == this.x && tile.y == this.y && tile.zoom == this.zoom);
    }
}
