package dev.cwoclient.mixin;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.BossBarTweaks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Boss Bar: 숨기기 / 크기 (화면 위 가운데 기준) */
@Mixin(BossHealthOverlay.class)
public abstract class BossBarHudMixin {
    //#if MC >= 26.1
    private static final String RENDER = "extractRenderState";
    //#else
    private static final String RENDER = "render";
    //#endif

    @Unique private boolean cwoclient$pushed;

    @Inject(method = RENDER, at = @At("HEAD"), cancellable = true)
    private void cwoclient$start(GuiGraphics context, CallbackInfo ci) {
        cwoclient$pushed = false;
        BossBarTweaks b = CwoClient.active(BossBarTweaks.class);
        if (b == null) return;
        if (b.hide.isOn()) { ci.cancel(); return; }
        float s = b.scale.floatValue() / 100f;
        if (s == 1f) return;
        float cx = context.guiWidth() / 2f;
        Draw.push(context);
        Draw.translate(context, cx, 0f);
        Draw.scale(context, s, s);
        Draw.translate(context, -cx, 0f);
        cwoclient$pushed = true;
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void cwoclient$end(GuiGraphics context, CallbackInfo ci) {
        if (cwoclient$pushed) {
            Draw.pop(context);
            cwoclient$pushed = false;
        }
    }
}
