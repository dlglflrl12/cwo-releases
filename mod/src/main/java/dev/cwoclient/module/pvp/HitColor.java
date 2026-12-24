package dev.cwoclient.module.pvp;

//#if MC < 26.4
import com.mojang.blaze3d.platform.NativeImage;
//#endif
import dev.cwoclient.mixin.OverlayTextureAccessor;
import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.ColorSetting;
//#if MC < 26.4
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif

/**
 * 맞은 몹/플레이어가 빨갛게 번쩍이는 색. 바닐라는 16x16 "오버레이 텍스처"의 위쪽 8줄을 반투명 빨강으로 칠해 두고 쓰는데,
 * 그 8줄만 원하는 색으로 다시 칠해서 올립니다.
 */
public class HitColor extends Module {
    public static final int VANILLA = 0xB2FF0000;
    public final ColorSetting color = add(new ColorSetting("color", "Hit Color", 0xB28B5CF6))
            .desc("Color (and opacity) of the damage flash");
    private int applied = VANILLA;

    public HitColor() {
        super("hitcolor", "Hit Color", "Change the red flash when players and mobs take damage", Category.PVP, false);
    }

    @Override
    public void onTick() {
        int want = color.color();
        if (want != applied) write(want);
    }

    @Override
    protected void onDisable() {
        if (applied != VANILLA) write(VANILLA);
    }

    @Override
    public boolean available() {
        //#if MC >= 26.4
        return false; // 26.4 부터 이 텍스처를 고칠 수 없게 바뀜
        //#else
        return true;
        //#endif
    }

    private void write(int argb) {
        //#if MC < 26.4
        if (mc.gameRenderer == null) return;
        DynamicTexture tex = ((OverlayTextureAccessor) mc.gameRenderer.overlayTexture()).cwoclient$texture();
        NativeImage img = tex.getPixels();
        if (img == null) return;
        //#if MC >= 1.21.2
        int px = argb;
        //#else
        int px = (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16); // ARGB → ABGR
        //#endif
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 16; col++) {
                //#if MC >= 1.21.2
                img.setPixel(col, row, px);
                //#else
                img.setPixelRGBA(col, row, px);
                //#endif
            }
        }
        tex.upload();
        //#endif
        applied = argb;
    }
}
