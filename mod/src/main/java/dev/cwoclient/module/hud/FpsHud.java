package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;

import java.util.List;

public class FpsHud extends TextHudModule {
    private final ModeSetting format = add(new ModeSetting("format", "Format", "144 FPS", "144 FPS", "FPS: 144", "144"));
    private final BoolSetting dynamicColor = add(new BoolSetting("dynamicColor", "Color by FPS", false));
    private final NumberSetting lowFps = add(new NumberSetting("lowFps", "Red Below FPS", 30, 10, 120, 5)).showIf(dynamicColor::isOn);
    private final NumberSetting midFps = add(new NumberSetting("midFps", "Yellow Below FPS", 60, 20, 240, 5)).showIf(dynamicColor::isOn);

    private int fps;

    public FpsHud() {
        super("fps", "FPS", "Frames per second", true, 0f, 0f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        fps = mc.getFps();
        return List.of(switch (format.get()) {
            case "FPS: 144" -> L("FPS") + " " + fps;
            case "144" -> String.valueOf(fps);
            default -> fps + " " + L("FPS");
        });
    }

    @Override
    protected int lineColor(int index, String line) {
        if (!dynamicColor.isOn()) return super.lineColor(index, line);
        if (fps < lowFps.intValue()) return 0xFFFF6B6B;
        if (fps < midFps.intValue()) return 0xFFFFD166;
        return 0xFF7EE2A8;
    }
}
