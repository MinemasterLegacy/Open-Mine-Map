package net.mmly.openminemap.waypoint;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.OpenMineMapClient;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.gui.ContextMenu;
import net.mmly.openminemap.gui.MapScreen;
import net.mmly.openminemap.map.TileManager;
import net.mmly.openminemap.maps.OmmMap;
import net.mmly.openminemap.util.UnitConvert;
import net.mmly.openminemap.util.Waypoint;
import net.mmly.openminemap.util.WaypointFile;
import org.jspecify.annotations.NonNull;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Optional;

public class WaypointScreen extends Screen {

    private static final int BLACK = 0xFF000000;
    private static final int GRAY = 0xFF7f7f7f;
    private static final int DARK_GRAY = 0xFF3f3f3f;
    private static final int GREEN = 0xFF55ff55;
    private static final int RED = 0xFFFF5555;
    private static final int DARK_RED = 0xFFaa0000;

    private static int pathInt = 0;

    private ColorSliderWidget hueSlider;
    private ColorSliderWidget saturationSlider;
    private ColorSliderWidget valueSlider;
    private Button createWaypointButton;
    private Button saveWaypointButton;
    private Button deleteWaypointButton;
    WaypointList waypointList;

    private WaypointParameterWidget nameField;
    private WaypointParameterWidget longitudeWidget;
    private WaypointParameterWidget latitudeWidget;
    private WaypointParameterWidget angleWidget;

    private WaypointIconSelectButton leftButton;
    private WaypointIconSelectButton rightButton;

    public static WaypointScreen instance;
    private static int midPoint = 0;

    private static int createScroll = 0;

    private static double initLong;
    private static double initLat;
    private static String initName;
    private static boolean initWithValues = false;
    private static boolean initInEditMode = false;
    private static Waypoint initEditWaypoint;
    private boolean shiftPressed = false;

    public boolean inEditMode = false;
    Waypoint editingWaypoint = null;
    public String editingWaypointName = "";

    public WaypointStyle styleSelection = WaypointStyle.DIAMOND;
    final ArrayList<WaypointEntryWidget> waypointWidgets = new ArrayList<>();
    final ArrayList<AnchorWidget> anchorWidgets = new ArrayList<>();

    private static final Identifier[] styleIdentifiers = new Identifier[]{
            Identifier.fromNamespaceAndPath("openminemap", "waypoints/diamond.png"),
            Identifier.fromNamespaceAndPath("openminemap", "waypoints/star.png"),
            Identifier.fromNamespaceAndPath("openminemap", "waypoints/house.png"),
            Identifier.fromNamespaceAndPath("openminemap", "waypoints/city.png"),
            Identifier.fromNamespaceAndPath("openminemap", "waypoints/cross.png")
    };

    public static WaypointScreen getInstance() {
        return instance;
    }

    public WaypointScreen() {
        super(Component.nullToEmpty("OpenMineMap Waypoints"));
        instance = this;
    }

    public WaypointScreen(double lat, double lon, String name) {
        this(lat, lon);
        initName = name;
    }

