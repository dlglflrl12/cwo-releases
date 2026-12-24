package dev.cwoclient.module.hud;

import dev.cwoclient.gui.Ui;
import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.util.Mc;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;

/** 서 있는 곳의 밝기. 블록 밝기가 0이면 몹이 나올 수 있음 (1.18 부터) */
public class LightLevelHud extends TextHudModule {
    private final BoolSetting sky = add(new BoolSetting("sky", "Sky Light", false));
    private final BoolSetting spawn = add(new BoolSetting("spawn", "Mob Warning", true))
            .desc("Says when it is dark enough for monsters to spawn where you stand");

    private boolean dark, safeNow;

    public LightLevelHud() {
        super("light", "Light Level", "Brightness where you stand, and if mobs can spawn", false, 0f, 0.42f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        int block = 7, skyLight = 15;
        if (mc.player != null && mc.level != null) {
            BlockPos p = mc.player.blockPosition();
            block = mc.level.getBrightness(LightLayer.BLOCK, p);
            skyLight = mc.level.getBrightness(LightLayer.SKY, p);
        } else if (!editor) {
            return null;
        }
        dark = block == 0;
        long time = mc.level == null ? 0 : Math.floorMod(Mc.dayTime(), 24000L);
        safeNow = skyLight >= 8 && (time < 13000 || time > 23500); // 하늘이 보이는 곳은 낮에는 안전
        List<String> out = new ArrayList<>();
        out.add(L("Light ") + block + (sky.isOn() ? L("  Sky ") + skyLight : ""));
        if (spawn.isOn() && dark) out.add(safeNow ? "Mobs spawn at night" : "Mobs can spawn");
        return out;
    }

    @Override
    protected int lineColor(int index, String line) {
        return !dark ? textColor.color() : safeNow ? 0xFFFBBF24 : Ui.DANGER;
    }
}
