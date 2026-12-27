package net.mmly.openminemap.util;

import net.minecraft.resources.Identifier;

public class DrawableMapTile {
    public final Identifier identifier;
    public final double x;
    public final double y;
    public final int tileRenderSize;
    public final int subSectionX;
    public final int subSectionY;
    public final double subSectionSize;

    public DrawableMapTile(Identifier identifier, double x, double y, int tileRenderSize, int subSectionX, int subSectionY, double subSectionSize) {
        this.identifier = identifier;
        this.x = x;
        this.y = y;
        this.tileRenderSize = tileRenderSize;
        this.subSectionX = subSectionX;
        this.subSectionY = subSectionY;
        this.subSectionSize = subSectionSize;
    }

    public DrawableMapTile(Identifier identifier, double x, double y, int tileRenderSize) {
        this(identifier, x, y, tileRenderSize, 0, 0, tileRenderSize);
    }
}
