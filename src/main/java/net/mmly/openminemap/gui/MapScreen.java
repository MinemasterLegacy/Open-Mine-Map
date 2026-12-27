package net.mmly.openminemap.gui;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.config.ConfigScreen;
import net.mmly.openminemap.config.MapConfigScreen;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ButtonFunction;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.event.KeyInputHandler;
import net.mmly.openminemap.http.MapType;
import net.mmly.openminemap.map.PlayerAttributes;
import net.mmly.openminemap.map.TileLoader;
import net.mmly.openminemap.map.TileManager;
import net.mmly.openminemap.maps.OmmMap;
import net.mmly.openminemap.raster.CreateRasterScreen;
import net.mmly.openminemap.raster.RasterScreen;
import net.mmly.openminemap.raster.RasterWarningScreen;
import net.mmly.openminemap.raster.ViewSetRastersScreen;
import net.mmly.openminemap.search.*;
import net.mmly.openminemap.util.*;
import net.mmly.openminemap.waypoint.WaypointScreen;
import org.jspecify.annotations.NonNull;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.function.BooleanSupplier;

import static net.mmly.openminemap.gui.AttributionLayer.LINE_HEIGHT;
import static net.mmly.openminemap.gui.ButtonLayer.BUTTON_MARGIN;
import static net.mmly.openminemap.gui.ButtonLayer.BUTTON_SIZE;

public class MapScreen extends Screen implements HudElement { //Screen object that represents the fullscreen map
    public MapScreen() {
        super(Component.nullToEmpty("OMM Fullscreen Map"));
        toggleAltScreenMap(false);
        instance = this;
    }

    private static final int[][] buttonPositions = new int[2][10];
    private static final LinkedHashMap<ButtonFunction, ButtonLayer> buttonCenterShelf = new LinkedHashMap<>();
    private static final LinkedHashMap<ButtonFunction, ButtonLayer> buttonLeftShelf = new LinkedHashMap<>();

    private static ContextMenu rightClickLayer;
    private static AttributionLayer attributionLayer;
    private static WikiLinkLayer bugReportLayer;
    private static CoordinateInfoLayer coordinateInfoLayer;
    private static ToggleButtonLayer toggleHudMapButtonLayer;
    private static ToggleButtonLayer toggleClaimRenderingButtonLayer;
    private static SearchButtonLayer searchButtonLayer;
    private static SearchBoxLayer searchBoxLayer;
    private static NetworkStatusLayer networkStatusLayer;
    public static final SearchResultLayer[] searchResultLayers = new SearchResultLayer[SearchBoxLayer.MAX_RESULTS];
    private static PinnedWaypointsLayer pinnedWaypointsLayer;

    private static MapScreen instance;
    public static final OmmMap map = new OmmMap(
            0,
            0,
            640,
            480,
            ConfigOption._FS_LAST_ZOOM.getAsDouble(),
            ConfigOption._FS_LAST_X.getAsDouble(),
            ConfigOption._FS_LAST_Y.getAsDouble(),
            ConfigOption._FS_LAST_TILE_SIZE.getAsInt()
    );
    private static final LinkedList<Notification> notifications = new LinkedList<>();

    public static int backingColor = 0x80000000;
    private static boolean textIsRainbow = false;
    private static int plainTextColor = 0xFFFFFFFF;
    private static int semiLightTextColor = 0xFFbfbfbf;
    private static int semiDarkTextColor = 0xFF7f7f7f;
    private static int darkTextColor = 0xFF3f3f3f;

    private static boolean renderAltMap = false;
    private boolean chatToBeOpened = false;
    private boolean chatIsOpened = false;
    private static boolean hudWasHidden;
    private static boolean altKeyPressed = false;
    public static boolean semiTransparentUi = false;

