package dev.cwoclient.gui;

import dev.cwoclient.util.Mc;
import com.mojang.blaze3d.platform.InputConstants;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.cwoclient.CwoClient;
import dev.cwoclient.gui.popup.Popup;
import dev.cwoclient.gui.popup.PresetsPopup;
import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.module.impl.ClientSettings;
import dev.cwoclient.setting.KeySetting;
import dev.cwoclient.util.FontUtil;
import dev.cwoclient.util.RenderUtil;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Cwo 모듈 메뉴: 카테고리마다 떠 있는 컬럼.
 * - 모듈 왼쪽 클릭: 켜기/끄기 · 오른쪽 클릭(또는 ›): 설정 펼치기
 * - 컬럼 머리를 끌어서 옮기기 · 머리 오른쪽 클릭: 접기
 * - 그냥 타자를 치면 아래 검색창에 입력
 */
public class ClickGuiScreen extends CwoScreen implements SettingsView.Host {
    private static final int HEADER = 23, ROW = 18, GAP = 10, TOP = 16;
    private static final Category[] ORDER = {Category.HUD, Category.VISUAL, Category.PVP, Category.UTILITY, Category.CLIENT};
    private static final Map<Category, String> ICONS = Map.of(
            Category.HUD, "layers", Category.VISUAL, "eye", Category.PVP, "sword", Category.UTILITY, "sparkle", Category.CLIENT, "gear");

    // 화면을 닫았다 열어도 유지되는 상태
    private static final Map<Category, int[]> positions = new EnumMap<>(Category.class);
    private static final Map<Category, Float> scrolls = new EnumMap<>(Category.class);
    private static final Set<Category> collapsed = EnumSet.noneOf(Category.class);
    private static final Set<String> expanded = new HashSet<>();

    @Nullable private final Screen parent;
    private final Hits hits = new Hits();
    private final Map<Category, int[]> columnRects = new EnumMap<>(Category.class);
    private String query = "";
    private long openedAt;
    @Nullable private Popup popup;
    @Nullable private KeySetting listening;
    @Nullable private Hits.Drag activeDrag;
    @Nullable private Category draggingColumn;
    private int dragOffX, dragOffY;

    // 툴팁 (오래 머문 곳)
    private String hoverKey, hoverTitle, hoverBody;
    private String lastHoverKey;
    private long hoverSince;

    public ClickGuiScreen(@Nullable Screen parent) {
        super(Component.literal("Cwo"));
        this.parent = parent;
    }

    /** 컬럼 최소 너비. 화면이 좁으면 메뉴 전체를 살짝 줄여서 모든 컬럼이 이 너비로 한 줄에 들어가게 */
    private static final int COL_MIN = 118;
    private float k = 1f;

    @Override
    protected void init() {
        int need = COL_MIN * ORDER.length + GAP * (ORDER.length - 1) + 16;
        k = Math.min(1f, width / (float) need);
        if (k < 1f) { // 이 화면 안에서는 "가상 크기"로 그리고 입력도 같은 비율로 바꿔 받음
            width = Math.round(width / k);
            height = Math.round(height / k);
        }
        openedAt = System.currentTimeMillis();
        Anim.reset("col:");
        int cw = colWidth();
        int total = cw * ORDER.length + GAP * (ORDER.length - 1);
        int x0 = Math.max(4, (width - total) / 2);
        for (int i = 0; i < ORDER.length; i++) {
            if (!positions.containsKey(ORDER[i]) || !rememberLayout()) {
                positions.put(ORDER[i], new int[]{x0 + i * (cw + GAP), TOP});
            }
        }
    }

    private int colWidth() {
        return Math.max(COL_MIN, Math.min(140, (width - 16 - GAP * (ORDER.length - 1)) / ORDER.length));
    }

    private static boolean rememberLayout() {
        return CwoClient.modules() == null || CwoClient.modules().get(ClientSettings.class).rememberLayout.isOn();
    }

    // ---------- Host ----------
    @Override public Hits hits() { return hits; }
    @Override public void openPopup(Popup p) { popup = p; }
    @Override public KeySetting listening() { return listening; }
    @Override public void listen(KeySetting k) { listening = k; }
    @Override public int screenW() { return width; }
    @Override public int screenH() { return height; }

