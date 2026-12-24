package dev.cwoclient.gui.popup;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.gui.Anim;
import dev.cwoclient.gui.Ui;
import dev.cwoclient.setting.ModeSetting;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/** 선택지 목록 (ModeSetting) */
public class DropdownPopup implements Popup {
    private static final int ROW = 15, PAD = 3;

    private final ModeSetting setting;
    private final int x, y, w, h;
    private final long opened = System.currentTimeMillis();
    private boolean done;

    public DropdownPopup(ModeSetting setting, int anchorRight, int anchorTop, int anchorBottom, int screenW, int screenH) {
        this.setting = setting;
        List<String> modes = setting.getModes();
        float maxW = 0;
        for (String m : modes) maxW = Math.max(maxW, Ui.width(m, Ui.T_LABEL, true));
        this.w = Math.max(70, Math.round(maxW) + 30);
        this.h = modes.size() * ROW + PAD * 2;
        int px = Math.max(4, Math.min(anchorRight - w, screenW - w - 4));
        int py = anchorBottom + 3;
        if (py + h > screenH - 4) py = Math.max(4, anchorTop - h - 3);
        this.x = px;
        this.y = py;
    }

    @Override
    public void render(GuiGraphics ctx, int mx, int my) {
        float t = Anim.ease(Math.min(1f, (System.currentTimeMillis() - opened) / 120f));
        Draw.push(ctx);
        Draw.translate(ctx, 0, (1 - t) * -4);
        Ui.shadow(ctx, x, y, w, h, 10, 0x99);
        Ui.rect(ctx, x, y, x + w, y + h, Ui.R_CARD, Ui.popup());
        Ui.outline(ctx, x, y, x + w, y + h, Ui.R_CARD, 0x1FFFFFFF);
        List<String> modes = setting.getModes();
        for (int i = 0; i < modes.size(); i++) {
            int ry = y + PAD + i * ROW;
            boolean sel = setting.is(modes.get(i));
            boolean hov = Ui.inside(mx, my, x, ry, w, ROW);
            if (hov) Ui.rect(ctx, x + 3, ry, x + w - 3, ry + ROW, Ui.R_CONTROL, Ui.SURFACE_HOVER);
            Ui.text(ctx, modes.get(i), x + 9, Ui.centerY(ry, ROW, Ui.T_LABEL), sel ? Ui.WHITE : Ui.MUTED, Ui.T_LABEL, sel);
            if (sel) Ui.icon(ctx, "check", x + w - 16, ry + 3, 9, Ui.accentLight());
        }
        Draw.pop(ctx);
    }

    @Override
    public boolean contains(double mx, double my) {
        return Ui.inside(mx, my, x, y, w, h);
    }

    @Override
    public void mouseClicked(double mx, double my, int button) {
        int i = (int) ((my - y - PAD) / ROW);
        List<String> modes = setting.getModes();
        if (i >= 0 && i < modes.size()) setting.set(modes.get(i));
        done = true;
    }

    @Override
    public boolean isDone() {
        return done;
    }
}