    public static void setPlainTextColor(int argb, boolean checkForRainbowText) {
        if (checkForRainbowText) textIsRainbow = (argb == 0xFF7f7f7f);
        plainTextColor = argb;
        semiLightTextColor = ColorUtil.darken(argb, 0.25);
        semiDarkTextColor = ColorUtil.darken(argb, 0.5);
        darkTextColor = ColorUtil.darken(argb, 0.75);
    }

    private int getMapboxAttributionSize() {
        int scale = minecraft.getWindow().getGuiScale() * 2;
        if (scale > 20) return 1;
        return (int) Math.ceil(30.0 / scale) * 2;
    }

    public static int getPlainTextColor() {
        return plainTextColor;
    }

    @SuppressWarnings("unused")
    public static int getSemiLightTextColor() {
        return semiLightTextColor;
    }

    public static int getSemiDarkTextColor() {
        return semiDarkTextColor;
    }

    public static int getDarkTextColor() {
        return darkTextColor;
    }

    public static void clampZoom() {
        //used to decrease zoom level (if needed) when artificial zoom is disabled
        map.clampZoom();
    }

    public static void followPlayer(boolean follow) {
        if (PlayerAttributes.positionIsValid()) map.setFollowPlayer(follow);
    }

    public static MapScreen getInstance() {
        return instance;
    }

    @Override
    public void onClose() {
        ContextMenu.disableMenu();
        writeParameters();
        ConfigFile.writeToFile();
        this.minecraft.gui.setScreen(null);
        toggleAltScreenMap(false);
    }

    public static void writeParameters() {
        ConfigOption._FS_LAST_ZOOM.write(Double.toString(map.getZoom()));
        ConfigOption._FS_LAST_X.write(Double.toString(map.getMapCenterX()));
        ConfigOption._FS_LAST_Y.write(Double.toString(map.getMapCenterY()));
        ConfigOption._FS_LAST_TILE_SIZE.write(Integer.toString(map.getTileSize()));
    }

    static protected void zoomIn() {
        map.zoomIn(1);
    }

    static protected void zoomOut() {
        map.zoomOut(1);
    }

    static protected void resetMap() {
        map.resetMap();
    }

    public static void openLinkScreen(String link, Screen returnScreen, boolean toggleAltScreenMap) {
        Minecraft.getInstance().gui.setScreen(
                new ConfirmLinkScreen(b -> {
                    if (b) {
                        Blaze3D.openUri(URI.create(link));
                    }
                    Minecraft.getInstance().gui.setScreen(returnScreen);
                }, URI.create(link), true)

        );
        if (toggleAltScreenMap) toggleAltScreenMap(true);
    }

    public static NamedLocation getRightClickMenuLocation() {
        return rightClickLayer.selectedLocation;
    }

    private static void onLeftClick() {
        ContextMenu.disableMenu();
        searchBoxLayer.setFocused(false);
    }

    private static void onRightClick() {
        if (map.mouseInBounds()) { //checks if mouse is positioned on the map (this variable will be "-.-" if it isn't)
            if (map.getHoveredWaypoint() != null)
                ContextMenu.enableMenu(ContextMenuType.WAYPOINT, map.getMouseX(), map.getMouseY(), map.getHoveredWaypoint());
            else if (map.getHoveredSearchResult() != null)
                ContextMenu.enableMenu(ContextMenuType.SEARCH_LOCATION, map.getMouseX(), map.getMouseY(), map.getHoveredSearchResult().asLocation());
            else ContextMenu.enableMenu(ContextMenuType.DEFAULT, map.getMouseX(), map.getMouseY(), null);
        } else {
            ContextMenu.disableMenu();
        }
    }

    public static void toggleSearchMenu(boolean toggle) {
        pinnedWaypointsLayer.setVisible(!toggle);
        searchBoxLayer.setVisible(toggle);
        if (toggle) {
            ContextMenu.disableMenu();
            MapScreen.getInstance().setFocused(searchBoxLayer);
            searchBoxLayer.recalculateResults();
            MapScreen.getInstance().jumpToSearchBox();
        } else {
            SearchBoxLayer.setValueStore("");
            SearchBoxLayer.toggleSearching(false);
            SearchHistoryFile.writeToFile();
        }
    }

