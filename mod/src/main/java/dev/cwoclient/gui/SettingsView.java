package dev.cwoclient.gui;

import dev.cwoclient.util.Mc;
import dev.cwoclient.CwoClient;
import dev.cwoclient.gui.popup.ColorPickerPopup;
import dev.cwoclient.gui.popup.DropdownPopup;
import dev.cwoclient.gui.popup.Popup;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.*;
import dev.cwoclient.util.RenderUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;

/**
 * 모듈 하나의 설정 목록을 그리는 부품 (모듈 메뉴와 HUD 편집기에서 같이 씀).
 * draw=false 로 부르면 높이만 계산합니다.
 *
 * 줄마다: 이름(왼쪽) + 조작(오른쪽). 기본값에서 바뀐 설정은 이름 왼쪽에 보라 점,
 * 오른쪽 클릭하면 그 설정만 기본값으로 돌아갑니다.
 */
public final class SettingsView {
    public interface Host {
        Hits hits();
        void openPopup(Popup popup);
        KeySetting listening();
        void listen(KeySetting key);
        void openHudEditor();
        int screenW();
        int screenH();
        /** 마우스가 오래 머문 설정의 설명 */
        void hoverInfo(String key, String title, String body);
    }

    private static final int PAD = 7, GAP = 2;
    private static final Set<String> styleOpen = new HashSet<>();

    private SettingsView() {}

    /** @return 끝 y */
    public static int render(GuiGraphics ctx, Host host, Module mod, int x, int y, int w, int mx, int my, boolean draw) {
        int ix = x + PAD, iw = w - PAD * 2;
        y += 5;
        List<Setting<?>> normal = new ArrayList<>(), style = new ArrayList<>();
        for (Setting<?> s : mod.getSettings()) if (s.isVisible()) (s.isStyle() ? style : normal).add(s);
        for (Setting<?> s : normal) y = row(ctx, host, mod, s, ix, y, iw, mx, my, draw) + GAP;

        if (!style.isEmpty()) {
            boolean open = styleOpen.contains(mod.getId());
            y += 2;
            if (draw) {
                boolean hov = host.hits().visible(mx, my) && Ui.inside(mx, my, ix - 3, y, iw + 6, 13);
                if (hov) Ui.rect(ctx, ix - 3, y, ix + iw + 3, y + 13, Ui.R_CONTROL, Ui.SURFACE);
                float p = Anim.to("style:" + mod.getId(), open ? 1 : 0, 18);
                Ui.icon(ctx, "chev", ix, y + 2, 9, RenderUtil.withAlpha(Ui.accentLight(), Math.round((1 - p) * 255)));
                Ui.icon(ctx, "chevdown", ix, y + 2, 9, RenderUtil.withAlpha(Ui.accentLight(), Math.round(p * 255)));
                Ui.text(ctx, "Style", ix + 12, Ui.centerY(y, 13, Ui.T_LABEL), Ui.accentLight(), Ui.T_LABEL, true);
                Ui.textRight(ctx, String.valueOf(style.size()), ix + iw, Ui.centerY(y, 13, Ui.T_TINY), Ui.DIM, Ui.T_TINY, false);
                host.hits().add(ix - 3, y, ix + iw + 3, y + 13, b -> { if (!styleOpen.remove(mod.getId())) styleOpen.add(mod.getId()); });
            }
            y += 15;
            if (open) for (Setting<?> s : style) y = row(ctx, host, mod, s, ix, y, iw, mx, my, draw) + GAP;
        }

        // 아래 버튼
        y += 3;
        int bh = 15;
        if (draw) {
            if (mod instanceof HudModule hud) {
                int bw = (iw - 4) / 2;
                button(ctx, host, ix, y, bw, bh, "reset", "Reset", false, mx, my, () -> {
                    mod.resetSettings();
                    hud.resetPosition();
                });
                button(ctx, host, ix + bw + 4, y, iw - bw - 4, bh, "move", "Move", true, mx, my, host::openHudEditor);
            } else {
                button(ctx, host, ix, y, iw, bh, "reset", "Reset to Defaults", false, mx, my, mod::resetSettings);
            }
        }
        y += bh + 6;
        return y;
    }

