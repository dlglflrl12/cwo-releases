package dev.cwoclient.mixin;

import dev.cwoclient.module.impl.ChatTweaks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {
    //#if MC >= 1.20.5
    private static final String LEAVE = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V";
    //#elif MC >= 1.20.2
    private static final String LEAVE = "disconnect(Lnet/minecraft/client/gui/screens/Screen;)V";
    //#else
    private static final String LEAVE = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V";
    //#endif

    /** Chat 모드의 "Keep Chat on Leave"용: 서버를 나가는 동안 표시 */
    @Inject(method = LEAVE, at = @At("HEAD"))
    private void cwoclient$leaveStart(CallbackInfo ci) {
        ChatTweaks.leaving++;
    }

    @Inject(method = LEAVE, at = @At("RETURN"))
    private void cwoclient$leaveEnd(CallbackInfo ci) {
        ChatTweaks.leaving = Math.max(0, ChatTweaks.leaving - 1);
    }
}
