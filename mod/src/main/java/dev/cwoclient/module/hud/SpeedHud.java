package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public class SpeedHud extends TextHudModule {
    private final ModeSetting unit = add(new ModeSetting("unit", "Unit", "blocks/s", "blocks/s", "km/h"));
    private final NumberSetting decimals = add(new NumberSetting("decimals", "Decimals", 2, 0, 3, 1));
    private final BoolSetting vertical = add(new BoolSetting("vertical", "Include Vertical", false));
    private final NumberSetting smoothing = add(new NumberSetting("smoothing", "Smoothing", 5, 1, 20, 1));

    private Vec3 lastPos;
    private double speed;

    public SpeedHud() {
        super("speed", "Speed", "Your movement speed", false, 1f, 0.70f);
    }

    @Override
    public void onTick() {
        if (mc.player == null) { lastPos = null; return; }
        Vec3 pos = mc.player.position();
        if (lastPos != null) {
            double dx = pos.x - lastPos.x, dy = pos.y - lastPos.y, dz = pos.z - lastPos.z;
            double now = Math.sqrt(dx * dx + dz * dz + (vertical.isOn() ? dy * dy : 0)) * 20.0;
            double a = 1.0 / smoothing.get();
            speed += (now - speed) * a;
        }
        lastPos = pos;
    }

    @Override
    protected List<String> lines(boolean editor) {
        if (mc.player == null && !editor) return null;
        boolean kmh = unit.is("km/h");
        double v = kmh ? speed * 3.6 : speed;
        return List.of(String.format("%." + decimals.intValue() + "f ", v) + L(kmh ? "km/h" : "b/s"));
    }
}
