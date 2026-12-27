package net.mmly.openminemap.enums;

import net.minecraft.resources.Identifier;
import net.mmly.openminemap.gui.ButtonLayer;
import net.mmly.openminemap.util.ColorUtil;

public enum ButtonFunction {
    ZOOM_IN("zoomin.png", 0),
    ZOOM_OUT("zoomout.png", 1),
    RESET("reset.png", 2),
    FOLLOW("follow.png", 3),
    WAYPOINTS("waypoint.png", 4),
    CONFIG("config.png", 5),
    EXIT("exit.png", 6),
    CHECKMARK("check.png", 7),
    RESET_CONFIG("resetconfig.png", 8),
    RASTER("raster.png", 9),
    ADD("add.png", 10),
    ADD_RASTER("add.png", 11),
    REMOVE_RASTER("remove.png", 12);

    private final Identifier TEX_DEFAULT;
    private final Identifier TEX_HIGHLIGHTED;
    private final Identifier TEX_DISABLED;
    private final Identifier TEX_GEN_DEFAULT;
    private final Identifier TEX_GEN_DARK;
    private final Identifier TEX_GEN_SHADOW;
    public final int ID;

    public Identifier getIdentifier(boolean disabled, boolean highlighted) {
        if (!ButtonLayer.texturedButtons) {
            if (disabled) return TEX_GEN_DARK;
            return TEX_GEN_DEFAULT;
        }
        if (disabled) return TEX_DISABLED;
        if (highlighted) return TEX_HIGHLIGHTED;
        return TEX_DEFAULT;
    }

    ButtonFunction(String textureFileName, int id) {
        this.ID = id;

        TEX_DEFAULT = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/default/" + textureFileName);
        TEX_HIGHLIGHTED = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/hover/" + textureFileName);
        TEX_DISABLED = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/locked/" + textureFileName);
        TEX_GEN_DEFAULT = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/generated/" + textureFileName);
        TEX_GEN_SHADOW = ColorUtil.getColoredIdentifier(TEX_GEN_DEFAULT, 0x00003e);
        TEX_GEN_DARK = ColorUtil.getColoredIdentifier(TEX_GEN_DEFAULT, 0x00007f);
    }

    public static ButtonFunction[] getCenterShelfFunctions() {
        return new ButtonFunction[]{
                ZOOM_IN,
                ZOOM_OUT,
                RESET,
                FOLLOW,
                WAYPOINTS,
                EXIT
        };
    }

    public static ButtonFunction[] getLeftShelfFunctions() {
        return new ButtonFunction[]{
                CONFIG,
                RASTER
        };
    }

    public Identifier getShadowTexture() {
        return TEX_GEN_SHADOW;
    }
}
