package net.mmly.openminemap.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.OpenMineMapClient;
import net.mmly.openminemap.map.PlayersManager;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.UUID;

public class PlayerInfoPacketCodec implements StreamCodec<ByteBuf, NetworkPlayerData> {

    private static final int SINGLE_PLAYER_SECTION_LENGTH = 26;

    @Override
    public @NonNull NetworkPlayerData decode(ByteBuf buf) {

        NetworkState.connectionEstablished();

        int packetVersion;
        if (buf.readableBytes() == 0) packetVersion = Integer.MAX_VALUE;
        else packetVersion = buf.readByte();

        if (OpenMineMapClient.MAX_PACKET_VERSION < packetVersion || buf.readableBytes() % SINGLE_PLAYER_SECTION_LENGTH != 0) {
            OpenMineMap.LOGGER.error("Received unrecognizable packet from server-side plugin (OpenServerMap). Network players will not be displayed (Packet version {}.", packetVersion);
            NetworkState.connectionErrored();
            buf.readBytes(buf.readableBytes());
            return NetworkPlayerData.empty();
        }

        ArrayList<UUID> uuids = new ArrayList<>();
        ArrayList<Float> latitude = new ArrayList<>();
        ArrayList<Float> longitude = new ArrayList<>();
        ArrayList<Short> encodedYaw = new ArrayList<>();

        while (buf.readableBytes() > 0) {
            long most = buf.readLong();
            long least = buf.readLong();

            uuids.add(new UUID(most, least));
            latitude.add(buf.readFloat());
            longitude.add(buf.readFloat());
            encodedYaw.add(buf.readShort());

        }

        PlayersManager.lastReceivedData = new NetworkPlayerData(uuids, latitude, longitude, encodedYaw);
        return PlayersManager.lastReceivedData;
    }

    @Override
    public void encode(@NonNull ByteBuf buf, @NonNull NetworkPlayerData value) {
        //not needed client-side
    }
}