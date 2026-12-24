package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.ItemInfo;
import dev.cwoclient.module.impl.ShulkerTooltip;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 아이템 설명 바꾸기(Item Info)와, 화면을 다 그린 뒤 셜커 미리보기 */
@Mixin(Screen.class)
public abstract class ItemTooltipMixin {
    @Inject(method = "getTooltipFromItem", at = @At("RETURN"), cancellable = true)
    private static void cwoclient$tooltip(Minecraft mc, ItemStack stack, CallbackInfoReturnable<List<Component>> cir) {
        List<Component> lines = cir.getReturnValue();
        if (lines == null || lines.isEmpty()) return;
        ItemInfo info = CwoClient.active(ItemInfo.class);
        if (info != null) lines = info.add(stack, lines);
        ShulkerTooltip shulker = CwoClient.active(ShulkerTooltip.class);
        if (shulker != null) lines = shulker.filter(stack, lines);
        if (lines != cir.getReturnValue()) cir.setReturnValue(lines);
    }

    //#if MC >= 26.4
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void cwoclient$preview(GuiGraphics g, CallbackInfo ci) {
        int mouseX = g.mouseX(), mouseY = g.mouseY();
    //#elif MC >= 26.1
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void cwoclient$preview(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
    //#elif MC >= 1.21.9
    @Inject(method = "renderWithTooltipAndSubtitles", at = @At("TAIL"))
    private void cwoclient$preview(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
    //#else
    @Inject(method = "renderWithTooltip", at = @At("TAIL"))
    private void cwoclient$preview(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
    //#endif
        ShulkerTooltip shulker = CwoClient.active(ShulkerTooltip.class);
        if (shulker != null) shulker.draw(g, (Screen) (Object) this, mouseX, mouseY);
    }
}
