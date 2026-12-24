package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.Zoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: 화면을 그릴 때마다 화각에 지금 배율을 적용 (손에 든 아이템의 화각은 그대로) */
//#if MC >= 26.1
@Mixin(net.minecraft.client.Camera.class)
//#else
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
//#endif
public abstract class ZoomFovMixin {
    //#if MC >= 26.1
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void cwoclient$zoom(float tickDelta, CallbackInfoReturnable<Float> cir) {
        Zoom z = CwoClient.active(Zoom.class);
        if (z != null) cir.setReturnValue((float) z.apply(cir.getReturnValueF()));
    }
    //#elif MC >= 1.21.2
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cwoclient$zoom(net.minecraft.client.Camera camera, float tickDelta, boolean useSetting, CallbackInfoReturnable<Float> cir) {
        Zoom z = useSetting ? CwoClient.active(Zoom.class) : null;
        if (z != null) cir.setReturnValue((float) z.apply(cir.getReturnValueF()));
    }
    //#else
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cwoclient$zoom(net.minecraft.client.Camera camera, float tickDelta, boolean useSetting, CallbackInfoReturnable<Double> cir) {
        Zoom z = useSetting ? CwoClient.active(Zoom.class) : null;
        if (z != null) cir.setReturnValue(z.apply(cir.getReturnValueD()));
    }
    //#endif
}
