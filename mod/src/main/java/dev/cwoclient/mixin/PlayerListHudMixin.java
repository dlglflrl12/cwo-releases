package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.TabList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tab List: 핑 막대 대신 숫자 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerListHudMixin {
    //#if MC >= 26.1
    @Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "renderPingIcon", at = @At("HEAD"), cancellable = true)
    //#endif
    private void cwoclient$numericPing(GuiGraphics context, int width, int x, int y, PlayerInfo entry, CallbackInfo ci) {
        TabList t = CwoClient.active(TabList.class);
        if (t != null) {
            t.drawPing(context, width, x, y, entry.getLatency());
            ci.cancel();
        }
    }
}
