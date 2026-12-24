package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.OptionUtil;

/** 밝기(감마)를 최대치 이상으로 올려 어두운 곳도 밝게 봅니다. */
public class Fullbright extends Module {
    private final NumberSetting strength = add(new NumberSetting("strength", "Brightness", 15, 1, 15, 1));
    private Double saved;

    public Fullbright() {
        super("fullbright", "Fullbright", "See clearly in caves and at night", Category.VISUAL, false);
    }

    @Override
    public void onTick() {
        // 모드 초기화 시점에는 옵션이 아직 없어서 틱에서 적용합니다
        if (mc.options == null) return;
        double want = strength.get();
        double g = mc.options.gamma().get();
        if (Math.abs(g - want) > 0.001) {
            if (saved == null) saved = Math.min(g, 1.0);
            OptionUtil.setRaw(mc.options.gamma(), want);
        }
    }

    @Override
    protected void onDisable() {
        restore();
    }

    public void restore() {
        if (saved != null && mc.options != null) {
            OptionUtil.setRaw(mc.options.gamma(), saved);
            saved = null;
        }
    }
}
