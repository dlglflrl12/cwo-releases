package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;

import java.util.ArrayList;
import java.util.List;

public class SaturationHud extends TextHudModule {
    private final BoolSetting showHunger = add(new BoolSetting("hunger", "Show Hunger", false));

    public SaturationHud() {
        super("saturation", "Saturation", "Shows the hidden saturation value", false, 0.62f, 0.80f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        if (mc.player == null) return editor ? List.of(L("Saturation") + " 5.0") : null;
        var h = mc.player.getFoodData();
        List<String> out = new ArrayList<>();
        out.add(L("Saturation") + String.format(" %.1f", h.getSaturationLevel()));
        if (showHunger.isOn()) out.add(L("Hunger") + " " + h.getFoodLevel() + "/20");
        return out;
    }
}
