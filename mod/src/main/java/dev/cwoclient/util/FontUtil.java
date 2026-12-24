package dev.cwoclient.util;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/**
 * Cwo UI 글꼴(Inter). Client 설정에서 "Smooth Font"를 끄면 마인크래프트 기본 픽셀 글꼴로 돌아갑니다.
 * Inter에 없는 글자(한글 채팅 등)는 기본 글꼴로 자동 대체됩니다.
 *
 * 매끈하게 보이는 방법:
 * 1) 같은 글꼴을 네 가지 크기(assets/cwoclient/font/ui_2, 4, 6, 8)로 두고, 화면에 실제로 그려질 크기의
 *    1~2.2배인 것을 골라 줄여서 그림 → 너무 많이 줄이다가 획이 빠지는 일이 없음
 * 2) 줄일 때 점을 건너뛰지 않고 섞음 (FontTextureMixin)
 * 3) 글자의 밑줄 위치를 화면 픽셀에 맞춤 (Draw.snapText)
 */
public final class FontUtil {
    private static final int[] SIZES = {2, 4, 6, 8};
    private static final ResourceLocation[] UI = new ResourceLocation[4], BOLD = new ResourceLocation[4];
    static {
        for (int i = 0; i < 4; i++) {
            UI[i] = Draw.id("cwoclient", "ui_" + SIZES[i]);
            BOLD[i] = Draw.id("cwoclient", "bold_" + SIZES[i]);
        }
    }

    /** GUI 배율 말고 지금 추가로 걸려 있는 배율 (HUD 크기, 작은 창에서 줄인 메뉴) */
    private static float context = 1f;

    private FontUtil() {}

    /** 추가 배율을 바꾸고 이전 값을 돌려줌. 다 쓰면 이전 값으로 되돌릴 것 */
    public static float context(float scale) {
        float old = context;
        context = scale;
        return old;
    }

    public static float context() { return context; }

    /** GUI 1칸이 실제 화면에서 몇 픽셀인지 (추가 배율 포함) */
    public static float pixels(float scale) {
        return (float) Minecraft.getInstance().getWindow().getGuiScale() * context * scale;
    }

    /** 이 배율로 그릴 때 쓸 글꼴 번호 (0~3) */
    public static int variant(float scale) {
        return Math.max(0, Math.min(3, (int) Math.floor(pixels(scale) + 0.3f) - 1));
    }

    public static boolean smooth() {
        return CwoClient.modules() == null || CwoClient.modules().get(ClientSettings.class).smoothFont.isOn();
    }

    private static MutableComponent styled(String s, boolean bold, float scale) {
        MutableComponent t = Component.literal(s);
        if (!smooth()) return t;
        ResourceLocation id = (bold ? BOLD : UI)[variant(scale)];
        return t.withStyle(st -> st.withFont(font(id)));
    }

    //#if MC >= 1.21.9
    private static net.minecraft.network.chat.FontDescription font(ResourceLocation id) {
        return new net.minecraft.network.chat.FontDescription.Resource(id);
    }
    //#else
    private static ResourceLocation font(ResourceLocation id) {
        return id;
    }
    //#endif

    /** scale 배로 그릴 글자의 너비 (배율을 곱하기 전, GUI 칸 단위) */
    public static int width(String s, boolean bold, float scale) {
        return Minecraft.getInstance().font.width(styled(s, bold, scale));
    }

    public static int width(String s) {
        return width(s, false, 1f);
    }

    public static void draw(GuiGraphics ctx, String s, int x, int y, int color, boolean shadow) {
        draw(ctx, s, x, y, color, shadow, false, 1f);
    }

    /** scale: 바깥에서 이미 Draw.scale로 걸어 둔 배율 (글꼴 크기를 고르는 데만 씀) */
    public static void draw(GuiGraphics ctx, String s, int x, int y, int color, boolean shadow, boolean bold, float scale) {
        MutableComponent t = styled(s, bold, scale);
        if (!smooth()) {
            Draw.text(ctx, t, x, y, color, shadow);
            return;
        }
        // 그림자는 바닐라처럼 1칸 진하게 밀지 않고 반 칸만 옅게
        int a = shadow ? Math.round((color >>> 24) * 0.55f) : 0;
        Draw.push(ctx);
        Draw.snapText(ctx, x, y);
        if (a >= 8) {
            Draw.push(ctx);
            Draw.translate(ctx, 0.5f, 0.6f);
            Draw.text(ctx, t, x, y, a << 24, false);
            Draw.pop(ctx);
        }
        Draw.text(ctx, t, x, y, color, false);
        Draw.pop(ctx);
    }
}
