package dev.cwoclient.gui.popup;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.gui.Anim;
import dev.cwoclient.gui.Ui;
import dev.cwoclient.setting.ColorSetting;
import dev.cwoclient.util.RenderUtil;
import net.minecraft.client.gui.GuiGraphics;

/**
 * 색 선택기: 채도/밝기 네모 + 색상 막대 + 투명도 막대 + 미리 정한 색 + Chroma(무지개) + 16진수 표시.
 * 끌면 바로 설정에 반영됩니다.
 */
public class ColorPickerPopup implements Popup {
    private static final int W = 146, PAD = 8, SV_H = 70, BAR_H = 7;

    private final ColorSetting setting;
    private final int x, y, h;
    private final int svX, svY, svW, hueY, alphaY, presetY, footY;
    private final long opened = System.currentTimeMillis();
    private float hue, sat, val, alpha;
    private int dragging = -1; // 0=sv 1=hue 2=alpha
    private boolean done;

    public ColorPickerPopup(ColorSetting setting, int anchorRight, int anchorTop, int anchorBottom, int screenW, int screenH) {
        this.setting = setting;
        int c = setting.get();
        float[] hsv = RenderUtil.toHsv(c);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        alpha = (c >>> 24) / 255f;

        boolean a = setting.allowsAlpha();
        this.h = PAD + SV_H + 8 + BAR_H + (a ? 7 + BAR_H : 0) + 9 + 10 + 8 + 12 + PAD;
        int px = Math.max(4, Math.min(anchorRight - W, screenW - W - 4));
        int py = anchorBottom + 3;
        if (py + h > screenH - 4) py = Math.max(4, anchorTop - h - 3);
        this.x = px;
        this.y = py;
        svX = x + PAD;
        svY = y + PAD;
        svW = W - PAD * 2;
        hueY = svY + SV_H + 8;
        alphaY = hueY + BAR_H + 7;
        presetY = (a ? alphaY + BAR_H : hueY + BAR_H) + 9;
        footY = presetY + 10 + 8;
    }

    private int currentRgb() {
        return RenderUtil.hsv(hue, sat, val);
    }

    private void apply() {
        int a = setting.allowsAlpha() ? Math.round(alpha * 255) : 255;
        setting.set(RenderUtil.withAlpha(currentRgb(), a));
        setting.setChroma(false);
    }

    @Override
    public void render(GuiGraphics ctx, int mx, int my) {
        float t = Anim.ease(Math.min(1f, (System.currentTimeMillis() - opened) / 140f));
        Draw.push(ctx);
        Draw.translate(ctx, 0, (1 - t) * -4);

        Ui.shadow(ctx, x, y, W, h, 12, 0xA0);
        Ui.rect(ctx, x, y, x + W, y + h, Ui.R_PANEL, Ui.popup());
        Ui.outline(ctx, x, y, x + W, y + h, Ui.R_PANEL, 0x1FFFFFFF);

        // 채도/밝기 네모: 세로줄마다 (흰색→색상) 위에서 검정으로
        int pure = RenderUtil.hsv(hue, 1f, 1f);
        for (int i = 0; i < svW; i++) {
            int top = RenderUtil.lerpColor(0xFFFFFFFF, pure, i / (float) (svW - 1)) | 0xFF000000;
            ctx.fillGradient(svX + i, svY, svX + i + 1, svY + SV_H, top, 0xFF000000);
        }
        Ui.outline(ctx, svX, svY, svX + svW, svY + SV_H, 2, 0x26FFFFFF);
        float kx = svX + sat * (svW - 1) - 3.5f, ky = svY + (1 - val) * (SV_H - 1) - 3.5f;
        Ui.circle(ctx, kx - 1, ky - 1, 9, 0x66000000);
        Ui.circle(ctx, kx, ky, 7, 0xFFFFFFFF);
        Ui.circle(ctx, kx + 1.5f, ky + 1.5f, 4, currentRgb() | 0xFF000000);

        // 색상 막대
        Draw.tex(ctx, Ui.HUE, svX, hueY, 0f, 0f, svW, BAR_H, 256, 8, 256, 8, 0xFFFFFFFF);
        marker(ctx, svX + hue * (svW - 1), hueY);

        // 투명도 막대
        if (setting.allowsAlpha()) {
            for (int i = 0; i < svW; i += 3) {
                for (int j = 0; j < BAR_H; j += 3) {
                    boolean dark = ((i / 3) + (j / 3)) % 2 == 0;
                    ctx.fill(svX + i, alphaY + j, Math.min(svX + svW, svX + i + 3), Math.min(alphaY + BAR_H, alphaY + j + 3), dark ? 0xFFB4B4B4 : 0xFFFFFFFF);
                }
            }
            int rgb = currentRgb();
            for (int i = 0; i < svW; i++) {
                ctx.fill(svX + i, alphaY, svX + i + 1, alphaY + BAR_H, RenderUtil.withAlpha(rgb, Math.round(255 * i / (float) (svW - 1))));
            }
            marker(ctx, svX + alpha * (svW - 1), alphaY);
        }

        // 미리 정한 색
        int[] presets = ColorSetting.PRESETS;
        float step = svW / (float) presets.length;
        for (int i = 0; i < presets.length; i++) {
            float cx = svX + i * step + (step - 10) / 2f;
            boolean sel = !setting.isChroma() && (setting.get() | 0xFF000000) == presets[i];
            if (sel) Ui.circle(ctx, cx - 1.5f, presetY - 1.5f, 13, 0xFFFFFFFF);
            Ui.circle(ctx, cx - 0.5f, presetY - 0.5f, 11, 0xFF000000 | 0x2A2A33);
            Ui.circle(ctx, cx, presetY, 10, presets[i]);
        }

        // 아래: 미리보기 칩 + 16진수 + Chroma 스위치
        int fy = footY;
        Ui.rect(ctx, svX, fy, svX + 16, fy + 12, 3, 0xFFFFFFFF);
        Ui.rect(ctx, svX + 1, fy + 1, svX + 15, fy + 11, 2, setting.color() | 0xFF000000);
        Ui.text(ctx, setting.display(), svX + 21, Ui.centerY(fy, 12, Ui.T_SMALL), Ui.TEXT, Ui.T_SMALL, true);
        boolean chromaHover = Ui.inside(mx, my, svX + svW - 52, fy, 52, 12);
        Ui.textRight(ctx, "Chroma", svX + svW - 22, Ui.centerY(fy, 12, Ui.T_SMALL), Ui.MUTED, Ui.T_SMALL, false);
        Ui.toggle(ctx, svX + svW - 18, fy + 1, Anim.to("picker:chroma", setting.isChroma() ? 1 : 0, 16), chromaHover);

        Draw.pop(ctx);
    }

