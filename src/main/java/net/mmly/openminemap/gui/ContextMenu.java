package net.mmly.openminemap.gui;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.OpenMineMapClient;
import net.mmly.openminemap.draw.Justify;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.enums.WebIcon;
import net.mmly.openminemap.http.RequestManager;
import net.mmly.openminemap.hud.HudMap;
import net.mmly.openminemap.map.PlayersManager;
import net.mmly.openminemap.map.TileManager;
import net.mmly.openminemap.projection.CoordinateValueError;
import net.mmly.openminemap.projection.Projection;
import net.mmly.openminemap.util.*;
import net.mmly.openminemap.waypoint.WaypointScreen;
import org.jspecify.annotations.NonNull;

import java.awt.*;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;

public class ContextMenu extends AbstractWidget {

    // = 16 * number of menu options
    private static final Identifier TEX_SELECTION = Identifier.fromNamespaceAndPath("openminemap", "locationhighlight.png");
    private static final Font FONT = Minecraft.getInstance().font;
    private static final int OPTION_HEIGHT = 16;
    private ContextMenuOption selectedOption;
    static double clickX = 0;
    static double clickY = 0;
    public int horizontalSide = 1;
    public NamedLocation selectedLocation;
    private static ContextMenu instance;
    static float savedMouseLat;
    static float savedMouseLong;

    private static final ArrayList<WebIcon> webIcons = new ArrayList<>();
    private WebIcon webIconSelection = null;
    private int webIconScroll = 0;
    private int webIconsTotalWidth = 0;
    private boolean showWebIcons = false;

    public static final ContextMenuOption[] WAYPOINT_MENU_OPTIONS = {
            ContextMenuOption.NAME,
            ContextMenuOption.TELEPORT_HERE,
            ContextMenuOption.COPY_COORDINATES,
            ContextMenuOption.OPEN_IN,
            ContextMenuOption.EDIT_WAYPOINT,
            ContextMenuOption.SET_SNAP_ANGLE
    };
    public static final ContextMenuOption[] PINNED_WAYPOINT_OPTIONS = {
            ContextMenuOption.NAME,
            ContextMenuOption.TELEPORT_HERE,
            ContextMenuOption.COPY_COORDINATES,
            ContextMenuOption.OPEN_IN,
            ContextMenuOption.EDIT_WAYPOINT,
            ContextMenuOption.VIEW_ON_MAP,
            ContextMenuOption.UNPIN,
            ContextMenuOption.SET_SNAP_ANGLE
    };
    public static final ContextMenuOption[] DEFAULT_OPTIONS = {
            ContextMenuOption.TELEPORT_HERE,
            ContextMenuOption.COPY_COORDINATES,
            ContextMenuOption.OPEN_IN,
            ContextMenuOption.CREATE_WAYPOINT,
            ContextMenuOption.REVERSE_SEARCH
    };
    public static final ContextMenuOption[] WAYPOINT_SCREEN_OPTIONS = {
            ContextMenuOption.TELEPORT_HERE,
            ContextMenuOption.COPY_COORDINATES,
    };
    public static final ContextMenuOption[] SEARCH_LOCATION_OPTIONS = {
            ContextMenuOption.NAME,
            ContextMenuOption.TELEPORT_HERE,
            ContextMenuOption.COPY_COORDINATES,
            ContextMenuOption.OPEN_IN,
            ContextMenuOption.CREATE_WAYPOINT
    };

    private ArrayList<ContextMenuOption> menuOptions;
    private ContextMenuType displayType = ContextMenuType.HIDDEN;

    public static ContextMenu getInstance() {
        return instance;
    }

    private ArrayList<ContextMenuOption> getDefaultMenuOptions() {
        return getMenuOptions(ContextMenuType.DEFAULT, false);
    }

    private ArrayList<ContextMenuOption> getMenuOptions(ContextMenuType type, boolean withSnapAngle) {
        ArrayList<ContextMenuOption> list = new ArrayList<>(Arrays.asList(determineOption(type)));
        if (ConfigOption.WEB_OPTIONS.getAsString().isEmpty()) list.remove(ContextMenuOption.OPEN_IN);
        if (!withSnapAngle) list.remove(ContextMenuOption.SET_SNAP_ANGLE);
        return list;
    }

    private static ContextMenuOption[] determineOption(ContextMenuType type) {
        if (type == ContextMenuType.WAYPOINT) return WAYPOINT_MENU_OPTIONS;
        if (type == ContextMenuType.PINNED_WAYPOINT) return PINNED_WAYPOINT_OPTIONS;
        if (type == ContextMenuType.SCREEN_WAYPOINT) return WAYPOINT_SCREEN_OPTIONS;
        if (type == ContextMenuType.SEARCH_LOCATION) return SEARCH_LOCATION_OPTIONS;
        return DEFAULT_OPTIONS;
    }

