package dev.cwoclient.mixin;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.21.2~1.21.3: 그림이 어느 모드의 것인지 */
//#if MC >= 1.21.2 && MC < 1.21.4
@Mixin(net.minecraft.client.renderer.texture.SimpleTexture.class)
//#else
@Mixin(net.minecraft.client.Minecraft.class) // 목록(mixins.json)에 없어서 쓰이지 않음
//#endif
public interface SimpleTextureAccessor {
    //#if MC >= 1.21.2 && MC < 1.21.4
    @Accessor("location")
    ResourceLocation cwoclient$location();
    //#endif
}
