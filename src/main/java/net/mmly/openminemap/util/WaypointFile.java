package net.mmly.openminemap.util;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.map.TileManager;
import net.mmly.openminemap.maps.OmmMap;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class WaypointFile {

    public static boolean loadWasFailed = false;
    private static WaypointObject[] waypoints = new WaypointObject[0];
    private static final File waypointsFile = new File(TileManager.getRootFile() + "openminemap/waypoints.json");
    private static WorldType worldType;
    private static String worldName;

    public static void save() {
        if (loadWasFailed) return;
        Gson gson = new Gson();

        try {
            try {

                FileWriter writer = new FileWriter(waypointsFile);

                gson.toJson(waypoints, writer);

                writer.flush();
                writer.close();

            } catch (JsonSyntaxException e) {
                OpenMineMap.LOGGER.error("Waypoints file save failed (syntax): {}", e.getMessage());
                throw new WaypointFileFormatException();
            }
        } catch (IOException | WaypointFileFormatException e) {
            OpenMineMap.LOGGER.error("Waypoints file save failed (IOError/format): {}", e.getMessage());
        }
    }

    public static void load() {

        Gson gson = new Gson();

        File file = new File(TileManager.getRootFile() + "openminemap/waypoints.json");
        if (!file.exists()) createDefaultFile();

        try (FileReader reader = new FileReader(file)) {
            try {
                waypoints = gson.fromJson(reader, WaypointObject[].class);
                if (waypoints == null) {
                    waypoints = new WaypointObject[0];
                    return;
                }
                return;
            } catch (JsonSyntaxException e) {
                throw new WaypointFileFormatException();
            }
        } catch (IOException | WaypointFileFormatException e) {
            OpenMineMap.LOGGER.warn("Error while loading waypoints.json, Waypoints will not appear");
            loadWasFailed = true;
        }

        waypoints = new WaypointObject[0];

    }

    private static boolean establishWorldType() {
        worldType = Minecraft.getInstance().isLocalServer() ? WorldType.SINGLEPLAYER : WorldType.MULTIPLAYER;
        if (worldType == WorldType.SINGLEPLAYER) {
            if (Minecraft.getInstance().getSingleplayerServer() == null) {
                OpenMineMap.LOGGER.error("Unable to determine singleplayer level identifier, \"null-singleplayer\" will be used instead");
                worldName = "null";
                return false;
            }
            worldName = Minecraft.getInstance().getSingleplayerServer().getWorldPath(LevelResource.ROOT).getParent().getFileName().toString();
        } else {
            if (Minecraft.getInstance().getCurrentServer() == null) {
                OpenMineMap.LOGGER.error("Unable to determine multiplayer level identifier, \"null-multiplayer\" will be used instead");
                worldName = "null";
                return false;
            }
            worldName = Minecraft.getInstance().getCurrentServer().name;
        }
        return true;
    }

    public static void setWaypointsOfThisWorld(boolean establishWorldType) {

        if (establishWorldType) {
            if (!establishWorldType()) {
                OmmMap.setWaypoints(new Waypoint[0]);
                return;
            }
        }

        int amount = 0;
        for (WaypointObject waypoint : waypoints) {
            if (waypoint.world_name.equals(worldName) && worldType.name().toLowerCase().equals(waypoint.world_type))
                amount++;
        }

        Waypoint[] wps = new Waypoint[amount];
        int j = 0;
        for (WaypointObject waypoint : waypoints) {
            if (waypoint.world_name.equals(worldName) && worldType.name().toLowerCase().equals(waypoint.world_type)) {
                wps[j] = synthesizeWaypoint(waypoint);
                j++;
            }
        }

        OmmMap.setWaypoints(wps);
    }

    public static void addWaypoint(String style, double lat, double lon, int color, double angle, String name, boolean pinned, boolean visible) {
        WaypointObject[] outputList = new WaypointObject[waypoints.length + 1];

        int i = 0;
        for (WaypointObject way : waypoints) {
            outputList[i] = way;
            i++;
        }

        outputList[outputList.length - 1] = new WaypointObject(worldType, worldName, name, lon, lat, color, style, angle, pinned, visible);
        waypoints = outputList;
    }

    private static Waypoint synthesizeWaypoint(WaypointObject waypointObject) {
        return new Waypoint(
                waypointObject.style,
                waypointObject.latitude,
                waypointObject.longitude,
                waypointObject.color,
                waypointObject.angle,
                waypointObject.name,
                waypointObject.pinned,
                waypointObject.visible
        );
    }

    private static void createDefaultFile() {
        waypoints = new WaypointObject[0];
        save();
    }

    public static boolean setWaypointVisibility(String name, boolean visible) {
        //will always be executed only on waypoints for the given world
        //returns false is something failed, which should cause the entry widget to revert to the previous state and throw an error
        for (WaypointObject waypoint : waypoints) {
            if (isInThisWorld(waypoint) && waypoint.name.equals(name)) {
                waypoint.visible = visible;
                setWaypointsOfThisWorld(false);
                return true;
            }
        }
        return false;
    }

    public static boolean setWaypointPinned(String name, boolean pinned) {
        for (WaypointObject waypoint : waypoints) {
            if (isInThisWorld(waypoint) && waypoint.name.equals(name)) {
                waypoint.pinned = pinned;
                setWaypointsOfThisWorld(false);
                return true;
            }
        }
        return false;
    }

    public static boolean deleteWaypoint(String name) {
        WaypointObject[] outputList = new WaypointObject[waypoints.length - 1];

        int i = 0;
        boolean found = false;

        for (WaypointObject way : waypoints) {
            if (way.name.equals(name) && !found) {
                found = true;
            } else {
                outputList[i - (found ? 1 : 0)] = way;
            }
            i++;
        }

        waypoints = outputList;
        return found;
    }

    public static boolean overwriteWaypoint(String originalName, String newName, double lat, double lon, int color, double snapAngle, String type) {
        int i = 0;
        for (WaypointObject waypoint : waypoints) {
            if (isInThisWorld(waypoint) && waypoint.name.equals(originalName)) {
                waypoints[i] = new WaypointObject(worldType, worldName, newName, lon, lat, color, type, snapAngle, waypoint.pinned, waypoint.visible);
                setWaypointsOfThisWorld(false);
                return true;
            }
            i++;
        }
        return false;
    }

    private static boolean isInThisWorld(WaypointObject waypointObject) {
        return (waypointObject.world_type.equals(worldType.toString().toLowerCase()) && waypointObject.world_name.equals(worldName));
    }

}

class WaypointObject {
    final String world_type;
    final String world_name;
    final String name;
    final double longitude;
    final double latitude;
    final int color;
    final String style;
    final double angle;
    boolean pinned;
    boolean visible;

    public WaypointObject(WorldType worldType, String worldName, String name, double longitude, double latitude, int argb, String style, double angle, boolean pinned, boolean visible) {
        this.angle = angle;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.style = style;
        this.color = argb;
        this.world_type = worldType.name().toLowerCase();
        this.world_name = worldName;
        this.pinned = pinned;
        this.visible = visible;
    }
}

class WaypointFileFormatException extends Exception {
    public WaypointFileFormatException() {
        super("Formatting error while reading waypoints.json");
    }
}

enum WorldType {
    SINGLEPLAYER,
    MULTIPLAYER
}