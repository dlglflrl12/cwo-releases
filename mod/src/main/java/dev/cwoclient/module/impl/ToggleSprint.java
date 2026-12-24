package dev.cwoclient.module.impl;

import dev.cwoclient.util.Mc;
import dev.cwoclient.module.Category;
import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;

import java.util.List;

/** 항상 달리기. 상태 글자를 HUD로 보여줄 수 있습니다. */
public class ToggleSprint extends TextHudModule {
    private final ModeSetting mode = add(new ModeSetting("mode", "Mode", "Always", "Always", "Toggle with Sprint Key"));
    private final BoolSetting showText = add(new BoolSetting("showText", "Show Status Text", true));
    private final BoolSetting showSneak = add(new BoolSetting("showSneak", "Show Sneaking", true)).showIf(showText::isOn);

    private boolean toggled = true;

    public ToggleSprint() {
        super("togglesprint", "Toggle Sprint", "Sprint without holding the sprint key", Category.UTILITY, false, 1f, 0.94f);
        align.set("Left");
        background.set(false);
    }

    @Override
    public void onTick() {
        if (mc.player == null || Mc.screen() != null) return;
        if (mode.is("Toggle with Sprint Key")) {
            while (mc.options.keySprint.consumeClick()) toggled = !toggled;
        } else {
            toggled = true;
        }
        mc.options.keySprint.setDown(toggled);
    }

    @Override
    protected void onDisable() {
        if (mc.options != null) mc.options.keySprint.setDown(false);
    }

    @Override
    protected List<String> lines(boolean editor) {
        if (!showText.isOn()) return editor ? List.of("(text hidden)") : null;
        if (mc.player == null) return editor ? List.of("[Sprinting (Toggled)]") : null;
        if (showSneak.isOn() && mc.player.isShiftKeyDown()) return List.of("[Sneaking]");
        if (mc.player.isSprinting()) return List.of("[Sprinting (Toggled)]");
        return editor ? List.of("[Sprinting (Toggled)]") : null;
    }
}
