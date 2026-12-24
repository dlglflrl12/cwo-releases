package dev.cwoclient.module.impl;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import net.minecraft.client.gui.GuiGraphics;

/** 탭 목록에서 핑을 막대 대신 숫자로 */
public class TabList extends Module {
    public final BoolSetting colors = add(new BoolSetting("colors", "Colored Ping", true))
            .desc("Green when low, red when high");
    public final BoolSetting unit = add(new BoolSetting("unit", "Show \"ms\"", false));

    public TabList() {
        super("tablist", "Tab List", "Show ping as a number in the player list", Category.UTILITY, false);
    }

    public void drawPing(GuiGraphics ctx, int width, int x, int y, int latency) {
        var tr = mc.font;
        String s = latency < 0 ? "?" : latency + (unit.isOn() ? "ms" : "");
        int color = 0xFFFFFFFF;
        if (colors.isOn()) {
            if (latency < 0) color = 0xFFAAAAAA;
            else if (latency < 60) color = 0xFF55FF55;
            else if (latency < 120) color = 0xFFA8E05F;
            else if (latency < 200) color = 0xFFFFD84D;
            else if (latency < 400) color = 0xFFFF9A3C;
            else color = 0xFFFF5555;
        }
        Draw.push(ctx);
        // 이름 칸을 덜 가리도록 조금 작게
        float sc = 0.75f;
        int w = tr.width(s);
        Draw.translate(ctx, x + width - 1 - w * sc, y + 1.5f);
        Draw.scale(ctx, sc, sc);
        Draw.text(ctx, s, 0, 0, color, true);
        Draw.pop(ctx);
    }
}
