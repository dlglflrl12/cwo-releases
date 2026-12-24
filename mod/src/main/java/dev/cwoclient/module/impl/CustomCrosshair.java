package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ColorSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.RenderUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.HitResult;

/** 바닐라 조준점을 원하는 모양으로 바꿉니다. (InGameHudMixin에서 호출) */
public class CustomCrosshair extends Module {
    private final ModeSetting shape = add(new ModeSetting("shape", "Shape", "Cross", "Cross", "T-Shape", "Circle", "Dot", "Plus Dot"));
    private final NumberSetting size = add(new NumberSetting("size", "Length", 4, 1, 15, 1));
    private final NumberSetting gap = add(new NumberSetting("gap", "Gap", 2, 0, 10, 1));
    private final NumberSetting thickness = add(new NumberSetting("thickness", "Thickness", 1, 1, 4, 1));
    private final ColorSetting color = add(new ColorSetting("color", "Color", 0xFF8B5CF6));
    private final BoolSetting outline = add(new BoolSetting("outline", "Black Outline", true));
    private final BoolSetting targetColorOn = add(new BoolSetting("targetColorOn", "Change Color on Target", true));
    private final ColorSetting targetColor = add(new ColorSetting("targetColor", "Target Color", 0xFFFF5555)).showIf(targetColorOn::isOn);
    private final BoolSetting thirdPerson = add(new BoolSetting("thirdPerson", "Show in Third Person", false));

    public CustomCrosshair() {
        super("crosshair", "Crosshair", "Change crosshair shape, size and color", Category.VISUAL, false);
    }

    public void render(GuiGraphics ctx) {
        if (!mc.options.getCameraType().isFirstPerson() && !thirdPerson.isOn()) return;
        int cx = ctx.guiWidth() / 2;
        int cy = ctx.guiHeight() / 2;
        int s = size.intValue(), g = gap.intValue(), t = thickness.intValue(), h = t / 2;
        boolean onTarget = targetColorOn.isOn() && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY;
        int c = onTarget ? targetColor.color() : color.color();

        String sh = shape.get();
        if (sh.equals("Circle")) {
            int radius = g + s / 2 + 1;
            if (outline.isOn()) RenderUtil.circle(ctx, cx - 1, cy - 1, radius, t + 2, 0xFF000000);
            RenderUtil.circle(ctx, cx, cy, radius, t, c);
            return;
        }

        int[][] rects = {
                {cx - g - s, cy - h, cx - g, cy - h + t},          // 왼쪽
                {cx + g + 1, cy - h, cx + g + 1 + s, cy - h + t},  // 오른쪽
                {cx - h, cy - g - s, cx - h + t, cy - g},          // 위
                {cx - h, cy + g + 1, cx - h + t, cy + g + 1 + s},  // 아래
        };
        boolean[] use = switch (sh) {
            case "T-Shape" -> new boolean[]{true, true, false, true};
            case "Dot" -> new boolean[]{false, false, false, false};
            default -> new boolean[]{true, true, true, true};
        };
        boolean dot = sh.equals("Dot") || sh.equals("Plus Dot");

        if (outline.isOn()) {
            for (int i = 0; i < 4; i++) if (use[i]) ctx.fill(rects[i][0] - 1, rects[i][1] - 1, rects[i][2] + 1, rects[i][3] + 1, 0xFF000000);
            if (dot) ctx.fill(cx - h - 1, cy - h - 1, cx - h + t + 1, cy - h + t + 1, 0xFF000000);
        }
        for (int i = 0; i < 4; i++) if (use[i]) ctx.fill(rects[i][0], rects[i][1], rects[i][2], rects[i][3], c);
        if (dot) ctx.fill(cx - h, cy - h, cx - h + t, cy - h + t, c);
    }
}