    public void setDisplayType(ContextMenuType type, NamedLocation location) {
        this.displayType = type;
        if (type.IS_LOCATION_TYPE) {
            this.selectedLocation = location;
            menuOptions = getMenuOptions(type, !(selectedLocation.angle < 0));
        } else if (type == ContextMenuType.DEFAULT) {
            menuOptions = getDefaultMenuOptions();
        }

        this.setHeight(Math.max(OPTION_HEIGHT * menuOptions.size(), OPTION_HEIGHT));
        width = 16;
        for (ContextMenuOption menuOption : menuOptions) {
            int compare = 8;
            if (menuOption == ContextMenuOption.NAME)
                compare += FONT.width(Component.literal(selectedLocation == null ? "(null)" : selectedLocation.name).withStyle(ChatFormatting.BOLD));
            else compare += FONT.width(Component.translatable(menuOption.getTranslationKey()));
            width = Math.max(width, 8 + compare);
        }
        this.setWidth(width);
    }

    public static ContextMenuType getDisplayType() {
        return instance.displayType;
    }

    public static boolean useTp() {
        String option = ConfigOption.TELEPORT_METHOD.getAsStringFromValues(ConfigOption.Values.TP_COMMANDS);
        if (option.equals("tpll")) return false;
        if (option.equals("tp")) return true;
        //option is dynamic
        return Minecraft.getInstance().isLocalServer();
    }

    public static boolean useTpll() {
        return !useTp();
    }

    public ContextMenu() {
        super(-500, -500, 0, 0, Component.empty());

        instance = this;

        webIcons.clear();
        for (String s : ConfigOption.WEB_OPTIONS.getAsString().split(",")) {
            WebIcon icon = WebIcon.getEnumFromName(s);
            if (icon != null) webIcons.add(icon);
        }

        this.menuOptions = getDefaultMenuOptions();
        this.setDisplayType(ContextMenuType.HIDDEN, null);

        populateWebOptions();
    }

    private void populateWebOptions() {
        webIcons.clear();
        for (String s : ConfigOption.WEB_OPTIONS.getAsString().split(",")) {
            WebIcon icon = WebIcon.getEnumFromName(s);
            if (icon != null) webIcons.add(icon);
        }
        webIconsTotalWidth = webIcons.size() * 14;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context) {
        //context.fill(getX(), getY(), getX() + width, getY() + height, 0x00000000);
        if (this.isMouseOver(context.mouseX(), context.mouseY())) {
            selectedOption = menuOptions.get((context.mouseY() - getY()) / OPTION_HEIGHT);
            if (selectedOption == ContextMenuOption.NAME) {
                selectedOption = null;
            }
        } else {
            selectedOption = null;
        }

        if (selectedOption == ContextMenuOption.OPEN_IN) {
            int selId = (context.mouseX() - getX() - webIconScroll) / 14;
            if (selId < 0) webIconSelection = null;
            else if (selId > webIcons.size() - 1) webIconSelection = null;
            else webIconSelection = webIcons.get(selId);
        } else {
            webIconSelection = null;
        }
        if (this.isHovered() && selectedOption != null) context.requestCursor(CursorTypes.POINTING_HAND);

    }

    public static void disableMenu() {
        if (instance != null) {
            instance.setDisplayType(ContextMenuType.HIDDEN, null);
            instance.setPosition(-500, 500);
        }
        PinnedWaypointsLayer.resetSelection();
        if (getInstance() != null) getInstance().selectedLocation = null;
    }

    public static void enableMenu(ContextMenuType type, double mapX, double mapY, NamedLocation waypoint) {
        if (type == ContextMenuType.HIDDEN) return;
        PinnedWaypointsLayer.resetSelection();
        instance.setDisplayType(type, waypoint);
        clickX = mapX;
        clickY = mapY;
        instance.webIconScroll = 0;
        instance.showWebIcons = false;
        instance.setPosition((int) mapX, (int) mapY);

        if (type.IS_LOCATION_TYPE) {
            instance.setSavedMouseLatLong(waypoint.longitude, waypoint.latitude);
        } else {
            instance.setSavedMouseLatLong(MapScreen.map.getMouseLong(), MapScreen.map.getMouseLat());
        }

        if (!(Minecraft.getInstance().gui.screen() instanceof WaypointScreen)) instance.repositionForOverflow();
    }

