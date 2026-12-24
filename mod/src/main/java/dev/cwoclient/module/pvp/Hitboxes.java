package dev.cwoclient.module.pvp;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.ColorSetting;

/** F3+B 히트박스를 켜 두고 색을 바꿉니다 */
public class Hitboxes extends Module {
    public final ColorSetting color = add(new ColorSetting("color", "Box Color", 0xFFFFFFFF, false));

    public Hitboxes() {
        super("hitboxes", "Hitboxes", "Show entity hitboxes with your own color", Category.PVP, false);
    }

    @Override
    public boolean available() {
        //#if MC >= 1.21.9
        return false; // 1.21.9 부터 히트박스가 디버그 화면 기능으로 바뀜 (F3+B 사용)
        //#else
        return true;
        //#endif
    }

    //#if MC < 1.21.9
    @Override
    public void onTick() {
        var d = mc.getEntityRenderDispatcher();
        if (d != null && !d.shouldRenderHitBoxes()) d.setRenderHitBoxes(true);
    }

    @Override
    protected void onDisable() {
        var d = mc.getEntityRenderDispatcher();
        if (d != null) d.setRenderHitBoxes(false);
    }
    //#endif

    public float r() { return ((color.color() >> 16) & 0xFF) / 255f; }
    public float g() { return ((color.color() >> 8) & 0xFF) / 255f; }
    public float b() { return (color.color() & 0xFF) / 255f; }
}
