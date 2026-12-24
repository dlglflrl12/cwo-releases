package dev.cwoclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.Overlays;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Screen Overlays: 낮은 불, 물속 색 숨기기 */
@Mixin(ScreenEffectRenderer.class)
public abstract class InGameOverlayRendererMixin {
    //#if MC >= 26.2
    private static final String FIRE = "submitFire", WATER = "submitWater";
    //#else
    private static final String FIRE = "renderFire", WATER = "renderWater";
    //#endif

    @Unique private static boolean cwoclient$pushed;

    //#if MC >= 26.2
    @Inject(method = FIRE, at = @At("HEAD"), cancellable = true)
    private static void cwoclient$lowFire(PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector c,
                                          net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, CallbackInfo ci) {
    //#elif MC >= 1.21.9
    @Inject(method = FIRE, at = @At("HEAD"), cancellable = true)
    private static void cwoclient$lowFire(PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource c,
                                          net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, CallbackInfo ci) {
    //#elif MC >= 1.21.4
    @Inject(method = FIRE, at = @At("HEAD"), cancellable = true)
    private static void cwoclient$lowFire(PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource c, CallbackInfo ci) {
    //#else
    @Inject(method = FIRE, at = @At("HEAD"), cancellable = true)
    private static void cwoclient$lowFire(net.minecraft.client.Minecraft mc, PoseStack matrices, CallbackInfo ci) {
    //#endif
        cwoclient$pushed = false;
        Overlays o = CwoClient.active(Overlays.class);
        if (o == null) return;
        if (o.hideFire()) { ci.cancel(); return; }
        float off = o.fireOffset();
        if (off > 0f) {
            matrices.pushPose();
            matrices.translate(0f, -off, 0f);
            cwoclient$pushed = true;
        }
    }

    //#if MC >= 26.2
    @Inject(method = FIRE, at = @At("RETURN"))
    private static void cwoclient$lowFireEnd(PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector c,
                                             net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, CallbackInfo ci) {
    //#elif MC >= 1.21.9
    @Inject(method = FIRE, at = @At("RETURN"))
    private static void cwoclient$lowFireEnd(PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource c,
                                             net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, CallbackInfo ci) {
    //#elif MC >= 1.21.4
    @Inject(method = FIRE, at = @At("RETURN"))
    private static void cwoclient$lowFireEnd(PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource c, CallbackInfo ci) {
    //#else
    @Inject(method = FIRE, at = @At("RETURN"))
    private static void cwoclient$lowFireEnd(net.minecraft.client.Minecraft mc, PoseStack matrices, CallbackInfo ci) {
    //#endif
        if (cwoclient$pushed) {
            matrices.popPose();
            cwoclient$pushed = false;
        }
    }

    @Inject(method = WATER, at = @At("HEAD"), cancellable = true)
    private static void cwoclient$underwater(CallbackInfo ci) {
        Overlays o = CwoClient.active(Overlays.class);
        if (o != null && o.underwater.isOn()) ci.cancel();
    }
}
