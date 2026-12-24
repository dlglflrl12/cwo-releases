package dev.cwoclient.gui;

import dev.cwoclient.util.Mc;
import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.CustomMainMenu;
import dev.cwoclient.util.RenderUtil;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** 바닐라 타이틀 화면을 대신하는 Cwo 메인 메뉴 */
public class CwoTitleScreen extends CwoScreen {
    private static final int BTN_W = 190, BTN_H = 24, BTN_GAP = 5, LOGO_H = 42;
    /** 로고 + 버전 + 버튼 네 줄의 전체 높이 (작은 창에서도 화면 안에 다 들어가게 이걸로 가운데를 맞춤) */
    private static final int BLOCK_H = LOGO_H + 38 + BTN_H * 4 + BTN_GAP * 3;
    private int top;

    private static final String MOD_VERSION = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("cwoclient")
            .map(m -> m.getMetadata().getVersion().getFriendlyString().replaceAll("\\+.*", "")).orElse("");

    private final long openedAt = System.currentTimeMillis();

    private record Button(String id, String icon, String label, String tip, int x, int y, int w, int h, boolean small, Runnable action) {}
    private final List<Button> buttons = new ArrayList<>();
    private int[] account; // 계정 카드 자리 {x, y, w, h} — 누르면 계정 바꾸기

    public CwoTitleScreen() {
        super(Component.literal("Cwo Client"));
    }

    private CustomMainMenu settings() {
        return CwoClient.modules().get(CustomMainMenu.class);
    }

