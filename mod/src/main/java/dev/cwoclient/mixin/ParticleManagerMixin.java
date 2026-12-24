package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.pvp.Particles;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Particles: 타격 파티클 늘리기 (+ 1.21.8 까지는 캐는 중 파티클 숨기기도 여기서) */
@Mixin(ParticleEngine.class)
public abstract class ParticleManagerMixin {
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
