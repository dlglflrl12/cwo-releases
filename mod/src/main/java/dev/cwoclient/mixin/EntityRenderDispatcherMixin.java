package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.pvp.Hitboxes;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hitboxes: 상자 색 (빨강·초록·파랑 인자를 바꿈) */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    //#if MC >= 1.21 && MC < 1.21.5
    @ModifyVariable(method = "renderHitbox", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static float cwoclient$red(float v) {
        Hitboxes h = CwoClient.active(Hitboxes.class);
        return h != null ? h.r() : v;
    }

    @ModifyVariable(method = "renderHitbox", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private static float cwoclient$green(float v) {
        Hitboxes h = CwoClient.active(Hitboxes.class);
        return h != null ? h.g() : v;
    }

    @ModifyVariable(method = "renderHitbox", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private static float cwoclient$blue(float v) {
        Hitboxes h = CwoClient.active(Hitboxes.class);
        return h != null ? h.b() : v;
    }
    //#endif
}
