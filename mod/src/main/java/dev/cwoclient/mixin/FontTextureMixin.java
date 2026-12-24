package dev.cwoclient.mixin;

import dev.cwoclient.util.SmoothTexture;
import net.minecraft.client.gui.font.FontTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cwo 글꼴의 글자 그림판만 부드러운 보간으로 */
@Mixin(FontTexture.class)
public abstract class FontTextureMixin implements SmoothTexture {
    @Unique private boolean cwoclient$smooth;

    @Override
    public boolean cwoclient$isSmooth() { return cwoclient$smooth; }

    //#if MC >= 26.3
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"))
    private com.mojang.renderpearl.api.textures.FilterMode cwoclient$linear(com.mojang.renderpearl.api.textures.FilterMode mode) {
        return SmoothTexture.Next.smooth ? com.mojang.renderpearl.api.textures.FilterMode.LINEAR : mode;
    }
    //#elif MC >= 1.21.11
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/blaze3d/textures/FilterMode;)Lcom/mojang/blaze3d/textures/GpuSampler;"))
    private com.mojang.blaze3d.textures.FilterMode cwoclient$linear(com.mojang.blaze3d.textures.FilterMode mode) {
        return SmoothTexture.Next.smooth ? com.mojang.blaze3d.textures.FilterMode.LINEAR : mode;
    }
    //#elif MC >= 1.21.5
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/textures/GpuTexture;setTextureFilter(Lcom/mojang/blaze3d/textures/FilterMode;Z)V"), index = 0)
    private com.mojang.blaze3d.textures.FilterMode cwoclient$linear(com.mojang.blaze3d.textures.FilterMode mode) {
        return SmoothTexture.Next.smooth ? com.mojang.blaze3d.textures.FilterMode.LINEAR : mode;
    }
    //#endif

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cwoclient$ready(CallbackInfo ci) {
        cwoclient$smooth = SmoothTexture.Next.smooth;
        SmoothTexture.Next.smooth = false;
        if (!cwoclient$smooth) return;
        cwoclient$clear();
        //#if MC >= 26.4
        VIEWS.add(texture.textureView());
        //#elif MC >= 1.21.11
        VIEWS.add(((net.minecraft.client.renderer.texture.AbstractTexture) (Object) this).getTextureView());
        //#endif
    }

    /**
     * 새 그림판을 투명하게 비움. 보간하면 글자 바로 옆 칸도 조금 섞이는데,
     * 그래픽카드에 따라 새 그림판에 쓰레기 값이 들어 있을 수 있어서 글자 둘레에 점이 생기지 않게 합니다.
     */
    @Unique
    private void cwoclient$clear() {
        //#if MC >= 26.2
        java.nio.ByteBuffer zero = org.lwjgl.system.MemoryUtil.memCalloc(256 * 256);
        try {
            com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(cwoclient$texture(), zero, 0, 0, 0, 0, 256, 256);
        } finally {
            org.lwjgl.system.MemoryUtil.memFree(zero);
        }
        //#else
        try (var zero = new com.mojang.blaze3d.platform.NativeImage(com.mojang.blaze3d.platform.NativeImage.Format.LUMINANCE, 256, 256, true)) {
            //#if MC >= 1.21.5
            com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(cwoclient$texture(), zero);
            //#else
            ((net.minecraft.client.renderer.texture.AbstractTexture) (Object) this).bind();
            zero.upload(0, 0, 0, false);
            //#endif
        }
        //#endif
    }

    //#if MC >= 26.4
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private net.minecraft.client.renderer.texture.TextureResources texture;

    @Unique
    private com.mojang.renderpearl.api.textures.GpuTexture cwoclient$texture() { return texture.texture(); }
    //#elif MC >= 26.3
    @Unique
    private com.mojang.renderpearl.api.textures.GpuTexture cwoclient$texture() {
        return ((net.minecraft.client.renderer.texture.AbstractTexture) (Object) this).getTexture();
    }
    //#elif MC >= 1.21.5
    @Unique
    private com.mojang.blaze3d.textures.GpuTexture cwoclient$texture() {
        return ((net.minecraft.client.renderer.texture.AbstractTexture) (Object) this).getTexture();
    }
    //#endif
}
