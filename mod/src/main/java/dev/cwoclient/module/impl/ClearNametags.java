package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.NumberSetting;

/**
 * 벽 뒤에서 흐리게 보이는 이름표를 선명하게.
 * 바닐라가 원래 벽 너머로 보여 주는 이름만 진하게 할 뿐, 숨겨진 이름(웅크림, 투명, 팀 설정, 거리 밖)은 그대로 안 보임.
 */
public class ClearNametags extends Module {
    private final NumberSetting opacity = add(new NumberSetting("opacity", "Opacity Behind Walls", 100, 40, 100, 5).unit("%"));

    public ClearNametags() {
        super("nametags", "Clear Nametags", "Makes the faded names behind walls easy to read", Category.VISUAL, false);
    }

    /** 바닐라의 반투명 흰색(0x20~0x80 FFFFFF)이면 정한 진하기로 */
    public int color(int vanilla) {
        if ((vanilla & 0xFFFFFF) != 0xFFFFFF || vanilla >>> 24 == 0xFF) return vanilla;
        return Math.max(vanilla >>> 24, (int) Math.round(opacity.get() * 2.55)) << 24 | 0xFFFFFF;
    }
}
