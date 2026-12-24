package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.CombatTracker;

import java.util.List;

public class ReachHud extends TextHudModule {
    private final NumberSetting decimals = add(new NumberSetting("decimals", "Decimals", 2, 0, 3, 1));
    private final NumberSetting hold = add(new NumberSetting("hold", "Hold Time", 3, 1, 10, 1).unit("s"));
    private final BoolSetting hideIdle = add(new BoolSetting("hideIdle", "Hide When Idle", true));

    public ReachHud() {
        super("reach", "Reach Display", "Distance of your last hit", false, 1f, 0.78f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        double r = CombatTracker.reach((long) (hold.get() * 1000));
        if (r < 0) return hideIdle.isOn() && !editor ? null : List.of(L("Reach") + " -");
        return List.of(L("Reach") + String.format(" %." + decimals.intValue() + "f", r));
    }
}
