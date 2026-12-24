package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;

/** 오른쪽 스코어보드 숨기기 / 크기 */
public class ScoreboardTweaks extends Module {
    public final BoolSetting hide = add(new BoolSetting("hide", "Hide Scoreboard", false));
    public final NumberSetting scale = add(new NumberSetting("scale", "Scale", 80, 30, 150, 5).unit("%"))
            .showIf(() -> !hide.isOn());
    public final NumberSetting offsetY = add(new NumberSetting("offsetY", "Move Up / Down", 0, -100, 100, 2).unit("px"))
            .showIf(() -> !hide.isOn());

    public ScoreboardTweaks() {
        super("scoreboard", "Scoreboard", "Hide, resize or move the sidebar scoreboard", Category.UTILITY, false);
    }
}
