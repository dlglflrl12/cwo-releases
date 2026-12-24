package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.ClearNametags;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Clear Nametags: 벽 너머로 그리는 이름표(SEE_THROUGH)의 글자색만 진하게. 이름표를 그리는 곳이 버전마다 다름 */
//#if MC >= 26.3
@Mixin(net.minecraft.client.renderer.SubmitNodeCollection.class)
//#elif MC >= 26.2
@Mixin(net.minecraft.client.renderer.feature.NameTagFeatureRenderer.Submit.class)
//#elif MC >= 1.21.9
@Mixin(net.minecraft.client.renderer.feature.NameTagFeatureRenderer.class)
//#else
@Mixin(net.minecraft.client.renderer.entity.EntityRenderer.class)
//#endif
public abstract class NametagMixin {
    //#if MC >= 26.3
    @ModifyVariable(method = "nameTag", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static int cwoclient$clear(int color, org.joml.Matrix4f pose, float x, float y, net.minecraft.util.FormattedCharSequence text, int light, int color2, int background, Font.DisplayMode mode) {
        ClearNametags n = mode == Font.DisplayMode.SEE_THROUGH ? CwoClient.active(ClearNametags.class) : null;
        return n == null ? color : n.color(color);
    }
    //#elif MC >= 26.2
    @Shadow public abstract Font.DisplayMode displayMode();

    @Inject(method = "color", at = @At("RETURN"), cancellable = true)
    private void cwoclient$clear(CallbackInfoReturnable<Integer> cir) {
        ClearNametags n = displayMode() == Font.DisplayMode.SEE_THROUGH ? CwoClient.active(ClearNametags.class) : null;
        if (n != null) cir.setReturnValue(n.color(cir.getReturnValueI()));
    }
    //#else
    //#if MC >= 26.1
    private static final String METHOD = "renderTranslucent";
    private static final String TEXT = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V";
    //#elif MC >= 1.21.9
    private static final String METHOD = "render";
    private static final String TEXT = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V";
    //#elif MC >= 1.21.6
    private static final String METHOD = "renderNameTag";
    private static final String TEXT = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V";
    //#else
    private static final String METHOD = "renderNameTag";
    private static final String TEXT = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I";
    //#endif

    @ModifyArgs(method = METHOD, at = @At(value = "INVOKE", target = TEXT))
    private void cwoclient$clear(Args args) {
        ClearNametags n = args.get(7) == Font.DisplayMode.SEE_THROUGH ? CwoClient.active(ClearNametags.class) : null;
        if (n != null) args.set(3, n.color(args.get(3)));
    }
    //#endif
}
