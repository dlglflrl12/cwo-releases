package dev.cwoclient.module.pvp;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/**
 * 머리 위에 체력 표시. 이름표가 있으면 그 옆에, 없는 몹은 체력만.
 * 벽 뒤에 있거나 투명하거나 이름이 숨겨진 플레이어의 체력은 보여 주지 않음.
 */
public class HealthIndicator extends Module {
    private final ModeSetting style = add(new ModeSetting("style", "Style", "Number", "Number", "Hearts", "Percent"));
    private final BoolSetting players = add(new BoolSetting("players", "Players", true));
    private final BoolSetting mobs = add(new BoolSetting("mobs", "Mobs", true));
    private final BoolSetting fullMobs = add(new BoolSetting("fullMobs", "Mobs at Full Health", false)).desc("Off = a mob's health shows up once it is hurt");
    private final NumberSetting distance = add(new NumberSetting("distance", "Distance", 32, 4, 64, 2).unit(" blocks"));

    /** 자동 검사용: 체력을 붙인 적 있는 대상 */
    public static final Map<Integer, String> SHOWN = new HashMap<>();
    private final Map<Integer, Integer> sight = new HashMap<>(); // 대상 → (확인한 틱 * 2 + 보이면 1)

    public HealthIndicator() {
        super("health", "Health Indicator", "Shows health above players and mobs you can see", Category.PVP, false);
    }

    /** name: 바닐라가 보여 주려던 이름 (없으면 null). 표시할 것이 없으면 name 그대로 */
    public Component label(Entity entity, Component name) {
        if (!(entity instanceof LivingEntity living) || entity instanceof ArmorStand || entity == mc.player || mc.player == null || !living.isAlive()) return name;
        boolean player = entity instanceof Player;
        float hp = living.getHealth(), max = Math.max(1, living.getMaxHealth());
        if (player ? !players.isOn() || name == null : !mobs.isOn() || hp >= max && !fullMobs.isOn()) return name;
        if (entity.distanceToSqr((Entity) mc.player) > distance.get() * distance.get() || entity.isInvisibleTo(mc.player) || !canSee(living)) return name;

        MutableComponent health = health(hp + living.getAbsorptionAmount(), hp, max);
        if (SHOWN.size() < 100) SHOWN.put(entity.getId(), health.getString());
        return name == null ? health : Component.empty().append(name).append(" ").append(health);
    }

    private MutableComponent health(float total, float hp, float max) {
        float part = hp / max;
        int color = part > 0.66f ? 0x4ADE80 : part > 0.33f ? 0xFBBF24 : 0xF87171;
        if (style.is("Hearts")) {
            int full = Math.max(1, Math.min(10, (int) Math.ceil(part * 10)));
            return text("❤".repeat(full), 0xFF5555).append(text("❤".repeat(10 - full), 0x55555F));
        }
        if (style.is("Percent")) return text(Math.max(1, Math.round(part * 100)) + "%", color);
        String n = String.format(Locale.ROOT, "%.1f", total).replace(".0", ""); // 노란 하트까지 더한 수
        return text(n, color).append(text("❤", 0xFF5555));
    }

    private static MutableComponent text(String s, int color) {
        return Component.literal(s).setStyle(Style.EMPTY.withColor(color));
    }

    /** 눈에 보이는지. 매 프레임 확인하면 무거워서 대상마다 4틱에 한 번만 */
    private boolean canSee(LivingEntity e) {
        int now = mc.player.tickCount;
        Integer last = sight.get(e.getId());
        if (last != null && now - (last >> 1) >= 0 && now - (last >> 1) < 4) return (last & 1) == 1;
        if (sight.size() > 512) sight.clear();
        boolean see = mc.player.hasLineOfSight(e);
        sight.put(e.getId(), now << 1 | (see ? 1 : 0));
        return see;
    }
}