    @Override
    protected void init() {
        buttons.clear();
        int x = (width - BTN_W) / 2;
        top = Math.max(8, (height - BLOCK_H) / 2 - (height > 300 ? 14 : 4));
        int y = top + LOGO_H + 38;
        buttons.add(new Button("sp", "user", "Singleplayer", null, x, y, BTN_W, BTN_H, false,
                () -> Mc.setScreen(new SelectWorldScreen(this))));
        y += BTN_H + BTN_GAP;
        buttons.add(new Button("mp", "server", "Multiplayer", null, x, y, BTN_W, BTN_H, false, () -> Mc.setScreen(
                minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this))));
        y += BTN_H + BTN_GAP;
        buttons.add(new Button("mods", "layers", "Mods", null, x, y, BTN_W, BTN_H, false,
                () -> Mc.setScreen(new ClickGuiScreen(this))));
        y += BTN_H + BTN_GAP;
        // 마지막 줄: Options + 언어 + 끄기
        int small = BTN_H + BTN_GAP;
        buttons.add(new Button("opt", "gear", "Options", null, x, y, BTN_W - small * 2, BTN_H, false,
                () -> Mc.setScreen(Mc.optionsScreen(this))));
        buttons.add(new Button("lang", "globe", null, "Language", x + BTN_W - small * 2 + BTN_GAP, y, BTN_H, BTN_H, true,
                () -> Mc.setScreen(Mc.languageScreen(this))));
        buttons.add(new Button("quit", "power", null, "Quit Game", x + BTN_W - BTN_H, y, BTN_H, BTN_H, true,
                () -> minecraft.stop()));
    }

    @Override
    protected void drawBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        if (settings().background.is("Panorama")) {
            vanillaBackground(ctx, mouseX, mouseY, delta); // 바닐라 파노라마 + 흐림
        } else {
            ctx.fillGradient(0, 0, width, height, 0xFF0E0C18, 0xFF1A1230);
        }
        // 위아래 어둡게 (글자 잘 보이게)
        ctx.fillGradient(0, 0, width, height / 3, 0x80050409, 0x00050409);
        ctx.fillGradient(0, height * 2 / 3, width, height, 0x00050409, 0xB0050409);
    }

    @Override
    protected void draw(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        vanillaRender(ctx, mouseX, mouseY, delta);
        long now = System.currentTimeMillis();

        // 로고 + 보라 빛
        float t = settings().logoAnimation.isOn() && Ui.animations() ? Anim.ease(Math.min(1f, (now - openedAt) / 700f)) : 1f;
        int logoH = LOGO_H;
        int logoW = Ui.logoWidth(logoH);
        int logoY = top + Math.round((1f - t) * -10);
        int lx = (width - logoW) / 2 + 5;
        Ui.logo(ctx, lx, logoY, logoH, Math.max(8, Math.round(t * 255)));

        String sub = "CLIENT";
        String ver = Mc.versionName();
        float sw = Ui.width(sub, Ui.T_SMALL, true) + 6 + Ui.width(ver, Ui.T_TINY, true) + 10;
        float sx = width / 2f - sw / 2f;
        int sy = logoY + logoH + 7;
        int subAlpha = Math.round(t * 255);
        Ui.text(ctx, sub, sx, sy, RenderUtil.withAlpha(0xFFFFFF, Math.round(subAlpha * 0.6f)), Ui.T_SMALL, true);
        int px = Math.round(sx + Ui.width(sub, Ui.T_SMALL, true) + 6);
        int pw = Math.round(Ui.width(ver, Ui.T_TINY, true) + 10);
        Ui.rect(ctx, px, sy - 2, px + pw, sy + 8, 5, Ui.accentAlpha(Math.round(0x50 * t)));
        Ui.textCenter(ctx, ver, px + pw / 2f, Ui.centerY(sy - 2, 10, Ui.T_TINY), RenderUtil.withAlpha(0xFFFFFF, subAlpha), Ui.T_TINY, true);

        // 버튼
        String tip = null;
        for (int i = 0; i < buttons.size(); i++) {
            Button b = buttons.get(i);
            float bt = Ui.animations() ? Anim.ease(Math.min(1f, Math.max(0f, (now - openedAt - 120 - i * 45L) / 260f))) : 1f;
            Draw.push(ctx);
            Draw.translate(ctx, 0, (1 - bt) * 8);
            boolean hov = Ui.inside(mouseX, mouseY, b.x(), b.y(), b.w(), b.h());
            float h = Anim.to("title:" + b.id(), hov ? 1 : 0, 16);
            if (b.small()) {
                Ui.shadow(ctx, b.x(), b.y(), b.w(), b.h(), 8, 0x80);
                Ui.rect(ctx, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), Ui.R_CARD, RenderUtil.lerpColor(0xD9131219, 0xF0252236, h));
                Ui.outline(ctx, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), Ui.R_CARD, 0x1AFFFFFF);
                int ic = b.id().equals("quit") ? RenderUtil.lerpColor(0xB3F87171, 0xFFF87171, h) : RenderUtil.lerpColor(0x99FFFFFF, Ui.WHITE, h);
                Ui.icon(ctx, b.icon(), b.x() + (b.w() - 11) / 2f, b.y() + (b.h() - 11) / 2f, 11, ic);
                if (hov) tip = b.tip();
            } else {
                Ui.shadow(ctx, b.x(), b.y(), b.w(), b.h(), hov ? 14 : 10, hov ? 0xB0 : 0x90);
                int base = RenderUtil.lerpColor(0xD9131219, Ui.accent(), h);
                Ui.rect(ctx, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), Ui.R_CARD, base);
                Ui.sheen(ctx, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), Ui.R_CARD, Math.round(0x14 + 0x18 * h));
                Ui.outline(ctx, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), Ui.R_CARD, RenderUtil.lerpColor(0x1AFFFFFF, 0x40FFFFFF, h));
                int iconColor = RenderUtil.lerpColor(Ui.accentLight(), Ui.WHITE, h);
                Ui.icon(ctx, b.icon(), b.x() + 10, b.y() + (b.h() - 11) / 2f, 11, iconColor);
                Ui.text(ctx, b.label(), b.x() + 28, Ui.centerY(b.y(), b.h(), Ui.T_BODY), Ui.WHITE, Ui.T_BODY, true);
                float ax = b.x() + b.w() - 20 + (1 - h) * -4;
                Ui.icon(ctx, "chev", ax, b.y() + (b.h() - 10) / 2f, 10, RenderUtil.withAlpha(0xFFFFFF, Math.round(h * 255)));
            }
            Draw.pop(ctx);
        }

        // 계정 카드 (오른쪽 위)
        if (settings().showAccount.isOn()) {
            String name = minecraft.getUser().getName();
            int cw = Math.max(112, Math.round(Ui.width(name, Ui.T_LABEL, true)) + 56), ch = 28;
            int cx = width - cw - 10, cy = 10;
            Ui.shadow(ctx, cx, cy, cw, ch, 10, 0x90);
            account = new int[]{cx, cy, cw, ch};
            float h = Anim.to("title:account", Ui.inside(mouseX, mouseY, cx, cy, cw, ch) ? 1 : 0, 16);
            Ui.rect(ctx, cx, cy, cx + cw, cy + ch, Ui.R_PANEL, RenderUtil.lerpColor(0xE0131219, 0xF0252236, h));
            Ui.outline(ctx, cx, cy, cx + cw, cy + ch, Ui.R_PANEL, RenderUtil.lerpColor(0x1AFFFFFF, 0x40FFFFFF, h));
            if (!Mc.drawOwnFace(ctx, cx + 6, cy + 6, 16)) Ui.rect(ctx, cx + 6, cy + 6, cx + 22, cy + 22, 3, 0xFF3A6EA5);
            Ui.text(ctx, Ui.trim(name, cw - 50, Ui.T_LABEL, true), cx + 29, cy + 6, Ui.WHITE, Ui.T_LABEL, true);
            Ui.circle(ctx, cx + 29, cy + 18, 4, Ui.SUCCESS);
            Ui.text(ctx, "Switch account", cx + 36, cy + 16, RenderUtil.lerpColor(Ui.DIM, Ui.WHITE, h), Ui.T_TINY, false);
            Ui.icon(ctx, "chevdown", cx + cw - 17, cy + 9, 10, RenderUtil.lerpColor(0x59FFFFFF, Ui.WHITE, h));
        } else {
            account = null;
        }

        // 아래 정보
        Ui.text(ctx, "Cwo Client " + MOD_VERSION, 8, height - 12, 0x66FFFFFF, Ui.T_TINY, false);
        Ui.textRight(ctx, "Not affiliated with Mojang or Microsoft", width - 8, height - 12, 0x4DFFFFFF, Ui.T_TINY, false);

        if (tip != null) Ui.tooltip(ctx, tip, null, mouseX, mouseY, width, height);
    }

    @Override
    protected boolean onClick(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (account != null && Ui.inside(mouseX, mouseY, account[0], account[1], account[2], account[3])) {
                Mc.clickSound();
                Mc.setScreen(new AccountsScreen(this));
                return true;
            }
            for (Button b : buttons) {
                if (Ui.inside(mouseX, mouseY, b.x(), b.y(), b.w(), b.h())) {
                    Mc.clickSound();
                    b.action().run();
                    return true;
                }
            }
        }
        return false;
    }

    /** 자동 테스트용: 버튼 가운데 좌표 (GUI 좌표) */
    public int[] testCenter(String id) {
        if (id.equals("account") && account != null) return new int[]{account[0] + account[2] / 2, account[1] + account[3] / 2};
        for (Button b : buttons) if (b.id().equals(id)) return new int[]{b.x() + b.w() / 2, b.y() + b.h() / 2};
        return null;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
