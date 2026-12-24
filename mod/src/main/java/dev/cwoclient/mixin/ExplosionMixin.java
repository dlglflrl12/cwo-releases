package dev.cwoclient.mixin;

import dev.cwoclient.module.impl.HideExplosions;
import dev.cwoclient.util.Mc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hide Explosions: 폭발이 연기를 만드는 동안 표시해 둠. 1.21.9 부터는 폭발 연기를 모아 두었다가 틱마다 조금씩 만듦 */
//#if MC >= 1.21.9
@Mixin(net.minecraft.client.multiplayer.ClientExplosionTracker.class)
//#else
@Mixin(net.minecraft.client.multiplayer.ClientPacketListener.class)
//#endif
public abstract class ExplosionMixin {
    //#if MC >= 1.21.9
    private static final String METHOD = "tick";
    //#else
    private static final String METHOD = "handleExplosion";
    //#endif

    @Inject(method = METHOD, at = @At("HEAD"))
    private void cwoclient$explosionStart(CallbackInfo ci) {
        // 통신 스레드에서 먼저 한 번 불렸다가 게임 스레드로 넘어오므로, 게임 스레드일 때만
        if (Mc.mc().isSameThread()) HideExplosions.exploding = true;
    }

    @Inject(method = METHOD, at = @At("RETURN"))
    private void cwoclient$explosionEnd(CallbackInfo ci) {
        if (Mc.mc().isSameThread()) HideExplosions.exploding = false;
    }
}
