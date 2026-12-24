package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.ChatTweaks;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chat: 시간 표시, 긴 기록, 서버 옮겨도 유지 */
@Mixin(ChatComponent.class)
public abstract class ChatHudMixin {
    //#if MC >= 26.1
    private static final String ADD = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V";
    //#else
    private static final String ADD = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V";
    //#endif
    //#if MC >= 1.20.5
    private static final String TRIM1 = "addMessageToQueue", TRIM2 = "addMessageToDisplayQueue";
    //#else
    private static final String TRIM1 = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V", TRIM2 = TRIM1;
    //#endif

    @ModifyVariable(method = ADD, at = @At("HEAD"), argsOnly = true)
    private Component cwoclient$timestamp(Component message) {
        ChatTweaks c = CwoClient.active(ChatTweaks.class);
        return c != null ? c.stamp(message) : message;
    }

    @ModifyConstant(method = {TRIM1, TRIM2},
            constant = @Constant(intValue = 100))
    private int cwoclient$history(int vanilla) {
        ChatTweaks c = CwoClient.active(ChatTweaks.class);
        return c != null ? Math.max(vanilla, c.historyLimit()) : vanilla;
    }

    @Inject(method = "clearMessages", at = @At("HEAD"), cancellable = true)
    private void cwoclient$keep(boolean clearHistory, CallbackInfo ci) {
        ChatTweaks c = CwoClient.active(ChatTweaks.class);
        if (c != null && c.keep.isOn() && ChatTweaks.leaving > 0) ci.cancel();
    }
}