    @Override
    public void openHudEditor() {
        if (minecraft.level == null) return;
        CwoClient.saveConfig();
        Mc.setScreen(new HudEditorScreen(this));
    }

    @Override
    public void hoverInfo(String key, String title, String body) {
        hoverKey = key;
        hoverTitle = title;
        hoverBody = body;
        hoverAnchor = null;
    }

    /** 모듈 줄 설명은 커서 밑이 아니라 컬럼 옆에 붙여서 (글자를 가리지 않게) */
    private void hoverInfoAt(String key, String title, String body, int ax, int ay, int leftEdge) {
        hoverInfo(key, title, body);
        hoverAnchor = new int[]{ax, ay, leftEdge};
    }

    private int[] hoverAnchor;

    // =========================== 그리기 ===========================

    @Override
    protected void drawBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) { vanillaBackground(ctx, mouseX, mouseY, delta); return; }
        switch (Ui.menuBackground()) {
            case "Blur" -> vanillaBackground(ctx, mouseX, mouseY, delta);
            case "Dim" -> ctx.fill(0, 0, width, height, 0x70000000);
            default -> { } // None: 게임 화면 그대로
        }
    }

    @Override
    protected void draw(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        if (k == 1f) { renderScaled(ctx, mouseX, mouseY, delta); return; }
        Draw.push(ctx);
        Draw.scale(ctx, k, k);
        float old = FontUtil.context(k);
        renderScaled(ctx, Math.round(mouseX / k), Math.round(mouseY / k), delta);
        FontUtil.context(old);
        Draw.pop(ctx);
    }

    private void renderScaled(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        vanillaRender(ctx, mouseX, mouseY, delta);
        hits.clear();
        columnRects.clear();
        hoverKey = null;
        // 팝업이 열려 있으면 아래 부품은 마우스에 반응하지 않게
        int mx = popup != null ? -999 : mouseX, my = popup != null ? -999 : mouseY;

        boolean anyVisible = false;
        for (int i = 0; i < ORDER.length; i++) {
            float t = Anim.ease(Math.min(1f, Math.max(0f, (System.currentTimeMillis() - openedAt - i * 35L) / 230f)));
            if (!Ui.animations()) t = 1f;
            Draw.push(ctx);
            Draw.translate(ctx, 0, (1f - t) * 10f);
            anyVisible |= drawColumn(ctx, ORDER[i], mx, my);
            Draw.pop(ctx);
        }
        if (!anyVisible) drawEmpty(ctx);
        drawDock(ctx, mx, my);

        // 툴팁 (잠깐 머물면)
        Draw.raise(ctx);
        if (!Objects.equals(hoverKey, lastHoverKey)) {
            lastHoverKey = hoverKey;
            hoverSince = System.currentTimeMillis();
        }
        if (hoverKey != null && popup == null && draggingColumn == null && activeDrag == null
                && System.currentTimeMillis() - hoverSince > 280) {
            if (hoverAnchor != null) Ui.tooltipAt(ctx, hoverTitle, hoverBody, hoverAnchor[0], hoverAnchor[1], hoverAnchor[2], width, height);
            else Ui.tooltip(ctx, hoverTitle, hoverBody, mouseX, mouseY, width, height);
        }
        if (popup != null) popup.render(ctx, mouseX, mouseY);
        Draw.lower(ctx);
    }

    private List<Module> modulesIn(Category c) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        List<Module> out = new ArrayList<>();
        for (Module mod : CwoClient.modules().all()) {
            if (mod.getCategory() != c || !mod.isToggleable()) continue;
            if (!q.isEmpty() && !mod.getName().toLowerCase(Locale.ROOT).contains(q)
                    && !mod.getDescription().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(mod);
        }
        return out;
    }

    /** @return 이 컬럼을 그렸는지 */
    private boolean drawColumn(GuiGraphics ctx, Category c, int mx, int my) {
        int[] pos = positions.get(c);
        int w = colWidth();
        int x = Math.max(2, Math.min(pos[0], width - w - 2));
        int y = Math.max(2, Math.min(pos[1], height - HEADER - 40));
        boolean isClient = c == Category.CLIENT;
        List<Module> mods = modulesIn(c);
        if (!query.isEmpty() && (isClient || mods.isEmpty())) return false;
        boolean folded = collapsed.contains(c);

        // 1) 높이 재기
        int contentH = folded ? 0 : layout(ctx, c, mods, x, 0, w, mx, my, false) + 4;
        int maxBody = Math.max(40, height - y - HEADER - 52);
        int bodyH = Math.min(contentH, maxBody);
        float maxScroll = Math.max(0, contentH - bodyH);
        float target = Math.max(0, Math.min(scrolls.getOrDefault(c, 0f), maxScroll));
        scrolls.put(c, target);
        float scroll = Anim.to("scroll:" + c, target, 22);
        int totalH = HEADER + bodyH;

        // 2) 패널
        Ui.shadow(ctx, x, y, w, totalH, 14, 0xB0);
        // 머리는 차분한 색, 보라는 "켜진 것"에만 → 무엇이 켜져 있는지 한눈에 보임
        Ui.rect(ctx, x, y, x + w, y + totalH, Ui.R_PANEL, Ui.panel());
        if (folded) Ui.rect(ctx, x, y, x + w, y + HEADER, Ui.R_PANEL, 0x12FFFFFF);
        else Ui.rectTop(ctx, x, y, x + w, y + HEADER, Ui.R_PANEL, 0x12FFFFFF);
        if (!folded) ctx.fill(x, y + HEADER - 1, x + w, y + HEADER, 0x14FFFFFF);
        Ui.outline(ctx, x, y, x + w, y + totalH, Ui.R_PANEL, 0x1AFFFFFF);

        // 머리: 아이콘 + 이름 + 켜진 개수
        Ui.icon(ctx, ICONS.get(c), x + 9, y + 6, 11, Ui.accentLight());
        Ui.text(ctx, c.displayName, x + 25, Ui.centerY(y, HEADER, Ui.T_BODY), Ui.WHITE, Ui.T_BODY, true);
        if (!isClient) {
            int on = 0;
            for (Module mod : mods) if (mod.isEnabled()) on++;
            Ui.textRight(ctx, on + " on", x + w - 10, Ui.centerY(y, HEADER, Ui.T_SMALL), on > 0 ? Ui.accentLight() : Ui.DIM, Ui.T_SMALL, true);
        }
        hits.tag(x, y, x + w, y + HEADER, c);
        columnRects.put(c, new int[]{x, y, w, totalH});
        if (folded) return true;

        // 3) 내용 (스크롤 + 잘라내기)
        int clipTop = y + HEADER, clipBottom = y + totalH - 1;
        Draw.clip(ctx, x, clipTop, x + w, clipBottom);
        hits.pushClip(x, clipTop, x + w, clipBottom);
        layout(ctx, c, mods, x, y + HEADER + 3 - Math.round(scroll), w, mx, my, true);
        hits.popClip();
        Draw.unclip(ctx);

        if (maxScroll > 0) { // 더 있다는 표시: 가장자리를 패널 색으로 흐리게
            int bg = Ui.panel() & 0x00FFFFFF;
            if (scroll > 1) ctx.fillGradient(x + 1, clipTop, x + w - 1, clipTop + 10, 0xE0000000 | bg, bg);
            if (scroll < maxScroll - 1) ctx.fillGradient(x + 1, clipBottom - 12, x + w - 1, clipBottom, bg, 0xF0000000 | bg);
        }
        if (maxScroll > 0) { // 스크롤 막대
            int barH = Math.max(14, bodyH * bodyH / contentH);
            int barY = clipTop + 2 + Math.round((bodyH - barH - 4) * (scroll / maxScroll));
            Ui.rect(ctx, x + w - 4, barY, x + w - 2, barY + barH, 1, 0x40FFFFFF);
        }
        return true;
    }

    /** 컬럼 내용. draw=false면 높이만 계산 (반환: 높이) */
    private int layout(GuiGraphics ctx, Category c, List<Module> mods, int x, int y, int w, int mx, int my, boolean draw) {
        int startY = y;
        if (c == Category.CLIENT) {
            ClientSettings cs = CwoClient.modules().get(ClientSettings.class);
            y = SettingsView.render(ctx, this, cs, x, y - 2, w, mx, my, draw) - 2;
            int bx = x + 7, bw = w - 14;
            if (draw) {
                boolean hov = hits.visible(mx, my) && Ui.inside(mx, my, bx, y, bw, 17);
                boolean can = minecraft.level != null;
                Ui.rect(ctx, bx, y, bx + bw, y + 17, Ui.R_CARD, can ? (hov ? Ui.accent() : Ui.accentAlpha(0xD0)) : 0x14FFFFFF);
                if (can) Ui.sheen(ctx, bx, y, bx + bw, y + 17, Ui.R_CARD, 0x22);
                Ui.icon(ctx, "edit", bx + 7, y + 4, 9, can ? Ui.WHITE : Ui.DIM);
                Ui.text(ctx, "Edit HUD Layout", bx + 20, Ui.centerY(y, 17, Ui.T_LABEL), can ? Ui.WHITE : Ui.DIM, Ui.T_LABEL, true);
                hits.add(bx, y, bx + bw, y + 17, b -> openHudEditor());
                if (!can && hov) hoverInfo("edithud", "Edit HUD Layout", "Join a world first, then move your HUD here.");
            }
            y += 22;
            return y - startY;
        }

        for (Module mod : mods) {
            boolean open = expanded.contains(mod.getId());
            if (draw) drawModuleRow(ctx, mod, x, y, w, mx, my, open);
            y += ROW;
            float p = Anim.to("exp:" + mod.getId(), open ? 1 : 0, 16);
            if (p > 0.01f) {
                int full = SettingsView.render(ctx, this, mod, x + 5, y, w - 10, mx, my, false) - y;
                int vis = Math.round(full * Anim.ease(p));
                if (draw) {
                    Draw.clip(ctx, x, y, x + w, y + vis);
                    hits.pushClip(x, y, x + w, y + vis);
                    Ui.rect(ctx, x + 5, y, x + w - 5, y + full - 3, Ui.R_CARD, Ui.SURFACE);
                    SettingsView.render(ctx, this, mod, x + 5, y, w - 10, mx, my, true);
                    hits.popClip();
                    Draw.unclip(ctx);
                }
                y += vis;
            }
        }
        return y - startY;
    }

    private void drawModuleRow(GuiGraphics ctx, Module mod, int x, int y, int w, int mx, int my, boolean open) {
        String id = mod.getId();
        boolean hov = hits.visible(mx, my) && Ui.inside(mx, my, x + 5, y + 1, w - 10, ROW - 2);
        float h = Anim.to("row:" + id, hov ? 1 : 0, 20);
        float e = Anim.to("on:" + id, mod.isEnabled() ? 1 : 0, 14);

        int bg = RenderUtil.lerpColor(0x00FFFFFF, 0x10FFFFFF, h);
        if (e > 0) bg = RenderUtil.lerpColor(bg, Ui.accentAlpha(0x30 + Math.round(h * 0x10)), e);
        Ui.rect(ctx, x + 5, y + 1, x + w - 5, y + ROW - 1, Ui.R_CARD, bg);
        if (e > 0.02f) {
            int barH = Math.round((ROW - 10) * e);
            int by = y + ROW / 2 - barH / 2;
            Ui.rect(ctx, x + 5, by, x + 7, by + barH, 1, Ui.accentLight());
        }

        int iconColor = RenderUtil.lerpColor(0x8CFFFFFF, Ui.accentLight(), e);
        Ui.icon(ctx, mod.getIcon(), x + 12, y + 4, 10, iconColor);
        int textColor = RenderUtil.lerpColor(RenderUtil.lerpColor(0xA6FFFFFF, 0xE0FFFFFF, h), Ui.WHITE, e);
        boolean blocked = mod.isBlocked();
        if (blocked) textColor = Ui.DIM;
        Ui.text(ctx, Ui.trim(mod.getName(), w - (blocked ? 61 : 47), Ui.T_BODY, false), x + 27, Ui.centerY(y, ROW, Ui.T_BODY), textColor, Ui.T_BODY, false);

        if (blocked) Ui.icon(ctx, "alert", x + w - 32, y + 5, 9, 0xFFFBBF24); // 하이픽셀이라 꺼 둔 모드

        // 오른쪽 화살표 (펼침 상태에 따라 › ↔ ⌄)
        float p = Anim.to("arrow:" + id, open ? 1 : 0, 18);
        boolean arrowHover = hov && mx >= x + w - 22;
        int ac = arrowHover ? Ui.WHITE : (open ? Ui.accentLight() : RenderUtil.lerpColor(0x40FFFFFF, 0x80FFFFFF, h));
        int ax = x + w - 18, ay = y + 4;
        if (arrowHover) Ui.rect(ctx, ax - 3, y + 2, ax + 13, y + ROW - 2, Ui.R_CONTROL, 0x14FFFFFF);
        Ui.icon(ctx, "chev", ax, ay, 10, RenderUtil.withAlpha(ac, Math.round((1 - p) * (ac >>> 24))));
        Ui.icon(ctx, "chevdown", ax, ay, 10, RenderUtil.withAlpha(ac, Math.round(p * (ac >>> 24))));

        hits.add(x + w - 22, y + 1, x + w - 5, y + ROW - 1, b -> toggleExpanded(mod));
        hits.add(x + 5, y + 1, x + w - 22, y + ROW - 1, b -> {
            if (b == 1) toggleExpanded(mod);
            else if (b == 0) mod.toggle();
        });
        if (hov) hoverInfoAt("mod:" + id, mod.getName(), blocked ? "Off while you are on Hypixel, where it could break the rules. " + (mod.isChosen() ? "It turns back on when you leave." : "You can use it again when you leave.") : mod.getDescription()
                + (mod.toggleKey.isBound() ? "  ·  Key: " + mod.toggleKey.display() : ""), x + w + 8, y, x - 8);
    }

    private void toggleExpanded(Module mod) {
        if (!expanded.remove(mod.getId())) expanded.add(mod.getId());
    }

    private void drawEmpty(GuiGraphics ctx) {
        int w = 190, h = 46, x = (width - w) / 2, y = height / 2 - 40;
        Ui.shadow(ctx, x, y, w, h, 12, 0x90);
        Ui.rect(ctx, x, y, x + w, y + h, Ui.R_PANEL, Ui.panel());
        Ui.icon(ctx, "search", x + w / 2f - 6, y + 8, 12, Ui.DIM);
        Ui.textCenter(ctx, "No mods match \"" + query + "\"", x + w / 2f, y + 26, Ui.MUTED, Ui.T_LABEL, false);
    }

    private static String menuKeyName() {
        var k = CwoClient.menuKey();
        String n = k == null ? "Right Shift" : k.getTranslatedKeyMessage().getString();
        return n.equals("Right Shift") ? "R Shift" : n.length() > 10 ? n.substring(0, 10) : n;
    }

    /** 아래: 검색창 + 프리셋 + HUD 편집 버튼 */
    private void drawDock(GuiGraphics ctx, int mx, int my) {
        int sw = 180, h = 21, pw = 76, bw = 78, gap = 6;
        int total = sw + gap + pw + gap + bw;
        int x = (width - total) / 2, y = height - h - 21;

        Ui.shadow(ctx, x, y, sw, h, 10, 0xA0);
        Ui.rect(ctx, x, y, x + sw, y + h, h / 2, Ui.panel());
        Ui.outline(ctx, x, y, x + sw, y + h, h / 2, query.isEmpty() ? 0x1AFFFFFF : Ui.accentAlpha(0xC0));
        Ui.icon(ctx, "search", x + 9, y + 5, 10, query.isEmpty() ? Ui.DIM : Ui.WHITE);
        if (query.isEmpty()) {
            Ui.text(ctx, "Search mods…", x + 24, Ui.centerY(y, h, Ui.T_LABEL), Ui.DIM, Ui.T_LABEL, false);
            Ui.keycap(ctx, menuKeyName(), x + sw - 5, y + 4, 13, false, false);
        } else {
            boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
            float tx = x + 24;
            Ui.text(ctx, query, tx, Ui.centerY(y, h, Ui.T_LABEL), Ui.WHITE, Ui.T_LABEL, false);
            if (caret) ctx.fill(Math.round(tx + Ui.width(query, Ui.T_LABEL, false) + 1), y + 5, Math.round(tx + Ui.width(query, Ui.T_LABEL, false) + 2), y + h - 5, Ui.accentLight());
            int count = 0;
            for (Category c : ORDER) if (c != Category.CLIENT) count += modulesIn(c).size();
            Ui.textRight(ctx, count + (count == 1 ? " result" : " results"), x + sw - 10, Ui.centerY(y, h, Ui.T_TINY), Ui.DIM, Ui.T_TINY, false);
        }

        // 프리셋
        int px = x + sw + gap;
        boolean phov = Ui.inside(mx, my, px, y, pw, h) || popup instanceof PresetsPopup;
        Ui.shadow(ctx, px, y, pw, h, 10, 0xA0);
        Ui.rect(ctx, px, y, px + pw, y + h, h / 2, Ui.panel());
        if (phov) Ui.rect(ctx, px, y, px + pw, y + h, h / 2, 0x18FFFFFF);
        Ui.outline(ctx, px, y, px + pw, y + h, h / 2, 0x1AFFFFFF);
        Ui.icon(ctx, "sliders", px + 10, y + 5, 11, Ui.accentLight());
        Ui.text(ctx, "Presets", px + 26, Ui.centerY(y, h, Ui.T_LABEL), Ui.WHITE, Ui.T_LABEL, true);
        final int dockY = y;
        hits.add(px, y, px + pw, y + h, b -> { if (b == 0) popup = new PresetsPopup(px + pw / 2, dockY - 5, width); });

        // 조작법 한 줄
        Ui.textCenter(ctx, "Click to turn on or off  ·  Right-click for settings  ·  Drag a title to move it", width / 2f, height - 13, 0x99FFFFFF, Ui.T_TINY, false);

        int bx = px + pw + gap;
        boolean can = minecraft.level != null;
        boolean over = Ui.inside(mx, my, bx, y, bw, h), hov = can && over;
        if (over && !can) hoverInfo("edithud", "Edit HUD", "Join a world first, then move your HUD here.");
        Ui.shadow(ctx, bx, y, bw, h, 10, 0xA0);
        Ui.rect(ctx, bx, y, bx + bw, y + h, h / 2, can ? (hov ? Ui.accentLight() : Ui.accent()) : Ui.panel());
        if (can) Ui.sheen(ctx, bx, y, bx + bw, y + h, h / 2, 0x26);
        Ui.icon(ctx, "edit", bx + 9, y + 5, 10, can ? Ui.WHITE : Ui.DIM);
        Ui.text(ctx, "Edit HUD", bx + 23, Ui.centerY(y, h, Ui.T_LABEL), can ? Ui.WHITE : Ui.DIM, Ui.T_LABEL, true);
        hits.add(bx, y, bx + bw, y + h, b -> openHudEditor());
    }

    // =========================== 입력 ===========================

    @Override
    protected boolean onClick(double mouseX, double mouseY, int button) {
        mouseX /= k;
        mouseY /= k;
        if (popup != null) {
            if (popup.contains(mouseX, mouseY)) popup.mouseClicked(mouseX, mouseY, button);
            else popup = null;
            if (popup != null && popup.isDone()) popup = null;
            return true;
        }
        if (listening != null) listening = null;
        Hits.Hit h = hits.find(mouseX, mouseY);
        if (h == null) return false;
        if (h.tag() instanceof Category c) {
            if (button == 0) {
                draggingColumn = c;
                int[] p = positions.get(c);
                dragOffX = (int) mouseX - p[0];
                dragOffY = (int) mouseY - p[1];
            } else if (button == 1) {
                if (!collapsed.remove(c)) collapsed.add(c);
            }
            return true;
        }
        if (h.drag() != null && button == 0) {
            activeDrag = h.drag();
            activeDrag.on(mouseX, mouseY);
            return true;
        }
        if (h.click() != null) h.click().on(button);
        return true;
    }

    @Override
    protected boolean onDrag(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        mouseX /= k;
        mouseY /= k;
        deltaX /= k;
        deltaY /= k;
        if (popup != null) {
            popup.mouseDragged(mouseX, mouseY);
            return true;
        }
        if (activeDrag != null) {
            activeDrag.on(mouseX, mouseY);
            return true;
        }
        if (draggingColumn != null) {
            int[] p = positions.get(draggingColumn);
            p[0] = Math.max(2, Math.min(width - colWidth() - 2, (int) mouseX - dragOffX));
            p[1] = Math.max(2, Math.min(height - HEADER - 40, (int) mouseY - dragOffY));
            return true;
        }
        return false;
    }

    @Override
    protected boolean onRelease(double mouseX, double mouseY, int button) {
        mouseX /= k;
        mouseY /= k;
        if (popup != null) popup.mouseReleased();
        activeDrag = null;
        draggingColumn = null;
        return false;
    }

    @Override
    protected boolean onScroll(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        mouseX /= k;
        mouseY /= k;
        if (popup != null) return true;
        for (var e : columnRects.entrySet()) {
            int[] r = e.getValue();
            if (Ui.inside(mouseX, mouseY, r[0], r[1], r[2], r[3])) {
                scrolls.put(e.getKey(), Math.max(0f, scrolls.getOrDefault(e.getKey(), 0f) - (float) verticalAmount * 22f));
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean onChar(char chr, int modifiers) {
        if (listening != null || popup != null) return true;
        if (chr >= ' ' && query.length() < 24) {
            query += chr;
            return true;
        }
        return false;
    }

    @Override
    protected boolean onKey(int keyCode, int scanCode, int modifiers) {
        if (listening != null) { // 단축키 정하는 중
            if (keyCode == InputConstants.KEY_BACKSPACE || keyCode == InputConstants.KEY_DELETE) listening.set(KeySetting.NONE);
            else if (keyCode != InputConstants.KEY_ESCAPE) listening.set(keyCode);
            listening = null;
            return true;
        }
        if (popup != null && keyCode == InputConstants.KEY_ESCAPE) {
            popup = null;
            return true;
        }
        if (keyCode == InputConstants.KEY_BACKSPACE && !query.isEmpty()) {
            query = (modifiers & InputConstants.MOD_CONTROL) != 0 ? "" : query.substring(0, query.length() - 1);
            return true;
        }
        if (keyCode == InputConstants.KEY_ESCAPE && !query.isEmpty()) {
            query = "";
            return true;
        }
        if (Mc.matches(CwoClient.menuKey(), keyCode, scanCode, modifiers)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        CwoClient.saveConfig();
        Mc.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** 자동 테스트용: 모듈 설정을 펼치거나(id) 프리셋 창 열기("presets") */
    public void testOpen(String id) {
        if (id.equals("presets")) popup = new PresetsPopup(width / 2 + 60, height - 48, width);
        else expanded.add(id);
    }

    // =========================== 위치 저장 ===========================

    public static JsonObject saveState() {
        JsonObject o = new JsonObject();
        for (var e : positions.entrySet()) {
            JsonArray a = new JsonArray();
            a.add(e.getValue()[0]);
            a.add(e.getValue()[1]);
            a.add(collapsed.contains(e.getKey()) ? 1 : 0);
            o.add(e.getKey().name(), a);
        }
        return o;
    }

    public static void loadState(JsonObject o) {
        for (Category c : ORDER) {
            JsonElement e = o.get(c.name());
            if (e != null && e.isJsonArray() && e.getAsJsonArray().size() >= 2) {
                JsonArray a = e.getAsJsonArray();
                positions.put(c, new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
                if (a.size() >= 3 && a.get(2).getAsInt() == 1) collapsed.add(c);
            }
        }
    }
}
