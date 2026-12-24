package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;

/** 보스 체력바 숨기기 / 크기 */
public class BossBarTweaks extends Module {
    public final BoolSetting hide = add(new BoolSetting("hide", "Hide Boss Bar", false));
    public final NumberSetting scale = add(new NumberSetting("scale", "Scale", 75, 30, 150, 5).unit("%"))
            .showIf(() -> !hide.isOn());

    public BossBarTweaks() {
        super("bossbar", "Boss Bar", "Hide or resize the boss health bar", Category.UTILITY, false);
    }
}
