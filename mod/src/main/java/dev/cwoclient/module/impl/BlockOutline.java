package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.ColorSetting;

/** 바라보는 블록 테두리 색 */
public class BlockOutline extends Module {
    public final ColorSetting color = add(new ColorSetting("color", "Outline Color", 0xCC8B5CF6))
            .desc("Color and opacity of the line around the block you're looking at");

    @Override
    public boolean available() {
        //#if MC >= 1.21.2
        return true;
        //#else
        return false; // 1.21.1 이하는 테두리 색을 바꿀 수 있는 곳이 없음
        //#endif
    }

    public BlockOutline() {
        super("blockoutline", "Block Outline", "Change the color of the block selection outline", Category.VISUAL, false);
    }
}
