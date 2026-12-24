package dev.cwoclient.gui;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.ClientSettings;
import dev.cwoclient.util.FontUtil;
import dev.cwoclient.util.RenderUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Cwo 메뉴 공통 그리기 도구.
 * 둥근 모서리·원·그림자는 미리 만든 부드러운 텍스처(circle, ring, shadow)로 그려서
 * GUI 배율이 커져도 계단 없이 매끈합니다.
 */
public final class Ui {
    // ---------- 디자인 규칙 ----------
    /** 글자 크기 (Inter 9px 기준 배율) */
    public static final float T_BODY = 0.84f, T_LABEL = 0.76f, T_SMALL = 0.7f, T_TINY = 0.66f;
    /** 반지름 */
    public static final int R_PANEL = 8, R_CARD = 6, R_CONTROL = 4;

    public static final int WHITE = 0xFFFFFFFF;
    public static final int TEXT = 0xFFF2F1F7;
    public static final int MUTED = 0xBFFFFFFF;   // 설정 이름
    public static final int DIM = 0x8CFFFFFF;     // 보조 글자
    public static final int HAIRLINE = 0x14FFFFFF;
    public static final int SURFACE = 0x0DFFFFFF; // 패널 안 한 단계 밝은 면
    public static final int SURFACE_HOVER = 0x17FFFFFF;
    public static final int DANGER = 0xFFF87171;
    public static final int SUCCESS = 0xFF4ADE80;

    private static final ResourceLocation SHADOW = id("textures/gui/shadow.png");
    public static final ResourceLocation HUE = id("textures/gui/hue.png");
    public static final int LOGO_W = 352, LOGO_H = 104;

    private Ui() {}

    private static ResourceLocation id(String path) {
        return Draw.id("cwoclient", path);
    }

    // =========================== 색 ===========================
    private static ClientSettings settings() {
        return CwoClient.modules() == null ? null : CwoClient.modules().get(ClientSettings.class);
    }

    public static int accent() {
        ClientSettings s = settings();
        return (s == null ? 0xFF8B5CF6 : s.accent.color()) | 0xFF000000;
    }

    public static int accentLight() {
        return RenderUtil.lerpColor(accent(), 0xFFFFFFFF, 0.45f) | 0xFF000000;
    }

    public static int accentAlpha(int alpha) {
        return RenderUtil.withAlpha(accent(), alpha);
    }

    /** 패널 배경 (Client 설정의 Menu Opacity 반영) */
    public static int panel() {
        ClientSettings s = settings();
        int alpha = s == null ? 238 : (int) Math.round(s.menuOpacity.get() * 2.55);
        return RenderUtil.withAlpha(0x121119, alpha);
    }

    /** 팝업은 항상 불투명에 가깝게 */
    public static int popup() {
        return 0xF8191822;
    }

    public static boolean animations() {
        ClientSettings s = settings();
        return s == null || s.animations.isOn();
    }

    /** "Blur" / "Dim" / "None" */
    public static String menuBackground() {
        ClientSettings s = settings();
        return s == null ? "Blur" : s.menuBackground.get();
    }

    // =========================== 글자 ===========================
    public static void text(GuiGraphics ctx, String s, float x, float y, int color, float scale, boolean bold) {
        Draw.push(ctx);
        Draw.translate(ctx, x, y);
        Draw.scale(ctx, scale, scale);
        FontUtil.draw(ctx, s, 0, 0, color, false, bold, scale);
        Draw.pop(ctx);
    }

    public static float width(String s, float scale, boolean bold) {
        return FontUtil.width(s, bold, scale) * scale;
    }

    public static void textRight(GuiGraphics ctx, String s, float right, float y, int color, float scale, boolean bold) {
        text(ctx, s, right - width(s, scale, bold), y, color, scale, bold);
    }

    public static void textCenter(GuiGraphics ctx, String s, float cx, float y, int color, float scale, boolean bold) {
        text(ctx, s, cx - width(s, scale, bold) / 2f, y, color, scale, bold);
    }

