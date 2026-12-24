package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.gui.CwoTitleScreen;
import dev.cwoclient.module.impl.CustomMainMenu;
import dev.cwoclient.util.Mc;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 타이틀 화면을 열려고 하면 Cwo 메인 메뉴로 바꿔치기 (26.2 부터 화면 관리가 Minecraft → Gui) */
//#if MC >= 26.2
@Mixin(net.minecraft.client.gui.Gui.class)
//#else
@Mixin(net.minecraft.client.Minecraft.class)
//#endif
public abstract class TitleScreenSwapMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void cwoclient$replaceTitle(@Nullable Screen screen, CallbackInfo ci) {
        if (screen instanceof TitleScreen && CwoClient.modules() != null
                && CwoClient.modules().get(CustomMainMenu.class).isEnabled()) {
            Mc.setScreen(new CwoTitleScreen());
            ci.cancel();
        }
    }
}