    private void marker(GuiGraphics ctx, float px, int top) {
        int x0 = Math.round(px);
        Ui.rect(ctx, x0 - 2, top - 2, x0 + 3, top + BAR_H + 2, 2, 0xFF000000);
        Ui.rect(ctx, x0 - 1, top - 1, x0 + 2, top + BAR_H + 1, 1, 0xFFFFFFFF);
    }

    @Override
    public boolean contains(double mx, double my) {
        return Ui.inside(mx, my, x, y, W, h);
    }

    @Override
    public void mouseClicked(double mx, double my, int button) {
        if (Ui.inside(mx, my, svX - 2, svY - 2, svW + 4, SV_H + 4)) dragging = 0;
        else if (Ui.inside(mx, my, svX - 2, hueY - 3, svW + 4, BAR_H + 6)) dragging = 1;
        else if (setting.allowsAlpha() && Ui.inside(mx, my, svX - 2, alphaY - 3, svW + 4, BAR_H + 6)) dragging = 2;
        else dragging = -1;
        if (dragging >= 0) {
            mouseDragged(mx, my);
            return;
        }
        int[] presets = ColorSetting.PRESETS;
        float step = svW / (float) presets.length;
        if (my >= presetY - 2 && my < presetY + 12) {
            int i = (int) ((mx - svX) / step);
            if (i >= 0 && i < presets.length) {
                float[] hsv = RenderUtil.toHsv(presets[i]);
                hue = hsv[0];
                sat = hsv[1];
                val = hsv[2];
                apply();
            }
            return;
        }
        if (Ui.inside(mx, my, svX + svW - 52, footY, 52, 12)) {
            setting.setChroma(!setting.isChroma());
        }
    }

    @Override
    public void mouseDragged(double mx, double my) {
        float fx = (float) Math.max(0, Math.min(1, (mx - svX) / (svW - 1)));
        switch (dragging) {
            case 0 -> {
                sat = fx;
                val = 1f - (float) Math.max(0, Math.min(1, (my - svY) / (SV_H - 1)));
                apply();
            }
            case 1 -> {
                hue = Math.min(0.999f, fx);
                apply();
            }
            case 2 -> {
                alpha = fx;
                apply();
            }
            default -> {}
        }
    }

    @Override
    public void mouseReleased() {
        dragging = -1;
    }

    @Override
    public boolean isDone() {
        return done;
    }
}
