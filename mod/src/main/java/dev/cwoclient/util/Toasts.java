package dev.cwoclient.util;

import dev.cwoclient.gui.Anim;
import dev.cwoclient.gui.Ui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/** 오른쪽 위에 잠깐 뜨는 알림 (단축키로 모드 켜고 끌 때 등) */
public final class Toasts {
    private static final long LIFE = 2200, IN = 220, OUT = 260;
    private static final int W = 128, H = 28, GAP = 4, MAX = 4;

    private record Toast(String icon, String title, String body, int dot, long start, long life) {}

    private static final List<Toast> toasts = new ArrayList<>();

    private Toasts() {}

    /** dot: 오른쪽 작은 상태 점 색 (0이면 없음) */
    public static void show(String icon, String title, String body, int dot) { show(icon, title, body, dot, LIFE); }

    public static synchronized void show(String icon, String title, String body, int dot, long life) {
        // 같은 제목이 떠 있으면 바꿔치기 (연타해도 쌓이지 않게)
        toasts.removeIf(t -> t.title().equals(title));
        toasts.add(0, new Toast(icon, title, body, dot, System.currentTimeMillis(), life));
        while (toasts.size() > MAX) toasts.remove(toasts.size() - 1);
    }

    public static synchronized void render(GuiGraphics ctx, int screenW) {
        long now = System.currentTimeMillis();
        toasts.removeIf(t -> now - t.start() > t.life());
        float y = 6;
        for (Toast t : toasts) {
            long age = now - t.start();
            float in = Anim.ease(Math.min(1f, age / (float) IN));
            float out = age > t.life() - OUT ? 1f - (age - (t.life() - OUT)) / (float) OUT : 1f;
            float vis = Math.max(0, Math.min(in, out));
            int x = Math.round(screenW - W - 6 + (1 - vis) * 24);
            int iy = Math.round(y);
            int a = Math.round(vis * 255);
            if (a < 6) { y += (H + GAP) * vis; continue; }
            Ui.shadow(ctx, x, iy, W, H, 10, Math.round(0x90 * vis));
            Ui.rect(ctx, x, iy, x + W, iy + H, 7, RenderUtil.withAlpha(0x131219, Math.round(0xF0 * vis)));
            Ui.outline(ctx, x, iy, x + W, iy + H, 7, RenderUtil.withAlpha(0xFFFFFF, Math.round(0x1A * vis)));
            // 아이콘 칸
            Ui.rect(ctx, x + 5, iy + 5, x + 23, iy + 23, 5, RenderUtil.withAlpha(Ui.accent(), Math.round(0x38 * vis)));
            Ui.icon(ctx, t.icon(), x + 9, iy + 9, 10, RenderUtil.withAlpha(Ui.accentLight(), a));
            Ui.text(ctx, Ui.trim(t.title(), W - 44, Ui.T_LABEL, true), x + 29, iy + 6, RenderUtil.withAlpha(0xFFFFFF, a), Ui.T_LABEL, true);
            if (t.body() != null) Ui.text(ctx, t.body(), x + 29, iy + 16, RenderUtil.withAlpha(0xFFFFFF, Math.round(a * 0.55f)), Ui.T_TINY, false);
            if (t.dot() != 0) Ui.circle(ctx, x + W - 12, iy + (H - 5) / 2f, 5, RenderUtil.withAlpha(t.dot(), a));
            // 남은 시간 막대
            float left = 1f - Math.min(1f, age / (float) t.life());
            int bw = Math.round((W - 14) * left);
            if (bw > 1) ctx.fill(x + 7, iy + H - 2, x + 7 + bw, iy + H - 1, RenderUtil.withAlpha(Ui.accent(), Math.round(0x90 * vis)));
            y += (H + GAP) * Math.min(1f, vis + 0.0001f);
        }
    }
}
