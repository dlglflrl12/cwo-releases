package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.pvp.Particles;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Particles: 블록이 부서질 때 / (1.21.9+) 캐는 중 파티클 숨기기 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
    private void cwoclient$blockBreak(CallbackInfo ci) {
        Particles p = CwoClient.active(Particles.class);
        if (p != null && !p.blockBreak.isOn()) ci.cancel();
    }

    //#if MC >= 1.21.9
    //#if MC >= 26.3
    @Inject(method = "addBreakingBlockEffects", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "addBreakingBlockEffect", at = @At("HEAD"), cancellable = true)
    //#endif
    private void cwoclient$blockMining(CallbackInfo ci) {
        Particles p = CwoClient.active(Particles.class);
        if (p != null && !p.blockMining.isOn()) ci.cancel();
    }
    //#endif
}
