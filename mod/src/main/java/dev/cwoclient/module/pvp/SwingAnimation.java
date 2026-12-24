package dev.cwoclient.module.pvp;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;

/** 내 손 휘두르는 모션 속도. 화면에 보이는 모션만 바뀌고 공격 속도(쿨다운)는 그대로입니다. */
public class SwingAnimation extends Module {
    public final NumberSetting speed = add(new NumberSetting("speed", "Swing Speed", 1, 0.3, 3, 0.1).unit("x"))
            .desc("Higher = faster swing. 1x is vanilla");
    public final BoolSetting ignoreEffects = add(new BoolSetting("ignoreEffects", "Ignore Haste / Fatigue", false))
            .desc("Keep the same swing speed even with Haste or Mining Fatigue");

    public SwingAnimation() {
        super("swing", "Swing Speed", "Make your hand swing faster or slower (visual only)", Category.PVP, false);
    }

    /** 바닐라 휘두르기 길이(틱)를 받아서 바꾼 값 */
    public int duration(int vanilla) {
        int base = ignoreEffects.isOn() ? 6 : vanilla;
        return Math.max(1, Math.round(base / speed.floatValue()));
    }
}
