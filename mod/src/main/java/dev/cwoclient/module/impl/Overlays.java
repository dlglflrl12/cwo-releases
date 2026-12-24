package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;

/** 화면을 가리는 효과들 정리: 낮은 불(Low Fire), 호박/서리/비네트/포탈/물속 효과 숨기기 */
public class Overlays extends Module {
    public final NumberSetting fireHeight = add(new NumberSetting("fireHeight", "Fire Height", 50, 0, 100, 5).unit("%"))
            .desc("How high the fire on your screen reaches when you burn. 100% = vanilla");
    public final BoolSetting fireResist = add(new BoolSetting("fireResist", "Hide Fire w/ Fire Resistance", true))
            .desc("No fire on screen when it can't hurt you (Fire Resistance or Creative)");
    public final BoolSetting pumpkin = add(new BoolSetting("pumpkin", "Hide Pumpkin Overlay", true));
    public final BoolSetting frost = add(new BoolSetting("frost", "Hide Powder Snow Frost", false));
    public final BoolSetting vignette = add(new BoolSetting("vignette", "Hide Vignette", true))
            .desc("The dark shading around the edges of the screen");
    public final BoolSetting portal = add(new BoolSetting("portal", "Hide Portal Swirl", false))
            .desc("The purple swirl while standing in a nether portal (and nausea)");
    public final BoolSetting underwater = add(new BoolSetting("underwater", "Hide Underwater Tint", false));

    public Overlays() {
        super("overlays", "Screen Overlays", "Low fire, and hide pumpkin, vignette and other screen effects", Category.VISUAL, false);
    }

    /** 화면 불을 얼마나 아래로 내릴지 (블록 단위) */
    public float fireOffset() {
        return (1f - fireHeight.floatValue() / 100f) * 0.42f;
    }

    public boolean hideFire() {
        if (fireHeight.get() <= 0) return true;
        if (!fireResist.isOn() || mc.player == null) return false;
        return mc.player.isCreative() || mc.player.hasEffect(MobEffects.FIRE_RESISTANCE);
    }

    /** 바닐라가 화면 전체에 덮는 텍스처(호박, 가루눈) 중 숨길 것 */
    public boolean hideTexture(ResourceLocation tex) {
        String p = tex.getPath();
        return (pumpkin.isOn() && p.contains("pumpkinblur")) || (frost.isOn() && p.contains("powder_snow"));
    }
}
