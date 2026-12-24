package dev.cwoclient.mixin;

import dev.cwoclient.util.SmoothTexture;
import org.spongepowered.asm.mixin.Mixin;
//#if MC >= 1.21.11
import net.minecraft.client.gui.font.TextRenderable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//#endif

/** 1.21.11+: 화면(GUI) 글자는 그릴 때마다 "점 단위"로 정해져 있어서, Cwo 글꼴만 부드러운 보간으로 */
//#if MC >= 26.1
@Mixin(net.minecraft.client.renderer.state.gui.GlyphRenderState.class)
//#elif MC >= 1.21.11
@Mixin(net.minecraft.client.gui.render.state.GlyphRenderState.class)
//#else
@Mixin(net.minecraft.client.Minecraft.class) // 목록(mixins.json)에 없어서 쓰이지 않음
//#endif
public abstract class GlyphRenderStateMixin {
    //#if MC >= 1.21.11
    @Shadow @Final private TextRenderable renderable;
    //#endif

    //#if MC >= 26.3
    @ModifyArg(method = "textureSetup", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/SamplerCache;getClampToEdge(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"))
    private com.mojang.renderpearl.api.textures.FilterMode cwoclient$linear(com.mojang.renderpearl.api.textures.FilterMode mode) {
        return SmoothTexture.VIEWS.contains(renderable.textureView()) ? com.mojang.renderpearl.api.textures.FilterMode.LINEAR : mode;
    }
    //#elif MC >= 1.21.11
    @ModifyArg(method = "textureSetup", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/SamplerCache;getClampToEdge(Lcom/mojang/blaze3d/textures/FilterMode;)Lcom/mojang/blaze3d/textures/GpuSampler;"))
    private com.mojang.blaze3d.textures.FilterMode cwoclient$linear(com.mojang.blaze3d.textures.FilterMode mode) {
        return SmoothTexture.VIEWS.contains(renderable.textureView()) ? com.mojang.blaze3d.textures.FilterMode.LINEAR : mode;
    }
    //#endif
}
