package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;

/** TNT, 크리퍼, 엔드 수정, 침대 같은 폭발의 이펙트 숨기기 (보이는 것만. 피해와 소리는 그대로) */
public class HideExplosions extends Module {
    private final BoolSetting cloud = add(new BoolSetting("cloud", "Hide Blast Cloud", true)).desc("The big white puffs in the middle");
    private final BoolSetting smoke = add(new BoolSetting("smoke", "Hide Smoke", true))
            .desc("Smoke flying out of an explosion. Torches, fires and mobs keep theirs");
    private final BoolSetting wind = add(new BoolSetting("wind", "Hide Wind Bursts", false)).desc("Wind charges and the Breeze");

    /** 지금 폭발을 처리하는 중 (이때 생기는 연기만 폭발 연기) — 게임 스레드에서만 씀 */
    public static boolean exploding;
    /** 자동 검사용: 터진 횟수, 숨긴 개수, 숨기지 않은 연기 개수 */
    public static int seen, hidden, passed;

    private enum Kind { CLOUD, SMOKE, WIND, OTHER }
    private static final Map<ParticleType<?>, Kind> KINDS = new IdentityHashMap<>();

    public HideExplosions() {
        super("explosions", "Hide Explosions", "No more white clouds blocking your view when something blows up", Category.VISUAL, false);
    }

    private static Kind kind(ParticleType<?> type) {
        if (type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER) return Kind.CLOUD;
        if (type == ParticleTypes.POOF || type == ParticleTypes.SMOKE) return Kind.SMOKE;
        var id = BuiltInRegistries.PARTICLE_TYPE.getKey(type); // 돌풍은 버전마다 종류가 달라서 이름으로
        return id != null && id.getPath().contains("gust") ? Kind.WIND : Kind.OTHER;
    }

    public boolean hides(ParticleOptions particle) {
        Kind kind = KINDS.computeIfAbsent(particle.getType(), HideExplosions::kind);
        boolean hide = switch (kind) {
            case CLOUD -> cloud.isOn();
            case SMOKE -> exploding && smoke.isOn();
            case WIND -> wind.isOn();
            case OTHER -> false;
        };
        if (hide) hidden++;
        else if (kind == Kind.SMOKE || kind == Kind.CLOUD) passed++;
        return hide;
    }
}
