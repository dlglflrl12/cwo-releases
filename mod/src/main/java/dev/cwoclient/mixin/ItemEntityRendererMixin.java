package dev.cwoclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cwoclient.CwoClient;
import dev.cwoclient.util.Mc;
import dev.cwoclient.module.impl.RetroItems;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
//#if MC >= 1.21.2
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
//#endif
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Retro Items: 바닐라는 떨어진 아이템을 시간에 따라 Y축으로 돌리는데(matrices.multiply(회전)),
 * 그 회전 대신 "카메라를 바라보는 회전"을 넣습니다. 그 바로 뒤에 크기/납작하게를 적용.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    //#if MC >= 26.1
    private static final String RENDER = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";
    //#elif MC >= 1.21.9
    private static final String RENDER = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V";
    //#elif MC >= 1.21.2
    private static final String RENDER = "render(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
    //#else
    private static final String RENDER = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
    //#endif
    //#if MC >= 26.3
    private static final String SPIN = "Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lcom/mojang/math/Axis;F)V";
    //#elif MC >= 1.21.5
    private static final String SPIN = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionfc;)V";
    //#else
    private static final String SPIN = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V";
    //#endif

    //#if MC >= 26.3
    /** 26.3+: 바닐라는 (축, 각도)로 돌려서, 각도를 0으로 만들고 아래에서 카메라 쪽으로 직접 돌림 */
    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = SPIN), index = 1)
    private float cwoclient$noSpin(float angle) {
        return CwoClient.active(RetroItems.class) != null ? 0f : angle;
    }
    //#else
    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = SPIN))
    //#if MC >= 1.21.5
    private org.joml.Quaternionfc cwoclient$faceCamera(org.joml.Quaternionfc spin) {
    //#else
    private Quaternionf cwoclient$faceCamera(Quaternionf spin) {
    //#endif
        RetroItems r = CwoClient.active(RetroItems.class);
        if (r == null) return spin;
        return cwoclient$facing(r);
    }
    //#endif

    private static Quaternionf cwoclient$facing(RetroItems r) {
        // 아이템 앞면(+Z)이 카메라 쪽을 보게: Y로 (180 - 카메라 yaw), 화면 모드면 위아래(pitch)도 맞춤
        Quaternionf q = new Quaternionf().rotationY((float) Math.toRadians(180f - Mc.camYaw()));
        if (r.faceScreen()) q.rotateX((float) Math.toRadians(-Mc.camPitch()));
        return q;
    }

    @Inject(method = RENDER, at = @At(value = "INVOKE", target = SPIN, shift = At.Shift.AFTER))
    //#if MC >= 26.1
    private void cwoclient$sizeAndFlat(ItemEntityRenderState state, PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector collector,
                                       net.minecraft.client.renderer.state.level.CameraRenderState camera, CallbackInfo ci) {
    //#elif MC >= 1.21.9
    private void cwoclient$sizeAndFlat(ItemEntityRenderState state, PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector collector,
                                       net.minecraft.client.renderer.state.CameraRenderState camera, CallbackInfo ci) {
    //#elif MC >= 1.21.2
    private void cwoclient$sizeAndFlat(ItemEntityRenderState state, PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource vertexConsumers,
                                       int light, CallbackInfo ci) {
    //#else
    private void cwoclient$sizeAndFlat(net.minecraft.world.entity.item.ItemEntity entity, float yaw, float tickDelta, PoseStack matrices,
                                       net.minecraft.client.renderer.MultiBufferSource vertexConsumers, int light, CallbackInfo ci) {
    //#endif
        RetroItems r = CwoClient.active(RetroItems.class);
        if (r == null) return;
        //#if MC >= 26.3
        matrices.rotate(cwoclient$facing(r));
        //#endif
        float s = r.size.floatValue() / 100f;
        float z = r.flatBlocks.isOn() ? s * 0.06f : s;
        if (s != 1f || z != 1f) matrices.scale(s, s, z);
    }
}