    private void repositionLeftward() {
        this.setX(this.getX() - width + 1);
        this.horizontalSide = -1;
    }

    private void repositionDownward() {
        this.setY(this.getY() - height + 1);
    }

    protected void repositionForOverflow() {
        Screen currentScreen = Minecraft.getInstance().gui.screen();
        if (currentScreen == null) return;
        int windowScaledWidth = currentScreen.width;
        int windowScaledHeight = currentScreen.height;

        if (displayType == ContextMenuType.PINNED_WAYPOINT) {
            horizontalSide = 1;
            return;
        }
        if (getX() + width > windowScaledWidth && getX() - width < 0) { //if there's no way to fit the whole menu on screen
            if (getX() > windowScaledWidth / 2) repositionLeftward();
            else horizontalSide = 1;
        } else if (getX() + width > windowScaledWidth) { //else, reposition left if needed
            repositionLeftward();
        } else horizontalSide = 1;

        if (getY() + height > windowScaledHeight && getY() - height < 0) {
            if (getY() > windowScaledHeight / 2) repositionDownward();
        } else if (getY() + height > windowScaledHeight) {
            repositionDownward();
        }
    }

    private MutableComponent getTextFor(ContextMenuOption option) {
        if (option == null) return Component.literal("[null]").withStyle(ChatFormatting.GRAY);
        if (option == ContextMenuOption.NAME)
            return Component.literal(selectedLocation.name).withStyle(ChatFormatting.BOLD);
        else return Component.translatable(option.getTranslationKey());
    }

