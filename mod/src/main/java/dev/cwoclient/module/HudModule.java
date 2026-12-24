package dev.cwoclient.module;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.util.FontUtil;
import com.google.gson.JsonObject;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ColorSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.RenderUtil;
import net.minecraft.client.gui.GuiGraphics;

/**
 * 화면에 그려지는 HUD 모듈. 처음에는 HudLayout이 자리를 정하고, 직접 옮긴 뒤에는 위치를 "화면에서 HUD를 빼고 남는 공간"에 대한 비율(0~1)로 저장합니다. 
 * 0 = 왼쪽/위 끝, 0.5 = 가운데, 1 = 오른쪽/아래 끝 — 창 크기나 GUI 배율이 바뀌어도 같은 자리에 남습니다.
 *
 * 모든 HUD가 공통으로 갖는 "스타일" 설정(배경, 모서리, 테두리, 글자, 크기)은 설정 목록 맨 아래에 묶여 나옵니다.
 */
public abstract class HudModule extends Module {
    private final float defaultX, defaultY;
    private float fx, fy;
    /** 아직 직접 옮기지 않음 → HudLayout이 겹치지 않게 자리를 정해 줌 */
    private boolean auto = true;

    // ---- 공통 스타일 설정 ----
    protected final BoolSetting background = add(new BoolSetting("background", "Background", true)).style();
    protected final ColorSetting bgColor = add(new ColorSetting("bgColor", "Background Color", 0xFF000000)).style().showIf(background::isOn);
    protected final NumberSetting bgOpacity = add(new NumberSetting("bgOpacity", "Background Opacity", 50, 0, 100, 5).unit("%")).style().showIf(background::isOn);
    protected final BoolSetting rounded = add(new BoolSetting("rounded", "Rounded Corners", true)).style();
    protected final BoolSetting border = add(new BoolSetting("border", "Border", false)).style();
    protected final ColorSetting borderColor = add(new ColorSetting("borderColor", "Border Color", 0xFF8B5CF6)).style().showIf(border::isOn);
    protected final ColorSetting textColor = add(new ColorSetting("textColor", "Text Color", 0xFFFFFFFF)).style();
    protected final ColorSetting labelColor = add(new ColorSetting("labelColor", "Label Color", 0xFFB8A6FF)).style();
    protected final BoolSetting shadow = add(new BoolSetting("shadow", "Text Shadow", true)).style();
    protected final NumberSetting size = add(new NumberSetting("size", "Scale", 100, 50, 300, 5).unit("%")).style();

    protected HudModule(String id, String name, String description, boolean enabledByDefault, float defaultX, float defaultY) {
        this(id, name, description, Category.HUD, enabledByDefault, defaultX, defaultY);
    }

    protected HudModule(String id, String name, String description, Category category, boolean enabledByDefault, float defaultX, float defaultY) {
        super(id, name, description, category, enabledByDefault);
        this.defaultX = this.fx = defaultX;
        this.defaultY = this.fy = defaultY;
    }

    /** 배율 적용 전 너비/높이 */
    public abstract int getWidth();
    public abstract int getHeight();

    /** 그리기 직전에 한 번 호출 — 텍스트 계산 등을 여기서 */
    protected void prepare(boolean editor) {}

    /** (0,0) 기준으로 그리기. editor=true면 실제 값이 없어도 미리보기 값을 보여줍니다. */
    protected abstract void draw(GuiGraphics ctx, boolean editor);

    /** 게임 중 표시 여부 (예: 아무 효과가 없으면 숨기기) */
    public boolean shouldRender() { return true; }

    public void render(GuiGraphics ctx, boolean editor) {
        float scale = getScale();
        float old = FontUtil.context(scale); // 크기를 바꾼 HUD도 그 크기에 맞는 글꼴로
        prepare(editor);
        int sw = ctx.guiWidth(), sh = ctx.guiHeight();
        Draw.push(ctx);
        Draw.translate(ctx, getX(sw), getY(sh));
        Draw.scale(ctx, scale, scale);
        try {
            draw(ctx, editor);
        } finally {
            Draw.pop(ctx);
            FontUtil.context(old);
        }
    }

