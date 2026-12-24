package dev.cwoclient.mixin;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.CwoClient;
import dev.cwoclient.module.hud.PotionEffectsHud;
import dev.cwoclient.module.impl.CustomCrosshair;
import dev.cwoclient.module.impl.ChatTweaks;
import dev.cwoclient.module.impl.Overlays;
import dev.cwoclient.module.impl.ScoreboardTweaks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 게임 HUD (26.2 부터 클래스 이름이 Hud) */
//#if MC >= 26.2
@Mixin(net.minecraft.client.gui.Hud.class)
//#else
@Mixin(net.minecraft.client.gui.Gui.class)
//#endif
public class InGameHudMixin {
    //#if MC >= 26.1
    private static final String CROSSHAIR = "extractCrosshair", EFFECTS = "extractEffects", TEXTURE = "extractTextureOverlay",
            VIGNETTE = "extractVignette", PORTAL = "extractPortalOverlay";
    //#else
    private static final String CROSSHAIR = "renderCrosshair", EFFECTS = "renderEffects", TEXTURE = "renderTextureOverlay",
            VIGNETTE = "renderVignette", PORTAL = "renderPortalOverlay";
    //#endif

    /** 커스텀 조준점이 켜져 있으면 바닐라 조준점 대신 그리기 */
    //#if MC >= 26.4 || MC < 1.20.5
    @Inject(method = CROSSHAIR, at = @At("HEAD"), cancellable = true)
    private void cwoclient$crosshair(GuiGraphics context, CallbackInfo ci) {
    //#elif MC >= 1.21
    @Inject(method = CROSSHAIR, at = @At("HEAD"), cancellable = true)
    private void cwoclient$crosshair(GuiGraphics context, net.minecraft.client.DeltaTracker tickCounter, CallbackInfo ci) {
    //#else
    @Inject(method = CROSSHAIR, at = @At("HEAD"), cancellable = true)
    private void cwoclient$crosshair(GuiGraphics context, float tickDelta, CallbackInfo ci) {
    //#endif
        if (CwoClient.modules() == null) return;
        CustomCrosshair c = CwoClient.modules().get(CustomCrosshair.class);
        if (c.isEnabled()) {
            c.render(context);
            ci.cancel();
        }
    }

    /** 포션 HUD를 쓰면 오른쪽 위 바닐라 효과 아이콘 숨기기 */
    @Inject(method = EFFECTS, at = @At("HEAD"), cancellable = true)
    private void cwoclient$hideEffects(CallbackInfo ci) {
        if (CwoClient.modules() == null) return;
        PotionEffectsHud p = CwoClient.modules().get(PotionEffectsHud.class);
        if (p.isEnabled() && p.hideVanilla.isOn()) ci.cancel();
    }

    // ---------- Screen Overlays ----------
    @Inject(method = TEXTURE, at = @At("HEAD"), cancellable = true)
    private void cwoclient$overlay(GuiGraphics context, ResourceLocation texture, float opacity, CallbackInfo ci) {
        Overlays o = CwoClient.active(Overlays.class);
        if (o != null && o.hideTexture(texture)) ci.cancel();
    }

    @Inject(method = VIGNETTE, at = @At("HEAD"), cancellable = true)
    private void cwoclient$vignette(CallbackInfo ci) {
        Overlays o = CwoClient.active(Overlays.class);
        if (o != null && o.vignette.isOn()) ci.cancel();
    }

    @Inject(method = PORTAL, at = @At("HEAD"), cancellable = true)
    private void cwoclient$portal(CallbackInfo ci) {
        Overlays o = CwoClient.active(Overlays.class);
        if (o != null && o.portal.isOn()) ci.cancel();
    }

    // ---------- Scoreboard (오른쪽 중앙 기준으로 크기/위치) ----------
    @Unique private boolean cwoclient$sbPushed;

    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void cwoclient$sidebarStart(GuiGraphics context, Objective objective, CallbackInfo ci) {
        cwoclient$sbPushed = false;
        ScoreboardTweaks s = CwoClient.active(ScoreboardTweaks.class);
        if (s == null) return;
        if (s.hide.isOn()) { ci.cancel(); return; }
        float k = s.scale.floatValue() / 100f;
        int dy = s.offsetY.intValue();
        if (k == 1f && dy == 0) return;
        float rx = context.guiWidth(), cy = context.guiHeight() / 2f;
        Draw.push(context);
        Draw.translate(context, rx, cy + dy);
        Draw.scale(context, k, k);
        Draw.translate(context, -rx, -cy);
        cwoclient$sbPushed = true;
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("RETURN"))
    private void cwoclient$sidebarEnd(GuiGraphics context, Objective objective, CallbackInfo ci) {
        if (cwoclient$sbPushed) {
            Draw.pop(context);
            cwoclient$sbPushed = false;
        }
    }

    // ---------- Chat: 서버를 나갈 때 채팅 지우기를 건너뛸 수 있게 표시 ----------
    @Inject(method = "onDisconnected", at = @At("HEAD"))
    private void cwoclient$clearStart(CallbackInfo ci) {
        ChatTweaks.leaving++;
    }

    @Inject(method = "onDisconnected", at = @At("RETURN"))
    private void cwoclient$clearEnd(CallbackInfo ci) {
        ChatTweaks.leaving = Math.max(0, ChatTweaks.leaving - 1);
    }
}