    public void drawWidget(GuiGraphicsExtractor context) {
        if (displayType == ContextMenuType.HIDDEN) return;

        if (displayType == ContextMenuType.DEFAULT)
            UGraphics.drawTexture(TEX_SELECTION, (int) clickX - 5, (int) clickY - 14, 10, 14);
        context.fill(getX(), getY(), getX() + width, getY() + height, displayType == ContextMenuType.SCREEN_WAYPOINT ? 0xFF000000 : MapScreen.backingColor);

        for (int i = 0; i < menuOptions.size(); i++) {
            boolean selected = selectedOption == menuOptions.get(i);
            MutableComponent text = getTextFor(menuOptions.get(i));

            if (menuOptions.get(i) == ContextMenuOption.OPEN_IN && selected && showWebIcons) {
                context.enableScissor(getX() + 1, getY(), getRight() - 1, getBottom());
                int x = getX() + 1 + webIconScroll;
                for (WebIcon icon : webIcons) {
                    if (webIconSelection == icon) {
                        UGraphics.drawTexture(icon.TEX_HIGHLIGHT, x, getY() + 1 + (OPTION_HEIGHT * i), 12, 16, 12, 16);
                    }
                    UGraphics.drawTexture(icon.TEX_ICON, x + 1, getY() + 2 + (OPTION_HEIGHT * i), 10, 14, 10, 14);
                    x += 14;
                }

                context.disableScissor();
                if (webIconSelection != null)
                    context.setTooltipForNextFrame(FONT, Component.translationArg(webIconSelection.TEXT), getX() - 6, getY() + (OPTION_HEIGHT * (i - 1) + 14));

                if (webIconScroll < 0) {
                    UGraphics.drawDottedVerticalLine(getY() + (OPTION_HEIGHT * i), getY() + (OPTION_HEIGHT * i) + 17, getX(), (MapScreen.getPlainTextColor() == 0xFFFFFFFF ? 0xFFa8afff : MapScreen.getPlainTextColor()));
                }
                if (webIconsTotalWidth + webIconScroll > width) {
                    UGraphics.drawDottedVerticalLine(getY() + (OPTION_HEIGHT * i), getY() + (OPTION_HEIGHT * i) + 17, getRight() - 1, (MapScreen.getPlainTextColor() == 0xFFFFFFFF ? 0xFFa8afff : MapScreen.getPlainTextColor()));
                }

                continue;
            }

            UGraphics.drawJustifiedText(
                    selected && MapScreen.getPlainTextColor() != 0xFFFFFFFF ? text.withStyle(ChatFormatting.UNDERLINE) : text,
                    horizontalSide == -1 ? Justify.RIGHT : Justify.LEFT,
                    horizontalSide == -1 ? getX() + width - 4 : getX() + 4,
                    getY() + 4 + (OPTION_HEIGHT * i),
                    selected ?
                            (MapScreen.getPlainTextColor() == 0xFFFFFFFF ? 0xFFa8afff : MapScreen.getPlainTextColor()) :
                            MapScreen.getPlainTextColor()

            );
        }

    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (webIconsTotalWidth < width) return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        if (verticalAmount > 0) {
            webIconScroll += 14;
        }
        if (verticalAmount < 0) {
            webIconScroll -= 14;
        }
        webIconScroll = Math.clamp(webIconScroll, width - webIconsTotalWidth, 0);
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled) {
        if (selectedOption == null) return;
        switch (selectedOption) {
            case TELEPORT_HERE: {
                //MinecraftClient.getInstance().player.networkHandler.sendChatCommand("tpll " + savedMouseLat + " " + savedMouseLong);
                try {//can be used during development to use the /tp command instead of /tpll
                    if (Minecraft.getInstance().player != null) {
                        double[] mcXz = Projection.from_geo(savedMouseLat, savedMouseLong);
                        if (useTp()) {
                            Minecraft.getInstance().player.connection.sendCommand("tp " + (int) mcXz[0] + " " + PlayersManager.getHighestPoint(mcXz[0], mcXz[1]) + " " + (int) mcXz[1]);
                        } else {
                            Minecraft.getInstance().player.connection.sendCommand("tpll " + savedMouseLat + " " + savedMouseLong);
                        }
                        if (Minecraft.getInstance().gui.screen() instanceof WaypointScreen) {
                            Minecraft.getInstance().gui.setScreen(new MapScreen());
                            MapScreen.map.setMapLatLong(selectedLocation.latitude, selectedLocation.longitude);
                        }
                    }
                } catch (CoordinateValueError error) {
                    MapScreen.addNotification(new Notification(Component.translatable("omm.notification.something-wrong")));
                }
                break;
            }
            case COPY_COORDINATES: {
                try {
                    //Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection("test"), null);
                    Minecraft.getInstance().keyboardHandler.setClipboard(savedMouseLat + " " + savedMouseLong);
                    MapScreen.addNotification(new Notification(Component.translatable("omm.key.execute.copy-coordinates")));
                } catch (HeadlessException e) {
                    MapScreen.addNotification(new Notification(Component.translatable("omm.notification.something-wrong")));
                }
                break;
            }
            case OPEN_IN: {
                if (!showWebIcons) {
                    showWebIcons = true;
                    return;
                }
                if (webIconSelection == null) return;
                openUrl(webIconSelection);
                return;
            }
            case CREATE_WAYPOINT: {
                if (selectedLocation != null) Minecraft.getInstance().gui.setScreen(
                        new WaypointScreen(savedMouseLat, savedMouseLong, selectedLocation.name)
                );
                else Minecraft.getInstance().gui.setScreen(
                        new WaypointScreen(savedMouseLat, savedMouseLong)
                );
                selectedLocation = null;
                break;
            }
            case EDIT_WAYPOINT: {
                //open the waypoint screen in edit mode
                Minecraft.getInstance().gui.setScreen(
                        new WaypointScreen((Waypoint) selectedLocation)
                );
                break;
            }
            case VIEW_ON_MAP: {
                MapScreen.followPlayer(false);
                MapScreen.map.setMapLatLong(selectedLocation.latitude, selectedLocation.longitude);
                break;
            }
            case UNPIN: {
                if (!WaypointFile.setWaypointPinned(selectedLocation.name, false)) {
                    OpenMineMapClient.debugMessages.add(Component.translatable("omm.error.waypoint-property-failiure").getString());
                }
                break;
            }
            case SET_SNAP_ANGLE: {
                setSnapAngle();
                MapScreen.addNotification(new Notification(Component.nullToEmpty(
                        Component.translatable("omm.notification.snap-angle-set").getString() +
                                UnitConvert.floorToPlace(HudMap.snapAngle, 3) +
                                "°")));
                break;
            }
            case REVERSE_SEARCH: {
                MapScreen.addNotification(new Notification(Component.translatable("omm.notification.searching")));
                RequestManager.reverseSearch(savedMouseLat, savedMouseLong);
                break;
            }
            case NAME: {
                return; //prevents from disabling right event menu when clicking name
            }
        }
        disableMenu();
    }

    private void setSnapAngle() {
        ConfigFile.writeParameter(ConfigOption.SNAP_ANGLE, Double.toString(selectedLocation.angle));
        HudMap.setSnapAngle();
    }

    protected void setSavedMouseLatLong(double x, double y) {
        savedMouseLat = (float) y;
        savedMouseLong = (float) x;
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }

