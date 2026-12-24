package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;

/** 떨어진 아이템이 빙글빙글 도는 대신 항상 나를 바라보게 (옛날 2D 아이템처럼, 루나의 2D Items) */
public class RetroItems extends Module {
    public final ModeSetting facing = add(new ModeSetting("facing", "Facing", "Screen", "Screen", "Upright"))
            .desc("Screen: always flat toward your view. Upright: only turns left/right, like old Minecraft");
    public final BoolSetting flatBlocks = add(new BoolSetting("flatBlocks", "Flat Blocks", false))
            .desc("Also squash dropped blocks into flat pictures");
    public final NumberSetting size = add(new NumberSetting("size", "Item Size", 100, 50, 200, 5).unit("%"));

    public RetroItems() {
        super("retroitems", "Retro Items", "Dropped items always face you in 2D, like old Minecraft", Category.VISUAL, false);
    }

    public boolean faceScreen() { return facing.is("Screen"); }
}
