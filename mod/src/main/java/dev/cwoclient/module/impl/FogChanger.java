package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.material.FogType;

/**
 * 안개 조절 (루나의 Fog Customizer 비슷하게). 실명/어둠 효과 안개는 건드리지 않습니다.
 * 버전마다 안개 계산 방식이 달라서, 여기서는 "시작·끝 거리"만 바꾸고 믹스인이 버전에 맞게 적용합니다.
 */
public class FogChanger extends Module {
    /** 안개를 아예 없앨 때 쓰는 아주 먼 거리 */
    public static final float NONE = 1.0e7f;

    public final NumberSetting distance = add(new NumberSetting("distance", "World Fog Distance", 100, 50, 300, 10).unit("%"))
            .desc("Where the normal distance fog starts. 100% = vanilla");
    public final BoolSetting noThick = add(new BoolSetting("noThick", "Remove Nether Fog", true))
            .desc("The thick fog in the Nether and some biomes");
    public final BoolSetting noWater = add(new BoolSetting("noWater", "Remove Water Fog", true));
    public final BoolSetting noLava = add(new BoolSetting("noLava", "Remove Lava Fog", false));
    public final BoolSetting noSnow = add(new BoolSetting("noSnow", "Remove Powder Snow Fog", false));

    public FogChanger() {
        super("fog", "Fog", "Push back or remove fog in the world, water and lava", Category.VISUAL, false);
    }

    @Override
    public boolean available() {
        //#if MC >= 1.21.6
        return false; // 1.21.6 부터 안개 구조가 완전히 바뀌어서 아직 지원 안 함
        //#else
        return true;
        //#endif
    }

    /** 실명·어둠 중이면 안 건드림 */
    public boolean blocked(Entity cameraEntity) {
        return cameraEntity instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS));
    }

    /**
     * 새 안개 {시작, 끝}. null 이면 그대로.
     * terrain: 지형(땅) 안개인지 (하늘 안개면 false) / thick: 네더처럼 짙은 안개 지역인지
     */
    public float[] adjust(float start, float end, FogType fluid, boolean terrain, float viewDistance, boolean thick) {
        if (fluid == FogType.WATER) return noWater.isOn() ? new float[]{NONE, NONE} : null;
        if (fluid == FogType.LAVA) return noLava.isOn() ? new float[]{NONE, NONE} : null;
        if (fluid == FogType.POWDER_SNOW) return noSnow.isOn() ? new float[]{NONE, NONE} : null;
        if (!terrain) return null;
        if (thick && noThick.isOn()) { // 짙은 안개 대신 평소 거리 안개로
            end = viewDistance;
            start = viewDistance - Math.max(4f, Math.min(64f, viewDistance / 10f));
        }
        float m = distance.floatValue() / 100f;
        return new float[]{start * m, end * m};
    }
}
