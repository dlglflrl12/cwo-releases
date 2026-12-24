package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.pvp.SwingAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swing Speed: 내 손 휘두르기 길이(틱) */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    //#if MC >= 26.3
    private static final String DURATION = "getModifiedSwingDuration";
    //#else
    private static final String DURATION = "getCurrentSwingDuration";
    //#endif

    @Inject(method = DURATION, at = @At("RETURN"), cancellable = true)
    private void cwoclient$swingSpeed(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this != Minecraft.getInstance().player) return;
        SwingAnimation s = CwoClient.active(SwingAnimation.class);
        if (s != null) cir.setReturnValue(s.duration(cir.getReturnValueI()));
    }
}
