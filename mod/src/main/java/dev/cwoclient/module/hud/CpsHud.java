package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.util.CpsTracker;

import java.util.List;

public class CpsHud extends TextHudModule {
    private final ModeSetting mode = add(new ModeSetting("mode", "Buttons", "Left | Right", "Left | Right", "Left Only", "Right Only", "Combined"));
    private final ModeSetting format = add(new ModeSetting("format", "Format", "8 CPS", "8 CPS", "CPS: 8", "8"));

    public CpsHud() {
        super("cps", "CPS", "Clicks per second", true, 0f, 0.065f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        int l = CpsTracker.left(), r = CpsTracker.right();
        String value = switch (mode.get()) {
            case "Left Only" -> String.valueOf(l);
            case "Right Only" -> String.valueOf(r);
            case "Combined" -> String.valueOf(l + r);
            default -> l + L(" · ") + r;
        };
        return List.of(switch (format.get()) {
            case "CPS: 8" -> L("CPS") + " " + value;
            case "8" -> value;
            default -> value + " " + L("CPS");
        });
    }
}