    public WaypointScreen(double lat, double lon) {
        super(Component.nullToEmpty("OpenMineMap Waypoints"));
        instance = this;
        initWithValues = true;
        initLong = lon;
        initLat = lat;
        initName = null;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.input() == InputConstants.KEY_LSHIFT || input.input() == InputConstants.KEY_RSHIFT)
            shiftPressed = true;
        return super.keyPressed(input);
    }

    @Override
    public boolean keyReleased(KeyEvent input) {
        if (input.input() == InputConstants.KEY_LSHIFT || input.input() == InputConstants.KEY_RSHIFT)
            shiftPressed = false;
        return super.keyReleased(input);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (ContextMenu.getInstance().isMouseOver(click.x(), click.y())) {
            if (ContextMenu.getInstance().mouseClicked(click, doubled)) {
                return true;
            }
        }
        boolean b = super.mouseClicked(click, doubled);
        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) ContextMenu.disableMenu();
        return b;
    }

    //called by the right click menu to immediately enter edit mode
    public WaypointScreen(Waypoint waypoint) {
        super(Component.nullToEmpty("OpenMineMap Waypoints"));
        instance = this;
        initEditWaypoint = waypoint;
        initInEditMode = true;
    }

    public void enableEditMode(Waypoint waypoint) {
        editingWaypoint = waypoint;
        editingWaypointName = waypoint.name;
        inEditMode = true;
        ColorSliderWidget.setColor(waypoint.color);
        styleSelection = WaypointStyle.getByString(waypoint.style);
        nameField.setValue(waypoint.name);
        latitudeWidget.setValue(Double.toString(waypoint.latitude));
        longitudeWidget.setValue(Double.toString(waypoint.longitude));
        if (waypoint.angle < 0) {
            angleWidget.setValue("");
        } else {
            angleWidget.setValue(Double.toString(waypoint.angle));
        }
        createWaypointButton.setVisible(false);
        saveWaypointButton.setVisible(true);
    }

    public void exitEditMode() {
        editingWaypoint = null;
        editingWaypointName = "";
        inEditMode = false;
        ColorSliderWidget.setColor(ColorSliderWidget.defaultHue, ColorSliderWidget.defaultSaturation, ColorSliderWidget.defaultValue);
        styleSelection = WaypointStyle.DIAMOND;
        nameField.setValue("");
        latitudeWidget.setValue("");
        longitudeWidget.setValue("");
        angleWidget.setValue("");
        saveWaypointButton.setVisible(false);
        createWaypointButton.setVisible(true);
    }

    @Override
    protected void init() {
        super.init();

        hueSlider = new ColorSliderWidget(20, 20, 20, 120, HsvChannel.HUE);
        saturationSlider = new ColorSliderWidget(60, 20, 20, 120, HsvChannel.SATURATION);
        valueSlider = new ColorSliderWidget(100, 20, 20, 120, HsvChannel.VALUE);

        this.addRenderableWidget(hueSlider);
        this.addRenderableWidget(saturationSlider);
        this.addRenderableWidget(valueSlider);

        generateWaypointEntries();

        createWaypointButton = Button.builder(Component.translatable("omm.waypoints.button.create"), (_) -> {
            if (fieldsInvalid()) return;
            WaypointScreen.createWaypoint(
                    nameField.getValue(),
                    Double.parseDouble(latitudeWidget.getValue()),
                    Double.parseDouble(longitudeWidget.getValue()),
                    getSelectedHSB(),
                    styleSelection,
                    angleWidget.getValue().isBlank() ? -1 : Double.parseDouble(angleWidget.getValue())
            );
        }).build();
        this.addRenderableWidget(createWaypointButton);

        saveWaypointButton = Button.builder(Component.translatable("omm.waypoints.button.save"), (_) -> {
            if (fieldsInvalid()) return;
            WaypointScreen.saveEditingWaypoint();
            exitEditMode();
        }).build();
        this.addRenderableWidget(saveWaypointButton);

        deleteWaypointButton = Button.builder(Component.translatable("omm.waypoints.button.delete"), (_) -> {
            if (!WaypointScreen.instance.inEditMode) return;
            WaypointScreen.deleteEditingWaypoint();
            exitEditMode();
        }).build();
        this.addRenderableWidget(deleteWaypointButton);

        nameField = new WaypointParameterWidget(this.font,
                Component.nullToEmpty(initWithValues ?
                        (initName != null ?
                         initName :
                         UnitConvert.floorToPlace(initLat, 7) + ", " + UnitConvert.floorToPlace(initLong, 7)) :
                        "")
                , true, WaypointValueInputType.NAME);
        nameField.setMaxLength(200);
        this.addRenderableWidget(nameField);

        latitudeWidget = new WaypointParameterWidget(this.font, Component.nullToEmpty(initWithValues ? Double.toString(initLat) : ""), true, WaypointValueInputType.LATITUDE);
        this.addRenderableWidget(latitudeWidget);

        longitudeWidget = new WaypointParameterWidget(this.font, Component.nullToEmpty(initWithValues ? Double.toString(initLong) : ""), true, WaypointValueInputType.LONGITUDE);
        this.addRenderableWidget(longitudeWidget);

        angleWidget = new WaypointParameterWidget(this.font, Component.nullToEmpty(""), false, WaypointValueInputType.SNAP_ANGLE);
        this.addRenderableWidget(angleWidget);

        leftButton = new WaypointIconSelectButton(-1);
        this.addRenderableWidget(leftButton);

        rightButton = new WaypointIconSelectButton(1);
        this.addRenderableWidget(rightButton);

        this.addRenderableWidget(new ContextMenu());

        if (initWithValues) {
            nameField.moveCursorToStart(false);
            nameField.setHighlightPos(nameField.getValue().length());
            nameField.setCursorPosition(0);
        }

        editingWaypoint = null;
        editingWaypointName = "";
        inEditMode = false;
        saveWaypointButton.setVisible(false);

        if (initInEditMode) {
            enableEditMode(initEditWaypoint);
            latitudeWidget.moveCursorToStart(false);
            longitudeWidget.moveCursorToStart(false);
            angleWidget.moveCursorToStart(false);
            nameField.moveCursorToStart(false);
        }

        initWithValues = false;
        initInEditMode = false;

        updateWidgetPositions();
        MapScreen.updateAltScreenMap(null, this);
    }

    public static void deleteEditingWaypoint() {
        if (WaypointFile.deleteWaypoint(getInstance().editingWaypointName)) {
            WaypointFile.setWaypointsOfThisWorld(false);
            instance.generateWaypointEntries();
        } else {
            OpenMineMapClient.debugMessages.add(Component.translatable("omm.error.waypoint-delete-failed").toString());
        }
    }

    private void refreshMidpoint() {
        midPoint = 240;
    }

    public static void saveEditingWaypoint() {
        if (WaypointFile.overwriteWaypoint(
                instance.editingWaypointName,
                instance.nameField.getValue(),
                Double.parseDouble(instance.latitudeWidget.getValue()),
                Double.parseDouble(instance.longitudeWidget.getValue()),
                instance.getSelectedHSB(),
                instance.angleWidget.getValue().isBlank() ? -1 : clampAngleToRange(Double.parseDouble(instance.angleWidget.getValue())),
                instance.styleSelection.toString().toLowerCase()
        )) {
            instance.generateWaypointEntries();
        } else {
            OpenMineMapClient.debugMessages.add(Component.translatable("omm.error.waypoint-property-failiure").getString());
        }
    }

    public boolean fieldsInvalid() {
        return !nameField.valueIsValid() || !longitudeWidget.valueIsValid() || !latitudeWidget.valueIsValid() || !angleWidget.valueIsValid();
    }

    public int getSelectedHSB() {
        int hue = (int) (ColorSliderWidget.hue * 255);
        int sat = (int) (ColorSliderWidget.saturation * 255);
        int val = (int) (ColorSliderWidget.value * 255);

        //System.out.println(hue +"\t"+ sat +"\t"+ val);

        return hue << 16 | sat << 8 | val;
    }

    private void generateWaypointEntries() {

        refreshMidpoint();
        if (waypointList != null) this.removeWidget(waypointList);
        for (WaypointEntryWidget widget : waypointWidgets) {
            this.removeWidget(widget);
        }

        waypointList = new WaypointList(Minecraft.getInstance(), midPoint, height, 0, 24);
        this.addRenderableWidget(waypointList);

        waypointWidgets.clear();
        anchorWidgets.clear();

        int numEntries = OmmMap.getWaypoints().length;
        //waypointEntries = new WaypointEntryWidget[numEntries];
        Waypoint[] waypoints = OmmMap.getWaypoints();

        for (int i = 0; i < numEntries; i++) {
            waypointWidgets.add(new WaypointEntryWidget(Component.nullToEmpty(""), waypoints[i], waypoints[i].pinned, waypoints[i].visible));
            this.addWaypointWidget(waypointWidgets.getLast());
        }
    }

    private void addWaypointWidget(WaypointEntryWidget widget) {
        waypointWidgets.add(widget);
        AnchorWidget anchor = new AnchorWidget();
        this.addRenderableWidget(widget);

        waypointList.addEntry(anchor);
        anchorWidgets.add(anchor);
        widget.setAnchor(anchor);
        anchor.setWidget(widget);
    }

    public static void createWaypoint(String name, double lat, double lon, int color, WaypointStyle style, double angle) {
        WaypointFile.addWaypoint(style.toString().toLowerCase(), lat, lon, color, angle, name, false, true);
        WaypointFile.setWaypointsOfThisWorld(false);
        WaypointScreen.getInstance().generateWaypointEntries();
        //Waypoint waypoint = new Waypoint(style.toString().toLowerCase(), lat, lon, color, Double.NaN, name);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {

        boolean b = super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        if (!TileManager.doReverseScroll) verticalAmount *= -1;

        if (shiftPressed) {
            if (verticalAmount < 0) leftButton.onClick();
            else rightButton.onClick();
        } else if (mouseX > midPoint) {
            int maxScroll = Math.max(390 - Minecraft.getInstance().getWindow().getGuiScaledHeight(), 0);
            createScroll = Math.clamp(
                    createScroll + (verticalAmount < 0 ? -10 : 10),
                    0,
                    maxScroll
            );
        }

        updateWidgetPositions();
        return b;
    }

    private void updateWidgetPositions() {
        refreshMidpoint();

        int creationAreaWidth = width - midPoint;

        int sliderWidths = Math.min((creationAreaWidth / 5), 30);
        float marginWidths = (float) (creationAreaWidth - (sliderWidths * 3)) / 4;

        float x = midPoint + marginWidths;

        hueSlider.setRectangle(sliderWidths, 120, (int) x, 20 - createScroll);
        x += marginWidths + sliderWidths;
        saturationSlider.setRectangle(sliderWidths, 120, (int) x, 20 - createScroll);
        x += marginWidths + sliderWidths;
        valueSlider.setRectangle(sliderWidths, 120, (int) x, 20 - createScroll);

        int elementWidths = width - midPoint - 40;
        int elementXs = midPoint + 20;

        createWaypointButton.setWidth(elementWidths);
        createWaypointButton.setPosition(elementXs, 310 - createScroll);
        saveWaypointButton.setWidth(elementWidths);
        saveWaypointButton.setPosition(elementXs, 310 - createScroll);

        deleteWaypointButton.setWidth(elementWidths);
        deleteWaypointButton.setPosition(elementXs, 350 - createScroll);

        nameField.setWidth(elementWidths);
        nameField.setPosition(elementXs, 190 - createScroll);

        longitudeWidget.setWidth(elementWidths);
        longitudeWidget.setPosition(elementXs, 250 - createScroll);

        latitudeWidget.setWidth(elementWidths);
        latitudeWidget.setPosition(elementXs, 220 - createScroll);

        angleWidget.setWidth(elementWidths);
        angleWidget.setPosition(elementXs, 280 - createScroll);

        //        context.fill(midPoint + 20, 148, context.getScaledWindowWidth() - 21, 180, 0xFF000000);
        leftButton.setPosition(midPoint + 11, 157 - createScroll);
        rightButton.setPosition(Minecraft.getInstance().getWindow().getGuiScaledWidth() - 18, 157 - createScroll);

    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {

        deleteWaypointButton.active = inEditMode;
        deleteWaypointButton.setTooltip(inEditMode ? Tooltip.create(Component.translatable("omm.waypoints.delete-tooltip")) : null);

        super.extractRenderState(graphics);
        UGraphics.setGraphics(graphics);

        while (pathInt > -1) {
            Minecraft.getInstance().getTextureManager().release(Identifier.fromNamespaceAndPath("openminemap", "waypoint-s-shaded-" + pathInt));
            pathInt--;
        }
        pathInt = 0;

        updateWidgetPositions();
        graphics.verticalLine(midPoint, -3, height, GRAY);

        if ((inEditMode && saveWaypointButton.isHovered()) || (!inEditMode && createWaypointButton.isHovered())) {
            if (nameField.valueIsValid() && longitudeWidget.valueIsValid() && latitudeWidget.valueIsValid() && angleWidget.valueIsValid()) {
                UGraphics.drawBorder(createWaypointButton.getX(), createWaypointButton.getY(), createWaypointButton.getWidth(), createWaypointButton.getHeight(), GREEN);
            } else {
                UGraphics.drawBorder(createWaypointButton.getX(), createWaypointButton.getY(), createWaypointButton.getWidth(), createWaypointButton.getHeight(), RED);
            }
        }

        if (inEditMode && deleteWaypointButton.isHovered()) {
            UGraphics.drawBorder(deleteWaypointButton.getX(), deleteWaypointButton.getY(), deleteWaypointButton.getWidth(), deleteWaypointButton.getHeight(), DARK_RED);
        }

        int createMidpoint = (width - midPoint) / 2 + midPoint;

        graphics.fill(midPoint + 20, 148 - createScroll, graphics.guiWidth() - 21, 180 - createScroll, BLACK);
        UGraphics.drawBorder(midPoint + 20, 148 - createScroll, graphics.guiWidth() - 40 - midPoint, 32, GRAY);
        graphics.enableScissor(midPoint + 21, 148 - createScroll, graphics.guiWidth() - 21, 180 - createScroll);

        int image = styleSelection.ordinal();
        graphics.fill(createMidpoint - 14, 149 - createScroll, createMidpoint + 14, 179 - createScroll, DARK_GRAY);
        drawColorizedWaypoint(graphics, styleIdentifiers[image], createMidpoint - 12, 152 - createScroll);

        for (int i = 1; (createMidpoint - 12 + (i * 30)) < graphics.guiWidth() - 20; i++) {
            drawColorizedWaypoint(graphics, styleIdentifiers[(image + i) % styleIdentifiers.length], createMidpoint - 12 + (i * 30), 152 - createScroll);
        }

        for (int i = -1; (createMidpoint - 12 + (i * 30)) > midPoint - 7; i--) {
            drawColorizedWaypoint(graphics, styleIdentifiers[(((image + i) % styleIdentifiers.length) + styleIdentifiers.length) % styleIdentifiers.length], createMidpoint - 12 + (i * 30), 152 - createScroll);
        }

        UGraphics.drawDottedVerticalLine(148 - createScroll, 180 - createScroll, midPoint + 21, GRAY);
        UGraphics.drawDottedVerticalLine(148 - createScroll, 180 - createScroll, graphics.guiWidth() - 22, GRAY);

        graphics.disableScissor();

        ContextMenu.getInstance().drawWidget(graphics);

    }

    private static double clampAngleToRange(double angle) {
        return (angle % 360 + 360) % 360;
    }

    private static void drawColorizedWaypoint(GuiGraphicsExtractor context, Identifier identifier, int x, int y) { //todo not do this every frame
        final int width = 24;
        final int height = 24;
        try {
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(identifier);
            if (resource.isEmpty()) {
                OpenMineMap.LOGGER.warn("Unable to colorize waypoint: Image resource is empty");
                throw new IllegalArgumentException();
            }
            BufferedImage image = ImageIO.read(resource.get().open());
            colorize(image, ColorSliderWidget.hue, ColorSliderWidget.saturation, ColorSliderWidget.value);

            ByteArrayOutputStream os = new ByteArrayOutputStream();
            ImageIO.write(image, "png", os);
            InputStream is = new ByteArrayInputStream(os.toByteArray());
            NativeImage nImage = NativeImage.read(is);

            Identifier wayIdent = Identifier.fromNamespaceAndPath("openminemap", "waypoint-s-shaded-" + pathInt);
            TextureResources resources = TextureProvider2d.INSTANCE.createTexture(new TextureContents(nImage, null), wayIdent);
            Minecraft.getInstance().getTextureManager().registerProvider(wayIdent, new ExternalTextureProvider(resources));
            pathInt++;

            context.blit(GuiPipeline.TEXTURED, wayIdent, x, y, 0, 0, width, height, width, height);

            is.close();
            nImage.close();
            os.close();
            return;

        } catch (IllegalArgumentException _) {

        } catch (IOException e) {
            OpenMineMap.LOGGER.warn("Unable to colorize waypoint: IOError occurred.");
        }

        context.blit(GuiPipeline.TEXTURED, identifier, x, y, 0, 0, width, height, width, height);
    }

    public static void colorize(BufferedImage image, float hue, float sat, float bright) throws IllegalArgumentException {

        if (hue < 0 || hue > 1 || Float.isNaN(hue)) {
            throw new IllegalArgumentException(
                    "Hue must be between 0 and 1 inclusive.");
        }

        int width = image.getWidth();
        int height = image.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(x, y);

                int alpha = (argb & 0xff000000);
                int grayLevel = (argb >> 8) & 0xff;

                float brightness = (grayLevel / 255f);

                brightness *= bright;

                int rgb = Color.HSBtoRGB(hue, sat, brightness);

                argb = (rgb & 0x00ffffff) | alpha;
                image.setRGB(x, y, argb);
            }
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(
                MapScreen.getInstance()
        );
        MapScreen.updateAltScreenMap(this);
        WaypointFile.save();
    }
}