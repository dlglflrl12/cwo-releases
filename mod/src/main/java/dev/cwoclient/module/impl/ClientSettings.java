package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.ColorSetting;
import dev.cwoclient.setting.NumberSetting;

/** 클라이언트 전체 설정 (테마 색, 메뉴 효과). 끌 수 없는 모듈입니다. */
public class ClientSettings extends Module {
    public final ColorSetting accent = add(new ColorSetting("accent", "Accent Color", 0xFF8B5CF6)).section("Menu");
    public final BoolSetting smoothFont = add(new BoolSetting("smoothFont", "Smooth Font", true))
            .desc("Use the Inter font. Turn off for the Minecraft pixel font");
    public final ModeSetting menuBackground = add(new ModeSetting("menuBackground", "Background", "Blur", "Blur", "Dim", "None"))
            .desc("What is drawn behind menus: blurred world, a dark tint, or nothing at all");
    public final BoolSetting allScreens = add(new BoolSetting("allScreens", "On All Screens", false))
            .desc("Also use this background for the inventory, chests, pause menu and other screens in a world");
    public final NumberSetting menuOpacity = add(new NumberSetting("menuOpacity", "Opacity", 92, 50, 100, 2).unit("%"));
    public final BoolSetting animations = add(new BoolSetting("animations", "Animations", true));
    public final BoolSetting rememberLayout = add(new BoolSetting("rememberLayout", "Keep Layout", true))
            .desc("Remember where you dragged the columns of this menu");
    public final BoolSetting hudBackgrounds = add(new BoolSetting("hudBackgrounds", "Boxes", true)).section("HUD")
            .desc("Turn off to remove the box behind every HUD at once. When on, each HUD's own Background setting decides");
    public final NumberSetting hudMargin = add(new NumberSetting("hudMargin", "Edge Gap", 3, 0, 12, 1).unit("px")
            .desc("Space between HUD elements and the edge of the screen"));
    public final BoolSetting hudInDebug = add(new BoolSetting("hudInDebug", "Show with F3", false))
            .desc("Keep the HUD visible while the F3 debug screen is open");
    public final BoolSetting toasts = add(new BoolSetting("toasts", "Popups", true))
            .desc("Show a small popup when a key turns a mod on or off");
    public final ModeSetting safeMode = add(new ModeSetting("safeMode", "Hypixel", "Safe", "Safe", "Strict", "Off")).section("Server Rules")
            .desc("On Hypixel, Safe turns off Freelook, Waypoints, Death Point, Clear Nametags, Health Indicator, Auto GG, Block Info and Reach until you leave. Toggle Sprint keeps working, but you start it with your sprint key. Strict also turns off every mod the rules don't clearly allow");

    public ClientSettings() {
        super("client", "Client", "Theme color and menu effects", Category.CLIENT, true);
    }

    @Override
    public boolean isToggleable() { return false; }
}
