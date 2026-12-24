package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.FogChanger;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//#if MC < 1.21.6
import net.minecraft.client.renderer.FogRenderer;
//#endif
//#if MC >= 1.21.2 && MC < 1.21.6
import net.minecraft.client.renderer.FogParameters;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#elif MC < 1.21.2
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

/** Fog: 안개 거리 바꾸기 / 없애기 (1.21.5 까지) */
//#if MC >= 1.21.6
@Mixin(Camera.class)
public abstract class BackgroundRendererMixin {
}
//#else
@Mixin(FogRenderer.class)
public abstract class BackgroundRendererMixin {
    //#if MC >= 1.21.2
    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
    private static void cwoclient$fog(Camera camera, FogRenderer.FogMode fogType, Vector4f color, float viewDistance,
                                      boolean thickenFog, float tickDelta, CallbackInfoReturnable<FogParameters> cir) {
        FogChanger f = CwoClient.active(FogChanger.class);
        FogParameters fog = cir.getReturnValue();
        if (f == null || fog == FogParameters.NO_FOG || f.blocked(camera.getEntity())) return;
        float[] r = f.adjust(fog.start(), fog.end(), camera.getFluidInCamera(), fogType == FogRenderer.FogMode.FOG_TERRAIN, viewDistance, thickenFog);
        if (r != null) cir.setReturnValue(new FogParameters(r[0], r[1], fog.shape(), fog.red(), fog.green(), fog.blue(), fog.alpha()));
    }
    //#else
    @Inject(method = "setupFog", at = @At("RETURN"))
    private static void cwoclient$fog(Camera camera, FogRenderer.FogMode fogType, float viewDistance, boolean thickenFog,
                                      float tickDelta, CallbackInfo ci) {
        FogChanger f = CwoClient.active(FogChanger.class);
        if (f == null || f.blocked(camera.getEntity())) return;
        float[] r = f.adjust(RenderSystem.getShaderFogStart(), RenderSystem.getShaderFogEnd(), camera.getFluidInCamera(),
                fogType == FogRenderer.FogMode.FOG_TERRAIN, viewDistance, thickenFog);
        if (r != null) {
            RenderSystem.setShaderFogStart(r[0]);
            RenderSystem.setShaderFogEnd(r[1]);
        }
    }
    //#endif
}
//#endif
