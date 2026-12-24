package net.mmly.openminemap.maps;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.mmly.openminemap.draw.PolygonsGuiElementRenderState;
import net.mmly.openminemap.draw.UContext;
import net.mmly.openminemap.enums.ConfigOptions;
import net.mmly.openminemap.enums.OverlayVisibility;
import net.mmly.openminemap.gui.DirectionIndicator;
import net.mmly.openminemap.gui.MapScreen;
import net.mmly.openminemap.gui.PinnedWaypointsLayer;
import net.mmly.openminemap.http.MapType;
import net.mmly.openminemap.hud.HudMap;
import net.mmly.openminemap.map.*;
import net.mmly.openminemap.raster.LayerType;
import net.mmly.openminemap.search.SearchBoxLayer;
import net.mmly.openminemap.search.SearchResult;
import net.mmly.openminemap.util.*;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class OmmMap extends AbstractWidget {

    public final static double TILEMAXZOOM = 18;
    public static double TILEMAXARTIFICIALZOOM = 23.99; //band-aid fix for integer overflow (map size at zoom 24 calculates to be over 2^31)
    private static int baseTileSize = 128; // the default size of the tiles (size when zoom is an integer)
    public int tileSize = baseTileSize; //the actual size the tiles are currently being rendered at
    public static int WAYPOINTSIZE;
    public static int PLAYERSIZE;

    //public boolean fieldsInitialized = false;
    private static boolean claimInitStarted = false;
    private Minecraft client;
    private LocalPlayer player;
    private Font textRenderer;

    private Waypoint hoveredWaypoint = null;
    private int hoveredPlayerX = -1;
    private int hoveredPlayerY = -1;
    private Component hoveredPlayerName = Component.nullToEmpty("");

    private int renderAreaX = 0;
    private int renderAreaY = 0;
    private int renderAreaX2 = 0;
    private int renderAreaY2 = 0;
    private int renderAreaWidth = 0;
    private int renderAreaHeight = 0;

    private double zoom = 0;
    private double mouseZoomStrength;
    private double mapCenterX = 64;
    private double mapCenterY = 64;
    private double playerMapX = 64;
    private double playerMapY = 64;

    private double mouseX = 0;
    private double mouseY = 0;
    private double mouseTileX = 0;
    private double mouseTileY = 0;

    private double mouseHoldY = 64;
    private double mouseHoldX = 64;

    private double maxZoom = TILEMAXARTIFICIALZOOM;
    private int backgroundColor = 0x00000000;

    private long lastSavedTime;
    //private static final int ZOOM_FADE_TIME_MS = 1000;
    public int zoomFadeAlpha = 255;

    private boolean doArtificialZoom = true;
    private boolean draggable = false;
    private boolean tooltipPlayerNames = false;

    private boolean followPlayer = false;
    private boolean mouseDown = false;
    private boolean mouseIsOutOfBounds = true;

    public MethodInterface rightClickProcedure;
    public MethodInterface leftClickProcedure;
    public BooleanSupplier blockZoomProcedure;
    public MethodInterface waypointClickedProcedure;

    private static Waypoint[] waypoints;
    public static DrawableClaim[] claims;
    public static boolean renderClaimsToggle = true;

    private SearchResult[] searchResults;
    private boolean showSearchResults = false;
    private int focusedResult = -1;
    private int hoveredResultId = -1;

    public static boolean geoCoordsOutOfBounds(double lat, double lon) {
        return !(Math.abs(lon) < 180 && Math.abs(lat) < 85.0511287798);
    }

    public void initFields() {
        //System.out.println("init called");
        client = Minecraft.getInstance();
        player = client.player;
        if (player == null) return;
        tryLoadClaims();
        //fieldsInitialized = true;
    }

    public void tryLoadClaims() {
        if (ConfigOptions.CLAIMS_RENDERING.getAsBooleanFromValues(ConfigOptions.Values.ON_OFF) && OmmMap.claims == null && !claimInitStarted) {
            claimInitStarted = true;
            DrawableClaim.reloadClaimData(false, false, false);
        }
    }

    public OmmMap(int x, int y, int width, int height) {
        super(x, y, width, height, Component.nullToEmpty(""));
        this.setRenderPositionAndSize(x, y, width, height);
    }

    /*
22.38
1.3216084634700358E8
2.810939433006437E8
167
     */

    public OmmMap(int x, int y, int width, int height, double zoom, double mapCenterX, double mapCenterY, int tileSize) {
        this(x, y, width, height);
        this.setMapZoom(zoom);
        this.setMapCenterPosition(mapCenterX, mapCenterY);
        this.tileSize = (int) Math.floor(baseTileSize * Math.pow(2, ((zoom + 0.5) % 1) - 0.5));
        this.lastSavedTime = Util.getEpochMillis();
        this.tileSize = tileSize;
    }

    private static int parseSize(String size) {
        return switch (size) {
            case "small" -> 8;
            case "large" -> 12;
            default -> 10;
        };
    }

    private final static double natLogOf1d2 = Math.log(0.5);
    private static void setBaseTileSize(int size) {
        baseTileSize = size;
        TILEMAXARTIFICIALZOOM = (Math.log(
                (double) baseTileSize / Integer.MAX_VALUE
        ) / natLogOf1d2) - 0.01;
        //System.out.println(TILEMAXARTIFICIALZOOM);
    }

    public static void initializeConfigParameters(boolean reloadZoom) {
        PLAYERSIZE = parseSize(ConfigOptions.PLAYER_SIZE.getAsStringFromValues(ConfigOptions.Values.SIZES));
        WAYPOINTSIZE = parseSize(ConfigOptions.WAYPOINT_SIZE.getAsStringFromValues(ConfigOptions.Values.SIZES));
        setBaseTileSize(ConfigOptions.TILE_SCALE.getAsInt());
        renderClaimsToggle = ConfigOptions._CLAIMS_TOGGLE.getAsBoolean();
        if (!reloadZoom) return;
        MapScreen.map.normalizeZoom(MapScreen.map.zoom);
        HudMap.map.normalizeZoom(HudMap.map.zoom);
    }

    public static void setWaypoints(Waypoint[] waypoints1) {
        waypoints = waypoints1;
        PinnedWaypointsLayer.updatePinnedWaypoints();
    }

    public static Waypoint[] getWaypoints() {
        return waypoints;
    }

    public void clampZoom() {
        if (zoom > TILEMAXARTIFICIALZOOM) {
            zoomOut(TILEMAXARTIFICIALZOOM - zoom);
        }
    }

    public void setMapLat(double lat) {
        if (Double.isNaN(lat)) return;
        this.mapCenterY = UnitConvert.latToMapY(lat, zoom, tileSize);
    }
    public void setMapLon(double lon) {
        if (Double.isNaN(lon)) return;
        this.mapCenterX = UnitConvert.longToMapX(lon, zoom, tileSize);
    }
    public void setMapLatLong(double lat, double lon) {
        setMapLat(lat);
        setMapLon(lon);
    }

    public void setMapCenterX(double x) {
        if (Double.isNaN(x)) return;
        this.mapCenterX = x;
    }
    public void setMapCenterY(double y) {
        if (Double.isNaN(y)) return;
        this.mapCenterY = y;
    }
    public void setMapCenterPosition(double mapPosX, double mapPosY) {
        setMapCenterX(mapPosX);
        setMapCenterY(mapPosY);
    }

    public void setMapZoom(double zoom1) {
        zoom1 = Math.clamp(zoom1, 0, maxZoom);
        if (zoom > zoom1) {
            zoomOut(zoom - zoom1);
        }
        if (zoom < zoom1) {
            zoomIn(zoom1 - zoom);
        }
    }

    public boolean zoomIsInClaimRenderRange() {
        return zoom <= 18 && zoom >= 7;
    }

    public void updateTimeRelatedVars() {
        int changeMs = Math.toIntExact(Math.min(1000, Util.getEpochMillis() - lastSavedTime));
        lastSavedTime = Util.getEpochMillis();

        if (zoomIsInClaimRenderRange()) {
            zoomFadeAlpha = Math.min(255, zoomFadeAlpha + changeMs);
        } else {
            zoomFadeAlpha = Math.max(0, zoomFadeAlpha - changeMs);
        }

    }

    public int getTileSize() {
        return tileSize;
    }

    public void doPlayerTooltipNames(boolean doTTNs) {
        this.tooltipPlayerNames = doTTNs;
    }

    public void setDraggable(boolean draggable) {
        this.draggable = draggable;
    }
    public void setArtificialZoom(boolean setTo) {
        doArtificialZoom = setTo;
        if (doArtificialZoom) maxZoom = TILEMAXARTIFICIALZOOM;
        else {
            maxZoom = TILEMAXZOOM;
            clampZoom();
        }
    }
    public void setMouseZoomStrength(double mouseZoomStrength) {
        this.mouseZoomStrength = mouseZoomStrength;
    }

    public void setWidthFromRight(int widthFromX, int minValue) {
        setRenderAreaWidth(Math.max(widthFromX, minValue));
    }
    public void setWidthFromLeft(int widthFromX2, int minValue) {
        setRenderSizeInverted(
                Math.max(widthFromX2, minValue),
                renderAreaHeight
        );
    }
    public void setHeightFromBottom(int heightFromY, int minValue) {
        setRenderAreaHeight(Math.max(heightFromY, minValue));
    }
    public void setHeightFromTop(int heightFromY2, int minValue) {
        setRenderSizeInverted(
                renderAreaWidth,
                Math.max(heightFromY2, minValue)
        );
    }

    public double getMaxZoom() {
        return maxZoom;
    }

    public double getMapCenterX() {
        return mapCenterX;
    }
    public double getMapCenterY() {
        return mapCenterY;
    }
    public double getMapCenterLat() {
        return UnitConvert.myToLat(mapCenterY, zoom, tileSize);
    }
    public double getMapCenterLon() {
        return UnitConvert.mxToLong(mapCenterX, zoom, tileSize);
    }

    public double getZoom() {
        return zoom;
    }
    public int getTileZoom() {
        return (int) Math.round(zoom);
    }

    public void setRenderAreaX(int x) {
        setRenderPosition(x, renderAreaY);
    }
    public void setRenderAreaY(int y) {
        setRenderPosition(renderAreaX, y);
    }
    public void setRenderAreaX2(int x2) {
        setRenderZone(renderAreaX, renderAreaY, x2, renderAreaY2);
    }
    public void setRenderAreaY2(int y2){
        setRenderZone(renderAreaX, renderAreaY, renderAreaX2, y2);
    }
    public void setRenderAreaWidth(int width) {
        setRenderSize(width, renderAreaHeight);
    }
    public void setRenderAreaHeight(int height) {
        setRenderSize(renderAreaWidth, height);
    }

    public void setRenderSize(int width, int height) {
        setRenderPositionAndSize(this.renderAreaX, this.renderAreaY, width, height);
    }
    public void setRenderPosition(int x, int y) {
        setRenderZone(x, y, x + this.width, y + this.height);
    }
    public void setRenderPositionAndSize(int x, int y, int width, int height) {
        setRenderZone(x, y, x + width, y + height);
    }
    public void setRenderZone(int x, int y, int x2, int y2) {
        renderAreaX = x;
        renderAreaY = y;
        renderAreaX2 = x2;
        renderAreaY2 = y2;
        renderAreaWidth = x2 - x;
        renderAreaHeight = y2 - y;
        if (x > x2) {
            int a = x;
            x = x2;
            x2 = a;
        }
        if (y > y2) {
            int a = y;
            y = y2;
            y2 = a;
        }
        setRectangle(renderAreaWidth, renderAreaHeight, renderAreaX, renderAreaY);
    }
    public void setRenderSizeInverted(int widthFromRight, int heightFromBottom) {
        setRenderZone(
                renderAreaX2 - widthFromRight,
                renderAreaY2 - heightFromBottom,
                renderAreaX2,
                renderAreaY2
        );
    }

    public int getRenderAreaX() {
        return renderAreaX;
    }
    public int getRenderAreaY() {
        return renderAreaY;
    }
    public int getRenderAreaWidth() {
        return renderAreaWidth;
    }
    public int getRenderAreaHeight() {
        return renderAreaHeight;
    }
    public int getRenderAreaX2() {
        return renderAreaX2;
    }
    public int getRenderAreaY2() {
        return renderAreaY2;
    }

    public double getWidthMidpoint() {
        return renderAreaX + ((double) renderAreaWidth / 2);
    }
    public double getHeightMidpoint() {
        return renderAreaY + ((double) renderAreaHeight / 2);
    }

    public double getMouseX() {
        return mouseX;
    }
    public double getMouseY() {
        return mouseY;
    }
    public double getMouseTileX() {
        return mouseTileX;
    }
    public double getMouseTileY() {
        return mouseTileY;
    }
    public double getMouseLat() {
        return UnitConvert.myToLat(mouseTileY, zoom, tileSize);
    }
    public double getMouseLong() {
        return UnitConvert.mxToLong(mouseTileX, zoom, tileSize);
    }

    public List<Component> getAtTooltipList() {
        return List.of(
                Component.literal("Tile: [" + ((int) (getMouseTileX() / getTileSize())) + ", " + ((int) (getMouseTileY() / getTileSize())) + "]"),
                Component.literal("Zoom: " + UnitConvert.floorToPlace(getZoom(), 3) + " (" + getTileZoom() + ")"),
                Component.literal("  T:" + getTileSize() + " M:" + UnitConvert.floorToPlace(getMaxZoom(), 3) + " B:" + ConfigOptions.TILE_SCALE.getAsInt()),
                Component.literal("Pos: [" + UnitConvert.floorToPlace(mapCenterX, 3) + ", " + UnitConvert.floorToPlace(mapCenterY, 3) + "]"),
                Component.literal("Mouse: [" + UnitConvert.floorToPlace(mouseTileX, 3) + ", " + UnitConvert.floorToPlace(mouseTileY, 3) + "]"),
                Component.literal((waypoints == null ? "n/a" : waypoints.length) + " Waypoints").withStyle(ChatFormatting.GRAY),
                Component.literal((searchResults == null ? "n/a" : searchResults.length) + " Search Results").withStyle(ChatFormatting.GRAY),
                Component.literal((claims == null ? "n/a" : claims.length) + " Claims").withStyle(ChatFormatting.GRAY)
        );
    }

    public void setFollowPlayer(boolean followPlayer) {
        this.followPlayer = followPlayer;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context) {
        mouseX = context.mouseX();
        mouseY = context.mouseY();

        mouseIsOutOfBounds =
                mouseTileX < 0 ||
                mouseTileY < 0 ||
                mouseTileX > tileSize * Math.pow(2, Math.round(zoom)) ||
                mouseTileY > tileSize * Math.pow(2, Math.round(zoom));
    }

    public void resetMap() {
        followPlayer = false;
        mapCenterY = (double) baseTileSize / 2;
        mapCenterX = (double) baseTileSize / 2;
        zoom = 0;
        tileSize = baseTileSize;
    }

    public void keyNavigate(int keyCode, int modifiers) {
        if (!draggable) return;
        if (mouseDown) return;
        //MapScreen.semiTransparentUi = false;
        //modifiers: bit 1 is shift, bit 2 is control, but 3 is alt

        modifiers %= 4;
        int change = 8;

        if (modifiers < 3) {
            if (modifiers == 2) {
                change = tileSize; //one whole tile
            }
            if (modifiers == 1) {
                change = 1;
            }
        }

        if (keyCode == InputConstants.KEY_UP || client.options.keyUp.matches(new KeyEvent(keyCode, 0, 0, false))) {
            mapCenterY -= change;
        }
        if (keyCode == InputConstants.KEY_RIGHT || client.options.keyRight.matches(new KeyEvent(keyCode, 0, 0, false))) {
            mapCenterX += change;
        }
        if (keyCode == InputConstants.KEY_DOWN || client.options.keyDown.matches(new KeyEvent(keyCode, 0, 0, false))) {
            mapCenterY += change;
        }
        if (keyCode == InputConstants.KEY_LEFT || client.options.keyLeft.matches(new KeyEvent(keyCode, 0, 0, false))) {
            mapCenterX -= change;
        }

    }

    public void setMouseDown(boolean mouseDown) {
        this.mouseDown = mouseDown;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        MapScreen.semiTransparentUi = false;
        if (hoveredWaypoint != null) {
            waypointClickedProcedure.execute();
            return false;
        }
        if (hoveredResultId != -1 && click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            getHoveredSearchResult().focusOnMapViaSearchMenu();
            return false;
        }
        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) { //left click
            setMouseDown(true);
            mouseHoldX = mouseTileX;
            mouseHoldY = mouseTileY;
            leftClickProcedure.execute();
        }
        if (click.button() == InputConstants.MOUSE_BUTTON_RIGHT) { //right click
            rightClickProcedure.execute();
        }
        followPlayer = false;
        return false;
    }

    @Override
    public void onRelease(MouseButtonEvent click) {
        setMouseDown(false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (verticalAmount * (TileManager.doReverseScroll ? -1 : 1) > 0) {
            mouseZoomIn();
        } else {
            mouseZoomOut();
        }
        return false;
    }

    public boolean mouseIsDown() {
        return mouseDown;
    }

    public boolean followingPlayer() {
        return followPlayer;
    }

    public boolean mouseIsOutOfBounds() {
       // return mouseTilePosX < 0 || mouseTilePosY < 0 || mouseTilePosX > Math.pow(2, zoom + 7) || mouseTilePosY > Math.pow(2, zoom + 7);;
        return mouseIsOutOfBounds;
    }

    public void zoomIn(double amount) {
        zoomIn(amount, false);
    }
    public void zoomOut(double amount) {
        zoomOut(amount, false);
    }

    public void zoomIn(double amount, boolean withMouse) {
        if (zoom + amount > maxZoom) amount = maxZoom - zoom; //change the total zoom amount if it is more than the max
        if (amount <= 0) return;
        double originalZoom = zoom;
        if (!followPlayer && withMouse) {
            if (mouseDown) return;
            double v = (Math.pow(2, amount) - 1) / Math.pow(2, amount);
            mapCenterX -= (mapCenterX - mouseTileX) * v;
            mapCenterY -= (mapCenterY - mouseTileY) * v;
        }
        zoom += amount; //change the zoom level
        normalizeZoom(originalZoom); //normalize the zoom level
    }
    public void zoomOut(double amount, boolean withMouse) {
        if (zoom - amount < 0) amount = zoom;
        if (amount <= 0) return;
        double originalZoom = zoom;
        if (!followPlayer && withMouse) {
            if (mouseDown) return;
            double v = (Math.pow(2, amount) - 1);
            mapCenterX += (mapCenterX - mouseTileX) * v;
            mapCenterY += (mapCenterY - mouseTileY) * v;
        }
        zoom -= amount;
        normalizeZoom(originalZoom);
    }

    public void mouseZoomIn() {
        if (blockZoomProcedure.getAsBoolean()) return;
        updateFields();
        zoomIn(mouseZoomStrength, true);

    }
    public void mouseZoomOut() {
        if (blockZoomProcedure.getAsBoolean()) return;
        updateFields();
        zoomOut(mouseZoomStrength, true);
    }

    private static final double log10of2 = Math.log10(2);
    private void normalizeZoom(double originalZoom) {
        //https://www.desmos.com/calculator/6nlrz2hv5z
        int oldMapSize = tileSize * (int) Math.pow(2, Math.round(originalZoom));
        tileSize = (int) Math.round(baseTileSize * Math.pow(2, ((zoom + 0.5) % 1) - 0.5)); //determine the desired tile size for this zoom level
        int totalMapSize = (int) (tileSize * Math.pow(2, Math.round(zoom))); //determine total map size (tile size * num of tiles)
        double zoom1 = (Math.log10(totalMapSize) - Math.log10(baseTileSize)) / log10of2; //get the desired zoom level of the current map
        zoom = (double) Math.round(zoom1 * 100) / 100; //set zoom to the desired zoom level
        mapCenterX *= ((double) totalMapSize / oldMapSize);
        mapCenterY *= ((double) totalMapSize / oldMapSize);
        updateFields();
    }

    public void setTextRenderer(Font textRenderer) {
        this.textRenderer = textRenderer;
    }

    private static final double log2 = Math.log(2);
    /// Bounds passed as \[lat1, lat2, lon1, lon2]
    public void goAndZoomToBounds(double[] bounds, boolean viaSearchMenu) {
        int searchMenuRightBound = SearchBoxLayer.getInstance().getRight();
        double areaWidth = Math.abs(
                UnitConvert.longToMapX(bounds[2], 0, 128) -
                        UnitConvert.longToMapX(bounds[3], 0, 128)
        );
        double areaHeight = Math.abs(
                UnitConvert.latToMapY(bounds[0], 0, 128) -
                        UnitConvert.latToMapY(bounds[1], 0, 128)
        );

        double percentage = (Math.max(areaHeight, areaWidth) / 128) * 1.15; //multiply by 1.15 to add some empty space around the focused area

        setMapZoom(
                Math.log( Math.min(getRenderAreaHeight(), getRenderAreaWidth() - (viaSearchMenu ? searchMenuRightBound : 0)) / (128 * percentage) ) / log2
        );

        double areaCenterY = (UnitConvert.latToMapY(bounds[0], zoom, tileSize) + UnitConvert.latToMapY(bounds[1], zoom, tileSize)) / 2;
        double areaCenterLon = (bounds[2] + bounds[3]) / 2;

        setMapLon(areaCenterLon);
        setMapCenterY(areaCenterY);

        if (viaSearchMenu) {
            setMapCenterX(mapCenterX - ((double) searchMenuRightBound / 2));
        }
    }

    public void setFocusedResult(int result) {
        focusedResult = result;
    }

    public void disableSearchResults() {
        showSearchResults = false;
    }

    public void setSearchResults(SearchResult[] results) {
        searchResults = results;
        showSearchResults = true;
    }

    public void displaySearchResults(SearchResult[] results) {
        double minLat = 90;
        double maxLat = -90;
        double minLon = 180;
        double maxLon = -180;

        for (SearchResult result : results) {
            if (result == null) break;
            maxLat = Math.max(maxLat, result.latitude);
            minLat = Math.min(minLat, result.latitude);
            maxLon = Math.max(maxLon, result.longitude);
            minLon = Math.min(minLon, result.longitude);
        }

        goAndZoomToBounds(new double[] {minLat, maxLat, minLon, maxLon}, true);
        setSearchResults(results);
    }

    @Override
    public void playDownSound(SoundManager soundManager) {
        // play no sound
    }

    private void drawMapLayer(MapType mapType, TileUrl raster) {
        DrawableMapTile[][] tiles = TileManager.getRangeOfDrawableTiles((int) mapCenterX, (int) mapCenterY, (int) Math.round(zoom), tileSize, renderAreaWidth, renderAreaHeight, mapType, raster);
        for (DrawableMapTile[] column : tiles) {
            for (DrawableMapTile tile : column) {
                drawTile(tile, raster);
            }
        }

        //context.fill(renderAreaX, renderAreaY, renderAreaX2, renderAreaY2, 0x33FFFFFF);
    }

    public void setBackgroundColor(int red, int green, int blue, int alpha) {
        backgroundColor = (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
    public void setBackgroundColor(int argb) {
        backgroundColor = argb;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {}

    private void drawBufferedPlayer(GuiGraphicsExtractor context, BufferedPlayer bufferedPlayer) {

        //get position of player relative to te screen (number passed to draw methods)
        int relativeX = getWindowRelativeX(bufferedPlayer.mapX, PLAYERSIZE / 2);
        int relativeY = getWindowRelativeY(bufferedPlayer.mapY, PLAYERSIZE / 2);

        //if outside render area in positive direction (right/down), return
        if (relativeX > renderAreaX2 || relativeY > renderAreaY2) return;

        //variable initialization
        int width = PLAYERSIZE;
        int height = PLAYERSIZE;
        int u = 8;
        int v = 8;
        int regionWidth = 8;
        int regionHeight = 8;

        //context.fill(relativeX, relativeY, relativeX + 8, relativeY + 8, 0xFF000000);

        context.blit(GuiPipeline.TEXTURED, bufferedPlayer.texture, relativeX, relativeY, u, v, width, height, regionWidth, regionHeight, 64, 64);
        context.blit(GuiPipeline.TEXTURED, bufferedPlayer.texture, relativeX, relativeY, u + 32, v, width, height, regionWidth, regionHeight, 64, 64);

        if (tooltipPlayerNames && mouseX >= relativeX && mouseY >= relativeY && mouseX < relativeX + width && mouseY < relativeY + height) {
            hoveredPlayerX = relativeX;
            hoveredPlayerY = relativeY;
            hoveredPlayerName = bufferedPlayer.name;
        }

        //do altitude shading if enabled, return early if not enabled
        if (!ConfigOptions.ALTITUDE_SHADING.getAsBooleanFromValues(ConfigOptions.Values.ON_OFF) || Double.isNaN(bufferedPlayer.y)) return;
        double altitudeOffset = bufferedPlayer.y - PlayerAttributes.altitude;
        int alpha = (int) (Math.clamp(Math.abs(altitudeOffset) -16, 0, 80) * 1.5);
        if (altitudeOffset > 0) {
            context.fill(
                    relativeX, relativeY, relativeX + width, relativeY + height,
                    ColorUtil.setAlpha(alpha, 0xFFFFFFFF)
            );
        } else {
            context.fill(
                    relativeX, relativeY, relativeX + width, relativeY + height,
                    ColorUtil.setAlpha(alpha, 0xFF000000)
                    );
        }



    }

    public Waypoint getHoveredWaypoint() {
        return hoveredWaypoint;
    }

    public SearchResult getHoveredSearchResult() {
        if (hoveredResultId == -1) return null;
        else return searchResults[hoveredResultId];
    }

    private BufferedPlayer drawDirectionIndicator(GuiGraphicsExtractor context, MappablePlayer playerDraw) {
        //Draws a direction indicator
        //May also return a BufferedPlayer if other players are to be drawn

        //Convert mc coordinates to geo coordinates, returning null if the conversion fails
        if (playerDraw.outOfBounds) return null;

        //convert geo coordinates to map coordinates
        double mapX = UnitConvert.longToMapX(playerDraw.longitude, zoom, tileSize); ///MAPXY
        double mapY = UnitConvert.latToMapY(playerDraw.latitude, zoom, tileSize);

        //get player texture
        Identifier playerTexture = PlayersManager.playerSkinList.get(playerDraw.uuid);
        if (playerTexture == null) playerTexture = Identifier.fromNamespaceAndPath("openminemap", "skinbackup.png");

        //Draw a direction indicator if the direction is a valid number and visibility permission is adequete
        if (playerDraw.isIndicatorDrawable() && !Double.isNaN(playerDraw.geoYaw))
            DirectionIndicator.draw(
                    context,
                    playerDraw.geoYaw,
                    getWindowRelativeX(mapX, (int) (PLAYERSIZE * 1.5)),
                    getWindowRelativeY(mapY, (int) (PLAYERSIZE * 1.5)),
                    !playerDraw.isPlayerDrawable()
            );

        if (playerDraw.isPlayerDrawable()) return new BufferedPlayer(mapX, mapY, playerTexture, playerDraw.altitude, playerDraw.stylizedName);
        else return null;
    }

    private static int roundTowardsZero(double num) {
        return num < 0 ?
                (int) Math.ceil(num) :
                (int) num;
    }

    //Given a pair of map-relative coordinates, returns a pair of the equivalent coordinates relative to the window (coordinates to be passed to context.draw methods)
    private int getWindowRelativeX(double mapX, int textureOffset) {
        return roundTowardsZero(mapX) + renderAreaX - textureOffset + (int) (((double) renderAreaWidth / 2) - mapCenterX);
    }

    private int getWindowRelativeY(double mapY, int textureOffset) {
        return roundTowardsZero(mapY) + renderAreaY - textureOffset + (int) (((double) renderAreaHeight / 2) - mapCenterY);
    }

    private float[][][] latLonTriangleArrayToWindowRelative(double[][][] triangle) {
        float[][][] newTriangle = new float[triangle.length][3][2];
        for (int i = 0; i < triangle.length; i++) {
            for (int j = 0; j < 3; j++) {
                newTriangle[i][j][0] = getWindowRelativeX(Math.round(UnitConvert.longToMapX(triangle[i][j][0], zoom, tileSize)), 0);
                newTriangle[i][j][1] = getWindowRelativeY(Math.round(UnitConvert.latToMapY(triangle[i][j][1], zoom, tileSize)), 0);
            }
        }
        return newTriangle;
    }

    private float[][] latLonPointArrayToWindowRelative(double[][] points) {
        float[][] newPoints = new float[points.length][2];
        for (int i = 0; i < points.length; i++) {
            newPoints[i][0] = getWindowRelativeX(Math.round(UnitConvert.longToMapX(points[i][0], zoom, tileSize)), 0);
            newPoints[i][1] = getWindowRelativeY(Math.round(UnitConvert.latToMapY(points[i][1], zoom, tileSize)), 0);
        }
        return newPoints;
    }

    private void drawSearchResultLocations() {
        if (!showSearchResults) return;
        if (searchResults == null) return;
        calculateHoveredSearchResult();
        SearchResult focusedResult = null;
        SearchResult hoveredResult = null;
        for (int i = searchResults.length - 1; i >= 0; i--) {
            if (searchResults[i] == null) continue;
            if (Double.isNaN(searchResults[i].latitude)) continue;
            if (i == hoveredResultId) hoveredResult = searchResults[i];
            else if (i == this.focusedResult) focusedResult = searchResults[i];
            else drawSearchResultLocation(searchResults[i], false);
        }
        if (hoveredResult != null) {
            drawSearchResultLocation(hoveredResult, true);
            UContext.getContext().setTooltipForNextFrame(textRenderer, Component.nullToEmpty(hoveredResult.name), (int) mouseX, (int) mouseY);
        }
        if (focusedResult != null) drawSearchResultLocation(focusedResult, true);
    }

    private void calculateHoveredSearchResult() {
        hoveredResultId = -1;
        for (int i = 0 ; i < searchResults.length ; i++) {
            if (searchResults[i] == null) return;
            int x = getWindowRelativeX(UnitConvert.longToMapX(searchResults[i].longitude, zoom, tileSize), 0);
            int y = getWindowRelativeY(UnitConvert.latToMapY(searchResults[i].latitude, zoom, tileSize), 0);
            //int x = (int) (((double) renderAreaWidth / 2) - 4 + (UnitConvert.longToMapX(waypoint.longitude, zoom, tileSize) - mapCenterX)) + renderAreaX;
            //int y = (int) (((double) renderAreaHeight / 2) - 4 + (UnitConvert.latToMapY(waypoint.latitude, zoom, tileSize) - mapCenterY)) + renderAreaY;

            if (mouseX >= x - 5 && mouseX < x + 5 && mouseY >= y - 14 && mouseY < y) {
                hoveredResultId = i;
                UContext.setCursorContext(CursorTypes.POINTING_HAND);
                return;
            }
        }
    }

    private void drawSearchResultLocation(SearchResult location, boolean highlight) {
        int x = getWindowRelativeX(UnitConvert.longToMapX(location.longitude, zoom, tileSize), 5);
        int y = getWindowRelativeY(UnitConvert.latToMapY(location.latitude, zoom, tileSize), 14);
        UContext.drawTexture(
                Identifier.fromNamespaceAndPath("openminemap", highlight ? "locationhighlight.png" : "location.png"),
                x,
                y,
                10,
                14
        );
    }

    private void drawTile(DrawableMapTile tile, TileUrl raster) {

        //offset the tiles so that the map is centered on the render area
        int relativeX = getWindowRelativeX(tile.x, 0);
        int relativeY = getWindowRelativeY(tile.y, 0);
        //int relativeY = (roundTowardsZero(tile.y) + renderAreaY + (int) (((double) renderAreaHeight / 2) - mapCenterY));

        //if out of bounds in the positive (right/down) direction, return
        if (relativeX > renderAreaX2 || relativeY > renderAreaY2) return;

        //calculate u and v based on sub tile position
        int u = tileSize * tile.subSectionX;
        int v = tileSize * tile.subSectionY;

        //System.out.println(tile.subSectionSize);
        //calculate scale multiplier, will be a power of 2
        double scaleMultiplier = tileSize / tile.subSectionSize;

        // texture width doubles for every offset of zoom level:
        // 0 zoom tile for zoom 0 : scaleMult = 1
        // 0 zoom tile for zoom 1 : scaleMult = 2
        // 0 zoom tile for zoom 2 : scaleMult = 4
        // etc.
        int textureWidth = (int) (tileSize * scaleMultiplier);
        int textureHeight = (int) (tileSize * scaleMultiplier);

        // define region + normal width and height to be modified momentarily (if needed)
        int regionWidth = tileSize;
        int regionHeight = tileSize;
        int width = tileSize;
        int height = tileSize;

        UContext.drawTexture(
                tile.identifier,
                relativeX,
                relativeY,
                width,
                height,
                u,
                v,
                regionWidth,
                regionHeight,
                textureWidth,
                textureHeight
        );

        //context.drawBorder(relativeX, relativeY, width, height, 0xFF000000);
    }

    private void updateFields() {
        //any variable changes/calculations go here
        if (mouseDown) {
            mapCenterX = mouseHoldX + (mapCenterX - mouseTileX);
            mapCenterY = mouseHoldY + (mapCenterY - mouseTileY);
            UContext.setCursorContext(CursorTypes.RESIZE_ALL);
        }

        if (followPlayer && PlayerAttributes.positionIsValid()) {
            mapCenterX = UnitConvert.longToMapX(PlayerAttributes.getLongitude(), zoom, tileSize);
            mapCenterY = UnitConvert.latToMapY(PlayerAttributes.getLatitude(), zoom, tileSize);
        }

        //update player map position
        //if (!fieldsInitialized) initFields();
        if (player != null) {
            PlayerAttributes.updatePlayerAttributes(client);
            if (!PlayerAttributes.positionIsValid()) {
                playerMapX = -9999;
                playerMapY = -9999;
            } else {
                playerMapX = (int) (UnitConvert.longToMapX(PlayerAttributes.getLongitude(), zoom, tileSize) - mapCenterX - 4 + ((double) renderAreaWidth / 2));
                playerMapY = (int) (UnitConvert.latToMapY(PlayerAttributes.getLatitude(), zoom, tileSize) - mapCenterY - 4 + ((double) renderAreaHeight / 2));
            }
        }

        int horzMargin = -width / 4;
        int vertMargin = -height / 4;

        if (mapCenterX < horzMargin)
            mapCenterX = horzMargin;
        if (mapCenterY < vertMargin)
            mapCenterY = vertMargin;
        if (mapCenterX > tileSize * Math.pow(2, Math.round(zoom)) - horzMargin)
            mapCenterX = tileSize * Math.pow(2, Math.round(zoom)) - horzMargin;
        if (mapCenterY > tileSize * Math.pow(2, Math.round(zoom)) - vertMargin)
            mapCenterY = tileSize * Math.pow(2, Math.round(zoom)) - vertMargin;

        mouseTileX = mapCenterX + mouseX - ((double) renderAreaWidth / 2);
        mouseTileY = mapCenterY + mouseY - ((double) renderAreaHeight / 2);
    }

    private void drawClientPlayerCentered(GuiGraphicsExtractor context) {
        context.blit(
                GuiPipeline.TEXTURED,
                PlayerAttributes.getIdentifier(),
                renderAreaX + (renderAreaWidth / 2) - (PLAYERSIZE / 2),
                renderAreaY + (renderAreaHeight / 2) - (PLAYERSIZE / 2),
                8, 8,
                PLAYERSIZE, PLAYERSIZE,
                8, 8,
                64, 64
        );
        context.blit(
                GuiPipeline.TEXTURED,
                PlayerAttributes.getIdentifier(),
                renderAreaX + (renderAreaWidth / 2) - (PLAYERSIZE / 2),
                renderAreaY + (renderAreaHeight / 2) - (PLAYERSIZE / 2),
                40, 8,
                PLAYERSIZE, PLAYERSIZE,
                8, 8,
                64, 64
        );
    }

    private void drawHoveredPlayerText(GuiGraphicsExtractor context) {

        int textWidth = textRenderer.width(hoveredPlayerName);
        int centerX = hoveredPlayerX + PLAYERSIZE / 2;

        context.fill(centerX - (textWidth/2) - 2, hoveredPlayerY + 2 + PLAYERSIZE, centerX + (textWidth/2) + 2, hoveredPlayerY + 2 + PLAYERSIZE + textRenderer.lineHeight + 4, 0x80000000);
        context.text(textRenderer, hoveredPlayerName, centerX - (textWidth/2), hoveredPlayerY + PLAYERSIZE + 5, 0xFFFFFFFF,false);
    }

    private float[][][] getDotPolygonAt(float x, float y) {
        return new float[][][] {
                {
                        {x-1, y-1},
                        {x+1, y-1},
                        {x-1, y+1}
                }, {
                        {x+1, y+1},
                        {x+1, y-1},
                        {x-1, y+1}
                }
        };
    }

    private float[][][] getLinePolygonOf(float x0, float y0, float x1, float y1) {
        Vector2f line = new Vector2f(x1 - x0, y1 - y0);
        line.normalize();
        return new float[][][] {
                {
                        {x0 - line.y, y0 + line.x},
                        {x1 - line.y, y1 + line.x},
                        {x1 + line.y, y1 - line.x}
                }, {
                        {x0 - line.y, y0 + line.x},
                        {x1 + line.y, y1 - line.x},
                        {x0 + line.y, y0 - line.x}
                }
        };
    }

    private void drawGeneratedOverlays(GuiGraphicsExtractor context) {

        //draw claims
        if (ConfigOptions.CLAIMS_RENDERING.getAsBooleanFromValues(ConfigOptions.Values.ON_OFF) && zoomFadeAlpha != 0 && zoom > 6 && zoom < 20 && claims != null && renderClaimsToggle) {
            PolygonsGuiElementRenderState state_finishedFill = new PolygonsGuiElementRenderState(context, ColorUtil.setAlpha(zoomFadeAlpha / 2, 0x0037b24d));
            PolygonsGuiElementRenderState state_finishedOutline = new PolygonsGuiElementRenderState(context, ColorUtil.setAlpha(zoomFadeAlpha, 0x0037b24d));
            PolygonsGuiElementRenderState state_unfinishedFill = new PolygonsGuiElementRenderState(context, ColorUtil.setAlpha(zoomFadeAlpha / 2, 0x009e2f2f));
            PolygonsGuiElementRenderState state_unfinishedOutline = new PolygonsGuiElementRenderState(context, ColorUtil.setAlpha(zoomFadeAlpha, 0x009e2f2f));
            PolygonsGuiElementRenderState state_fill;
            PolygonsGuiElementRenderState state_outline;

            for (DrawableClaim claim : claims) {
                if (claim == null) continue;
                if (claim.triangles == null) continue;
                if (!claim.inBoundsOf(mapCenterX, mapCenterY, renderAreaWidth, renderAreaHeight, zoom, tileSize)) continue;

                if (claim.finished) {
                    state_fill = state_finishedFill;
                    state_outline = state_finishedOutline;
                } else {
                    state_fill = state_unfinishedFill;
                    state_outline = state_unfinishedOutline;
                }
                float[][] winRelPoints = latLonPointArrayToWindowRelative(claim.vertices);

                state_outline.addPolygon(getDotPolygonAt(winRelPoints[0][0], winRelPoints[0][1]));
                if (zoomFadeAlpha == 0) continue;

                state_fill.addPolygon(latLonTriangleArrayToWindowRelative(claim.triangles));
                for (int i = 0; i < winRelPoints.length; i++) {
                    float[] p0 = winRelPoints[i];
                    float[] p1 = winRelPoints[i + 1 >= winRelPoints.length ? 0 : i + 1];
                    state_outline.addPolygon(getLinePolygonOf(p0[0], p0[1], p1[0], p1[1]));
                }
                if (zoom > 12) for (float[] point : winRelPoints) {
                    state_outline.addPolygon(getDotPolygonAt(point[0], point[1]));
                }
            }

            context.guiRenderState.addGuiElement(state_unfinishedFill);
            context.guiRenderState.addGuiElement(state_finishedFill);
            context.guiRenderState.addGuiElement(state_unfinishedOutline);
            context.guiRenderState.addGuiElement(state_finishedOutline);
        }

        //draw waypoints
        hoveredWaypoint = null;
        for (Waypoint waypoint : waypoints) {

            if (!waypoint.visible) continue;

            int x = getWindowRelativeX(UnitConvert.longToMapX(waypoint.longitude, zoom, tileSize), WAYPOINTSIZE / 2);
            int y = getWindowRelativeY(UnitConvert.latToMapY(waypoint.latitude, zoom, tileSize), WAYPOINTSIZE / 2);
            //int x = (int) (((double) renderAreaWidth / 2) - 4 + (UnitConvert.longToMapX(waypoint.longitude, zoom, tileSize) - mapCenterX)) + renderAreaX;
            //int y = (int) (((double) renderAreaHeight / 2) - 4 + (UnitConvert.latToMapY(waypoint.latitude, zoom, tileSize) - mapCenterY)) + renderAreaY;

            if (mouseX >= x && mouseX <= x + WAYPOINTSIZE && mouseY >= y && mouseY <= y + WAYPOINTSIZE) {
                hoveredWaypoint = waypoint;
                context.requestCursor(CursorTypes.POINTING_HAND);
            }

            context.blit(
                    GuiPipeline.TEXTURED,
                    waypoint.identifier,
                    x,
                    y,
                    0,
                    0,
                    WAYPOINTSIZE,
                    WAYPOINTSIZE,
                    WAYPOINTSIZE,
                    WAYPOINTSIZE,
                    WAYPOINTSIZE,
                    WAYPOINTSIZE
            );

        }

        hoveredPlayerY = -250;

        ArrayList<BufferedPlayer> players = new ArrayList<>();
        //draw other players' direction indicators
        for (MappablePlayer player : PlayersManager.getMappablePlayers()) {
            players.add(drawDirectionIndicator(context, player));
        }

        //draw other players
        for (BufferedPlayer bufferedPlayer : players) {
            if (bufferedPlayer == null) continue;
            drawBufferedPlayer(context, bufferedPlayer);
        }

        MappablePlayer selfMappable = new MappablePlayer(player, OverlayVisibility.SELF);
        BufferedPlayer self = null;
        if (ConfigOptions.HOVER_NAMES.getAsBooleanFromValues(ConfigOptions.Values.SHOW_HIDE)) drawHoveredPlayerText(context);

        //draw search results
        drawSearchResultLocations();

        //draw self direction indicator
        if (followPlayer) {
            if (selfMappable.isIndicatorDrawable()) DirectionIndicator.draw(
                    context,
                    PlayerAttributes.geoYaw,
                    renderAreaX + (renderAreaWidth / 2) - (int) (PLAYERSIZE * 1.5),
                    renderAreaY + (renderAreaHeight / 2) - (int) (PLAYERSIZE * 1.5),
                    !selfMappable.isPlayerDrawable()
            );
        } else {
            self = drawDirectionIndicator(context, selfMappable);
        }

        //draw self player
        if (selfMappable.isPlayerDrawable()) {
            if (followPlayer) {
                drawClientPlayerCentered(context);
            } else {
                if (self != null) drawBufferedPlayer(context, self);
            }
        }

    }

    public void renderMap(GuiGraphicsExtractor context, MapType mapType) {

        UContext.setContext(context);
        updateFields();

        if (mapType == MapType.HUD && HudMap.showBorder) context.enableScissor(renderAreaX + 1, renderAreaY + 1, renderAreaX2 - 1, renderAreaY2 - 1);
        else context.enableScissor(renderAreaX, renderAreaY, renderAreaX2, renderAreaY2);

        context.fill(renderAreaX, renderAreaY, renderAreaX2, renderAreaY2, backgroundColor);
        drawMapLayer(mapType, RasterProvider.getCurrentBaseRaster()); //draw the map tiles + background

        for (TileUrl raster : RasterProvider.getCurrentOverlays()) {
            UContext.setTextureAlpha((int) (RasterProvider.getOpacityOf(raster) * 255));
            if (raster.layerType == LayerType.LOCAL_GEN) {
                drawGeneratedOverlays(context);
                continue;
            }
            if (!RasterProvider.getVisibilityOf(raster)) continue;
            drawMapLayer(mapType, raster);
        }

        UContext.resetTextureAlpha();
        context.disableScissor();

    }

}