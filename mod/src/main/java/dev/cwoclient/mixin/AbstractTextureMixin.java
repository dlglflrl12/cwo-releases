package dev.cwoclient.mixin;

import dev.cwoclient.util.SmoothTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** 1.21.10 이하: 글자를 그릴 때마다 게임이 "점 단위"로 되돌려 놓는 것을 Cwo 글꼴에서만 막음 */
//#if MC < 1.21.11
@Mixin(net.minecraft.client.renderer.texture.AbstractTexture.class)
//#else
@Mixin(net.minecraft.client.Minecraft.class) // 목록(mixins.json)에 없어서 쓰이지 않음
//#endif
public abstract class AbstractTextureMixin {
    //#if MC < 1.21.11
    @ModifyVariable(method = "setFilter(ZZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean cwoclient$keepSmooth(boolean blur) {
        if (blur) return true;
        Object self = this;
        // 1.21.2~1.21.5 는 그림 옆의 .mcmeta "blur"도 무시함 → 우리 아이콘·모서리·로고도 여기서 부드럽게
        //#if MC >= 1.21.4
        if (self instanceof net.minecraft.client.renderer.texture.ReloadableTexture t) return t.resourceId().getNamespace().equals("cwoclient");
        //#elif MC >= 1.21.2
        if (self instanceof SimpleTextureAccessor t) return t.cwoclient$location().getNamespace().equals("cwoclient");
        //#endif
        return self instanceof SmoothTexture s && s.cwoclient$isSmooth();
    }
    //#endif
}
