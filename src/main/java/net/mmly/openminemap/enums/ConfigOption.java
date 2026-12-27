package net.mmly.openminemap.enums;

import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.util.ColorUtil;
import net.mmly.openminemap.util.ConfigFile;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum ConfigOption { //no underscore for standard config option, one for session variables (Ex: map positioning and zoom), two for development variables
    HUD_MAP_X("HudMapX", "10"),
    HUD_MAP_Y("HudMapY", "10"),
    HUD_MAP_WIDTH("HudMapWidth", "144"),
    HUD_MAP_HEIGHT("HudMapHeight", "81"),
    HUD_COMPASS_X("HudCompassX", "10"),
    HUD_COMPASS_Y("HudCompassY", "96"),
    HUD_COMPASS_WIDTH("HudCompassWidth", "144"),
    TILE_MAP_URL("TileMapUrl", "OpenStreetMap", "", "omm.config.tooltip.tile-source"),
    RASTER_OVERLAYS("RasterOverlays", ""),
    RASTER_VISIBILITIES("RasterVisibilities", ""),
    RASTER_OPACITIES("RasterOpacities", ""),
    ARTIFICIAL_ZOOM("ArtificialZoom", "off", "artificial-zoom"),
    SNAP_ANGLE("SnapAngle", "", "snap-angle"),
    TELEPORT_METHOD("TeleportMethod", "dynamic", "teleport-method"),
    REVERSE_SCROLL("ReverseScroll", "off", "reverse-scroll"),
    SHOW_PLAYERS("ShowPlayers2", "all", "players"),
    SHOW_DIRECTION_INDICATORS("ShowDirectionIndicators2", "all", "directions"),
    ALTITUDE_SHADING("AltitudeShading", "on", "altitude-shading"),
    ZOOM_STRENGTH("ZoomStrength2", "0.40", "zoom-strength"),
    HOVER_NAMES("HoverNames", "show", "hover-names"),
    INTERFACE_OPACITY("InterfaceOpacity", "0.50", "interface-opacity"),
    PLAYER_SIZE("PlayerSize", "normal", "player-size"),
    WAYPOINT_SIZE("WaypointSize", "normal", "waypoint-size"),
    SHOW_CONNECTION_STATUS("ConnectionStatus", "hide", "connection-status"),
    TILE_SCALE("TileScale", "128", "tile-scale"),
    CLAIMS_RENDERING("ClaimsRendering", "off", "claims"),
    HIDDEN_CLAIMS("HiddenClaims", "off", "hidden-claims"),
    HUDMAP_BORDER("HudmapBorder", "show", "border"),
    COMPASS("ShowCompass", "show", "compass"),
    TEXT_COLOR("TextColor", "#FFFFFF", "text-color"),
    WEB_OPTIONS("WebOptions", "gm,osm,bte,mpy"),
    TELEPORT_INTERCEPT("TeleportIntercept", "off", "teleport-intercept"),
    BUTTON_STYLE("ButtonStyle", "texture", "button-style"),
    DISTORTION_DISPLAY("DistortionDisplay", "off", "distortion-display"),

    _CLAIMS_TOGGLE("§claimstoggle", "true"),
    _HUD_TOGGLE("§hudtoggle", "true"),
    _HUD_ENABLED("§hudenabled", "true"),
    _HUD_LAST_ZOOM("§hudlastzoom", "0"),
    _FS_LAST_ZOOM("§fslastzoom", "0"),
    _FS_LAST_X("§fslastx", "64"),
    _FS_LAST_Y("§fslasty", "64"),
    _FS_LAST_TILE_SIZE("§fslasttilesize", "128"),
    _RASTER_WARNING_ACCEPTED("§rasterwarningaccepted", "false"),
    _FIRST_SESSION_TIP_GIVEN("§firstsessiontipgiven", "false"),

    __SHOW_DEVELOPER_OPTIONS("ShowDeveloperOptions", "false"),
    __DISABLE_WEB_REQUESTS("DisableWebRequests", "false", "DisableWebRequests", ""),
    __SHOW_MEMORY_CACHE_SIZE("ShowMemoryCacheSize", "false", "ShowMemoryCacheSize", ""),
    __ALT_INFO_TOOLTIP("AltInfoTooltip", "false", "AltInfoTooltip", ""),
    __LOG_HTTP_REQUESTS("LogHttpRequests", "false", "LogHttpRequests", "");

    private final String defaultValue;
    private final String rawText;
    public final String message;
    public final String tooltip;
    public static final String[] defaultValues = calcDefaults();

    private static String[] calcDefaults() {
        String[] defaults = new String[length()];
        for (int i = 0; i < length(); i++) {
            defaults[i] = values()[i].defaultValue;
        }
        return defaults;
    }

    private static final String messageKeyStart = "omm.config.option.";
    private static final String tooltipKeyStart = "omm.config.tooltip.";

    ConfigOption(String rawTextOf, String defaultValue, String subKey) {
        this(rawTextOf, defaultValue, messageKeyStart + subKey, tooltipKeyStart + subKey);
    }

    ConfigOption(String rawTextOf, String defaultValue) {
        this(rawTextOf, defaultValue, "", "");
    }

    ConfigOption(String rawTextOf, String defaultValue, String message, String tooltip) {
        this.defaultValue = defaultValue;
        this.rawText = rawTextOf;
        this.message = message;
        this.tooltip = tooltip;
    }

    public static String getRawTextOf(ConfigOption configOption) {
        return configOption == null ? null : configOption.rawText;
    }

    public static ConfigOption getOptionOf(String option) {
        for (ConfigOption enu : ConfigOption.values()) {
            if (enu.rawText.equals(option)) return enu;
        }
        return null;
    }

    public static int length() {
        return ConfigOption.values().length;
    }

    public void write(String value) {
        ConfigFile.writeParameter(this, value);
    }

    public int getAsInt() {
        try {
            return Integer.parseInt(ConfigFile.readOption(this));
        } catch (NumberFormatException e) {
            OpenMineMap.LOGGER.warn("Failed to parse config option {} with value {} to integer.", this, ConfigFile.readOption(this));
            return Integer.parseInt(ConfigFile.readDefaultParameter(this));
        }
    }

    public double getAsDouble() {
        try {
            return Double.parseDouble(ConfigFile.readOption(this));
        } catch (NumberFormatException | NullPointerException e) {
            OpenMineMap.LOGGER.warn("Failed to parse config option {} with value {} to double.", this, ConfigFile.readOption(this));
            return Double.parseDouble(ConfigFile.readDefaultParameter(this));
        }
    }

    public boolean getAsBoolean() {
        return Boolean.parseBoolean(ConfigFile.readOption(this));
    }

    public String getAsString() {
        return ConfigFile.readOption(this);
    }

    public boolean getAsBooleanFromValues(List<String> values) {
        String value = ConfigFile.readOption(this);
        if (values.getFirst().equalsIgnoreCase(value)) return true;
        else if (values.get(1).equalsIgnoreCase(value)) return false;
        else {
            OpenMineMap.LOGGER.warn("Config option {} with value {} could not be parsed to boolean from values list.", this, ConfigFile.readOption(this));
            return false;
        }
    }

    public String getAsStringFromValues(List<String> values) {
        String value = ConfigFile.readOption(this);
        for (String string : values) {
            if (string.equalsIgnoreCase(value)) return value;
        }

        OpenMineMap.LOGGER.warn("Config option {} with value {} was not contained in values list.", this, ConfigFile.readOption(this));
        return ConfigFile.readDefaultParameter(this);
    }

    public static class Values {
        public static final List<String> ON_OFF = Arrays.stream(new String[] {"On", "Off"}).toList();
        public static final List<String> SHOW_HIDE = Arrays.stream(new String[] {"Show", "Hide"}).toList();
        public static final List<String> TRUE_FALSE = Arrays.stream(new String[] {"true", "false"}).toList();
        public static final List<String> VISIBILITY = Arrays.stream(new String[] {"None", "Self", "Local", "All"}).toList();
        public static final List<String> SIZES = Arrays.stream(new String[] {"Small", "Normal", "Large"}).toList();
        public static final List<String> TP_COMMANDS = Arrays.stream(new String[] {"Tpll", "Tp", "Dynamic"}).toList();
        public static final List<String> ZOOM_STRENGTHS = Arrays.stream(range(0.05f, 2)).toList();
        public static final List<String> DECIMAL_PERCENT = Arrays.stream(range(0, 1.01f)).toList();
        //public static final List<String> TILE_SCALES = Arrays.stream(range(64, 256, 8, 0)).toList();
        public static final List<String> COLORS = Arrays.stream(genColorRange()).toList();
        public static final List<String> BUTTON_STYLES = Arrays.stream(new String[]{"Texture", "Generated"}).toList();

        public static final List<String> TILE_SCALES = Arrays.stream(new String[]{
                "64", "72", "80", "88", "96", "104", "112", "120", "128",
                "144", "160", "176", "192", "208", "224", "240", "256",
                "288", "320", "352", "384", "416", "448", "480", "512"
        }).toList();

        private static String[] range(float start, float end) {
            final float step = 0.05f;
            final int roundToPlace = 2;
            String format = "%." + roundToPlace + "f";
            String[] values = new String[(int) ((end - start) / step) + 1];
            int index = 0;
            for (float i = start; i <= end; i += step) {
                values[index] = String.format(Locale.US, format, i);
                index++;
            }
            return values;
        }

        private static String[] genColorRange() {
            String[] choices = new String[22];
            choices[0] = "#FFFFFF";
            choices[21] = "Rainbow";
            int index = 0;
            for (int i = 0; i < 360; i += 18) {
                index += 1;
                choices[index] = "#" + Integer.toHexString(ColorUtil.hsl(255, i, 0.95f, 0.75f)).substring(2, 8);
            }
            return choices;
        }
    }

}
