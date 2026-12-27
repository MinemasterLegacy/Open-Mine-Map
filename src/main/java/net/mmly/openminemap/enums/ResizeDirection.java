package net.mmly.openminemap.enums;

import net.minecraft.resources.Identifier;

public enum ResizeDirection {
    UP_MAP(true),
    RIGHT_MAP(false),
    DOWN_MAP(true),
    LEFT_MAP(false),
    RIGHT_COMPASS(false),
    LEFT_COMPASS(false);

    public final Identifier TEXTURE;
    private final boolean IS_VERTICAL;

    ResizeDirection(boolean isVertical) {
        this.IS_VERTICAL = isVertical;
        TEXTURE = isVertical ?
                Identifier.fromNamespaceAndPath("openminemap", "resizevertical.png") :
                Identifier.fromNamespaceAndPath("openminemap", "resizehorizontal.png");

    }

    public boolean isVertical() {
        return this.IS_VERTICAL;
    }

    public boolean isHorizontal() {
        return !this.IS_VERTICAL;
    }

    public int width() {
        return IS_VERTICAL ? 20 : 7;
    }

    public int height() {
        return IS_VERTICAL ? 7 : 20;
    }

}
