package dev.cwoclient.module.hud;

import dev.cwoclient.gui.Anim;
import dev.cwoclient.gui.Draw;
import dev.cwoclient.util.FontUtil;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ColorSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.CpsTracker;
import dev.cwoclient.util.RenderUtil;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;

public class KeystrokesHud extends HudModule {
    private final NumberSetting keySize = add(new NumberSetting("keySize", "Key Size", 22, 14, 32, 1));
    private final NumberSetting gap = add(new NumberSetting("gap", "Key Gap", 2, 0, 6, 1));
    private final ModeSetting labels = add(new ModeSetting("labels", "Key Labels", "Bound Keys", "Bound Keys", "Always WASD", "Arrow Symbols"));
    private final BoolSetting showMouse = add(new BoolSetting("mouse", "Mouse Buttons", true));
    private final BoolSetting showCps = add(new BoolSetting("cps", "CPS on Mouse Keys", true)).showIf(showMouse::isOn);
    private final BoolSetting showSpace = add(new BoolSetting("space", "Space Bar", true));
    private final BoolSetting showSneak = add(new BoolSetting("sneak", "Sneak (Shift) Key", false));
    private final ColorSetting pressedColor = add(new ColorSetting("pressedColor", "Pressed Key Color", 0xFFFFFFFF));
    private final ColorSetting pressedText = add(new ColorSetting("pressedText", "Pressed Text Color", 0xFF000000));
    private final NumberSetting fade = add(new NumberSetting("fade", "Fade Speed", 6, 1, 10, 1));

    public KeystrokesHud() {
        super("keystrokes", "Keystrokes", "Shows WASD, mouse and space presses", true, 1f, 0.85f);
    }

    private int k() { return keySize.intValue(); }
    private int g() { return gap.intValue(); }

    @Override public int getWidth() { return k() * 3 + g() * 2; }

    @Override
    public int getHeight() {
        int h = k() * 2 + g();
        if (showMouse.isOn()) h += g() + k();
        if (showSpace.isOn()) h += g() + Math.max(8, k() / 2);
        if (showSneak.isOn()) h += g() + Math.max(8, k() / 2);
        return h;
    }

    @Override
    protected void draw(GuiGraphics ctx, boolean editor) {
        var o = mc.options;
        int K = k(), G = g(), w = getWidth(), y = 0;
        String[] fixed = labels.is("Arrow Symbols") ? new String[]{"▲", "◀", "▼", "▶"} : labels.is("Always WASD") ? new String[]{"W", "A", "S", "D"} : null;
        key(ctx, 0, o.keyUp, fixed == null ? null : fixed[0], K + G, y, K, K);
        y += K + G;
        key(ctx, 1, o.keyLeft, fixed == null ? null : fixed[1], 0, y, K, K);
        key(ctx, 2, o.keyDown, fixed == null ? null : fixed[2], K + G, y, K, K);
        key(ctx, 3, o.keyRight, fixed == null ? null : fixed[3], (K + G) * 2, y, K, K);
        y += K + G;
        if (showMouse.isOn()) {
            int mw = (w - G) / 2;
            key(ctx, 4, o.keyAttack, "LMB", 0, y, mw, K);
            key(ctx, 5, o.keyUse, "RMB", mw + G, y, w - mw - G, K);
            y += K + G;
        }
        int barH = Math.max(8, K / 2);
        if (showSpace.isOn()) {
            key(ctx, 6, o.keyJump, "", 0, y, w, barH);
            y += barH + G;
        }
        if (showSneak.isOn()) {
            key(ctx, 7, o.keyShift, "Shift", 0, y, w, barH);
        }
    }

    private void key(GuiGraphics ctx, int idx, KeyMapping bind, String label, int x, int y, int w, int h) {
        float target = bind.isDown() ? 1f : 0f;
        float t = Anim.to("key:" + idx, target, fade.floatValue() * 5f); // FPS와 상관없이 같은 속도

        int bg = RenderUtil.lerpColor(showBackground() ? bgColor() : 0x00000000,
                RenderUtil.withAlpha(pressedColor.color(), 0xD8), t);
        int r = rounded.isOn() ? 4 : 0;
        dev.cwoclient.gui.Ui.rect(ctx, x, y, x + w, y + h, r, bg);
        if (border.isOn()) dev.cwoclient.gui.Ui.outline(ctx, x, y, x + w, y + h, r, borderColor.color());
        int fg = RenderUtil.lerpColor(textColor.color(), pressedText.color(), t);

        if (idx == 6) { // 스페이스바: 가운데 막대
            int bw = w / 3;
            ctx.fill(x + (w - bw) / 2, y + h / 2, x + (w + bw) / 2, y + h / 2 + 1, fg);
            return;
        }

        String text = label != null ? label : bind.getTranslatedKeyMessage().getString();
        if (text.length() > 5) text = text.substring(0, 5);

        if ((idx == 4 || idx == 5) && showCps.isOn() && h >= 18) {
            String cps = (idx == 4 ? CpsTracker.left() : CpsTracker.right()) + " CPS";
            FontUtil.draw(ctx, text, x + (w - FontUtil.width(text)) / 2, y + h / 2 - 8, fg, shadow.isOn() && t < 0.5f);
            Draw.push(ctx);
            Draw.translate(ctx, x + w / 2f, y + h / 2f + 2);
            Draw.scale(ctx, 0.75f, 0.75f);
            FontUtil.draw(ctx, cps, -FontUtil.width(cps, false, 0.75f) / 2, 0, fg, false, false, 0.75f);
            Draw.pop(ctx);
        } else {
            FontUtil.draw(ctx, text, x + (w - FontUtil.width(text)) / 2, y + (h - 8) / 2 + 1, fg, shadow.isOn() && t < 0.5f);
        }
    }
}