    /** 높이 h 칸 안에서 글자를 세로 가운데에 두는 y */
    public static float centerY(float top, float h, float scale) {
        return top + (h - 9f * scale) / 2f + 0.5f * scale;
    }

    public static String trim(String s, float maxW, float scale, boolean bold) {
        if (width(s, scale, bold) <= maxW) return s;
        while (s.length() > 1 && width(s + "…", scale, bold) > maxW) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    /** 최대 너비로 줄바꿈 */
    public static List<String> wrap(String s, float maxW, float scale) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String test = line.isEmpty() ? word : line + " " + word;
            if (width(test, scale, false) > maxW && !line.isEmpty()) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (!line.isEmpty()) out.add(line.toString());
        return out;
    }

    // =========================== 아이콘 ===========================
    /**
     * 그림을 크게 줄이면 가는 선이 빠져서 거칠어 보임 → 같은 그림을 여러 크기로 두고,
     * 실제 화면 픽셀(px)의 2.2배를 넘지 않는 가장 큰 것을 고름
     */
    private static int pick(float px, int... sizes) {
        int best = sizes[0];
        for (int s : sizes) if (s <= px * 2.2f) best = s;
        return best;
    }

    /** 아이콘 크기 → 이름 → 텍스처 id (매번 새로 만들지 않게 기억) */
    private static final Map<Integer, Map<String, ResourceLocation>> ICON_IDS = new HashMap<>();

    private static ResourceLocation iconId(String name, int px) {
        return ICON_IDS.computeIfAbsent(px, k -> new HashMap<>())
                .computeIfAbsent(name, n -> id("textures/gui/icon/" + (px == 64 ? "" : px + "/") + n.toLowerCase() + ".png"));
    }

    /** 흰색 선 아이콘을 size 크기로, color로 물들여 그리기 */
    public static void icon(GuiGraphics ctx, String name, float x, float y, int size, int color) {
        Draw.push(ctx);
        Draw.translate(ctx, x, y);
        Draw.snap(ctx, 0, 0);
        int px = pick(FontUtil.pixels(size), 16, 24, 32, 48, 64);
        Draw.tex(ctx, iconId(name, px), 0, 0, 0f, 0f, size, size, px, px, px, px, color);
        Draw.pop(ctx);
    }

    public static void logo(GuiGraphics ctx, int x, int y, int height, int alpha) {
        int w = logoWidth(height);
        int th = pick(FontUtil.pixels(height), 52, 104, 208, 416), tw = th * LOGO_W / LOGO_H;
        Draw.tex(ctx, id("textures/gui/logo/" + th + ".png"), x, y, 0f, 0f, w, height, tw, th, tw, th,
                RenderUtil.withAlpha(0xFFFFFF, alpha));
    }

    public static int logoWidth(int height) {
        return Math.round(height * LOGO_W / (float) LOGO_H);
    }

