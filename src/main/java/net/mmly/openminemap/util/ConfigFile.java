package net.mmly.openminemap.util;

import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.gui.MapScreen;
import net.mmly.openminemap.map.TileManager;

import java.io.*;
import java.util.HashMap;
import java.util.Objects;

public class ConfigFile {
    public static File configFile;
    public static boolean isConfigLoaded = false;
    private static final HashMap<ConfigOption, String> configParams = new HashMap<>();
    private static final String[] defaultValues = ConfigOption.defaultValues;
    private static final int numOfArgs = ConfigOption.length();

    public static void establishConfigFile() {
        try {
            configFile = new File(TileManager.getRootFile() + "openminemap/config.txt");
            if (configFile.createNewFile()) OpenMineMap.LOGGER.info("Created config file.");
            if (!readFromFile()) throw new IOException();
            isConfigLoaded = true;
            writeToFile();
        } catch (IOException e) {
            OpenMineMap.LOGGER.warn("Could not create/read config.txt ; Configuration options will not be loaded or saved");
        }
    }

    public static void writeParameter(ConfigOption parameter, String value) {
        configParams.replace(parameter, value);
    }

    @SuppressWarnings("unused")
    public static void writeDefaultParameter(ConfigOption parameter) {
        configParams.replace(parameter, defaultValues[searchFor(ConfigOption.getRawTextOf(parameter))]);
    }

    public static String readDefaultParameter(ConfigOption parameter) {
        return defaultValues[searchFor(ConfigOption.getRawTextOf(parameter))];
    }

    public static String readOption(ConfigOption parameter) {
        return configParams.get(parameter);
        //Erroneous value handling is now handled in the ConfigOptions enum
    }

    @SuppressWarnings("unused")
    public static void writeOnClose() {
        MapScreen.writeParameters();
        writeToFile();
    }

    public static void writeToFile() {
        if (!isConfigLoaded) return;
        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter(configFile));
            for (int i = 0; i < numOfArgs; i++) {
                writer.write(ConfigOption.getRawTextOf(ConfigOption.values()[i]) + " : " + configParams.get(ConfigOption.values()[i]));
                writer.newLine();

            }
            writer.close();
        } catch (IOException e) {
            OpenMineMap.LOGGER.error("Could not write to config file: {}", e.getMessage());
        }
    }

    public static boolean readFromFile() {
        configParams.clear();
        String line;
        String[] kvPair;
        boolean[] foundParameter = new boolean[ConfigOption.length()];
        try {
            BufferedReader reader = new BufferedReader(new FileReader(configFile));
            for (int i = 0; i < numOfArgs; i++) {
                line = reader.readLine();
                if (line == null) break;
                kvPair = line.split(" : ");
                if (kvPair.length == 1) kvPair = new String[]{kvPair[0], ""};
                int searchResult = searchFor(kvPair[0]);
                if (searchResult >= 0) {
                    configParams.put(ConfigOption.getOptionOf(kvPair[0]), kvPair[1]);
                    //System.out.println("set "+kvPair[0]+" to "+kvPair[1]);
                    foundParameter[searchResult] = true;
                }
            }
            reader.close();
            for (int i = 0; i < numOfArgs; i++) {
                if (!foundParameter[i]) {
                    configParams.put(ConfigOption.values()[i], defaultValues[i]);
                }
            }
            OpenMineMap.LOGGER.info("Loaded {} configuration options", configParams.size());
        } catch (IOException e) {
            OpenMineMap.LOGGER.error("Could not read from config file: {}", e.getMessage());
            return false;
        }
        return true;
    }

    private static int searchFor(String searchFor) {
        ConfigOption[] array = ConfigOption.values();
        for (int i = 0; i < array.length; i++) {
            if (Objects.equals(ConfigOption.getRawTextOf(array[i]), searchFor)) return i;
        }
        return -1;
    }
}
