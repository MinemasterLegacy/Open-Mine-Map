package net.mmly.openminemap.util;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class BufferedPlayer {
    public final double mapX;
    public final double mapY;
    public final Identifier texture;
    public final double y;
    public final Component name;

    public BufferedPlayer(double mapX, double mapY, Identifier texture, double y, Component name) {
        this.mapX = mapX;
        this.mapY = mapY;
        this.y = y;
        this.name = name;
        if (this.name.getString().equals("FreeCamera")) this.texture = Identifier.fromNamespaceAndPath("openminemap", "freecam-skin.png");
        else this.texture = texture;
    }
}