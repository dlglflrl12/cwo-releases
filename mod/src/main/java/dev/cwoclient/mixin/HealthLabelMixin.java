package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.pvp.HealthIndicator;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Health Indicator: 이름표에 체력 붙이기, 이름표가 없는 몹에는 체력만 띄우기 */
@Mixin(EntityRenderer.class)
public abstract class HealthLabelMixin {
    //#if MC >= 1.21.2
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("TAIL"))
    private void cwoclient$health(Entity entity, net.minecraft.client.renderer.entity.state.EntityRenderState state, float delta, CallbackInfo ci) {
        HealthIndicator h = CwoClient.active(HealthIndicator.class);
        if (h == null) return;
        boolean named = state.nameTag != null;
        state.nameTag = h.label(entity, state.nameTag);
        if (!named && state.nameTag != null) {
            state.nameTagAttachment = entity.getAttachments().getNullable(net.minecraft.world.entity.EntityAttachment.NAME_TAG, 0, entity.getYRot(delta));
        }
    }
    //#else
    @Shadow protected abstract boolean shouldShowName(Entity entity);

    private boolean cwoclient$named;

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;shouldShowName(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean cwoclient$showHealth(EntityRenderer<?> self, Entity entity) {
        cwoclient$named = shouldShowName(entity);
        HealthIndicator h = CwoClient.active(HealthIndicator.class);
        return cwoclient$named || h != null && h.label(entity, null) != null;
    }

    //#if MC >= 1.20.5
    @ModifyArg(method = "render", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;renderNameTag(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V"))
    private Component cwoclient$health(Entity entity, Component name, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, float delta) {
    //#else
    @ModifyArg(method = "render", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;renderNameTag(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private Component cwoclient$health(Entity entity, Component name, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
    //#endif
        HealthIndicator h = CwoClient.active(HealthIndicator.class);
        if (h == null) return name;
        Component label = h.label(entity, cwoclient$named ? name : null);
        return label == null ? name : label;
    }
    //#endif
}
