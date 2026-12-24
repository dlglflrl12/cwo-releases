package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;

/** 켜져 있으면 바닐라 타이틀 화면 대신 Cwo 메인 메뉴를 보여줍니다. (MinecraftClientMixin) */
public class CustomMainMenu extends Module {
    public final ModeSetting background = add(new ModeSetting("background", "Background", "Panorama", "Panorama", "Gradient"));
    public final BoolSetting logoAnimation = add(new BoolSetting("logoAnimation", "Logo Animation", true));
    public final BoolSetting showAccount = add(new BoolSetting("showAccount", "Show Account Card", true));

    public CustomMainMenu() {
        super("mainmenu", "Main Menu", "Replace the title screen with the Cwo menu", Category.VISUAL, true);
    }
}
