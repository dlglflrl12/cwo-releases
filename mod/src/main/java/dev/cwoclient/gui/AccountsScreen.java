package dev.cwoclient.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cwoclient.account.Accounts;
import dev.cwoclient.account.Accounts.Account;
import dev.cwoclient.account.Accounts.Work;
import dev.cwoclient.util.Mc;
import dev.cwoclient.util.RenderUtil;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** 게임 안에서 계정 바꾸기 / 추가하기 */
public class AccountsScreen extends CwoScreen {
    private static final int W = 236, HEAD = 38, ROW = 32, GAP = 3, PAD = 8, FOOT = 40, NOTE_LINE = 9;

    private final Screen parent;
    private final Account before = Accounts.current();
    private final long opened = System.currentTimeMillis();
    private final Hits hits = new Hits();
    private float scroll, scrollTo;
    private int maxScroll;

    public AccountsScreen(Screen parent) {
        super(Component.literal("Accounts"));
        this.parent = parent;
        Accounts.refresh();
    }

    @Override
    protected void drawBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        vanillaBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, width, height, 0x99050409);
    }

    @Override
    protected void draw(GuiGraphics ctx, int mx, int my, float delta) {
        vanillaRender(ctx, mx, my, delta);
        hits.clear();
        List<Account> list = Accounts.list();
        boolean adding = Accounts.work() == Work.ADDING;

        List<String> note = noteLines();
        int noteH = note.isEmpty() ? 0 : note.size() * NOTE_LINE + 12;
        int full = list.size() * (ROW + GAP) - GAP;
        int room = Math.max(ROW, height - 24 - HEAD - FOOT - noteH);
        int body = adding ? 62 : Math.min(full, room);
        int h = HEAD + body + noteH + FOOT;
        int x = (width - W) / 2, y = Math.max(12, (height - h) / 2);
        maxScroll = adding ? 0 : Math.max(0, full - body);
        scrollTo = Math.max(0, Math.min(maxScroll, scrollTo));
        scroll = Ui.animations() ? scroll + (scrollTo - scroll) * Math.min(1f, delta * 0.6f) : scrollTo;
        if (Math.abs(scrollTo - scroll) < 0.4f) scroll = scrollTo;

        float t = Ui.animations() ? Anim.ease(Math.min(1f, (System.currentTimeMillis() - opened) / 180f)) : 1f;
        Draw.push(ctx);
        Draw.translate(ctx, 0, (1 - t) * 8);
        Ui.shadow(ctx, x, y, W, h, 18, 0xB0);
        Ui.rect(ctx, x, y, x + W, y + h, Ui.R_PANEL, Ui.popup());
        Ui.outline(ctx, x, y, x + W, y + h, Ui.R_PANEL, 0x1FFFFFFF);

        // 제목
        Ui.text(ctx, "Accounts", x + 12, y + 9, Ui.WHITE, Ui.T_BODY, true);
        Ui.text(ctx, "Switch without restarting the game", x + 12, y + 21, Ui.DIM, Ui.T_SMALL, false);
        boolean closeHov = Ui.inside(mx, my, x + W - 26, y + 9, 18, 18);
        if (closeHov) Ui.rect(ctx, x + W - 26, y + 9, x + W - 8, y + 27, Ui.R_CONTROL, Ui.SURFACE_HOVER);
        Ui.icon(ctx, "close", x + W - 22, y + 13, 10, closeHov ? Ui.WHITE : Ui.DIM);
        hits.add(x + W - 26, y + 9, x + W - 8, y + 27, b -> onClose());

        int by = y + HEAD;
        if (adding) drawAdding(ctx, x, by, body);
        else drawList(ctx, mx, my, list, x, by, body);

        // 알림 (성공 / 실패)
        if (noteH > 0) {
            int ny = by + body + 6;
            Accounts.Note n = Accounts.note();
            Accounts.Tone tone = n == null ? Accounts.Tone.INFO : n.tone();
            int c = tone == Accounts.Tone.ERROR ? Ui.DANGER : tone == Accounts.Tone.OK ? Ui.SUCCESS : Ui.MUTED;
            for (int i = 0; i < note.size(); i++) Ui.textCenter(ctx, note.get(i), x + W / 2f, ny + 2 + i * NOTE_LINE, c, Ui.T_SMALL, false);
        }

        // 아래 버튼
        int fy = y + h - FOOT + 8, fh = 24;
        boolean on = Accounts.available() && (adding || Accounts.work() == Work.NONE);
        boolean hov = on && Ui.inside(mx, my, x + PAD, fy, W - PAD * 2, fh);
        float a = Anim.to("accounts:add", hov ? 1 : 0, 16);
        int bg = !on ? Ui.SURFACE : adding ? RenderUtil.lerpColor(Ui.SURFACE, Ui.SURFACE_HOVER, a) : RenderUtil.lerpColor(Ui.accentAlpha(0xD0), Ui.accent(), a);
        Ui.rect(ctx, x + PAD, fy, x + W - PAD, fy + fh, Ui.R_CARD, bg);
        String label = adding ? "Cancel" : "Add account";
        int fg = on ? Ui.WHITE : Ui.DIM;
        float lw = Ui.width(label, Ui.T_LABEL, true) + (adding ? 0 : 14), lx = x + (W - lw) / 2f;
        if (!adding) { Ui.icon(ctx, "plus", lx, fy + 7, 10, fg); lx += 14; }
        Ui.text(ctx, label, lx, Ui.centerY(fy, fh, Ui.T_LABEL), fg, Ui.T_LABEL, true);
        if (on) hits.add(x + PAD, fy, x + W - PAD, fy + fh, b -> { if (adding) Accounts.cancelAdd(); else Accounts.add(); });
        Draw.pop(ctx);
    }

    private List<String> noteLines() {
        if (!Accounts.available()) return Ui.wrap("Start the game from the Cwo Launcher to switch or add accounts here.", W - 28, Ui.T_SMALL);
        return Accounts.note() == null ? List.of() : Ui.wrap(Accounts.note().text(), W - 28, Ui.T_SMALL);
    }

    /** 로그인 창이 열려 있는 동안 */
    private void drawAdding(GuiGraphics ctx, int x, int y, int h) {
        Ui.rect(ctx, x + PAD, y, x + W - PAD, y + h, Ui.R_CARD, Ui.SURFACE);
        dots(ctx, x + W / 2f, y + 13);
        Ui.textCenter(ctx, "Finish signing in", x + W / 2f, y + 24, Ui.WHITE, Ui.T_LABEL, true);
        Ui.textCenter(ctx, "Use the Microsoft window that just opened.", x + W / 2f, y + 37, Ui.DIM, Ui.T_SMALL, false);
        Ui.textCenter(ctx, "Your password never goes through the game.", x + W / 2f, y + 47, Ui.DIM, Ui.T_SMALL, false);
    }

    private void drawList(GuiGraphics ctx, int mx, int my, List<Account> list, int x, int y, int h) {
        String now = Accounts.current().uuid();
        Work work = Accounts.work();
        Draw.clip(ctx, x, y, x + W, y + h);
        hits.pushClip(x, y, x + W, y + h);
        for (int i = 0; i < list.size(); i++) {
            Account a = list.get(i);
            int ry = y + i * (ROW + GAP) - Math.round(scroll);
            if (ry + ROW < y || ry > y + h) continue;
            boolean current = a.uuid().equals(now), busy = work == Work.SWITCHING && a.uuid().equals(Accounts.target());
            boolean can = !current && work == Work.NONE;
            boolean hov = can && hits.visible(mx, my) && Ui.inside(mx, my, x + PAD, ry, W - PAD * 2, ROW);
            float hv = Anim.to("account:" + a.uuid(), hov ? 1 : 0, 16);
            Ui.rect(ctx, x + PAD, ry, x + W - PAD, ry + ROW, Ui.R_CARD, current ? Ui.accentAlpha(0x38) : RenderUtil.lerpColor(Ui.SURFACE, Ui.SURFACE_HOVER, hv));
            if (current) Ui.outline(ctx, x + PAD, ry, x + W - PAD, ry + ROW, Ui.R_CARD, Ui.accentAlpha(0x90));
            face(ctx, a, x + PAD + 7, ry + 7, 18);
            int tx = x + PAD + 33;
            Ui.text(ctx, Ui.trim(a.name(), W - 100, Ui.T_BODY, true), tx, ry + 7, Ui.WHITE, Ui.T_BODY, true);
            Ui.text(ctx, current ? "Playing now" : busy ? "Switching..." : "Click to switch", tx, ry + 19, current ? Ui.accentLight() : Ui.DIM, Ui.T_SMALL, false);
            int right = x + W - PAD - 10;
            if (current) Ui.icon(ctx, "check", right - 11, ry + (ROW - 11) / 2f, 11, Ui.accentLight());
            else if (busy) dots(ctx, right - 10, ry + ROW / 2f - 2);
            else Ui.icon(ctx, "chev", right - 10 + (1 - hv) * -3, ry + (ROW - 10) / 2f, 10, RenderUtil.withAlpha(0xFFFFFF, Math.round(0x40 + hv * 0xBF)));
            if (can) hits.add(x + PAD, ry, x + W - PAD, ry + ROW, b -> Accounts.switchTo(a));
        }
        hits.popClip();
        Draw.unclip(ctx);
        if (maxScroll > 0) { // 스크롤 막대
            int bh = Math.max(12, h * h / (h + maxScroll)), top = y + Math.round((h - bh) * (scroll / maxScroll));
            Ui.rect(ctx, x + W - 5, top, x + W - 3, top + bh, 1, 0x40FFFFFF);
        }
    }

    /** 스킨 얼굴. 아직 없으면 이름 첫 글자 */
    private static void face(GuiGraphics ctx, Account a, int x, int y, int size) {
        if (Mc.drawFace(ctx, Accounts.face(a), x, y, size)) return;
        Ui.rect(ctx, x, y, x + size, y + size, Ui.R_CONTROL, Ui.accentAlpha(0x80));
        String s = a.name().isEmpty() ? "?" : a.name().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        Ui.textCenter(ctx, s, x + size / 2f, Ui.centerY(y, size, Ui.T_BODY), Ui.WHITE, Ui.T_BODY, true);
    }

    /** 기다리는 중 표시: 차례로 밝아지는 점 세 개 */
    private static void dots(GuiGraphics ctx, float cx, float y) {
        double t = System.currentTimeMillis() / 180.0;
        for (int i = 0; i < 3; i++) {
            float b = Ui.animations() ? (float) (0.35 + 0.65 * Math.max(0, Math.sin(t - i * 0.9))) : 0.8f;
            Ui.circle(ctx, cx - 9 + i * 7, y, 4, RenderUtil.withAlpha(Ui.accentLight() & 0xFFFFFF, Math.round(b * 255)));
        }
    }

    @Override
    protected boolean onClick(double x, double y, int button) {
        if (button != 0) return false;
        Hits.Hit h = hits.find(x, y);
        if (h == null || h.click() == null) return false;
        Mc.clickSound();
        h.click().on(button);
        return true;
    }

    @Override
    protected boolean onScroll(double x, double y, double horizontal, double vertical) {
        scrollTo = (float) Math.max(0, Math.min(maxScroll, scrollTo - vertical * 20));
        return true;
    }

    @Override
    protected boolean onKey(int key, int scanCode, int modifiers) {
        if (key == InputConstants.KEY_ESCAPE && Accounts.work() == Work.ADDING) { // 먼저 로그인 창부터 닫기
            Accounts.cancelAdd();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        if (Accounts.work() == Work.ADDING) Accounts.cancelAdd();
        // 계정이 바뀌었으면 메인 화면을 새로 만듦 (Realms 알림처럼 예전 계정에 묶인 것이 남지 않게)
        boolean changed = !before.uuid().equals(Accounts.current().uuid());
        Mc.setScreen(changed && parent instanceof TitleScreen ? new TitleScreen() : parent);
    }

    // ---------- 자동 테스트용 ----------
    public int[] testAdd() {
        Hits.Hit last = hits.all().get(hits.all().size() - 1);
        return new int[]{(last.x1() + last.x2()) / 2, (last.y1() + last.y2()) / 2};
    }

    /** i번째 계정 줄 가운데 (GUI 좌표) */
    public int[] testRow(int i) {
        for (Hits.Hit h : hits.all()) if (h.y2() - h.y1() == ROW && i-- == 0) return new int[]{(h.x1() + h.x2()) / 2, (h.y1() + h.y2()) / 2};
        return null;
    }
}
