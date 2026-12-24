package dev.cwoclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cwoclient.CwoClient;
import dev.cwoclient.module.pvp.HandView;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC >= 1.21.9
import net.minecraft.client.renderer.SubmitNodeCollector;
//#else
import net.minecraft.client.renderer.MultiBufferSource;
//#endif

/** Hand View: 1인칭 아이템/팔 위치, 오프핸드 숨기기, 장착 애니메이션 끄기 (26.3 부터 클래스 이름 FirstPersonHandsAndItemsRenderer) */
@Mixin(ItemInHandRenderer.class)
public abstract class HeldItemRendererMixin {
    //#if MC >= 26.3
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void cwoclient$hideOffhand(net.minecraft.client.renderer.state.level.PlayerRenderState player,
                                       net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState state,
                                       float tickDelta, float pitch, InteractionHand hand, float swingProgress,
                                       net.minecraft.world.item.ItemStack item, float equipProgress, PoseStack matrices,
                                       SubmitNodeCollector collector, int light, CallbackInfo ci) {
    //#elif MC >= 26.2
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void cwoclient$hideOffhand(net.minecraft.client.player.AbstractClientPlayer player, float tickDelta, float pitch,
                                       InteractionHand hand, float swingProgress, net.minecraft.world.item.ItemStack item,
                                       float equipProgress, PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci) {
    //#elif MC >= 1.21.9
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void cwoclient$hideOffhand(net.minecraft.client.player.AbstractClientPlayer player, float tickDelta, float pitch,
                                       InteractionHand hand, float swingProgress, net.minecraft.world.item.ItemStack item,
                                       float equipProgress, PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci) {
    //#else
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void cwoclient$hideOffhand(net.minecraft.client.player.AbstractClientPlayer player, float tickDelta, float pitch,
                                       InteractionHand hand, float swingProgress, net.minecraft.world.item.ItemStack item,
                                       float equipProgress, PoseStack matrices, MultiBufferSource vertexConsumers, int light, CallbackInfo ci) {
    //#endif
        HandView h = CwoClient.active(HandView.class);
        if (h != null && hand == InteractionHand.OFF_HAND && h.hideOffhand.isOn()) ci.cancel();
    }

    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void cwoclient$itemPosition(PoseStack matrices, HumanoidArm arm, float equipProgress, CallbackInfo ci) {
        HandView h = CwoClient.active(HandView.class);
        if (h != null) h.applyItem(matrices, arm);
    }

    @ModifyVariable(method = "applyItemArmTransform", at = @At("HEAD"), argsOnly = true)
    private float cwoclient$noEquipDip(float equipProgress) {
        HandView h = CwoClient.active(HandView.class);
        return h != null && !h.equipAnim.isOn() ? 0f : equipProgress;
    }

    //#if MC >= 26.4
    private static final String ARM = "submitPlayerArm";
    @Inject(method = ARM, at = @At("HEAD"))
    private void cwoclient$armPosition(PoseStack matrices, SubmitNodeCollector collector, int light, float equipProgress,
                                       float swingProgress, InteractionHand hand, HumanoidArm arm,
                                       net.minecraft.client.renderer.state.level.PlayerRenderState player, CallbackInfo ci) {
    //#elif MC >= 26.3
    private static final String ARM = "renderPlayerArm";
    @Inject(method = ARM, at = @At("HEAD"))
    private void cwoclient$armPosition(PoseStack matrices, SubmitNodeCollector collector, int light, float equipProgress,
                                       float swingProgress, HumanoidArm arm,
                                       net.minecraft.client.renderer.state.level.PlayerRenderState player, CallbackInfo ci) {
    //#elif MC >= 1.21.9
    private static final String ARM = "renderPlayerArm";
    @Inject(method = ARM, at = @At("HEAD"))
    private void cwoclient$armPosition(PoseStack matrices, SubmitNodeCollector collector, int light, float equipProgress,
                                       float swingProgress, HumanoidArm arm, CallbackInfo ci) {
    //#else
    private static final String ARM = "renderPlayerArm";
    @Inject(method = ARM, at = @At("HEAD"))
    private void cwoclient$armPosition(PoseStack matrices, MultiBufferSource vertexConsumers, int light, float equipProgress,
                                       float swingProgress, HumanoidArm arm, CallbackInfo ci) {
    //#endif
        HandView h = CwoClient.active(HandView.class);
        if (h != null) h.applyArm(matrices, arm);
    }

    @ModifyVariable(method = ARM, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float cwoclient$armNoEquipDip(float equipProgress) {
        HandView h = CwoClient.active(HandView.class);
        return h != null && !h.equipAnim.isOn() ? 0f : equipProgress;
    }
}
