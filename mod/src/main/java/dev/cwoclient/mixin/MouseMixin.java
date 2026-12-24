package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.Zoom;
import dev.cwoclient.util.CpsTracker;
import dev.cwoclient.util.Hotkey;
import dev.cwoclient.util.Mc;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseMixin {
    /** CPS 기록 */
    //#if MC >= 1.21.9
    @Inject(method = "onButton", at = @At("HEAD"))
    private void cwoclient$onMouseButton(long window, net.minecraft.client.input.MouseButtonInfo info, int action, CallbackInfo ci) {
        int button = info.button();
    //#else
    @Inject(method = "onPress", at = @At("HEAD"))
    private void cwoclient$onMouseButton(long window, int button, int action, int mods, CallbackInfo ci) {
    //#endif
        Hotkey.mouse(button, action != 0);
        if (action == 1 && Mc.screen() == null) {
            CpsTracker.click(Mc.mouseButton(button));
        }
    }

    /** 줌 중 스크롤 → 배율 조절 (핫바가 넘어가지 않게 취소) */
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void cwoclient$onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (CwoClient.modules() == null || Mc.screen() != null) return;
        if (CwoClient.modules().get(Zoom.class).onScroll(vertical)) ci.cancel();
    }
}
