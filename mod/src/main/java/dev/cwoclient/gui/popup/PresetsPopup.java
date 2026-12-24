package dev.cwoclient.gui.popup;

import dev.cwoclient.gui.Anim;
import dev.cwoclient.gui.Draw;
import dev.cwoclient.gui.Ui;
import dev.cwoclient.module.Presets;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/** 프리셋 고르기 (모드 메뉴 아래 "Presets" 버튼 위로 뜸) */
public class PresetsPopup implements Popup {
    private static final int W = 168, ROW = 26, PAD = 4, UNDO = 18;

    private final int x, y, h;
    private final boolean undo = Presets.canUndo();
    private final long opened = System.currentTimeMillis();
    private boolean done;

    public PresetsPopup(int centerX, int bottom, int screenW) {
        h = PAD * 2 + 15 + Presets.ALL.size() * ROW + (undo ? UNDO + 3 : 0);
        x = Math.max(4, Math.min(centerX - W / 2, screenW - W - 4));
        y = Math.max(4, bottom - h);
    }

    @Override
    public void render(GuiGraphics ctx, int mx, int my) {
        float t = Ui.animations() ? Anim.ease(Math.min(1f, (System.currentTimeMillis() - opened) / 130f)) : 1f;
        Draw.push(ctx);
        Draw.translate(ctx, 0, (1 - t) * 5);
        Ui.shadow(ctx, x, y, W, h, 14, 0xB0);
        Ui.rect(ctx, x, y, x + W, y + h, Ui.R_PANEL, Ui.popup());
        Ui.outline(ctx, x, y, x + W, y + h, Ui.R_PANEL, 0x1FFFFFFF);
        Ui.text(ctx, "Turn on a whole setup", x + 10, y + 7, Ui.DIM, Ui.T_SMALL, false);
        List<Presets.Preset> all = Presets.ALL;
        for (int i = 0; i < all.size(); i++) {
            Presets.Preset p = all.get(i);
            int ry = y + PAD + 15 + i * ROW;
            boolean hov = Ui.inside(mx, my, x, ry, W, ROW);
            if (hov) Ui.rect(ctx, x + PAD, ry, x + W - PAD, ry + ROW, Ui.R_CARD, Ui.SURFACE_HOVER);
            Ui.icon(ctx, p.icon(), x + 11, ry + 7, 12, hov ? Ui.WHITE : Ui.accentLight());
            Ui.text(ctx, p.name(), x + 31, ry + 5, Ui.WHITE, Ui.T_LABEL, true);
            Ui.text(ctx, p.info(), x + 31, ry + 15, Ui.DIM, Ui.T_TINY, false);
        }
        if (undo) {
            int uy = undoY();
            boolean hov = Ui.inside(mx, my, x, uy, W, UNDO);
            ctx.fill(x + 9, uy - 2, x + W - 9, uy - 1, Ui.HAIRLINE);
            if (hov) Ui.rect(ctx, x + PAD, uy, x + W - PAD, uy + UNDO, Ui.R_CARD, Ui.SURFACE_HOVER);
            Ui.text(ctx, "Undo last preset", x + 31, Ui.centerY(uy, UNDO, Ui.T_LABEL), hov ? Ui.WHITE : Ui.MUTED, Ui.T_LABEL, false);
        }
        Draw.pop(ctx);
    }

    private int undoY() { return y + h - PAD - UNDO; }

    @Override public boolean contains(double mx, double my) { return Ui.inside(mx, my, x, y, W, h); }

    @Override
    public void mouseClicked(double mx, double my, int button) {
        if (button != 0) return;
        if (undo && my >= undoY()) {
            Presets.undo();
            done = true;
            return;
        }
        int i = (int) Math.floor((my - y - PAD - 15) / ROW);
        if (i < 0 || i >= Presets.ALL.size()) return;
        Presets.apply(Presets.ALL.get(i));
        done = true;
    }

    @Override public boolean isDone() { return done; }
}