    public static boolean searchMenuEnabled() {
        return searchBoxLayer.isVisible();
    }

    public void jumpToSearchBox() {
        setFocused(searchBoxLayer);
        SearchBoxLayer.resetScroll();
    }

    public void jumpToBestOption() {
        for (SearchResultLayer layer : searchResultLayers) {
            if (layer.isOption(SearchResultType.SEARCH) || layer.isOption(SearchResultType.COORDINATES) || layer.isHistoric()) {
                setFocused(layer);
                layer.keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, 0, false));
                return;
            }
        }
    }

    public void jumpToSearchBox(KeyEvent input) {
        jumpToSearchBox();
        searchBoxLayer.keyPressed(input);
    }

    private static boolean blockZoomOnZoom() {
        return ContextMenu.getDisplayType() != ContextMenuType.HIDDEN;
    }

    @Override
    public boolean mouseReleased(@NonNull MouseButtonEvent event) {
        map.setMouseDown(false);
        return super.mouseReleased(event);
    }

    private BooleanSupplier getDisableConditionOf(ButtonFunction f) {
        return switch (f) {
            case ZOOM_IN -> () -> map.getZoom() >= map.getMaxZoom();
            case ZOOM_OUT -> () -> map.getZoom() <= 0;
            case FOLLOW -> () -> !PlayerAttributes.positionIsValid() || map.followingPlayer();
            case null, default -> null;
        };
    }

    @Override
    protected void init() { //called when screen is being initialized
        map.initFields();
        toggleAltScreenMap(false);

        rightClickLayer = new ContextMenu();
        this.addRenderableWidget(rightClickLayer);

        int windowScaledWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int windowScaledHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();

        for (ButtonFunction function : ButtonFunction.getCenterShelfFunctions()) {
            buttonCenterShelf.put(function, new ButtonLayer(0, 0, function, getDisableConditionOf(function)));
            this.addRenderableWidget(buttonCenterShelf.get(function));
        }

        for (ButtonFunction function : ButtonFunction.getLeftShelfFunctions()) {
            buttonLeftShelf.put(function, new ButtonLayer(0, 0, function, getDisableConditionOf(function)));
            this.addRenderableWidget(buttonLeftShelf.get(function));
        }

        toggleClaimRenderingButtonLayer = new ToggleButtonLayer(windowScaledWidth - 50, windowScaledHeight - 57, ToggleButtonLayer.Type.CLAIM_RENDERING);
        if (ConfigOption.CLAIMS_RENDERING.getAsBooleanFromValues(ConfigOption.Values.ON_OFF))
            this.addRenderableWidget(toggleClaimRenderingButtonLayer);

        toggleHudMapButtonLayer = new ToggleButtonLayer(windowScaledWidth - 25, windowScaledHeight - 57, ToggleButtonLayer.Type.TOGGLE_HUDMAP);
        this.addRenderableWidget(toggleHudMapButtonLayer);

        for (int i = 0; i < SearchBoxLayer.MAX_RESULTS; i++) {
            searchResultLayers[i] = new SearchResultLayer(26, 0, 250, i);
            this.addRenderableWidget(searchResultLayers[i]);
        }

        networkStatusLayer = new NetworkStatusLayer();
        this.addRenderableWidget(networkStatusLayer);

        searchButtonLayer = new SearchButtonLayer(3, 3);
        this.addRenderableWidget(searchButtonLayer);
        searchBoxLayer = new SearchBoxLayer(this.font, 26, 3);
        this.addRenderableWidget(searchBoxLayer);

        coordinateInfoLayer = new CoordinateInfoLayer();
        this.addRenderableWidget(coordinateInfoLayer);
        attributionLayer = new AttributionLayer(windowScaledWidth - 157, windowScaledHeight - 16, 157, LINE_HEIGHT);
        this.addRenderableWidget(attributionLayer); //windowScaledWidth - 157, windowScaledHeight - 16, windowScaledWidth, windowScaledHeight,
        bugReportLayer = new WikiLinkLayer(windowScaledWidth - 157, windowScaledHeight - 32);
        this.addRenderableWidget(bugReportLayer); //windowScaledWidth - 157, windowScaledHeight - 16, windowScaledWidth, windowScaledHeight,

        TileManager.initializeConfigParameters();

        pinnedWaypointsLayer = new PinnedWaypointsLayer();
        this.addRenderableWidget(pinnedWaypointsLayer);

        this.addRenderableWidget(map); //added last so it's checked last for clicking

        map.setDraggable(true);
        map.rightClickProcedure = MapScreen::onRightClick;
        map.leftClickProcedure = MapScreen::onLeftClick;
        map.blockZoomProcedure = MapScreen::blockZoomOnZoom;
        map.waypointClickedProcedure = MapScreen::onRightClick;
        map.setTextRenderer(this.font);
        map.doPlayerTooltipNames(true);
        map.setMouseDown(false);

        toggleSearchMenu(false);
    }

    private static void drawButtons() {
        for (ButtonFunction function : buttonCenterShelf.keySet()) {
            buttonCenterShelf.get(function).drawWidget();
        }
        for (ButtonFunction function : buttonLeftShelf.keySet()) {
            buttonLeftShelf.get(function).drawWidget();
        }
    }

    private static void updateWidgetPositions(@NonNull GuiGraphicsExtractor graphics) {
        attributionLayer.updatePositionAndDimensions(coordinateInfoLayer.getWidth() + 3, graphics.guiWidth(), graphics.guiHeight());
        //if attribution would overlay the coordinate display
        //coordinate sample is meant to simulate the longest possible case so movement doesn't occur when the mouse is moved

        int buttonShelfWidth = (BUTTON_SIZE * buttonCenterShelf.size()) + (BUTTON_MARGIN * (buttonCenterShelf.size() - 1));
        int buttonX = (int) ((float) (graphics.guiWidth() - buttonShelfWidth) / 2);
        int buttonY = graphics.guiHeight() - BUTTON_SIZE - BUTTON_MARGIN - attributionLayer.getHeight();
        if (coordinateInfoLayer.getRight() >= (graphics.guiWidth() / 2) - (buttonShelfWidth / 2)) {
            buttonY = Math.min(buttonY, coordinateInfoLayer.getY() - BUTTON_MARGIN - BUTTON_SIZE);
        }

        //calculate button positions
        for (ButtonFunction function : buttonCenterShelf.keySet()) {
            buttonPositions[0][function.ID] = buttonX;
            buttonPositions[1][function.ID] = buttonY;
            buttonX += BUTTON_SIZE + BUTTON_MARGIN;
        }

        //Set positions of elements
        for (ButtonFunction function : buttonCenterShelf.keySet()) { //update button positions (in case screen size has changed)
            buttonCenterShelf.get(function).setPosition(buttonPositions[0][function.ID], buttonPositions[1][function.ID]);
        }

        int i = 0;
        for (ButtonFunction function : buttonLeftShelf.keySet()) {
            buttonLeftShelf.get(function).setPosition(
                    BUTTON_MARGIN + (i * (BUTTON_SIZE + BUTTON_MARGIN)),
                    graphics.guiHeight() - BUTTON_SIZE - BUTTON_MARGIN - coordinateInfoLayer.getHeight()
            );
            i++;
        }

        bugReportLayer.setPosition(graphics.guiWidth() - bugReportLayer.getWidth(), attributionLayer.getY() - LINE_HEIGHT);
        toggleHudMapButtonLayer.setPosition(graphics.guiWidth() - (BUTTON_MARGIN + BUTTON_SIZE), bugReportLayer.getY() - BUTTON_SIZE - BUTTON_MARGIN);
        toggleClaimRenderingButtonLayer.setPosition(graphics.guiWidth() - 2 * (BUTTON_MARGIN + BUTTON_SIZE), bugReportLayer.getY() - BUTTON_SIZE - BUTTON_MARGIN);

        if (networkStatusLayer.shouldBeVisible()) networkStatusLayer.setX(instance.width - 26);
        else networkStatusLayer.setX(-100);
    }

    private void arrowNavigateSearch(int code) {
        int change;
        if (code == InputConstants.KEY_DOWN) change = 1;
        else if (code == InputConstants.KEY_UP) change = -1;
        else return;

        GuiEventListener[] searchElements = new GuiEventListener[SearchBoxLayer.getNumResults() + 1];
        searchElements[0] = searchBoxLayer;
        System.arraycopy(searchResultLayers, 0, searchElements, 1, SearchBoxLayer.getNumResults());

        for (int i = 0; i < searchElements.length; i++) {
            if (searchElements[i].isFocused()) {
                setFocused(searchElements[(i + change + searchElements.length) % searchElements.length]);
                SearchBoxLayer.ensureFocusDisplay(i + change);
                return;
            }
        }

    }

    public boolean searchElementsFocused() {
        return (getFocused() instanceof SearchBoxLayer || getFocused() instanceof SearchResultLayer || getFocused() instanceof SearchButtonLayer) && searchBoxLayer.isVisible();
    }

    public String getSearchBoxContents() {
        return searchBoxLayer.getValue();
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.input() == InputConstants.KEY_ESCAPE) {
            if (searchElementsFocused()) toggleSearchMenu(false);
            else onClose();
            return true;
        }

        if (input.input() == InputConstants.KEY_LALT || input.input() == InputConstants.KEY_RALT) altKeyPressed = true;

        if (searchElementsFocused()) {
            if (input.input() == InputConstants.KEY_UP || input.input() == InputConstants.KEY_DOWN) {
                arrowNavigateSearch(input.input());
                return true;
            } else {
                if (input.input() == InputConstants.KEY_TAB) {
                    toggleSearchMenu(false);
                    return true;
                }
                return super.keyPressed(input);
            }
        }

        if (KeyInputHandler.getOpenFullscreenOsmMapKey().matches(input)) {
            this.onClose();
        }

        if (minecraft.options.keyChat.matches(input)) {
            chatToBeOpened = true;
        }

        if (input.input() == InputConstants.KEY_TAB) {
            toggleSearchMenu(true);
            return true;
        }

        map.keyNavigate(input.input(), input.modifiers());

        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent input) {
        if (input.input() == InputConstants.KEY_LALT || input.input() == InputConstants.KEY_RALT) altKeyPressed = false;
        return super.keyReleased(input);
    }

    public static void updateAltScreenMap(Screen previous) {
        updateAltScreenMap(previous, Minecraft.getInstance().gui.screen());
    }

    public static void updateAltScreenMap(Screen previous, Screen next) {
        if (next == null) {
            toggleAltScreenMap(false);
            return;
        }
        if (screenAlwaysHasAltMap(next)) toggleAltScreenMap(true);
        else if (screenCanHaveAltMap(next)) toggleAltScreenMap(previous instanceof MapScreen || renderAltMap);
        else toggleAltScreenMap(false);
    }

    private static boolean screenAlwaysHasAltMap(Screen screen) {
        return (
                screen instanceof ChatScreen ||
                        screen instanceof ConfirmLinkScreen ||
                        screen instanceof WaypointScreen
        );
    }

    private static boolean screenCanHaveAltMap(Screen screen) {
        return (
                screen instanceof ConfigScreen ||
                        screen instanceof RasterScreen ||
                        screen instanceof CreateRasterScreen ||
                        screen instanceof RasterWarningScreen ||
                        screen instanceof ViewSetRastersScreen ||
                        screen instanceof MapConfigScreen
        );
    }

    private static void toggleAltScreenMap(boolean state) {
        if (state == renderAltMap) return;
        renderAltMap = state;
        map.setDraggable(!state);
        if (state) {
            hudWasHidden = Minecraft.getInstance().gui.hud.isHidden();
            setHudHidden(true);
        } else setHudHidden(hudWasHidden);
    }

    private static void setHudHidden(boolean hidden) {
        if (Minecraft.getInstance().gui.hud.isHidden() == !hidden) {
            Minecraft.getInstance().gui.hud.toggle();
        }
    }

    public static void addNotification(Notification notification) {
        notifications.addFirst(notification);
        if (notifications.size() > 10) notifications.removeLast();
    }

    private void purgeNotifications() {
        int i = 0;
        while (i < notifications.size()) {
            if (notifications.get(i).timeToExpirationMs() < 0) {
                notifications.remove(i);
            } else {
                i++;
            }
        }
    }

    private void drawNotificationText(@NonNull GuiGraphicsExtractor graphics) {
        if (notifications.isEmpty()) return;
        int yPos = buttonPositions[1][0] - BUTTON_MARGIN - 9;
        for (Notification notification : notifications) {
            Component text = notification.getText();
            int textWidth = font.width(text);
            int centerX = graphics.guiWidth() / 2;
            float alphaPercent = Math.clamp((float) notification.timeToExpirationMs() / 1000, 0, 1);
            graphics.fill(
                    centerX - (textWidth / 2) - 3,
                    yPos - 3,
                    centerX + (textWidth / 2) + 3,
                    yPos + 1 + font.lineHeight,
                    ColorUtil.setAlpha((int) (alphaPercent * ColorUtil.decompose(backingColor)[0]), backingColor)
            );
            if (alphaPercent > 0.02) graphics.text( //under 0.02 makes it draw the text fully opaque for some reason
                    font,
                    text,
                    centerX - (textWidth / 2),
                    yPos,
                    ColorUtil.setAlpha((int) (alphaPercent * 255), plainTextColor),
                    false);
            yPos -= 13;
        }
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) { //called every frame
        UGraphics.setGraphics(graphics);
        super.extractRenderState(graphics);

        if (chatToBeOpened) {
            if (minecraft.computeChatAbilities().canSendCommands()) { //copied from minecraft class
                minecraft.gui.setScreen(new ChatScreen("", false));
                toggleAltScreenMap(true);
                chatIsOpened = true;
            }
            chatToBeOpened = false;
        }

        MapScreen.map.updateTimeRelatedVars();

        map.setRenderSize(graphics.guiWidth(), graphics.guiHeight());
        PlayerAttributes.updatePlayerAttributes();
        if (textIsRainbow) setPlainTextColor(ColorUtil.getCurrentRainbowColor(), false);

        updateWidgetPositions(graphics); //update the positions of button and text field widgets in case window has been resized

        map.setArtificialZoom(TileManager.doArtificialZoom);
        map.setMouseZoomStrength(TileManager.mouseZoomStrength);
        map.renderMap(graphics, MapType.FULLSCREEN);

        semiTransparentUi = searchElementsFocused() && !map.mouseIsDown() && searchMenuEnabled();
        drawButtons();

        toggleHudMapButtonLayer.draw();
        if (ConfigOption.CLAIMS_RENDERING.getAsBooleanFromValues(ConfigOption.Values.ON_OFF))
            toggleClaimRenderingButtonLayer.draw();

        //draws the Mouse and player coordinates text fields
        coordinateInfoLayer.drawWidget(height);

        // -28 is for left shelf buttons
        // -23 on search box layer is for the search box
        pinnedWaypointsLayer.setRoundedHeight(graphics.guiHeight() - coordinateInfoLayer.getHeight() - 28 - pinnedWaypointsLayer.getY() - (int) (RasterProvider.doMapboxAttribution() ? getMapboxAttributionSize() * 1.5 : 0));
        SearchBoxLayer.setMaxDisplayedResults(graphics.guiHeight() - 32 - 28 - 23 - (int) (RasterProvider.doMapboxAttribution() ? getMapboxAttributionSize() * 1.5 : 0));
        purgeNotifications();
        drawNotificationText(graphics);

        if (ConfigOption.__SHOW_MEMORY_CACHE_SIZE.getAsBoolean()) {
            Component text = Component.literal(TileLoader.getStylizedCacheSize()).withStyle(ChatFormatting.BOLD);
            int width = font.width(text);
            UGraphics.fillAndDrawText(text, (graphics.guiWidth() / 2) - (width / 2) - 3, 0, 3, 3, backingColor, plainTextColor, false);
        }

        if (altKeyPressed && ConfigOption.__ALT_INFO_TOOLTIP.getAsBoolean()) {
            graphics.setComponentTooltipForNextFrame(font, map.getAtTooltipList(), graphics.mouseX(), graphics.mouseY());
            graphics.requestCursor(CursorTypes.CROSSHAIR);
        }

        //draws the attribution and report bug text fields
        attributionLayer.drawWidget(graphics, this.font);
        bugReportLayer.drawWidget(graphics, this.font);

        networkStatusLayer.drawWidget();

        //draws the right click menu
        rightClickLayer.drawWidget(graphics);

        pinnedWaypointsLayer.drawWidget(graphics);

        for (SearchResultLayer layer : searchResultLayers) {
            layer.drawWidget(graphics, font);
        }
        searchButtonLayer.drawWidget();
        searchBoxLayer.drawWidget(graphics);

        if (RasterProvider.doMapboxAttribution()) {
            // 1.75x space for Mapbox logo
            int size = getMapboxAttributionSize(); //pixel size for attribution asset
            int margin = size / 4;
            int yPos = coordinateInfoLayer.getY() - BUTTON_SIZE - 2 * BUTTON_MARGIN - size - 2 * margin;

            UGraphics.fillZone(
                    0,
                    yPos,
                    size * 4 + margin * 2,
                    size + 2 * margin,
                    ColorUtil.decompose(backingColor)[0] < 64 ? 0x3f000000 : backingColor
            );
            UGraphics.drawTexture(
                    Identifier.fromNamespaceAndPath("openminemap", "mapbox.png"),
                    margin,
                    yPos + margin,
                    size * 4,
                    size,
                    800,
                    200
            );
        }
    }

    //used in the hud to render a 'fake' fullscreen map screen when chat is opened
    public static void renderHud(GuiGraphicsExtractor context) {
        if (instance == null) return;
        if (!renderAltMap) return;
        if (Minecraft.getInstance().gui.screen() instanceof MapConfigScreen) return;
        if (getInstance().chatIsOpened && !(Minecraft.getInstance().gui.screen() instanceof ChatScreen)) {
            Minecraft.getInstance().gui.setScreen(new MapScreen());
            toggleAltScreenMap(false);
            getInstance().chatIsOpened = false;
        }

        MapScreen.map.updateTimeRelatedVars();

        //context.fill(map.getRenderAreaX(), map.getRenderAreaY(), map.getRenderAreaX2(), map.getRenderAreaY2(), 0x22FF0000);
        UGraphics.setGraphics(context);
        if (Minecraft.getInstance().gui.screen() instanceof ChatScreen) MapScreen.instance.extractBackground(context);

        map.setRenderSize(
                Minecraft.getInstance().getWindow().getGuiScaledWidth(),
                Minecraft.getInstance().getWindow().getGuiScaledHeight()
        );
        map.renderMap(context, MapType.FULLSCREEN);

    }

}