    private static void button(GuiGraphics ctx, Host host, int x, int y, int w, int h, String icon, String label,
                               boolean primary, int mx, int my, Runnable action) {
        boolean hov = host.hits().visible(mx, my) && Ui.inside(mx, my, x, y, w, h);
        int bg = primary ? (hov ? Ui.accent() : Ui.accentAlpha(0xC0)) : (hov ? 0x24FFFFFF : 0x14FFFFFF);
        Ui.pill(ctx, x, y, w, h, bg, icon, label, Ui.WHITE);
        host.hits().add(x, y, x + w, y + h, b -> { if (b == 0) action.run(); });
    }

    /** 오른쪽 조작 부품이 차지하는 너비 */
    private static int controlWidth(Host host, Setting<?> s) {
        if (s instanceof BoolSetting) return 18;
        if (s instanceof NumberSetting n) return Math.round(Ui.width(n.display(), Ui.T_SMALL, true));
        if (s instanceof ModeSetting m) return Math.round(Ui.width(m.display(), Ui.T_SMALL, true)) + 20;
        if (s instanceof KeySetting k) return Math.max(18, Math.round(Ui.width(keyLabel(host, k), Ui.T_SMALL, true)) + 10);
        return 20;
    }

    private static String keyLabel(Host host, KeySetting k) {
        return host.listening() == k ? "Press a key…" : k.display();
    }