    // =========================== 모양 ===========================
    /** 매끈한 둥근 사각형 (모서리 = 원 텍스처 1/4) */
    public static void rect(GuiGraphics ctx, int x1, int y1, int x2, int y2, int r, int color) {
        int w = x2 - x1, h = y2 - y1;
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            ctx.fill(x1, y1, x2, y2, color);
            return;
        }
        corner(ctx, x1, y1, r, 0, 0, color);
        corner(ctx, x2 - r, y1, r, 64, 0, color);
        corner(ctx, x1, y2 - r, r, 0, 64, color);
        corner(ctx, x2 - r, y2 - r, r, 64, 64, color);
        ctx.fill(x1 + r, y1, x2 - r, y2, color);
        ctx.fill(x1, y1 + r, x1 + r, y2 - r, color);
        ctx.fill(x2 - r, y1 + r, x2, y2 - r, color);
    }

    /** 위쪽만 둥근 사각형 (컬럼 머리 등) */
    public static void rectTop(GuiGraphics ctx, int x1, int y1, int x2, int y2, int r, int color) {
        r = Math.min(r, Math.min((x2 - x1) / 2, y2 - y1));
        if (r <= 0) {
            ctx.fill(x1, y1, x2, y2, color);
            return;
        }
        corner(ctx, x1, y1, r, 0, 0, color);
        corner(ctx, x2 - r, y1, r, 64, 0, color);
        ctx.fill(x1 + r, y1, x2 - r, y1 + r, color);
        ctx.fill(x1, y1 + r, x2, y2, color);
    }

    private static void corner(GuiGraphics ctx, int x, int y, int r, int u, int v, int color) {
        int full = pick(FontUtil.pixels(r * 2), 16, 32, 64, 128), t = full / 2;
        Draw.tex(ctx, circleId(full), x, y, u * t / 64f, v * t / 64f, r, r, t, t, full, full, color);
    }

    private static final Map<Integer, ResourceLocation> CIRCLES = new HashMap<>();

    private static ResourceLocation circleId(int full) {
        return CIRCLES.computeIfAbsent(full, f -> id("textures/gui/circle/" + f + ".png"));
    }

    /** 링 텍스처: [GUI 한 칸당 2/4/8픽셀][반지름 2~12] */
    private static final Map<Integer, ResourceLocation[]> RINGS = new HashMap<>();

    private static ResourceLocation ringId(int perUnit, int r) {
        ResourceLocation[] set = RINGS.computeIfAbsent(perUnit, q -> new ResourceLocation[13]);
        if (set[r] == null) set[r] = id("textures/gui/ring/" + perUnit + "/r" + r + ".png");
        return set[r];
    }

    /** 1px 둥근 테두리 (모서리 = 링 텍스처) */
    public static void outline(GuiGraphics ctx, int x1, int y1, int x2, int y2, int r, int color) {
        int w = x2 - x1, h = y2 - y1;
        if (w <= 1 || h <= 1) return;
        r = Math.max(0, Math.min(Math.min(r, 12), Math.min(w, h) / 2));
        if (r < 2) {
            RenderUtil.outline(ctx, x1, y1, w, h, color);
            return;
        }
        int q = pick(FontUtil.pixels(1), 2, 4, 8);
        ResourceLocation ring = ringId(q, r);
        int t = r * q, full = t * 2;
        Draw.tex(ctx, ring, x1, y1, 0, 0, r, r, t, t, full, full, color);
        Draw.tex(ctx, ring, x2 - r, y1, t, 0, r, r, t, t, full, full, color);
        Draw.tex(ctx, ring, x1, y2 - r, 0, t, r, r, t, t, full, full, color);
        Draw.tex(ctx, ring, x2 - r, y2 - r, t, t, r, r, t, t, full, full, color);
        ctx.fill(x1 + r, y1, x2 - r, y1 + 1, color);
        ctx.fill(x1 + r, y2 - 1, x2 - r, y2, color);
        ctx.fill(x1, y1 + r, x1 + 1, y2 - r, color);
        ctx.fill(x2 - 1, y1 + r, x2, y2 - r, color);
    }

    /** 채워진 원 (지름 d, 왼쪽 위 기준) */
    public static void circle(GuiGraphics ctx, float x, float y, float d, int color) {
        Draw.push(ctx);
        Draw.translate(ctx, x, y);
        int px = pick(FontUtil.pixels(d), 16, 32, 64, 128);
        Draw.scale(ctx, d / 64f, d / 64f);
        Draw.tex(ctx, circleId(px), 0, 0, 0, 0, 64, 64, px, px, px, px, color);
        Draw.pop(ctx);
    }

    /** 부드러운 그림자 (9조각 텍스처). spread: 번지는 거리, alpha: 진하기 */
    public static void shadow(GuiGraphics ctx, int x, int y, int w, int h, int spread, int alpha) {
        float k = spread / 22f;
        int c = Math.max(2, Math.round(32 * k));    // 바깥 조각 크기
        int off = Math.round(28 * k);                // 내용과 텍스처 가장자리 거리
        int dy = Math.max(1, spread / 4);            // 살짝 아래로
        int x1 = x - off, y1 = y - off + dy, x2 = x + w + off, y2 = y + h + off + dy;
        int color = RenderUtil.withAlpha(0x000000, alpha);
        int midW = x2 - x1 - 2 * c, midH = y2 - y1 - 2 * c;
        if (midW < 0 || midH < 0) return;
        slice(ctx, x1, y1, c, c, 0, 0, 32, 32, color);
        slice(ctx, x2 - c, y1, c, c, 64, 0, 32, 32, color);
        slice(ctx, x1, y2 - c, c, c, 0, 64, 32, 32, color);
        slice(ctx, x2 - c, y2 - c, c, c, 64, 64, 32, 32, color);
        slice(ctx, x1 + c, y1, midW, c, 32, 0, 32, 32, color);
        slice(ctx, x1 + c, y2 - c, midW, c, 32, 64, 32, 32, color);
        slice(ctx, x1, y1 + c, c, midH, 0, 32, 32, 32, color);
        slice(ctx, x2 - c, y1 + c, c, midH, 64, 32, 32, 32, color);
        slice(ctx, x1 + c, y1 + c, midW, midH, 32, 32, 32, 32, color);
    }

    private static void slice(GuiGraphics ctx, int x, int y, int w, int h, int u, int v, int rw, int rh, int color) {
        if (w <= 0 || h <= 0) return;
        Draw.tex(ctx, SHADOW, x, y, u, v, w, h, rw, rh, 96, 96, color);
    }

    /** 위에서 아래로 살짝 밝아지는 광택 (버튼/머리용) */
    public static void sheen(GuiGraphics ctx, int x1, int y1, int x2, int y2, int r, int strength) {
        int mid = (y1 + y2) / 2;
        int span = Math.max(1, mid - y1);
        r = Math.min(r, Math.min((x2 - x1) / 2, span));
        // 둥근 모서리 줄은 한 줄씩 모양에 맞춰 안쪽으로
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int in = (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            int a = Math.round(strength * (1f - (i + 0.5f) / span));
            ctx.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, RenderUtil.withAlpha(0xFFFFFF, a));
        }
        int a0 = Math.round(strength * (1f - r / (float) span));
        if (mid > y1 + r) ctx.fillGradient(x1, y1 + r, x2, mid, RenderUtil.withAlpha(0xFFFFFF, a0), 0x00FFFFFF);
    }

    // =========================== 조작 부품 ===========================
    /** 켜기/끄기 스위치 18x10. t: 0(꺼짐)~1(켜짐) 애니메이션 값 */
    public static void toggle(GuiGraphics ctx, int x, int y, float t, boolean hover) {
        int track = RenderUtil.lerpColor(hover ? 0x38FFFFFF : 0x29FFFFFF, accent(), t);
        rect(ctx, x, y, x + 18, y + 10, 5, track);
        float kx = x + 1.5f + t * 8f;
        circle(ctx, kx, y + 1.5f, 7, 0xFFFFFFFF);
    }

    /** 슬라이더: 트랙 3px + 손잡이 원 */
    public static void slider(GuiGraphics ctx, int x, int y, int w, float t, boolean hover) {
        t = Math.max(0, Math.min(1, t));
        rect(ctx, x, y, x + w, y + 3, 1, 0x24FFFFFF);
        int fw = Math.round(w * t);
        if (fw > 0) rect(ctx, x, y, x + fw, y + 3, 1, accent());
        float d = hover ? 9 : 8;
        float kx = x + w * t - d / 2f;
        circle(ctx, kx, y + 1.5f - d / 2f + 0.6f, d, 0x40000000);
        circle(ctx, kx, y + 1.5f - d / 2f, d, 0xFFFFFFFF);
        circle(ctx, kx + d * 0.3f, y + 1.5f - d * 0.2f, d * 0.4f, accent());
    }

    /** 키캡 모양 (단축키 표시) */
    public static int keycap(GuiGraphics ctx, String label, int right, int y, int h, boolean active, boolean conflict) {
        float tw = width(label, T_SMALL, true);
        int w = Math.max(18, Math.round(tw) + 10);
        int x = right - w;
        rect(ctx, x, y, right, y + h, R_CONTROL, active ? accentAlpha(0x40) : 0x16FFFFFF);
        outline(ctx, x, y, right, y + h, R_CONTROL, active ? accent() : (conflict ? DANGER : 0x1FFFFFFF));
        textCenter(ctx, label, x + w / 2f, centerY(y, h, T_SMALL), conflict ? DANGER : (active ? WHITE : TEXT), T_SMALL, true);
        return w;
    }

    /** 알약 버튼 */
    public static void pill(GuiGraphics ctx, int x, int y, int w, int h, int bg, String iconName, String label, int textColor) {
        rect(ctx, x, y, x + w, y + h, h / 2, bg);
        float ts = T_SMALL;
        float tw = width(label, ts, true) + (iconName != null ? 12 : 0);
        float sx = x + (w - tw) / 2f;
        if (iconName != null) {
            icon(ctx, iconName, sx, y + (h - 9) / 2f, 9, textColor);
            sx += 12;
        }
        text(ctx, label, sx, centerY(y, h, ts), textColor, ts, true);
    }

    /** 툴팁 상자 (마우스 근처, 화면 밖으로 안 나가게) */
    public static void tooltip(GuiGraphics ctx, String title, String body, int mx, int my, int screenW, int screenH) {
        Tip t = new Tip(title, body);
        int x = mx + 8, y = my + 12;
        if (x + t.w > screenW - 4) x = mx - t.w - 6;
        if (y + t.h > screenH - 4) y = my - t.h - 6;
        t.draw(ctx, x, y);
    }

    /** 오른쪽(ax)에 붙여 띄우고, 화면 밖이면 왼쪽(leftEdge)으로 */
    public static void tooltipAt(GuiGraphics ctx, String title, String body, int ax, int ay, int leftEdge, int screenW, int screenH) {
        Tip t = new Tip(title, body);
        int x = ax, y = ay;
        if (x + t.w > screenW - 4) x = leftEdge - t.w;
        x = Math.max(4, x);
        y = Math.max(4, Math.min(y, screenH - t.h - 4));
        t.draw(ctx, x, y);
    }

    /** 툴팁 한 개: 줄바꿈과 크기를 한 번만 계산 */
    private static final class Tip {
        final String title;
        final List<String> lines;
        final int w, h;

        Tip(String title, String body) {
            this.title = title;
            this.lines = body == null ? List.of() : wrap(body, 150, T_SMALL);
            float tw = title == null ? 0 : width(title, T_LABEL, true);
            for (String l : lines) tw = Math.max(tw, width(l, T_SMALL, false));
            this.w = Math.round(tw) + 14;
            this.h = 8 + (title != null ? 10 : 0) + lines.size() * 9 + (title != null && !lines.isEmpty() ? 1 : 0);
        }

        void draw(GuiGraphics ctx, int x, int y) {
            shadow(ctx, x, y, w, h, 8, 0x80);
            rect(ctx, x, y, x + w, y + h, R_CONTROL + 1, popup());
            outline(ctx, x, y, x + w, y + h, R_CONTROL + 1, 0x1AFFFFFF);
            float ty = y + 5;
            if (title != null) {
                text(ctx, title, x + 7, ty, WHITE, T_LABEL, true);
                ty += 11;
            }
            for (String l : lines) {
                text(ctx, l, x + 7, ty, 0xB3FFFFFF, T_SMALL, false);
                ty += 9;
            }
        }
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
