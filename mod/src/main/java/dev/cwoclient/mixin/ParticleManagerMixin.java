package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.HideExplosions;
import dev.cwoclient.module.pvp.Particles;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hide Explosions: 폭발 파티클 막기. Particles: 타격 파티클 늘리기 (+ 1.21.8 까지는 캐는 중 파티클 숨기기도 여기서) */
@Mixin(ParticleEngine.class)
public abstract class ParticleManagerMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void cwoclient$explosions(ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz, CallbackInfoReturnable<Particle> cir) {
        if (particle == net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER) HideExplosions.seen++;
        HideExplosions h = CwoClient.active(HideExplosions.class);
        if (h != null && h.hides(particle)) cir.setReturnValue(null); // 바닐라도 못 만들면 null 을 돌려줌
    }

    //#if MC < 1.21.9
    @Inject(method = "crack", at = @At("HEAD"), cancellable = true)
    private void cwoclient$blockMining(CallbackInfo ci) {
        Particles p = CwoClient.active(Particles.class);
        if (p != null && !p.blockMining.isOn()) ci.cancel();
    }
    //#endif

    @Inject(method = "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;)V", at = @At("HEAD"))
    private void cwoclient$moreHits(Entity entity, ParticleOptions effect, CallbackInfo ci) {
        Particles p = CwoClient.active(Particles.class);
        if (p != null) p.multiply(entity, effect);
    }
}
