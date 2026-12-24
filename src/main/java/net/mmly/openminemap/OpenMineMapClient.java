package net.mmly.openminemap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.enums.ConfigOptions;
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

import java.util.ArrayList;

public class OpenMineMapClient implements ClientModInitializer, ClientLifecycleEvents.ClientStopping { // client class

    public static ArrayList<String> debugMessages = new ArrayList<>();
    public static boolean SHOWDEVELOPEROPTIONS = false;
    public static final String MODVERSION = "1.8.3";
    public static final int MAX_PACKET_VERSION = 1;

    private static final Identifier HUD_MAP_LAYER = Identifier.fromNamespaceAndPath("openminemap", "hud-example-layer");
    private static final Identifier HUD_MAP_LAYER_FS = Identifier.fromNamespaceAndPath("openminemap", "hud-example-layer-fs");

    @Override
    public void onInitializeClient() { //method where other fabric api methods for registering and adding objects and behaviors will be called

        //OpenMineMapDataFixer.fix();

        KeyInputHandler.register(); //register all new keybinds
        CommandHandler.register(); //register commands

        TileManager.createOpenminemapDir();
        ConfigFile.establishConfigFile();
        SearchHistoryFile.establishFile();
        //ScreenMouseEvents.EVENT.re

        //RequestManager.startTileRequester();
        //TileLoader tileLoader = new TileLoader();
        //tileLoader.start();

        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, HUD_MAP_LAYER, new HudMap());
        HudElementRegistry.attachElementBefore(VanillaHudElements.SLEEP, HUD_MAP_LAYER_FS, MapScreen::renderHud);

        //ClientLoginConnectionEvents.INIT.register(WaypointFile::setWaypointsOfThisWorld);
        WaypointFile.load();
        RasterApiKeysFile.readFromFile();

        //ClientLifecycleEvents.CLIENT_STARTED.register(TileUrlFile::addApplicableErrors);
        ClientLifecycleEvents.CLIENT_STOPPING.register(ConfigFile::writeOnClose);

        //TileUrlFile.establishUrls();
        //TileUrlFile.establishPresets();

        TileManager.initializeConfigParameters();
        OmmMap.initializeConfigParameters(false);

        OpenMineMapClient.SHOWDEVELOPEROPTIONS = ConfigOptions.__SHOW_DEVELOPER_OPTIONS.getAsBoolean();

        PayloadTypeRegistry.clientboundPlay().register(PlayerDataS2CPayload.ID, PlayerDataS2CPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(PlayerDataS2CPayload.ID, ((playerDataS2CPayload, context) -> {}));
        ClientPlayConnectionEvents.DISCONNECT.register(NetworkState::resetNetworkState);

        ClientTickEvents.START_CLIENT_TICK.register(minecraftClient -> {
            if (minecraftClient.gui.screen() instanceof TitleScreen && HudMap.initialized) {
                HudMap.initialized = false;
            }
        });
        //PlayerInfoPacketCodec.CODEC.encodeStart(JsonOps.IN);

        ClientLifecycleEvents.CLIENT_STOPPING.register(this);

    }

    @Override
    public void onClientStopping(Minecraft client) {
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