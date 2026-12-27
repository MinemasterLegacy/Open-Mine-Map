package net.mmly.openminemap.util;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public class Notification {
    private final double EXPIRATION_TIME;
    private final Component TEXT;

    public Notification(Component text, double durationMs) {
        this.TEXT = text;
        this.EXPIRATION_TIME = Util.getMillis() + durationMs;
    }

    public Notification(Component text) {
        this(text, 3000);
    }

    public int timeToExpirationMs() {
        return (int) (EXPIRATION_TIME - Util.getMillis());
    }

    public Component getText() {
        return TEXT;
    }
}
