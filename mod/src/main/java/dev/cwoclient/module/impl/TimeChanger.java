package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;

/** 내 화면에서만 시간대를 고정 (서버 시간은 그대로) */
public class TimeChanger extends Module {
    private final ModeSetting time = add(new ModeSetting("time", "Time", "Day", "Day", "Sunset", "Night", "Midnight", "Sunrise", "Custom"));
    private final NumberSetting hour = add(new NumberSetting("hour", "Hour", 12, 0, 23.5, 0.5).unit("h"))
            .showIf(() -> time.is("Custom"));

    @Override
    public boolean available() {
        //#if MC >= 26.1
        return false; // 26.1 부터 하루 시간 구조가 바뀜
        //#else
        return true;
        //#endif
    }

    public TimeChanger() {
        super("time", "Time Changer", "Pick the time of day on your screen only", Category.VISUAL, false);
    }

    /** 마인크래프트 시간(틱). 0 = 아침 6시, 6000 = 정오 */
    public long timeOfDay(long real) {
        long day = Math.floorDiv(real, 24000L) * 24000L; // 달 모양은 그대로 두기
        long t = switch (time.get()) {
            case "Sunset" -> 12500;
            case "Night" -> 15000;
            case "Midnight" -> 18000;
            case "Sunrise" -> 23200;
            case "Custom" -> Math.floorMod(Math.round((hour.get() - 6) * 1000), 24000);
            default -> 6000;
        };
        return day + t;
    }
}
