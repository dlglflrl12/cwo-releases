package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;

/** 내 화면에서만 날씨를 바꿉니다 (서버 날씨는 그대로). */
public class WeatherChanger extends Module {
    private final ModeSetting mode = add(new ModeSetting("mode", "Weather", "Clear", "Clear", "Rain", "Thunder"));
    private final NumberSetting intensity = add(new NumberSetting("intensity", "Intensity", 100, 10, 100, 10).unit("%")).showIf(() -> !mode.is("Clear"));

    public WeatherChanger() {
        super("weather", "Weather", "Force clear, rain or thunder on your screen only", Category.VISUAL, false);
    }

    @Override
    public void onTick() {
        if (mc.level == null) return;
        float amount = intensity.floatValue() / 100f;
        mc.level.setRainLevel(mode.is("Clear") ? 0f : amount);
        mc.level.setThunderLevel(mode.is("Thunder") ? amount : 0f);
    }
}
