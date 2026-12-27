package net.mmly.openminemap.config;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.OpenMineMapClient;
import net.mmly.openminemap.draw.Justify;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ButtonFunction;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.enums.WebIcon;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.gui.ButtonLayer;
import net.mmly.openminemap.gui.MapScreen;
import net.mmly.openminemap.http.RequestManager;
import net.mmly.openminemap.hud.HudMap;
import net.mmly.openminemap.map.DrawableClaim;
import net.mmly.openminemap.map.TileManager;
import net.mmly.openminemap.maps.OmmMap;
import net.mmly.openminemap.raster.ViewSetRastersScreen;
import net.mmly.openminemap.util.ConfigFile;
import org.jspecify.annotations.NonNull;

import java.awt.*;
import java.util.ArrayList;

public class ConfigScreen extends Screen {
    public ConfigScreen() {
        super(Component.nullToEmpty("OMM Config"));
        this.returnScreen = Minecraft.getInstance().gui.screen();
    }

    private static final int BOTTOM_SPACE = 40;
    private static final int BOTTOM_BUTTON_OFFSET = 30;
    private static final int ITEM_HEIGHT = 24;

    private static ConfigScreen instance;
    private static ConfigList configList;
    private static CreditLayer creditLayer;
    private static ButtonLayer exitButtonLayer;
    private static ButtonLayer checkButtonLayer;
    private static Button configHud;

    private final Screen returnScreen;
    private int overlayLabelPosition;

