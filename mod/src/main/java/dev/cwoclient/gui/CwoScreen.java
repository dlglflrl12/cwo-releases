package dev.cwoclient.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//#if MC >= 1.21.9
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif

/**
 * Cwo 화면들의 공통 부모. 마인크래프트 버전마다 화면 함수 모양(이름·인자)이 달라서,
 * 여기서 버전별로 받아서 아래의 "버전 상관없는" 함수로 넘겨 줍니다.
 * 각 on* 함수가 false를 돌려주면 바닐라 동작(예: ESC로 닫기)이 이어서 실행됩니다.
 */
public abstract class CwoScreen extends Screen {
    protected CwoScreen(Component title) {
        super(title);
    }

    // =================== 하위 화면이 구현하는 것 ===================
    protected abstract void draw(GuiGraphics g, int mouseX, int mouseY, float delta);

    /** 배경. 기본은 바닐라 배경(흐림/파노라마) */
    protected void drawBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        vanillaBackground(g, mouseX, mouseY, delta);
    }

    protected boolean onClick(double x, double y, int button) { return false; }
    protected boolean onDrag(double x, double y, int button, double dx, double dy) { return false; }
    protected boolean onRelease(double x, double y, int button) { return false; }
    protected boolean onScroll(double x, double y, double horizontal, double vertical) { return false; }
    protected boolean onChar(char chr, int modifiers) { return false; }
    protected boolean onKey(int key, int scanCode, int modifiers) { return false; }

    // =================== 바닐라 기능 호출 ===================
    /** 바닐라 화면 그리기 (배경 + 위젯) — draw() 맨 앞에서 부름 */
    protected final void vanillaRender(GuiGraphics g, int mouseX, int mouseY, float delta) {
        //#if MC >= 26.4
        super.extractRenderState(g);
        //#elif MC >= 26.1
        super.extractRenderState(g, mouseX, mouseY, delta);
        //#elif MC >= 1.20.2
        super.render(g, mouseX, mouseY, delta);
        //#else
        drawBackground(g, mouseX, mouseY, delta); // 1.20.1 은 render 가 배경을 안 그림
        super.render(g, mouseX, mouseY, delta);
        //#endif
    }

    protected final void vanillaBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        //#if MC >= 26.4
        super.extractBackground(g);
        //#elif MC >= 26.1
        super.extractBackground(g, mouseX, mouseY, delta);
        //#elif MC >= 1.20.2
        super.renderBackground(g, mouseX, mouseY, delta);
        //#else
        super.renderBackground(g);
        //#endif
    }

    private static int btn(int raw) {
        return dev.cwoclient.util.Mc.mouseButton(raw);
    }

    // =================== 버전별 연결 ===================
    //#if MC >= 26.4
    @Override
    public void extractRenderState(GuiGraphics g) {
        draw(g, g.mouseX(), g.mouseY(), g.partialTicks());
    }

    @Override
    public void extractBackground(GuiGraphics g) {
        drawBackground(g, g.mouseX(), g.mouseY(), g.partialTicks());
    }
    //#elif MC >= 26.1
    @Override
    public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float delta) {
        draw(g, mouseX, mouseY, delta);
    }

    @Override
    public void extractBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        drawBackground(g, mouseX, mouseY, delta);
    }
    //#else
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        draw(g, mouseX, mouseY, delta);
    }

    //#if MC >= 1.20.2
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        drawBackground(g, mouseX, mouseY, delta);
    }
    //#endif
    //#endif

    //#if MC >= 1.21.9
    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (Boolean.getBoolean("cwo.exitAfterAudit")) System.out.println("[Cwo] Test screen click " + e.x() + "," + e.y() + " raw=" + e.button() + " -> " + btn(e.button()));
        return onClick(e.x(), e.y(), btn(e.button())) || super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        return onDrag(e.x(), e.y(), btn(e.button()), dx, dy) || super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        boolean r = onRelease(e.x(), e.y(), btn(e.button()));
        return super.mouseReleased(e) || r;
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        int cp = e.codepoint();
        //#if MC >= 26.1
        int mods = 0;
        //#else
        int mods = e.modifiers();
        //#endif
        return (Character.isBmpCodePoint(cp) && onChar((char) cp, mods)) || super.charTyped(e);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        //#if MC >= 26.3
        return onKey(e.key(), e.keycode(), e.modifiers()) || super.keyPressed(e);
        //#else
        return onKey(e.key(), e.scancode(), e.modifiers()) || super.keyPressed(e);
        //#endif
    }
    //#else
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return onClick(x, y, btn(button)) || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return onDrag(x, y, btn(button), dx, dy) || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        boolean r = onRelease(x, y, btn(button));
        return super.mouseReleased(x, y, button) || r;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        return onChar(chr, modifiers) || super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return onKey(key, scanCode, modifiers) || super.keyPressed(key, scanCode, modifiers);
    }
    //#endif

    //#if MC >= 1.20.2
    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return onScroll(x, y, horizontal, vertical) || super.mouseScrolled(x, y, horizontal, vertical);
    }
    //#else
    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        return onScroll(x, y, 0, amount) || super.mouseScrolled(x, y, amount);
    }
    //#endif
}
