package net.mmly.openminemap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.event.CommandHandler;
import net.mmly.openminemap.event.KeyInputHandler;
import net.mmly.openminemap.gui.MapScreen;
import net.mmly.openminemap.http.RequestManager;
import net.mmly.openminemap.hud.HudMap;
import net.mmly.openminemap.map.DrawableClaim;
import net.mmly.openminemap.map.TileManager;
import net.mmly.openminemap.maps.OmmMap;
import net.mmly.openminemap.network.NetworkState;
import net.mmly.openminemap.network.PlayerDataS2CPayload;
import net.mmly.openminemap.search.SearchHistoryFile;
import net.mmly.openminemap.util.ConfigFile;
import net.mmly.openminemap.util.RasterApiKeysFile;
import net.mmly.openminemap.util.WaypointFile;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;

public class OpenMineMapClient implements ClientModInitializer, ClientLifecycleEvents.ClientStopping { // client class

    public static final ArrayList<String> debugMessages = new ArrayList<>();
    public static boolean SHOW_DEVELOPER_OPTIONS = false;
    public static final String MOD_VERSION = "1.8.3";
    public static final int MAX_PACKET_VERSION = 1;

    public static final MouseButtonEvent NULL_EVENT = new MouseButtonEvent(-1, -1, new MouseButtonInfo(-1, 0));
    private static final Identifier HUD_MAP_LAYER = Identifier.fromNamespaceAndPath("openminemap", "hud-example-layer");
    private static final Identifier HUD_MAP_LAYER_FS = Identifier.fromNamespaceAndPath("openminemap", "hud-example-layer-fs");

    @Override
    public void onInitializeClient() { //method where other fabric api methods for registering and adding objects and behaviors will be called

        KeyInputHandler.register(); //register all new keybinds
        CommandHandler.register(); //register commands

        TileManager.createOpenminemapDir();
        ConfigFile.establishConfigFile();
        SearchHistoryFile.establishFile();

        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, HUD_MAP_LAYER, new HudMap());
        HudElementRegistry.attachElementBefore(VanillaHudElements.SLEEP, HUD_MAP_LAYER_FS, MapScreen::renderHud);

        WaypointFile.load();
        RasterApiKeysFile.readFromFile();

        TileManager.initializeConfigParameters();
        OmmMap.initializeConfigParameters(false);

        OpenMineMapClient.SHOW_DEVELOPER_OPTIONS = ConfigOption.__SHOW_DEVELOPER_OPTIONS.getAsBoolean();

        PayloadTypeRegistry.clientboundPlay().register(PlayerDataS2CPayload.ID, PlayerDataS2CPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(PlayerDataS2CPayload.ID, ((_, _) -> {
        }));
        ClientPlayConnectionEvents.DISCONNECT.register(NetworkState::resetNetworkState);

        ClientTickEvents.START_CLIENT_TICK.register(minecraftClient -> {
            if (minecraftClient.gui.screen() instanceof TitleScreen && HudMap.initialized) {
                HudMap.initialized = false;
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(this);
    }

    @Override
    public void onClientStopping(@NonNull Minecraft client) {
        ConfigFile.writeOnClose();
        RequestManager.stopAll();
        DrawableClaim.stopLoader();
        TileManager.stopLoaders();
    }
}

/*
This is bob

    /-----\
    |     |
    \-----/
       |
      /|\
     / | \
    /  |  \
       |
      / \
     /   \
    /     \

Say hi to bob!
 */