    // ---------- 위치 ----------
    public int scaledWidth() { return (int) Math.ceil(getWidth() * getScale()); }
    public int scaledHeight() { return (int) Math.ceil(getHeight() * getScale()); }

    /** 화면 가장자리와 HUD 사이 여백 (Client 설정) */
    public static int margin() {
        var cm = dev.cwoclient.CwoClient.modules();
        return cm == null ? 3 : cm.get(dev.cwoclient.module.impl.ClientSettings.class).hudMargin.intValue();
    }

    public boolean isAuto() { return auto; }

    public int getX(int screenW) {
        int[] p = auto ? HudLayout.place(this, screenW, mc.getWindow().getGuiScaledHeight()) : null;
        return p == null ? manualX(screenW) : p[0];
    }

    public int getY(int screenH) {
        int[] p = auto ? HudLayout.place(this, mc.getWindow().getGuiScaledWidth(), screenH) : null;
        return p == null ? manualY(screenH) : p[1];
    }

    int manualX(int screenW) {
        int m = margin();
        return m + Math.round(fx * Math.max(0, screenW - scaledWidth() - m * 2));
    }

    int manualY(int screenH) {
        int m = margin();
        return m + Math.round(fy * Math.max(0, screenH - scaledHeight() - m * 2));
    }

    public void setPosition(int x, int y, int screenW, int screenH) {
        auto = false;
        int m = margin();
        int freeW = screenW - scaledWidth() - m * 2, freeH = screenH - scaledHeight() - m * 2;
        fx = freeW > 0 ? clamp01((x - m) / (float) freeW) : 0;
        fy = freeH > 0 ? clamp01((y - m) / (float) freeH) : 0;
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    public float getScale() { return size.floatValue() / 100f; }
    public void setScale(float s) { size.set((double) s * 100.0); }

    public void resetPosition() {
        fx = defaultX;
        fy = defaultY;
        auto = true;
        size.reset();
    }

    // ---------- 그리기 도우미 ----------
    protected int bgColor() {
        return RenderUtil.withAlpha(bgColor.color(), (int) Math.round(bgOpacity.get() * 2.55));
    }

    /** 공통 스타일(배경 색/불투명도, 둥근 모서리, 테두리)로 상자 그리기 */
    protected void box(GuiGraphics ctx, int x, int y, int w, int h) {
        int r = rounded.isOn() ? 4 : 0;
        if (showBackground()) dev.cwoclient.gui.Ui.rect(ctx, x, y, x + w, y + h, r, bgColor());
        if (border.isOn()) dev.cwoclient.gui.Ui.outline(ctx, x, y, x + w, y + h, r, borderColor.color());
    }

    /** 이 HUD의 Background 설정 + 클라이언트 설정의 "HUD Backgrounds" (전체 끄기) */
    protected boolean showBackground() {
        if (!background.isOn()) return false;
        var cs = dev.cwoclient.CwoClient.modules().get(dev.cwoclient.module.impl.ClientSettings.class);
        return cs == null || cs.hudBackgrounds.isOn();
    }

    protected void text(GuiGraphics ctx, String s, int x, int y, int color) {
        FontUtil.draw(ctx, s, x, y, color, shadow.isOn());
    }

    // ---------- 저장 ----------
    @Override
    public JsonObject save() {
        JsonObject obj = super.save();
        obj.addProperty("x", fx);
        obj.addProperty("y", fy);
        obj.addProperty("auto", auto);
        return obj;
    }

    @Override
    public void load(JsonObject obj) {
        super.load(obj);
        if (obj.has("x")) fx = obj.get("x").getAsFloat();
        if (obj.has("y")) fy = obj.get("y").getAsFloat();
        // 예전 설정 파일에는 auto가 없음: 기본 자리에 그대로 있던 HUD만 자동 배치로
        auto = obj.has("auto") ? obj.get("auto").getAsBoolean()
                : Math.abs(fx - defaultX) < 0.002f && Math.abs(fy - defaultY) < 0.002f;
    }
}
