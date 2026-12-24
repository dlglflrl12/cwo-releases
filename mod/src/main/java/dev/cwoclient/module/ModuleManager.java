package dev.cwoclient.module;

import dev.cwoclient.module.hud.*;
import dev.cwoclient.module.impl.*;
import dev.cwoclient.module.pvp.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final List<HudModule> huds = new ArrayList<>();
    /** 클래스로 바로 찾기 (매 프레임 여러 번 불리므로 목록을 훑지 않게) */
    private final Map<Class<?>, Module> byClass = new HashMap<>();

    public ModuleManager() {
        // HUD
        register(new FpsHud());
        register(new CpsHud());
        register(new CoordinatesHud());
        register(new KeystrokesHud());
        register(new ArmorStatusHud());
        register(new PotionEffectsHud());
        register(new CompassHud());
        register(new PingHud());
        register(new ServerAddressHud());
        register(new ClockHud());
        register(new MemoryHud());
        register(new SpeedHud());
        register(new ReachHud());
        register(new ComboHud());
        register(new DayCounterHud());
        register(new SaturationHud());
        register(new ItemCounterHud());
        register(new WaypointsHud());
        register(new StopwatchHud());
        register(new PackDisplayHud());
        register(new BlockInfoHud());
        register(new InventoryHud());
        register(new SessionHud());
        register(new LightLevelHud());
        // 화면
        register(new Zoom());
        register(new Freelook());
        register(new Fullbright());
        register(new CustomCrosshair());
        register(new WeatherChanger());
        register(new CustomMainMenu());
        register(new Overlays());
        register(new FogChanger());
        register(new BlockOutline());
        register(new TimeChanger());
        register(new ChunkBorders());
        register(new OwnNametag());
        register(new RetroItems());
        register(new ClearNametags());
        register(new HideExplosions());
        // PvP
        register(new HandView());
        register(new SwingAnimation());
        register(new HurtCam());
        register(new HitColor());
        register(new HealthIndicator());
        register(new Particles());
        register(new Hitboxes());
        // 편의
        register(new ShulkerTooltip());
        register(new ItemInfo());
        register(new DeathPoint());
        register(new Reconnect());
        register(new ToggleSprint());
        register(new AutoGG());
        register(new ChatTweaks());
        register(new TabList());
        register(new BossBarTweaks());
        register(new ScoreboardTweaks());
        register(new DurabilityAlert());
        // 클라이언트
        register(new ClientSettings());
        HudLayout.init(huds);
    }

    private static final Map<String, String> ICONS = Map.ofEntries(
            Map.entry("fps", "fps"), Map.entry("cps", "cps"), Map.entry("coordinates", "coords"),
            Map.entry("keystrokes", "keyboard"), Map.entry("armor", "armor"), Map.entry("potions", "potion"),
            Map.entry("compass", "compass"), Map.entry("ping", "ping"), Map.entry("server", "server"),
            Map.entry("clock", "clock"), Map.entry("memory", "chip"), Map.entry("speed", "gauge"),
            Map.entry("reach", "sword"), Map.entry("combo", "bolt"), Map.entry("day", "calendar"),
            Map.entry("saturation", "apple"), Map.entry("itemcounter", "box"), Map.entry("waypoints", "flag"),
            Map.entry("zoom", "zoom"), Map.entry("freelook", "eye"), Map.entry("fullbright", "sun"),
            Map.entry("crosshair", "cross"), Map.entry("weather", "cloud"), Map.entry("mainmenu", "layout"),
            Map.entry("togglesprint", "sprint"), Map.entry("autogg", "gg"), Map.entry("client", "gear"),
            Map.entry("stopwatch", "stopwatch"), Map.entry("packdisplay", "pack"),
            Map.entry("overlays", "flame"), Map.entry("fog", "fog"), Map.entry("blockoutline", "cube"),
            Map.entry("time", "moon"), Map.entry("chunkborders", "chunk"), Map.entry("ownnametag", "tag"), Map.entry("retroitems", "retro"),
            Map.entry("handview", "hand"), Map.entry("swing", "swing"), Map.entry("hurtcam", "shake"),
            Map.entry("hitcolor", "droplet"), Map.entry("particles", "sparkles"), Map.entry("hitboxes", "hitbox"),
            Map.entry("chat", "chat"), Map.entry("tablist", "list"), Map.entry("bossbar", "skull"),
            Map.entry("scoreboard", "scoreboard"),
            Map.entry("blockinfo", "scan"), Map.entry("inventory", "chest"), Map.entry("session", "hourglass"),
            Map.entry("durability", "alert"), Map.entry("shulkertooltip", "shulker"), Map.entry("iteminfo", "info"),
            Map.entry("deathpoint", "grave"), Map.entry("reconnect", "reconnect"), Map.entry("nametags", "nametag"), Map.entry("light", "bulb"),
            Map.entry("explosions", "blast"), Map.entry("health", "heart"));

    private void register(Module m) {
        if (!m.available()) return;
        m.icon(ICONS.getOrDefault(m.getId(), "grid"));
        modules.add(m);
        byClass.put(m.getClass(), m);
        if (m instanceof HudModule h) huds.add(h);
    }

    public List<Module> all() {
        return Collections.unmodifiableList(modules);
    }

    public List<HudModule> huds() {
        return Collections.unmodifiableList(huds);
    }

    public <T extends Module> T get(Class<T> type) {
        Module m = byClass.get(type);
        return m == null ? null : type.cast(m); // 이 버전에서 못 쓰는 모드면 null
    }

    public void tick() {
        for (Module m : modules) {
            if (!m.isEnabled()) continue;
            try {
                m.onTick();
            } catch (Exception e) {
                System.err.println("[Cwo] " + m.getId() + " tick error: " + e);
            }
        }
    }
}
