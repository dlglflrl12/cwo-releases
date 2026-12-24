package dev.cwoclient.gui;

import dev.cwoclient.util.Mc;
import com.mojang.blaze3d.platform.InputConstants;
import dev.cwoclient.CwoClient;
import dev.cwoclient.gui.popup.Popup;
import dev.cwoclient.module.HudLayout;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.setting.KeySetting;
import dev.cwoclient.util.RenderUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * HUD 편집기.
 * - 끌어서 이동: 화면 가장자리·가운데·다른 HUD의 가장자리/가운데에 착 붙음 (보라 안내선)
 * - 오른쪽 아래 손잡이를 끌거나 스크롤: 크기 · 화살표 키: 1칸 이동 (Shift: 5칸)
 * - 오른쪽 클릭: 그 HUD의 설정 창 · Widgets: 숨긴 HUD 다시 켜기
 */
public class HudEditorScreen extends CwoScreen implements SettingsView.Host {
    //#if MC >= 1.21.9
    private static final int SHIFT_MOD = InputConstants.MOD_SHIFT;
    //#else
    private static final int SHIFT_MOD = 1; // GLFW_MOD_SHIFT
    //#endif
    private static final int SNAP = 4, TB_H = 25, PANEL_W = 158;

    @Nullable private final Screen parent;
    private final Hits hits = new Hits();

    @Nullable private HudModule selected;
    @Nullable private HudModule dragging;
    @Nullable private HudModule resizing;
    private double offX, offY;
    private float resizeStartScale;
    private double resizeStartX;
    private final List<int[]> guides = new ArrayList<>(); // {세로?1:0, 위치}

    @Nullable private HudModule settingsFor;    // 오른쪽 클릭한 HUD의 설정 창
    private float settingsScroll;
    private boolean widgetsOpen;
    private float widgetsScroll;
    private int[] widgetsRect;
    @Nullable private Popup popup;
    @Nullable private KeySetting listening;
    @Nullable private Hits.Drag activeDrag;
    private String hoverKey, hoverTitle, hoverBody, lastHoverKey;
    private long hoverSince;

    public HudEditorScreen(@Nullable Screen parent) {
        super(Component.literal("Edit HUD"));
        this.parent = parent;
    }

    // ---------- Host ----------
    @Override public Hits hits() { return hits; }
    @Override public void openPopup(Popup p) { popup = p; }
    @Override public KeySetting listening() { return listening; }
    @Override public void listen(KeySetting k) { listening = k; }
    @Override public void openHudEditor() { settingsFor = null; }
    @Override public int screenW() { return width; }
    @Override public int screenH() { return height; }
    @Override public void hoverInfo(String key, String title, String body) { hoverKey = key; hoverTitle = title; hoverBody = body; }

    private List<HudModule> enabledHuds() {
        List<HudModule> out = new ArrayList<>();
        for (HudModule h : CwoClient.modules().huds()) if (h.isEnabled()) out.add(h);
        return out;
    }

    @Nullable
    private HudModule hudAt(double mx, double my) {
        List<HudModule> list = enabledHuds();
        for (int i = list.size() - 1; i >= 0; i--) {
            HudModule h = list.get(i);
            int[] r = rect(h);
            if (mx >= r[0] - 2 && mx < r[0] + r[2] + 2 && my >= r[1] - 2 && my < r[1] + r[3] + 2) return h;
        }
        return null;
    }

    private int[] rect(HudModule h) {
        return new int[]{h.getX(width), h.getY(height), Math.max(12, h.scaledWidth()), Math.max(8, h.scaledHeight())};
    }

    // =========================== 그리기 ===========================

