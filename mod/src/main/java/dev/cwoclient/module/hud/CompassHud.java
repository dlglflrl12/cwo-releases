package dev.cwoclient.module.hud;

import dev.cwoclient.util.FontUtil;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ColorSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.RenderUtil;
import dev.cwoclient.util.WaypointManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** 화면 위쪽 나침반 띠. 마인크래프트 yaw: 0=남, 90=서, 180=북, 270=동 */
public class CompassHud extends HudModule {
    private static final int H = 16;
    private static final String[] LABELS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

    private final NumberSetting width = add(new NumberSetting("width", "Width", 160, 100, 320, 10).unit("px"));
    private final NumberSetting range = add(new NumberSetting("range", "Field of View", 160, 90, 270, 10).unit("°"));
    private final BoolSetting intercardinal = add(new BoolSetting("intercardinal", "Intercardinals (NE, SW)", true));
    private final BoolSetting ticks = add(new BoolSetting("ticks", "Tick Marks", true));
    private final BoolSetting showDegrees = add(new BoolSetting("degrees", "Show Degrees", true));
    private final BoolSetting waypoints = add(new BoolSetting("waypoints", "Show Waypoints", true));
    private final ColorSetting northColor = add(new ColorSetting("northColor", "North Color", 0xFFFF5555));
    private final ColorSetting markerColor = add(new ColorSetting("markerColor", "Center Marker Color", 0xFF8B5CF6));

    public CompassHud() {
        super("compass", "Compass", "Heading strip at the top of the screen", false, 0.5f, 0f);
    }

    @Override public int getWidth() { return width.intValue(); }
    @Override public int getHeight() { return showDegrees.isOn() ? H + 10 : H; }

    @Override
    protected void draw(GuiGraphics ctx, boolean editor) {
        int W = getWidth();
        float yaw = mc.player != null ? Mth.wrapDegrees(mc.player.getYRot()) : 180f;
        if (yaw < 0) yaw += 360f;
        float pxPerDeg = W / range.floatValue();
        int cx = W / 2;
        int gray = 0xFFAAAAAA;
        box(ctx, 0, 0, W, H);

        float half = range.floatValue() / 2f;
        int start = (int) Math.floor((yaw - half) / 15f) * 15;
        for (int d = start; d <= yaw + half; d += 15) {
            int x = Math.round(cx + (d - yaw) * pxPerDeg);
            if (x < 3 || x > W - 3) continue;
            int norm = Math.floorMod(d, 360);
            boolean cardinal = norm % 90 == 0;
            if (norm % 45 == 0 && (cardinal || intercardinal.isOn())) {
                String l = LABELS[norm / 45];
                int c = cardinal ? (norm == 180 ? northColor.color() : textColor.color()) : gray;
                text(ctx, l, x - FontUtil.width(l) / 2, 4, c);
            } else if (ticks.isOn()) {
                ctx.fill(x, 3, x + 1, 6, 0x90FFFFFF);
                ctx.fill(x, H - 5, x + 1, H - 2, 0x90FFFFFF);
            }
        }

        if (waypoints.isOn() && mc.player != null) {
            for (var w : WaypointManager.visible()) {
                double dx = w.x + 0.5 - mc.player.getX(), dz = w.z + 0.5 - mc.player.getZ();
                float bearing = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float diff = Mth.wrapDegrees(bearing - yaw);
                if (Math.abs(diff) > half) continue;
                int x = Math.round(cx + diff * pxPerDeg);
                RenderUtil.roundedRect(ctx, x - 2, H - 4, x + 2, H, 1, 0xFF55FFFF);
            }
        }

        ctx.fill(cx, 0, cx + 1, 3, markerColor.color());
        ctx.fill(cx, H - 3, cx + 1, H, markerColor.color());

        if (showDegrees.isOn()) {
            String deg = Math.round(yaw) % 360 + "°";
            text(ctx, deg, cx - FontUtil.width(deg) / 2, H + 2, textColor.color());
        }
    }
}
