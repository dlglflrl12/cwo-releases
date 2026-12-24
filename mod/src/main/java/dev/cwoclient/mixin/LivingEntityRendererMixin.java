package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.OwnNametag;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Own Nametag: 3인칭에서 내 이름표 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    //#if MC >= 1.21.2
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("RETURN"), cancellable = true)
    private void cwoclient$ownLabel(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
    //#else
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"), cancellable = true)
    private void cwoclient$ownLabel(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
    //#endif
        if (cir.getReturnValueZ()) return;
        OwnNametag n = CwoClient.active(OwnNametag.class);
        if (n != null && n.show(entity)) cir.setReturnValue(true);
    }
}