    /** 설정 한 줄. 이름이 길면 자르지 않고 두 줄로 나누거나 조작 부품을 아래 줄로 내림. 반환: 줄 끝 y */
    private static int row(GuiGraphics ctx, Host host, Module mod, Setting<?> s, int x, int y, int w, int mx, int my, boolean draw) {
        final float ls = Ui.T_LABEL;
        if (s.getSection() != null) {
            if (draw) Ui.text(ctx, s.getSection(), x, y + 4, Ui.accentLight(), Ui.T_SMALL, true);
            y += 15;
        }
        int cw = controlWidth(host, s);
        boolean wide = s instanceof ModeSetting || s instanceof KeySetting;
        boolean below = wide && Ui.width(s.getName(), ls, false) > w - cw - 6; // 조작 부품을 아래 줄로
        List<String> label = below ? List.of(s.getName()) : Ui.wrap(s.getName(), w - cw - 6, ls);
        int extra = (label.size() - 1) * 8;
        int h = below ? 27 : (s instanceof NumberSetting ? 21 : wide ? 15 : 14) + extra;
        if (!draw) return y + h;

        Hits hits = host.hits();
        String key = mod.getId() + ":" + s.getId();
        boolean rowHover = hits.visible(mx, my) && Ui.inside(mx, my, x - 4, y, w + 8, h);
        if (rowHover) {
            Ui.rect(ctx, x - 4, y, x + w + 4, y + h, Ui.R_CONTROL, 0x0AFFFFFF);
            if (s.getDescription() != null) host.hoverInfo("set:" + key, s.getName(), s.getDescription());
        }
        boolean topLabel = below || s instanceof NumberSetting;
        float ly = topLabel ? y + 2 : Ui.centerY(y, h - extra, ls);
        if (!s.isDefault()) Ui.circle(ctx, x - 5.5f, ly + 2f, 3, Ui.accentLight());
        for (int i = 0; i < label.size(); i++) {
            Ui.text(ctx, Ui.trim(label.get(i), w - (below ? 0 : cw + 2), ls, false), x, ly + i * 8, rowHover ? Ui.TEXT : Ui.MUTED, ls, false);
        }
        final int rowY = y, rowH = h;

        if (s instanceof BoolSetting b) {
            float t = Anim.to("sw:" + key, b.isOn() ? 1 : 0, 18);
            Ui.toggle(ctx, x + w - 18, y + (h - 10) / 2, t, rowHover);
            hits.add(x - 4, y, x + w + 4, y + h, btn -> { if (btn == 0) b.toggle(); else s.reset(); });
        } else if (s instanceof NumberSetting n) {
            Ui.textRight(ctx, n.display(), x + w, y + 2.5f, rowHover ? Ui.WHITE : Ui.MUTED, Ui.T_SMALL, true);
            float t = Anim.to("sl:" + key, n.progress(), 30);
            int sy = y + 14 + extra;
            Ui.slider(ctx, x + 1, sy, w - 2, t, rowHover && my >= sy - 5);
            final int sx = x + 1, sw = w - 2;
            // 위쪽(이름 칸)은 오른쪽 클릭 = 기본값, 아래쪽(막대)은 끌어서 조절
            hits.add(x - 4, y, x + w + 4, y + h, btn -> { if (btn == 1) s.reset(); });
            hits.add(x - 4, sy - 5, x + w + 4, y + h, btn -> { if (btn == 1) s.reset(); },
                    (dmx, dmy) -> n.set(n.getMin() + Math.max(0, Math.min(1, (dmx - sx) / sw)) * (n.getMax() - n.getMin())), null);
        } else if (s instanceof ModeSetting mode) {
            int pw = below ? w : cw;
            int px = x + w - pw, py = below ? y + 12 : y + (h - 13) / 2;
            boolean hov = rowHover && my >= py;
            Ui.rect(ctx, px, py, px + pw, py + 13, Ui.R_CONTROL, hov ? 0x2BFFFFFF : 0x18FFFFFF);
            Ui.text(ctx, Ui.trim(mode.display(), pw - 18, Ui.T_SMALL, true), px + 6, Ui.centerY(py, 13, Ui.T_SMALL), Ui.TEXT, Ui.T_SMALL, true);
            Ui.icon(ctx, "chevdown", px + pw - 11, py + 3f, 7, Ui.MUTED);
            hits.add(x - 4, y, x + w + 4, y + h, btn -> {
                if (btn == 0) host.openPopup(new DropdownPopup(mode, px + pw, py, py + 13, host.screenW(), host.screenH()));
                else s.reset();
            });
        } else if (s instanceof ColorSetting c) {
            int ch = 11, cx = x + w - cw, cy = y + (h - ch) / 2;
            if ((c.get() >>> 24) < 0xFF) { // 투명도 있으면 체크무늬 위에
                Ui.rect(ctx, cx, cy, cx + cw / 2, cy + ch, 0, 0xFFFFFFFF);
                Ui.rect(ctx, cx + cw / 2, cy, cx + cw, cy + ch, 0, 0xFFB4B4B4);
            }
            Ui.rect(ctx, cx, cy, cx + cw, cy + ch, 3, c.color());
            Ui.outline(ctx, cx, cy, cx + cw, cy + ch, 3, rowHover ? 0x80FFFFFF : 0x38FFFFFF);
            if (c.isChroma()) Ui.icon(ctx, "sparkle", cx + cw / 2f - 3.5f, cy + 2f, 7, 0xCCFFFFFF);
            hits.add(x - 4, y, x + w + 4, y + h, btn -> {
                if (btn == 0) host.openPopup(new ColorPickerPopup(c, cx + cw, cy, cy + ch, host.screenW(), host.screenH()));
                else s.reset();
            });
        } else if (s instanceof KeySetting k) {
            boolean active = host.listening() == k;
            boolean conflict = k.isBound() && conflicts(mod, k);
            Ui.keycap(ctx, keyLabel(host, k), x + w, below ? y + 13 : y + (h - 12) / 2, 12, active, conflict);
            if (conflict && rowHover) host.hoverInfo("set:" + key, "Key already in use", "Another mod uses " + k.display() + " too. Both will react to it.");
            hits.add(x - 4, rowY, x + w + 4, rowY + rowH, btn -> {
                if (btn == 0) host.listen(active ? null : k);
                else s.reset();
            });
        }
        return y + h;
    }

    /** 다른 모듈이 같은 키를 쓰는지 (메뉴 키 포함) */
    public static boolean conflicts(Module self, KeySetting k) {
        if (CwoClient.menuKey() != null && Mc.matches(CwoClient.menuKey(), k.key(), 0, 0)) return true;
        for (Module m : CwoClient.modules().all()) {
            if (m == self || !m.toggleKey.isBound()) continue;
            if (m.toggleKey.key() == k.key()) return true;
        }
        return false;
    }
}
