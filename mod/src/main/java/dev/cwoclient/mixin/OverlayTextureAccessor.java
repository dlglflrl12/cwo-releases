package dev.cwoclient.mixin;

//#if MC < 26.4
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Hit Color: 맞았을 때 빨간 색이 들어 있는 텍스처 */
@Mixin(OverlayTexture.class)
public interface OverlayTextureAccessor {
    //#if MC < 26.4
    @Accessor("texture")
    DynamicTexture cwoclient$texture();
    //#endif
}
