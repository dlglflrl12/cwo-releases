package dev.cwoclient.mixin;

import dev.cwoclient.util.SmoothTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 글자 그림판 이름을 보고 Cwo 글꼴인지 기억 → 바로 뒤에 FontTextureMixin이 씀 */
@Mixin(GlyphRenderTypes.class)
public abstract class GlyphRenderTypesMixin {
    //#if MC >= 26.2
    @Inject(method = "createForGrayscaleTexture", at = @At("HEAD"))
    //#else
    @Inject(method = "createForIntensityTexture", at = @At("HEAD"))
    //#endif
    private static void cwoclient$mark(ResourceLocation id, CallbackInfoReturnable<GlyphRenderTypes> cir) {
        SmoothTexture.Next.smooth = id.getNamespace().equals("cwoclient");
    }
}
