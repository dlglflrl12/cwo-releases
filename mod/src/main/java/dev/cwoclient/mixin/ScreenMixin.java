package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.gui.ClickGuiScreen;
import dev.cwoclient.gui.CwoTitleScreen;
import dev.cwoclient.gui.HudEditorScreen;
import dev.cwoclient.module.impl.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Apply to All Screens" 가 켜져 있으면 인벤토리·상자·일시정지 화면 뒤 배경도 Cwo 설정대로 (흐림 / 어둡게 / 없음) */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    //#if MC >= 26.4
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void cwoclient$menuBackground(GuiGraphics ctx, CallbackInfo ci) {
    //#elif MC >= 26.1
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void cwoclient$menuBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
    //#elif MC >= 1.20.2
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void cwoclient$menuBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
    //#else
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void cwoclient$menuBackground(GuiGraphics ctx, CallbackInfo ci) {
    //#endif
        Object self = this;
        if (self instanceof ClickGuiScreen || self instanceof HudEditorScreen || self instanceof CwoTitleScreen) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return; // 타이틀 쪽 화면은 바닐라 그대로
        ClientSettings cs = CwoClient.modules() == null ? null : CwoClient.modules().get(ClientSettings.class);
        if (cs == null || !cs.allScreens.isOn()) return;
        switch (cs.menuBackground.get()) {
            case "Dim" -> {
                ctx.fill(0, 0, ((Screen) self).width, ((Screen) self).height, 0x70000000);
                ci.cancel();
            }
            case "None" -> ci.cancel();
            default -> { } // Blur: 바닐라 흐림 그대로
        }
    }
}
