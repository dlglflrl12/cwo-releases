package dev.cwoclient.module.pvp;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** 파티클 정리·강화 (루나의 Particle Changer 비슷하게) */
public class Particles extends Module {
    public final BoolSetting blockBreak = add(new BoolSetting("blockBreak", "Block Break Particles", false))
            .desc("Pieces that fly out when a block breaks. Off = hidden");
    public final BoolSetting blockMining = add(new BoolSetting("blockMining", "Mining Particles", false))
            .desc("Small bits while you're still mining a block. Off = hidden");
    public final NumberSetting multiplier = add(new NumberSetting("multiplier", "Hit Particle Amount", 1, 1, 10, 1).unit("x"))
            .desc("More crit / sharpness particles on every hit");
    public final BoolSetting alwaysCrit = add(new BoolSetting("alwaysCrit", "Always Show Crits", false))
            .desc("Show crit particles on every hit, not only real crits (visual only)");
    public final BoolSetting alwaysSharp = add(new BoolSetting("alwaysSharp", "Always Show Sharpness", false))
            .desc("Show the blue enchanted-hit particles on every hit");

    /** 우리가 추가로 만드는 중이면 다시 늘리지 않게 */
    private static boolean spawning;

    public Particles() {
        super("particles", "Particles", "Hide block particles or get more hit particles", Category.PVP, false);
    }

    public void onAttack(Entity target) {
        if (!(target instanceof LivingEntity living) || !living.isAlive() || mc.particleEngine == null) return;
        if (alwaysCrit.isOn()) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
        if (alwaysSharp.isOn()) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
    }

    /** 타격 파티클이 하나 생길 때 몇 개를 더 만들지 */
    public void multiply(Entity entity, ParticleOptions effect) {
        if (spawning || multiplier.intValue() <= 1) return;
        if (effect != ParticleTypes.CRIT && effect != ParticleTypes.ENCHANTED_HIT) return;
        spawning = true;
        try {
            for (int i = 1; i < multiplier.intValue(); i++) mc.particleEngine.createTrackingEmitter(entity, effect);
        } finally {
            spawning = false;
        }
    }
}
