package net.mmly.openminemap.network;

import net.mmly.openminemap.enums.OverlayVisibility;
import net.mmly.openminemap.map.MappablePlayer;

import java.util.List;
import java.util.UUID;

public class NetworkPlayerData {

    public final List<UUID> uuids;
    public final List<Float> latitudes;
    public final List<Float> longitudes;
    public final List<Short> encodedYaws;

    public static NetworkPlayerData empty() {
        return new NetworkPlayerData(List.of(), List.of(), List.of(), List.of());
    }

    public NetworkPlayerData(List<UUID> uuids, List<Float> latitudes, List<Float> longitudes, List<Short> encodedYaws) {
        this.uuids = uuids;
        this.latitudes = latitudes;
        this.longitudes = longitudes;
        this.encodedYaws = encodedYaws;
    }

    private static final double CONVERSION_FACTOR = 182.0444;

    // 0-360 -> 0-65535
    public static double decodeDirection(short encodedYaw) {
        return encodedYaw / CONVERSION_FACTOR;
    }

    public MappablePlayer[] getMappablePlayers() {
        MappablePlayer[] players = new MappablePlayer[uuids.size()];
        for (int i = 0; i < uuids.size(); i++) {
            players[i] = new MappablePlayer(latitudes.get(i), longitudes.get(i), decodeDirection(encodedYaws.get(i)), uuids.get(i), OverlayVisibility.ALL);
        }
        return players;
    }

}
