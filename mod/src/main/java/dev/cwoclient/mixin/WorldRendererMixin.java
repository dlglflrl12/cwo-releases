package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.BlockOutline;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Block Outline: 테두리 색 */
@Mixin(LevelRenderer.class)
public abstract class WorldRendererMixin {
    //#if MC >= 1.21.2
    //#if MC >= 26.2
    @ModifyVariable(method = "submitHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    //#else
    @ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    //#endif
    private int cwoclient$outlineColor(int color) {
        BlockOutline b = CwoClient.active(BlockOutline.class);
        return b != null ? b.color.color() : color;
    }
    //#endif
}
