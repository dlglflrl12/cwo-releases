package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;

import java.util.ArrayList;
import java.util.List;

public class DayCounterHud extends TextHudModule {
    private final BoolSetting showTime = add(new BoolSetting("showTime", "In-game Time", true));
    private final BoolSetting showPhase = add(new BoolSetting("showPhase", "Show Day/Night", true));

    public DayCounterHud() {
        super("day", "Day Counter", "World day and in-game time", false, 1f, 0.13f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        long t = mc.level == null ? 30000 : dev.cwoclient.util.Mc.dayTime();
        if (mc.level == null && !editor) return null;
        List<String> out = new ArrayList<>();
        out.add(L("Day") + " " + (t / 24000L + 1));
        long tod = Math.floorMod(t, 24000L);
        if (showTime.isOn()) {
            // 게임 시간 0 = 오전 6시
            long minutes = (tod * 1440 / 24000 + 360) % 1440;
            out.add(String.format("%02d:%02d", minutes / 60, minutes % 60));
        }
        if (showPhase.isOn()) {
            out.add(tod < 12000 ? "Day" : tod < 13800 ? "Dusk" : tod < 22200 ? "Night (mobs spawn)" : "Dawn");
        }
        return out;
    }
}