    @Override
    protected void drawBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x2A000000);
    }

    @Override
    protected void draw(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        vanillaRender(ctx, mouseX, mouseY, delta);
        hits.clear();
        HudLayout.beginFrame(true);
        hoverKey = null;
        int accent = Ui.accent();
        boolean uiBlocks = popup != null;
        int mx = uiBlocks ? -999 : mouseX, my = uiBlocks ? -999 : mouseY;

        // 안내선
        for (int[] gl : guides) {
            if (gl[0] == 1) for (int y = 0; y < height; y += 4) ctx.fill(gl[1], y, gl[1] + 1, Math.min(height, y + 2), accent);
            else for (int x = 0; x < width; x += 4) ctx.fill(x, gl[1], Math.min(width, x + 2), gl[1] + 1, accent);
        }

        HudModule hover = dragging != null ? dragging : (overUi(mx, my) ? null : hudAt(mx, my));
        for (HudModule h : enabledHuds()) {
            h.render(ctx, true);
            int[] r = rect(h);
            int x = r[0], y = r[1], w = r[2], hh = r[3];
            boolean sel = h == selected, hov = h == hover;
            float t = Anim.to("ed:" + h.getId(), sel || hov ? 1 : 0, 20);
            if (t > 0.01f) Ui.rect(ctx, x - 2, y - 2, x + w + 2, y + hh + 2, 4, RenderUtil.withAlpha(accent, Math.round(0x22 * t)));
            Ui.outline(ctx, x - 2, y - 2, x + w + 2, y + hh + 2, 4,
                    RenderUtil.lerpColor(0x33FFFFFF, sel ? accent : Ui.accentLight(), t));
            if (sel) {
                // 이름표
                String label = h.getName() + "  " + Math.round(h.getScale() * 100) + "%";
                int lw = Math.round(Ui.width(label, Ui.T_TINY, true)) + 10;
                int ly = y - 14 >= 2 ? y - 14 : y + hh + 4;
                Ui.rect(ctx, x - 2, ly, x - 2 + lw, ly + 10, 3, accent);
                Ui.text(ctx, label, x + 3, Ui.centerY(ly, 10, Ui.T_TINY), Ui.WHITE, Ui.T_TINY, true);
                // 크기 손잡이
                int hx = x + w - 2, hy = y + hh - 2;
                Ui.circle(ctx, hx - 1, hy - 1, 8, 0x66000000);
                Ui.circle(ctx, hx - 0.5f, hy - 0.5f, 7, Ui.WHITE);
                Ui.circle(ctx, hx + 1, hy + 1, 4, accent);
            }
        }

        Draw.raise(ctx);
        drawToolbar(ctx, mx, my);
        widgetsRect = null;
        if (widgetsOpen) drawWidgets(ctx, mx, my);
        if (settingsFor != null) drawSettings(ctx, mx, my);

        if (!java.util.Objects.equals(hoverKey, lastHoverKey)) {
            lastHoverKey = hoverKey;
            hoverSince = System.currentTimeMillis();
        }
        if (hoverKey != null && popup == null && System.currentTimeMillis() - hoverSince > 280) {
            Ui.tooltip(ctx, hoverTitle, hoverBody, mouseX, mouseY, width, height);
        }
        if (popup != null) {
            Draw.raise(ctx);
            popup.render(ctx, mouseX, mouseY);
            Draw.lower(ctx);
        }
        Draw.lower(ctx);
    }

    /** 도구 막대는 조준점 조금 위 — HUD가 모이는 화면 가장자리를 가리지 않게 */
    private int tbY() { return Math.max(32, Math.round(height * 0.38f)); }
    private int tbX, tbW;

    private void drawToolbar(GuiGraphics ctx, int mx, int my) {
        String hint = selected == null ? "Drag to move  ·  Right-click for settings" : "Arrows to nudge  ·  Scroll or drag corner to resize";
        int btnW = 56, gap = 4;
        tbW = Math.round(26 + Ui.width("Edit HUD", Ui.T_BODY, true) + 14) + btnW * 3 + gap * 2 + 4;
        tbX = (width - tbW) / 2;
        int y = tbY();
        Ui.shadow(ctx, tbX, y, tbW, TB_H, 12, 0xB0);
        Ui.rect(ctx, tbX, y, tbX + tbW, y + TB_H, TB_H / 2, Ui.popup());
        Ui.outline(ctx, tbX, y, tbX + tbW, y + TB_H, TB_H / 2, 0x1AFFFFFF);
        Ui.icon(ctx, "edit", tbX + 11, y + 7, 10, Ui.accentLight());
        Ui.text(ctx, "Edit HUD", tbX + 26, Ui.centerY(y, TB_H, Ui.T_BODY), Ui.WHITE, Ui.T_BODY, true);
        if (!widgetsOpen) { // 안내는 막대 아래 작은 글자로 → 막대가 좁아져서 양쪽 HUD를 안 가림
            int hw = Math.round(Ui.width(hint, Ui.T_TINY, false)) + 14, hy = y + TB_H + 5;
            Ui.rect(ctx, (width - hw) / 2, hy, (width + hw) / 2, hy + 12, 6, 0xA6121119);
            Ui.textCenter(ctx, hint, width / 2f, Ui.centerY(hy, 12, Ui.T_TINY), 0xD9FFFFFF, Ui.T_TINY, false);
        }

        int bx = tbX + tbW - 4 - btnW * 3 - gap * 2, by = y + 4, bh = TB_H - 8;
        toolbarButton(ctx, bx, by, btnW, bh, "layers", "Widgets", widgetsOpen, false, mx, my, () -> widgetsOpen = !widgetsOpen);
        toolbarButton(ctx, bx + btnW + gap, by, btnW, bh, "reset", "Reset", false, false, mx, my, () -> {
            for (HudModule h : enabledHuds()) h.resetPosition();
        });
        toolbarButton(ctx, bx + (btnW + gap) * 2, by, btnW, bh, "check", "Done", false, true, mx, my, this::onClose);
    }

    private void toolbarButton(GuiGraphics ctx, int x, int y, int w, int h, String icon, String label, boolean active,
                               boolean primary, int mx, int my, Runnable action) {
        boolean hov = Ui.inside(mx, my, x, y, w, h);
        int bg = primary ? (hov ? Ui.accentLight() : Ui.accent()) : (active ? Ui.accentAlpha(0x55) : (hov ? 0x26FFFFFF : 0x12FFFFFF));
        Ui.pill(ctx, x, y, w, h, bg, icon, label, Ui.WHITE);
        hits.add(x, y, x + w, y + h, b -> { if (b == 0) action.run(); });
    }

    /** 모든 HUD 목록 (숨긴 것 다시 켜기) */
    private void drawWidgets(GuiGraphics ctx, int mx, int my) {
        List<HudModule> all = CwoClient.modules().huds();
        int rowH = 16, w = 160, h = 26 + all.size() * rowH + 6;
        int x = Math.min(tbX + tbW - w, width - w - 6), y = tbY() + TB_H + 6;
        h = Math.min(h, height - y - 8);
        Ui.shadow(ctx, x, y, w, h, 12, 0xB0);
        Ui.rect(ctx, x, y, x + w, y + h, Ui.R_PANEL, Ui.popup());
        Ui.outline(ctx, x, y, x + w, y + h, Ui.R_PANEL, 0x1AFFFFFF);
        Ui.text(ctx, "Widgets", x + 9, Ui.centerY(y + 2, 18, Ui.T_LABEL), Ui.WHITE, Ui.T_LABEL, true);
        Ui.textRight(ctx, enabledHuds().size() + " shown", x + w - 9, Ui.centerY(y + 2, 18, Ui.T_TINY), Ui.DIM, Ui.T_TINY, false);
        Draw.clip(ctx, x, y + 22, x + w, y + h - 3);
        hits.pushClip(x, y + 22, x + w, y + h - 3);
        hits.tag(x, y, x + w, y + h, "panel");
        widgetsRect = new int[]{x, y, w, h};
        float maxScroll = Math.max(0, all.size() * rowH - (h - 28));
        widgetsScroll = Math.max(0, Math.min(widgetsScroll, maxScroll));
        float sc = Anim.to("wdscroll", widgetsScroll, 22);
        int ry = y + 23 - Math.round(sc);
        for (HudModule m : all) {
            boolean hov = hits.visible(mx, my) && Ui.inside(mx, my, x + 4, ry, w - 8, rowH);
            if (hov) Ui.rect(ctx, x + 4, ry, x + w - 4, ry + rowH, Ui.R_CONTROL, Ui.SURFACE_HOVER);
            Ui.icon(ctx, m.getIcon(), x + 10, ry + 3, 10, m.isEnabled() ? Ui.accentLight() : 0x66FFFFFF);
            Ui.text(ctx, m.getName(), x + 25, Ui.centerY(ry, rowH, Ui.T_LABEL), m.isEnabled() ? Ui.WHITE : Ui.MUTED, Ui.T_LABEL, false);
            Ui.toggle(ctx, x + w - 26, ry + 3, Anim.to("wd:" + m.getId(), m.isEnabled() ? 1 : 0, 18), hov);
            if (m.isBlocked()) Ui.icon(ctx, "alert", x + w - 38, ry + 4, 9, 0xFFFBBF24); // 하이픽셀이라 꺼 둔 모드
            hits.add(x + 4, ry, x + w - 4, ry + rowH, b -> { if (b == 0) m.toggle(); });
            ry += rowH;
        }
        hits.popClip();
        Draw.unclip(ctx);
        if (maxScroll > 0) { // 스크롤 막대
            int track = h - 28, bar = Math.max(14, track * track / (all.size() * rowH));
            int by = y + 23 + Math.round((track - bar) * (sc / maxScroll));
            Ui.rect(ctx, x + w - 4, by, x + w - 2, by + bar, 1, 0x40FFFFFF);
        }
    }

    /** 오른쪽 클릭한 HUD의 설정 창 (HUD 옆에 붙어서 뜸) */
    private void drawSettings(GuiGraphics ctx, int mx, int my) {
        HudModule m = settingsFor;
        int[] r = rect(m);
        int full = SettingsView.render(ctx, this, m, 0, 0, PANEL_W, mx, my, false);
        int x = r[0] + r[2] + 10;
        if (x + PANEL_W > width - 6) x = r[0] - PANEL_W - 10;
        x = Math.max(6, Math.min(x, width - PANEL_W - 6));
        int minY = 8;
        int h = Math.min(full + 26, height - minY - 8);
        int y = Math.max(minY, Math.min(r[1], height - h - 8));

        Ui.shadow(ctx, x, y, PANEL_W, h, 14, 0xC0);
        Ui.rect(ctx, x, y, x + PANEL_W, y + h, Ui.R_PANEL, Ui.popup());
        Ui.outline(ctx, x, y, x + PANEL_W, y + h, Ui.R_PANEL, 0x1FFFFFFF);
        Ui.icon(ctx, m.getIcon(), x + 9, y + 7, 10, Ui.accentLight());
        Ui.text(ctx, m.getName(), x + 24, Ui.centerY(y + 2, 20, Ui.T_BODY), Ui.WHITE, Ui.T_BODY, true);
        boolean closeHov = Ui.inside(mx, my, x + PANEL_W - 20, y + 5, 14, 14);
        if (closeHov) Ui.rect(ctx, x + PANEL_W - 20, y + 5, x + PANEL_W - 6, y + 19, Ui.R_CONTROL, 0x1FFFFFFF);
        Ui.icon(ctx, "close", x + PANEL_W - 18, y + 7, 10, closeHov ? Ui.WHITE : Ui.DIM);
        hits.tag(x, y, x + PANEL_W, y + h, "panel");
        hits.add(x + PANEL_W - 20, y + 5, x + PANEL_W - 6, y + 19, b -> settingsFor = null);
        ctx.fill(x + 8, y + 23, x + PANEL_W - 8, y + 24, Ui.HAIRLINE);

        float maxScroll = Math.max(0, full - (h - 26));
        settingsScroll = Math.max(0, Math.min(settingsScroll, maxScroll));
        float sc = Anim.to("edscroll", settingsScroll, 22);
        Draw.clip(ctx, x, y + 24, x + PANEL_W, y + h - 2);
        hits.pushClip(x, y + 24, x + PANEL_W, y + h - 2);
        SettingsView.render(ctx, this, m, x, y + 22 - Math.round(sc), PANEL_W, mx, my, true);
        hits.popClip();
        Draw.unclip(ctx);
    }

    private boolean overUi(double mx, double my) {
        Hits.Hit h = hits.find(mx, my);
        return h != null || (my >= tbY() && my < tbY() + TB_H && mx >= tbX && mx < tbX + tbW);
    }

    // =========================== 입력 ===========================

    @Override
    protected boolean onClick(double mouseX, double mouseY, int button) {
        if (popup != null) {
            if (popup.contains(mouseX, mouseY)) popup.mouseClicked(mouseX, mouseY, button);
            else popup = null;
            if (popup != null && popup.isDone()) popup = null;
            return true;
        }
        if (listening != null) listening = null;
        Hits.Hit hit = hits.find(mouseX, mouseY);
        if (hit != null) {
            if (hit.drag() != null && button == 0) {
                activeDrag = hit.drag();
                activeDrag.on(mouseX, mouseY);
            } else if (hit.click() != null) {
                hit.click().on(button);
            }
            return true;
        }
        // 선택된 HUD의 크기 손잡이
        if (selected != null && button == 0) {
            int[] r = rect(selected);
            if (Ui.inside(mouseX, mouseY, r[0] + r[2] - 5, r[1] + r[3] - 5, 10, 10)) {
                resizing = selected;
                resizeStartScale = selected.getScale();
                resizeStartX = mouseX;
                return true;
            }
        }
        HudModule h = hudAt(mouseX, mouseY);
        if (h == null) {
            selected = null;
            widgetsOpen = false;
            settingsFor = null;
            return false;
        }
        selected = h;
        if (button == 0) {
            dragging = h;
            HudLayout.freeze(true); // 끄는 동안 나머지 HUD는 제자리에
            offX = mouseX - h.getX(width);
            offY = mouseY - h.getY(height);
        } else if (button == 1) {
            settingsFor = settingsFor == h ? null : h;
            settingsScroll = 0;
        }
        return true;
    }

    @Override
    protected boolean onDrag(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (popup != null) {
            popup.mouseDragged(mouseX, mouseY);
            return true;
        }
        if (activeDrag != null) {
            activeDrag.on(mouseX, mouseY);
            return true;
        }
        if (resizing != null) {
            int[] r = rect(resizing);
            float base = Math.max(10, r[2] / resizing.getScale());
            resizing.setScale(resizeStartScale + (float) ((mouseX - resizeStartX) / base));
            return true;
        }
        if (dragging == null) return false;
        int w = dragging.scaledWidth(), h = dragging.scaledHeight();
        double nx = mouseX - offX, ny = mouseY - offY;

        // 붙을 후보: 화면 가장자리·가운데 + 다른 HUD의 가장자리·가운데
        guides.clear();
        List<int[]> xs = new ArrayList<>(), ys = new ArrayList<>();
        int m = HudModule.margin();
        xs.add(new int[]{m, 0});
        xs.add(new int[]{width - m, 2});
        xs.add(new int[]{width / 2, 1});
        ys.add(new int[]{m, 0});
        ys.add(new int[]{height - m, 2});
        ys.add(new int[]{height / 2, 1});
        for (HudModule o : enabledHuds()) {
            if (o == dragging) continue;
            int[] r = rect(o);
            xs.add(new int[]{r[0], 3});
            xs.add(new int[]{r[0] + r[2], 3});
            xs.add(new int[]{r[0] + r[2] / 2, 1});
            ys.add(new int[]{r[1], 3});
            ys.add(new int[]{r[1] + r[3], 3});
            ys.add(new int[]{r[1] + r[3] / 2, 1});
        }
        nx = snap(nx, w, xs, true);
        ny = snap(ny, h, ys, false);
        dragging.setPosition((int) Math.round(nx), (int) Math.round(ny), width, height);
        return true;
    }

    /**
     * 내 왼쪽/가운데/오른쪽(위/가운데/아래)이 후보선에 가까우면 붙이기.
     * 후보 종류: 0=왼쪽(위) 가장자리, 1=가운데선, 2=오른쪽(아래) 가장자리, 3=다른 HUD 선(어느 변이든)
     */
    private double snap(double pos, int size, List<int[]> lines, boolean vertical) {
        double best = Double.MAX_VALUE, result = pos;
        int guide = -1;
        for (int[] l : lines) {
            int[][] tries = switch (l[1]) {
                case 0 -> new int[][]{{l[0], 0}};
                case 2 -> new int[][]{{l[0] - size, 0}};
                case 1 -> new int[][]{{l[0] - size / 2, 1}, {l[0], 0}, {l[0] - size, 0}};
                default -> new int[][]{{l[0], 0}, {l[0] - size, 0}, {l[0] + 2, 0}, {l[0] - size - 2, 0}};
            };
            for (int[] t : tries) {
                double d = Math.abs(pos - t[0]);
                if (d < SNAP && d < best) {
                    best = d;
                    result = t[0];
                    guide = l[1] == 0 || l[1] == 2 ? -1 : l[0];
                }
            }
        }
        if (guide >= 0) guides.add(new int[]{vertical ? 1 : 0, guide});
        return result;
    }

    @Override
    protected boolean onRelease(double mouseX, double mouseY, int button) {
        if (popup != null) popup.mouseReleased();
        dragging = null;
        HudLayout.freeze(false);
        resizing = null;
        activeDrag = null;
        guides.clear();
        return false;
    }

    @Override
    protected boolean onScroll(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (widgetsRect != null && Ui.inside(mouseX, mouseY, widgetsRect[0], widgetsRect[1], widgetsRect[2], widgetsRect[3])) {
            widgetsScroll -= (float) verticalAmount * 20f;
            return true;
        }
        Hits.Hit hit = hits.find(mouseX, mouseY);
        if (hit != null && settingsFor != null) {
            settingsScroll -= (float) verticalAmount * 20f;
            return true;
        }
        HudModule h = hudAt(mouseX, mouseY);
        if (h != null) {
            h.setScale(h.getScale() + (float) verticalAmount * 0.05f);
            selected = h;
            return true;
        }
        return false;
    }

    @Override
    protected boolean onKey(int keyCode, int scanCode, int modifiers) {
        if (listening != null) {
            if (keyCode == InputConstants.KEY_BACKSPACE || keyCode == InputConstants.KEY_DELETE) listening.set(KeySetting.NONE);
            else if (keyCode != InputConstants.KEY_ESCAPE) listening.set(keyCode);
            listening = null;
            return true;
        }
        if (keyCode == InputConstants.KEY_ESCAPE && (popup != null || settingsFor != null || widgetsOpen)) {
            if (popup != null) popup = null;
            else if (settingsFor != null) settingsFor = null;
            else widgetsOpen = false;
            return true;
        }
        if (selected != null) {
            int step = (modifiers & SHIFT_MOD) != 0 ? 5 : 1;
            int dx = 0, dy = 0;
            switch (keyCode) {
                case InputConstants.KEY_LEFT -> dx = -step;
                case InputConstants.KEY_RIGHT -> dx = step;
                case InputConstants.KEY_UP -> dy = -step;
                case InputConstants.KEY_DOWN -> dy = step;
                case InputConstants.KEY_R -> {
                    selected.resetPosition();
                    return true;
                }
                case InputConstants.KEY_DELETE -> {
                    selected.setEnabled(false);
                    selected = null;
                    return true;
                }
                default -> {}
            }
            if (dx != 0 || dy != 0) {
                selected.setPosition(selected.getX(width) + dx, selected.getY(height) + dy, width, height);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        HudLayout.freeze(false);
        CwoClient.saveConfig();
        Mc.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** 검사 도구용: 선택 상태를 바깥에서 정하기 */
    public void select(HudModule h, boolean openSettings) {
        selected = h;
        settingsFor = openSettings ? h : null;
    }
}
