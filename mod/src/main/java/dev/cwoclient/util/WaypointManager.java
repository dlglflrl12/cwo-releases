package dev.cwoclient.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 서버/월드별 웨이포인트 저장소. config/cwoclient-waypoints.json */
public final class WaypointManager {
    public static final class Waypoint {
        public String name;
        public int x, y, z;
        public String dimension;
        public String world;

        public Waypoint(String name, int x, int y, int z, String dimension, String world) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension;
            this.world = world;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cwoclient-waypoints.json");
    private static List<Waypoint> waypoints = new ArrayList<>();

    private WaypointManager() {}

    /** 지금 접속한 서버 주소 또는 싱글 월드 이름 */
    public static String currentWorldKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCurrentServer() != null) return "mp:" + mc.getCurrentServer().ip;
        if (mc.getSingleplayerServer() != null) return "sp:" + mc.getSingleplayerServer().getWorldData().getLevelName();
        return "unknown";
    }

    public static String currentDimension() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? "" : mc.level.dimension().location().toString();
    }

    /** 현재 월드 + 현재 차원의 웨이포인트만 */
    public static List<Waypoint> visible() {
        String w = currentWorldKey(), d = currentDimension();
        return waypoints.stream().filter(p -> p.world.equals(w) && p.dimension.equals(d)).toList();
    }

    public static List<Waypoint> inWorld() {
        String w = currentWorldKey();
        return waypoints.stream().filter(p -> p.world.equals(w)).toList();
    }

    public static void add(String name, int x, int y, int z) {
        remove(name);
        waypoints.add(new Waypoint(name, x, y, z, currentDimension(), currentWorldKey()));
        save();
    }

    public static boolean remove(String name) {
        String w = currentWorldKey();
        boolean removed = waypoints.removeIf(p -> p.world.equals(w) && p.name.equalsIgnoreCase(name));
        if (removed) save();
        return removed;
    }

    public static void clearWorld() {
        String w = currentWorldKey();
        waypoints.removeIf(p -> p.world.equals(w));
        save();
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                List<Waypoint> list = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8),
                        new TypeToken<List<Waypoint>>() {}.getType());
                if (list != null) waypoints = new ArrayList<>(list);
            }
        } catch (Exception e) {
            System.err.println("[Cwo] Could not read waypoints: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(waypoints), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[Cwo] Could not save waypoints: " + e.getMessage());
        }
    }
}
