package dev.cwoclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cwoclient.CwoClient;
import dev.cwoclient.module.pvp.HurtCam;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hurt Cam: 맞았을 때 화면 기울기 세기 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    //#if MC >= 26.1
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void cwoclient$hurtCam(net.minecraft.client.renderer.state.level.CameraRenderState state, PoseStack matrices, CallbackInfo ci) {
        float tickDelta = net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
    //#else
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void cwoclient$hurtCam(PoseStack matrices, float tickDelta, CallbackInfo ci) {
    //#endif
        HurtCam h = CwoClient.active(HurtCam.class);
        if (h != null) {
            h.apply(matrices, tickDelta);
            ci.cancel();
        }
    }
}
