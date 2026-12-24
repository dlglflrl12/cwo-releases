package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ColorSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;

public class CoordinatesHud extends TextHudModule {
    private final BoolSetting singleLine = add(new BoolSetting("singleLine", "Single Line", false));
    private final BoolSetting labels = add(new BoolSetting("labels", "X/Y/Z Labels", true));
    private final BoolSetting decimals = add(new BoolSetting("decimals", "One Decimal", false));
    private final BoolSetting showDirection = add(new BoolSetting("direction", "Show Facing", true));
    private final BoolSetting directionAxis = add(new BoolSetting("axis", "Show Axis (+X etc.)", false)).showIf(showDirection::isOn);
    private final BoolSetting showBiome = add(new BoolSetting("biome", "Show Biome", true));
    private final BoolSetting netherCoords = add(new BoolSetting("nether", "Nether/Overworld Coords", false));
    private final BoolSetting axisColors = add(new BoolSetting("axisColors", "Color per Axis", false));
    private final ColorSetting xColor = add(new ColorSetting("xColor", "X Color", 0xFFFF5555)).showIf(axisColors::isOn);
    private final ColorSetting yColor = add(new ColorSetting("yColor", "Y Color", 0xFF55FF55)).showIf(axisColors::isOn);
    private final ColorSetting zColor = add(new ColorSetting("zColor", "Z Color", 0xFF5599FF)).showIf(axisColors::isOn);

    private static final String[] DIRS = {"South", "Southwest", "West", "Northwest", "North", "Northeast", "East", "Southeast"};
    private static final String[] AXES = {"+Z", "-X +Z", "-X", "-X -Z", "-Z", "+X -Z", "+X", "+X +Z"};

    public CoordinatesHud() {
        super("coordinates", "Coordinates", "Position, facing and biome", true, 0f, 0.15f);
        align.set("Left");
    }

    /** cherry_grove → Cherry Grove */
    private static String pretty(String path) {
        StringBuilder sb = new StringBuilder();
        for (String w : path.substring(path.lastIndexOf('/') + 1).split("_")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    private String num(double v) {
        return decimals.isOn() ? String.format("%.1f", v) : String.valueOf((int) Math.floor(v));
    }

    private String axis(String label, double v) {
        return labels.isOn() ? L(label) + " " + num(v) : num(v);
    }

    @Override
    protected List<String> lines(boolean editor) {
        double x, y, z;
        if (mc.player == null || mc.level == null) {
            if (!editor) return null;
            x = 123; y = 64; z = -456;
        } else {
            x = mc.player.getX(); y = mc.player.getY(); z = mc.player.getZ();
        }
        List<String> out = new ArrayList<>();
        if (singleLine.isOn()) {
            out.add(labels.isOn() ? L("XYZ") + " " + num(x) + " " + num(y) + " " + num(z) : num(x) + " " + num(y) + " " + num(z));
        } else {
            out.add(axis("X", x));
            out.add(axis("Y", y));
            out.add(axis("Z", z));
        }
        if (showDirection.isOn()) {
            float yaw = mc.player != null ? Mth.wrapDegrees(mc.player.getYRot()) : 180f;
            int idx = Math.floorMod(Math.round(yaw / 45f), 8);
            out.add(directionAxis.isOn() ? DIRS[idx] + "  " + L(AXES[idx]) : DIRS[idx]);
        }
        if (showBiome.isOn() && mc.level != null && mc.player != null) {
            String biome = mc.level.getBiome(mc.player.blockPosition()).unwrapKey()
                    .map(k -> pretty(k.location().getPath())).orElse("?");
            out.add(L("Biome") + " " + biome);
        }
        if (netherCoords.isOn() && mc.level != null) {
            String dim = mc.level.dimension().location().getPath();
            if (dim.equals("the_nether")) out.add(L("Overworld") + " " + num(x * 8) + ", " + num(z * 8));
            else if (dim.equals("overworld")) out.add(L("Nether") + " " + num(x / 8) + ", " + num(z / 8));
        }
        return out;
    }

    @Override
    protected int lineColor(int index, String line) {
        if (axisColors.isOn() && !singleLine.isOn()) {
            if (index == 0) return xColor.color();
            if (index == 1) return yColor.color();
            if (index == 2) return zColor.color();
        }
        return super.lineColor(index, line);
    }
}