    private static final ArrayList<AbstractWidget> choiceWidgets = new ArrayList<>();
    //private static final ArrayList<AnchorWidget> anchorWidgets = new ArrayList<>();

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(
                returnScreen instanceof ViewSetRastersScreen ? returnScreen : MapScreen.getInstance()
        );
        MapScreen.updateAltScreenMap(this);
    }

    public static ConfigScreen getInstance() {
        return instance;
    }

    private void addConfigOptionWidget(AbstractWidget widget) {
        if (!ConfigChoice.class.isAssignableFrom(widget.getClass())) return;
        choiceWidgets.add(widget);
        AnchorWidget anchor = new AnchorWidget() {
            @Override
            public int getWidth() {
                return super.getWidth() - 4;
            }
        };
        this.addRenderableWidget(widget);

        configList.addEntry(anchor);
        //anchorWidgets.add(anchor);
        ((ConfigChoice) widget).setAnchor(anchor);
        anchor.setWidget(widget);
    }

    public void scrollToOverlay() {
        configList.setScrollAmount(Math.max((overlayLabelPosition - 1.5) * ITEM_HEIGHT, 0));
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.input() == InputConstants.KEY_ESCAPE) return true; //prevents exiting without saving changes
        return super.keyPressed(input);
    }

    @Override
    protected void init() {
        instance = this;

        final int windowScaledWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        final int windowScaledHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();

        configList = new ConfigList(Minecraft.getInstance(), windowScaledWidth, windowScaledHeight - BOTTOM_SPACE, 0, 24);
        addRenderableWidget(configList);

        creditLayer = new CreditLayer();
        addRenderableWidget(creditLayer);

        exitButtonLayer = new ButtonLayer(windowScaledWidth - 22, (windowScaledHeight / 2) - BOTTOM_BUTTON_OFFSET, ButtonFunction.EXIT);
        checkButtonLayer = new ButtonLayer(windowScaledWidth + 2, (windowScaledHeight / 2) - BOTTOM_BUTTON_OFFSET, ButtonFunction.CHECKMARK);
        exitButtonLayer.setTooltip(Tooltip.create(Component.translatable("omm.config.gui.exit-without-saving")));
        checkButtonLayer.setTooltip(Tooltip.create(Component.translatable("omm.config.gui.save-and-exit")));
        addRenderableWidget(exitButtonLayer);
        addRenderableWidget(checkButtonLayer);

        configHud = Button.builder(Component.translatable("omm.config.option.configure-hud"), (_) -> {
            this.saveChanges();
            Minecraft.getInstance().gui.setScreen(new MapConfigScreen());
            MapScreen.updateAltScreenMap(this);
        }).bounds(15, windowScaledHeight - 35, 120, 20).build();
        configHud.setTooltip(Tooltip.create(Component.translatable("omm.config.tooltip.configure-hud")));
        this.addRenderableWidget(configHud);

        // General Category
        addConfigOptionWidget(new CategoryLabelWidget(Component.translatable("omm.config.category.general"), this.font));
        addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.ON_OFF, ConfigOption.ARTIFICIAL_ZOOM));
        addConfigOptionWidget(new ChoiceNumberWidget(font));
        addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.TP_COMMANDS, ConfigOption.TELEPORT_METHOD, false));
        addConfigOptionWidget(new ChoiceSliderWidget(ConfigOption.Values.TILE_SCALES, ConfigOption.TILE_SCALE, true));
        addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.ON_OFF, ConfigOption.REVERSE_SCROLL));
        addConfigOptionWidget(new ChoiceSliderWidget(ConfigOption.Values.ZOOM_STRENGTHS, ConfigOption.ZOOM_STRENGTH, true));
        addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.ON_OFF, ConfigOption.TELEPORT_INTERCEPT));

        // Generated Overlays Category
        addConfigOptionWidget(new CategoryLabelWidget(Component.translatable("omm.raster.type.local-gen"), this.font));
        overlayLabelPosition = configList.getItemCount();
        addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.ON_OFF, ConfigOption.CLAIMS_RENDERING));
        addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.ON_OFF, ConfigOption.HIDDEN_CLAIMS));
        addConfigOptionWidget(new ChoiceSliderWidget(ConfigOption.Values.VISIBILITY, ConfigOption.SHOW_PLAYERS));
        addConfigOptionWidget(new ChoiceSliderWidget(ConfigOption.Values.VISIBILITY, ConfigOption.SHOW_DIRECTION_INDICATORS));
        addConfigOptionWidget(new ChoiceSliderWidget(ConfigOption.Values.SIZES, ConfigOption.PLAYER_SIZE));
        addConfigOptionWidget(new ChoiceSliderWidget(ConfigOption.Values.SIZES, ConfigOption.WAYPOINT_SIZE));
        addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.SHOW_HIDE, ConfigOption.HOVER_NAMES));
        addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.ON_OFF, ConfigOption.ALTITUDE_SHADING));

        // Raster Providers Category
        addConfigOptionWidget(new CategoryLabelWidget(Component.translatable("omm.config.category.tile-source"), this.font));
        addConfigOptionWidget(new RasterConfigWidget(Component.translatable("omm.config.option.configure-rasters")));

        // Interface Category
        this.addConfigOptionWidget(new CategoryLabelWidget(Component.nullToEmpty("Interface"), this.font));
        this.addConfigOptionWidget(new ChoiceSliderWidget(ConfigOption.Values.DECIMAL_PERCENT, ConfigOption.INTERFACE_OPACITY, true));
        this.addConfigOptionWidget(new ColorChoiceSliderWidget(ConfigOption.TEXT_COLOR));
        this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.SHOW_HIDE, ConfigOption.SHOW_CONNECTION_STATUS));
        this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.SHOW_HIDE, ConfigOption.COMPASS));
        this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.SHOW_HIDE, ConfigOption.HUDMAP_BORDER));
        this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.BUTTON_STYLES, ConfigOption.BUTTON_STYLE));
        this.addConfigOptionWidget(new ChoiceMultiSelectWidget(WebIcon.ORDERED_LIST, ConfigOption.WEB_OPTIONS));
        this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.ON_OFF, ConfigOption.DISTORTION_DISPLAY));

        // Developer options category
        if (OpenMineMapClient.SHOW_DEVELOPER_OPTIONS) {
            this.addConfigOptionWidget(new CategoryLabelWidget(Component.nullToEmpty("Developer"), this.font));
            this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.TRUE_FALSE, ConfigOption.__DISABLE_WEB_REQUESTS, true));
            this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.TRUE_FALSE, ConfigOption.__SHOW_MEMORY_CACHE_SIZE, true));
            this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.TRUE_FALSE, ConfigOption.__ALT_INFO_TOOLTIP, true));
            this.addConfigOptionWidget(new ChoiceButtonWidget(ConfigOption.Values.TRUE_FALSE, ConfigOption.__LOG_HTTP_REQUESTS, true));
        }

        configList.restoreScroll();
        MapScreen.updateAltScreenMap(returnScreen, this);

    }

    public void saveChanges() {
        for (AbstractWidget widget : choiceWidgets) {
            ((ConfigChoice) widget).writeParameterToFile();
        }
        if (!ConfigOption.ARTIFICIAL_ZOOM.getAsBooleanFromValues(ConfigOption.Values.ON_OFF)) {
            MapScreen.clampZoom();
            HudMap.clampZoom();
        }
        TileManager.initializeConfigParameters();
        OmmMap.initializeConfigParameters(true);
        MapScreen.map.tryLoadClaims();
        HudMap.loadConfigParameters();
        ConfigFile.writeToFile();
        ButtonLayer.texturedButtons = ConfigOption.BUTTON_STYLE.getAsBooleanFromValues(ConfigOption.Values.BUTTON_STYLES);
        String textColor = ConfigOption.TEXT_COLOR.getAsString();
        if (textColor.equals("rainbow")) MapScreen.setPlainTextColor(0xFF7f7f7f, true);
        else MapScreen.setPlainTextColor(Color.decode(textColor).getRGB(), false);
        if (ConfigOption.CLAIMS_RENDERING.getAsBooleanFromValues(ConfigOption.Values.ON_OFF) && RequestManager.claimsNotLoaded()) {
            DrawableClaim.reloadClaimData(false, false, true);
        }
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
        creditLayer.setPosition(graphics.guiWidth() - creditLayer.getWidth() - 3, graphics.guiHeight() - BOTTOM_SPACE + 7);
        exitButtonLayer.setPosition(graphics.guiWidth() / 2 - 22, graphics.guiHeight() - BOTTOM_BUTTON_OFFSET);
        checkButtonLayer.setPosition(graphics.guiWidth() / 2 + 2, graphics.guiHeight() - BOTTOM_BUTTON_OFFSET);
        configHud.setY(graphics.guiHeight() - BOTTOM_BUTTON_OFFSET);

        //context.enableScissor(0, 0, windowScaledWidth, windowScaledHeight - BOTTOM_SPACE);
        super.extractRenderState(graphics);

        UGraphics.setGraphics(graphics);
        creditLayer.drawWidget(graphics, font);
        checkButtonLayer.drawWidget();
        exitButtonLayer.drawWidget();
        UGraphics.drawJustifiedText(Component.literal("OpenMineMap v" + OpenMineMapClient.MOD_VERSION), Justify.RIGHT, graphics.guiWidth() - 5, graphics.guiHeight() - 16, 0xFFFFFFFF, true);
    }
}
