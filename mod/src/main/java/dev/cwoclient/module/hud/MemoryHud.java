package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;

import java.util.List;

public class MemoryHud extends TextHudModule {
    private final ModeSetting format = add(new ModeSetting("format", "Format", "Percent + MB", "Percent + MB", "Percent", "MB"));
    private final BoolSetting colorByUsage = add(new BoolSetting("colorByUsage", "Color by Usage", true));

    private long pct;

    public MemoryHud() {
        super("memory", "Memory", "Memory used by the game", false, 1f, 0.065f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) / 1024 / 1024;
        long max = rt.maxMemory() / 1024 / 1024;
        pct = used * 100 / Math.max(1, max);
        return List.of(switch (format.get()) {
            case "Percent" -> L("Memory") + " " + pct + "%";
            case "MB" -> used + " / " + max + " " + L("MB");
            default -> L("Memory") + " " + pct + "% " + L(used + "/" + max + "MB");
        });
    }

    @Override
    protected int lineColor(int index, String line) {
        if (!colorByUsage.isOn()) return super.lineColor(index, line);
        if (pct < 60) return super.lineColor(index, line);
        if (pct < 85) return 0xFFFFD166;
        return 0xFFFF6B6B;
    }
}