    private static void openUrl(WebIcon icon) {
        float lat = ContextMenu.savedMouseLat;
        float lon = ContextMenu.savedMouseLong;
        int zoom = MapScreen.map.getTileZoom();
        switch (icon) {
            case GOOGLE_MAPS: {
                openUrl("https://google.com/maps/@" + lat + "," + lon + "," + Math.max(2, zoom) + "z", false);
                break;
            }
            case GOOGLE_EARTH: {
                openUrl("https://earth.google.com/web/search/" + lat + "+" + lon, false);
                break;
            }
            case GOOGLE_EARTH_PRO: {
                openUrl(lat + ", " + lon + " (.kml file)", true);
                break;
            }
            case OPEN_STREET_MAP: {
                openUrl("https://openstreetmap.org/#map=" + Math.clamp(zoom, 0, 19) + "/" + lat + "/" + lon, false);
                break;
            }
            case YANDEX_MAPS: {
                openUrl("https://yandex.com/maps/?ll=" + lon + "%2C" + lat + "&z=" + Math.clamp(zoom, 2, 19), false);
                break;
            }
            case BING_MAPS: {
                openUrl("https://bing.com/maps?cp=" + lat + "~" + lon + "&lvl=" + Math.clamp(zoom, 2, 22), false);
                break;
            }
            case APPLE_MAPS: {
                openUrl("https://maps.apple.com/frame?center=" + lat + "%2C" + lon, false);
                break;
            }
            case BUILD_THE_EARTH: {
                openUrl("https://buildtheearth.net/map?z=" + Math.clamp(zoom, 1, 22) + "&lat=" + lat + "&lng=" + lon, false);
                break;
            }
            case MAPILLARY: {
                openUrl("https://www.mapillary.com/app/?lat=" + lat + "&lng=" + lon + "&z=" + Math.clamp(zoom, 1, 19.9), false);
                break;
            }
            case LOOKMAP: {
                openUrl("https://lookmap.skzk.dev/#c=" + Math.clamp(zoom, 3, 20) + "/" + lat + "/" + lon, false);
                break;
            }
        }

    }

    private static void openUrl(String url, boolean isGep) {
        Minecraft.getInstance().gui.setScreen(
                new ConfirmLinkScreen(b -> {
                    if (b) {
                        if (isGep) openInGep();
                        else Blaze3D.openUri(URI.create(url));
                    }
                    Minecraft.getInstance().gui.setScreen(new MapScreen());
                }, URI.create("about:blank"), true)

        );
    }

    private static void openInGep() {
        File file = new File(TileManager.getRootFile() + "openminemap/location.kml");
        try (Writer writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write(
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
                            "<kml xmlns=\"http://www.opengis.net/kml/2.2\" xmlns:gx=\"http://www.google.com/kml/ext/2.2\" xmlns:kml=\"http://www.opengis.net/kml/2.2\" xmlns:atom=\"http://www.w3.org/2005/Atom\">\n" +
                            "<Document>\n" +
                            "\t<name>OpenMineMap Location</name>\n" +
                            "\t<Placemark>\n" +
                            "\t\t<name>" + ContextMenu.savedMouseLat + ", " + ContextMenu.savedMouseLong + "</name>\n" +
                            "\t\t<LookAt>\n" +
                            "\t\t\t<longitude>" + ContextMenu.savedMouseLong + "</longitude>\n" +
                            "\t\t\t<latitude>" + ContextMenu.savedMouseLat + "</latitude>\n" +
                            "\t\t\t<altitude>0</altitude>\n" +
                            "\t\t\t<heading>-11.42103893546798</heading>\n" +
                            "\t\t\t<tilt>0</tilt>\n" +
                            "\t\t\t<range>" + zoomToMetersAbove(MapScreen.map.getTileZoom()) + "</range>\n" +
                            "\t\t\t<gx:altitudeMode>relativeToSeaFloor</gx:altitudeMode>\n" +
                            "\t\t</LookAt>\n" +
                            "\t\t<Point>\n" +
                            "\t\t\t<gx:drawOrder>1</gx:drawOrder>\n" +
                            "\t\t\t<coordinates>" + ContextMenu.savedMouseLong + "," + ContextMenu.savedMouseLat + ",0</coordinates>\n" +
                            "\t\t</Point>\n" +
                            "\t</Placemark>\n" +
                            "</Document>\n" +
                            "</kml>"
            );
        } catch (IOException e) {
            return;
        }
        //System.out.println(file.exists());
        Blaze3D.openUri(URI.create(file.getAbsolutePath()));
    }

    private static String zoomToMetersAbove(int z) {
        return String.format("%.7f",
                84412457.8 * Math.pow(0.5, z)
        );
    }

}