package net.mmly.openminemap.event;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.mmly.openminemap.OpenMineMapClient;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.map.DrawableClaim;
import net.mmly.openminemap.map.MappablePlayer;
import net.mmly.openminemap.map.PlayerAttributes;
import net.mmly.openminemap.map.PlayersManager;
import net.mmly.openminemap.maps.OmmMap;
import net.mmly.openminemap.projection.CoordinateValueError;
import net.mmly.openminemap.projection.Projection;
import net.mmly.openminemap.util.UnitConvert;
import net.mmly.openminemap.util.Waypoint;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

//todo make commands here obey the teleport method config option
public class CommandHandler {

    public static final ChatFormatting FEEDBACK_COLOR = ChatFormatting.BLUE;
    public static final ChatFormatting ERROR_COLOR = ChatFormatting.RED;
    private static final int ERROR = 0;
    private static final int SUCCESS = 1;
    public static boolean forceNoIntercept = false;

    public static void register() { //this chaining is f***ing horrible
        Registry.register(
                BuiltInRegistries.COMMAND_ARGUMENT_TYPE,
                Identifier.fromNamespaceAndPath("openminemap", "coordinate-argument"),
                CoordinateArgument.TYPE
                //SingletonArgumentInfo.contextFree(CoordinateArgument::coordinateArgumentType)
        );

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, _) ->
                dispatcher.register(ClientCommands.literal("omm")
                        .then(ClientCommands.literal("tpllwtp")
                                .then(ClientCommands.argument("latitude longitude [altitude]", CoordinateArgument.coordinateArgumentType())
                                        .executes(CommandHandler::tpllwtp)))

                        .then(ClientCommands.literal("tpwtpll")
                                .then(ClientCommands.argument("x y z", CoordinateArgument.coordinateArgumentType())
                                        .executes(CommandHandler::tpwtpll)))

                        .then(ClientCommands.literal("tpllto")
                                .then(ClientCommands.argument("player name", CoordinateArgument.coordinateArgumentType())
                                        .suggests(new TplltoSuggestionProvider())
                                        .executes(CommandHandler::tpllto)))

                        .then(ClientCommands.literal("warp")
                                .then(ClientCommands.argument("warp", CoordinateArgument.coordinateArgumentType())
                                        .suggests(new WarpSuggestionProvider())
                                        .executes(CommandHandler::warp)))

                        .then(ClientCommands.literal("distortion")
                                .executes(CommandHandler::distortionAtPlayer)
                                .then(ClientCommands.argument("[latitude longitude]", CoordinateArgument.coordinateArgumentType())
                                        .executes(CommandHandler::distortionAtLocation)))

                        .then(ClientCommands.literal("reloadclaims")
                                .executes(CommandHandler::reloadclaims))
                ));
        //registerCommands();
    }

    private static int reloadclaims(CommandContext<FabricClientCommandSource> context) {
        if (!ConfigOption.CLAIMS_RENDERING.getAsBooleanFromValues(ConfigOption.Values.ON_OFF)) {
            context.getSource().getPlayer().sendSystemMessage(Component.translatable("omm.claims.not-enabled").withStyle(ERROR_COLOR));
            return ERROR;
        }
        DrawableClaim.reloadClaimData(false, true, true);
        return SUCCESS;
    }

    private static int sendDistortionAtLocation(double lat, double lon, Player feedbackPlayer) {
        try {
            double[] distortion = Projection.getDistortion(lon, lat);
            String distString = UnitConvert.floorToPlace(Math.sqrt(Math.abs(distortion[0])), 10);
            String errString = UnitConvert.floorToPlace(Math.toDegrees(distortion[1]), 10);

            MutableComponent distText = Component.literal(distString).withStyle((style) -> style
                    .withColor(FEEDBACK_COLOR)
                    .applyFormat(ChatFormatting.ITALIC)
                    .withClickEvent(new ClickEvent.CopyToClipboard(distString))
                    .withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.copy.click")))
            );
            MutableComponent errText = Component.literal(errString).withStyle((style) -> style
                    .withColor(FEEDBACK_COLOR)
                    .applyFormat(ChatFormatting.ITALIC)
                    .withClickEvent(new ClickEvent.CopyToClipboard(errString))
                    .withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.copy.click")))
            );

            feedbackPlayer.sendSystemMessage(
                    Component.translatable("omm.text.distortion")
                            .append(" \n")
                            .append(distText)
                            .append(" ± ")
                            .append(errText)
                            .append("°")
                            .withStyle(ChatFormatting.ITALIC).withStyle(FEEDBACK_COLOR));
        } catch (CoordinateValueError e) {
            feedbackPlayer.sendSystemMessage(Component.translatable("omm.error.distortion").withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));
            return ERROR;
        }

        return SUCCESS;
    }

    private static int distortionAtPlayer(CommandContext<FabricClientCommandSource> context) {
        PlayerAttributes.updatePlayerAttributes();
        return sendDistortionAtLocation(PlayerAttributes.getLatitude(), PlayerAttributes.getLongitude(), context.getSource().getPlayer());
    }

    private static int distortionAtLocation(CommandContext<FabricClientCommandSource> context) {
        double latitude;
        double longitude;

        String[] coords = context.getArgument("[latitude longitude]", CoordinateValue.class).VALUE.split(" ");
        if (coords.length < 2) {
            context.getSource().sendFeedback(Component.translatable("omm.error.incomplete-coordinates").withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));
            return ERROR;
        }

        try {
            latitude = Double.parseDouble(coords[0]);
            longitude = Double.parseDouble(coords[1]);
        } catch (NumberFormatException e) {
            context.getSource().sendFeedback(Component.translatable("omm.error.formatted-coordinates").withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));
            return ERROR;
        }

        return sendDistortionAtLocation(latitude, longitude, context.getSource().getPlayer());
    }

    private static int warp(CommandContext<FabricClientCommandSource> context) {

        String warp = context.getArgument("warp", CoordinateValue.class).VALUE;

        for (Waypoint waypoint : OmmMap.getWaypoints()) {
            if (waypoint.name.equals(warp)) {
                context.getSource().getPlayer().connection.sendCommand("tpll " + waypoint.latitude + " " + waypoint.longitude);
                return SUCCESS;
            }
        }
        context.getSource().getPlayer().sendSystemMessage(Component.translatable("omm.key.execute.error.snap-angle").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.ITALIC));
        return ERROR;
    }

    private static int tpllwtp(CommandContext<FabricClientCommandSource> context) {

        String[] coords = context.getArgument("latitude longitude [altitude]", CoordinateValue.class).VALUE.split(" ");
        if (coords.length < 2) {
            context.getSource().sendFeedback(Component.translatable("omm.error.incomplete-coordinates").withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));
            return ERROR;
        }
        String lat = coords[0];
        String lon = coords[1];
        String altitude;
        if (coords.length < 3) altitude = null;
        else altitude = coords[2];

        double[] convertedCoords = UnitConvert.toDecimalDegrees(lat, lon);
        if (convertedCoords == null) {
            context.getSource().sendFeedback(Component.translatable("omm.error.formatted-coordinates").withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));
            return ERROR;
        }

        try {
            double[] coordsToTp = Projection.from_geo(convertedCoords[0], convertedCoords[1]);
            if (altitude == null) altitude = Double.toString(PlayersManager.getHighestPoint(coordsToTp[0], coordsToTp[1]));
            forceNoIntercept = true;
            context.getSource().getPlayer().connection.sendCommand("tp "+String.format("%.7f", coordsToTp[0])+" "+altitude+" "+String.format("%.7f", coordsToTp[1]));
            forceNoIntercept = false;
            return 1;
        } catch (CoordinateValueError e) {
            context.getSource().sendFeedback(Component.translatable("omm.error.invalid-or-out-of-bounds").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.ITALIC));
            return 0;
        }


    }

    private static int tpwtpll(CommandContext<FabricClientCommandSource> context) {
        String[] xyzStrings = context.getArgument("x y z", CoordinateValue.class).VALUE.split(" ");

        LocalPlayer player = context.getSource().getPlayer();
        double[] xyz = new double[3];
        double[] xyzPlayer = new double[]{player.getX(), player.getY(), player.getZ()};

        try {
            for (int i = 0; i < 3; i++) {
                if (xyzStrings[i].startsWith("~")) {
                    if (xyzStrings[i].length() == 1) xyz[i] = xyzPlayer[i];
                    else xyz[i] = xyzPlayer[i] + Double.parseDouble(xyzStrings[i].substring(1));
                } else {
                    xyz[i] = Double.parseDouble(xyzStrings[i]);
                }
            }
        } catch (NumberFormatException error) {
            context.getSource().sendFeedback(Component.translatable("omm.error.formatted-coordinates").withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));
            return ERROR;
        }

        try {
            double[] coordsToTp = Projection.to_geo(xyz[0], xyz[2]);
            if (Double.isNaN(coordsToTp[0])) {
                context.getSource().sendFeedback(Component.translatable("omm.error.out-of-bounds").withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));
                return ERROR;
            }
            player.connection.sendCommand("tpll " + String.format("%.7f", coordsToTp[0]) + " " + String.format("%.7f", coordsToTp[1]) + " " + xyz[1]);
            return SUCCESS;
        } catch (CoordinateValueError e) {
            context.getSource().sendFeedback(Component.translatable("omm.error.invalid-or-out-of-bounds").withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));
            return ERROR;
        }
    }

    private static int tpllto(CommandContext<FabricClientCommandSource> context) {
        String desiredPlayer = context.getArgument("player name", CoordinateValue.class).VALUE.trim();

        for (MappablePlayer knownPlayer : PlayersManager.getMappablePlayers()) {
            if (knownPlayer.outOfBounds) continue;
            try {
                if (Objects.equals(Objects.requireNonNull(knownPlayer.name).getString(), desiredPlayer)) {
                    double desiredY = knownPlayer.altitude;
                    context.getSource().getPlayer().connection.sendCommand("tpll " + String.format("%.7f", knownPlayer.latitude) + " " + String.format("%.7f", knownPlayer.longitude) + " " + desiredY);
                    return SUCCESS;
                }
            } catch (NullPointerException e) {
                OpenMineMapClient.debugMessages.add(Component.translatable("omm.notification.something-wrong").getString());
                return ERROR;
            }
        }

        context.getSource().sendFeedback(Component.literal(
                Component.translatable("omm.error.cannot-find-player-start").getString()
                        + desiredPlayer +
                        Component.translatable("omm.error.cannot-find-player-end").getString()
        ).withStyle(ERROR_COLOR).withStyle(ChatFormatting.ITALIC));

        return SUCCESS;
    }

}

class TplltoSuggestionProvider implements SuggestionProvider<FabricClientCommandSource> {

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<FabricClientCommandSource> context, SuggestionsBuilder builder) {
        for (MappablePlayer knownPlayer : PlayersManager.getMappablePlayers()) {
            if (knownPlayer.outOfBounds) continue;
            String name = knownPlayer.name.getString();
            if (name.equals(context.getSource().getPlayer().getName().getString())) continue;
            builder.suggest(name);
        }
        return builder.buildFuture();
    }
}

class WarpSuggestionProvider implements SuggestionProvider<FabricClientCommandSource> {

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<FabricClientCommandSource> context, SuggestionsBuilder builder) {

        String existing = context.getInput().substring(10);

        for (Waypoint waypoint : OmmMap.getWaypoints()) {
            if (!(waypoint.name.toLowerCase().startsWith(existing.toLowerCase()))) continue;
            builder.suggest(waypoint.name);
        }
        return builder.buildFuture();
    }
}
