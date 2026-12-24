package dev.cwoclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.cwoclient.module.Module;
import dev.cwoclient.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/cwoclient.json 에 모든 모듈의 켜짐 상태, 설정, HUD 위치를 저장합니다. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cwoclient.json");

    private ConfigManager() {}

    public static void load(ModuleManager modules) {
        if (!Files.exists(FILE)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("gui") && root.get("gui").isJsonObject()) dev.cwoclient.gui.ClickGuiScreen.loadState(root.getAsJsonObject("gui"));
            JsonObject mods = root.getAsJsonObject("modules");
            if (mods == null) return;
            for (Module m : modules.all()) {
                if (mods.has(m.getId()) && mods.get(m.getId()).isJsonObject()) {
                    m.load(mods.getAsJsonObject(m.getId()));
                }
            }
        } catch (Exception e) {
            System.err.println("[Cwo] Could not read config, using defaults: " + e.getMessage());
        }
    }

    public static void save(ModuleManager modules) {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            JsonObject mods = new JsonObject();
            for (Module m : modules.all()) mods.add(m.getId(), m.save());
            root.add("modules", mods);
            root.add("gui", dev.cwoclient.gui.ClickGuiScreen.saveState());
            Files.writeString(FILE, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Cwo] Failed to save config: " + e.getMessage());
        }
    }
}
