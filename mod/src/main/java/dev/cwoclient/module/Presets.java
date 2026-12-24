package dev.cwoclient.module;

import dev.cwoclient.CwoClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 한 번에 여러 모드를 켜고 끄는 묶음. 켜짐/꺼짐만 바꾸고, 모드마다 정한 설정과 HUD 위치는 그대로 둡니다. */
public final class Presets {
    public record Preset(String icon, String name, String info, Set<String> on) {}

    public static final List<Preset> ALL = List.of(
            new Preset("sword", "PvP", "Keys, CPS, combo, reach, armor",
                    Set.of("fps", "cps", "ping", "keystrokes", "armor", "potions", "combo", "reach", "togglesprint", "hitcolor", "hurtcam", "overlays", "zoom", "mainmenu", "durability", "shulkertooltip", "iteminfo", "reconnect")),
            new Preset("compass", "Survival", "Coordinates, block info, waypoints",
                    Set.of("fps", "coordinates", "armor", "potions", "day", "waypoints", "blockinfo", "durability", "zoom", "freelook", "mainmenu", "shulkertooltip", "iteminfo", "deathpoint", "reconnect", "light")),
            new Preset("layout", "Clean Screen", "Only FPS and zoom",
                    Set.of("fps", "zoom", "mainmenu", "shulkertooltip", "reconnect")),
            new Preset("reset", "Cwo Defaults", "The set you start with", Set.of()));

    private static List<Module> before; // 되돌리기용: 바꾸기 전에 켜져 있던 것

    private Presets() {}

    public static void apply(Preset p) {
        before = enabled();
        for (Module m : CwoClient.modules().all()) {
            if (m.isToggleable()) m.setEnabled(p.on().isEmpty() ? m.isEnabledByDefault() : p.on().contains(m.getId()));
        }
        CwoClient.saveConfig();
    }

    public static boolean canUndo() { return before != null; }

    public static void undo() {
        if (before == null) return;
        List<Module> was = before;
        before = null;
        for (Module m : CwoClient.modules().all()) if (m.isToggleable()) m.setEnabled(was.contains(m));
        CwoClient.saveConfig();
    }

    private static List<Module> enabled() {
        List<Module> out = new ArrayList<>();
        for (Module m : CwoClient.modules().all()) if (m.isToggleable() && m.isChosen()) out.add(m);
        return out;
    }
}
