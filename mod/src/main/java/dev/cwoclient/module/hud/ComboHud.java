package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.CombatTracker;

import java.util.List;

public class ComboHud extends TextHudModule {
    private final NumberSetting timeout = add(new NumberSetting("timeout", "Timeout", 3, 1, 10, 1).unit("s"));
    private final BoolSetting hideZero = add(new BoolSetting("hideZero", "Hide When Zero", true));
    private final NumberSetting highlightAt = add(new NumberSetting("highlightAt", "Highlight From Combo", 5, 2, 20, 1));

    private int combo;

    public ComboHud() {
        super("combo", "Combo Counter", "Hits in a row without getting hit", false, 1f, 0.86f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        combo = CombatTracker.combo((long) (timeout.get() * 1000));
        if (combo == 0) return hideZero.isOn() && !editor ? null : List.of(L("No combo"));
        return List.of(combo + " " + L("combo"));
    }

    @Override
    protected int lineColor(int index, String line) {
        return combo >= highlightAt.intValue() ? 0xFFC4B5FD : super.lineColor(index, line);
    }
}
