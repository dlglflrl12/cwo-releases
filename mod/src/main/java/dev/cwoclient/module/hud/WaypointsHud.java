package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.WaypointManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Mth;

/** 저장한 웨이포인트까지의 거리와 방향 화살표. /wp 명령어 또는 B키로 추가 */
public class WaypointsHud extends TextHudModule {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private final NumberSetting maxShown = add(new NumberSetting("max", "Max Shown", 5, 1, 15, 1));
    private final ModeSetting sort = add(new ModeSetting("sort", "Sort By", "Distance", "Distance", "Name", "Newest"));
    private final BoolSetting arrows = add(new BoolSetting("arrows", "Direction Arrow", true));
    private final BoolSetting coords = add(new BoolSetting("coords", "Show Coordinates", false));
    private final BoolSetting height = add(new BoolSetting("height", "Height Difference", false));
    private final NumberSetting maxDistance = add(new NumberSetting("maxDistance", "Max Distance", 0, 0, 10000, 100).unit("m"));

    public WaypointsHud() {
        super("waypoints", "Waypoints", "Distance and direction to saved spots (/wp, B key)", true, 1f, 0.5f);
        align.set("Left");
    }

    @Override
    protected List<String> lines(boolean editor) {
        if (mc.player == null) return editor ? List.of("Home  " + L("120m ↗")) : null;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        float yaw = mc.player.getYRot();

        List<WaypointManager.Waypoint> list = new ArrayList<>(WaypointManager.visible());
        switch (sort.get()) {
            case "Name" -> list.sort(Comparator.comparing(w -> w.name.toLowerCase()));
            case "Newest" -> java.util.Collections.reverse(list);
            default -> list.sort(Comparator.comparingDouble(w -> dist2(w, px, pz)));
        }

        List<String> out = new ArrayList<>();
        for (var w : list) {
            if (out.size() >= maxShown.intValue()) break;
            double dx = w.x + 0.5 - px, dz = w.z + 0.5 - pz;
            int dist = (int) Math.sqrt(dx * dx + dz * dz);
            if (maxDistance.intValue() > 0 && dist > maxDistance.intValue()) continue;
            StringBuilder sb = new StringBuilder(w.name).append("  ").append(MARK).append(dist).append("m");
            if (height.isOn()) {
                int dy = (int) Math.round(w.y - py);
                sb.append(dy >= 0 ? " +" : " ").append(dy);
            }
            if (arrows.isOn()) {
                float target = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float diff = Mth.wrapDegrees(target - yaw);
                sb.append(" ").append(ARROWS[Math.floorMod(Math.round(diff / 45f), 8)]);
            }
            sb.append(MARK);
            if (coords.isOn()) sb.append("  ").append(w.x).append(", ").append(w.y).append(", ").append(w.z);
            out.add(sb.toString());
        }
        if (out.isEmpty() && editor) out.add("No waypoints (press B)");
        return out;
    }

    private static double dist2(WaypointManager.Waypoint w, double px, double pz) {
        double dx = w.x - px, dz = w.z - pz;
        return dx * dx + dz * dz;
    }
}
