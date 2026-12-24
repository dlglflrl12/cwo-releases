package dev.cwoclient.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * 마인크래프트 버전마다 위치·이름이 바뀐 것들을 한곳에서 감싼 도우미.
 * (예: 26.2 부터 화면 관리가 Minecraft → Gui 로, HUD 가 Gui → Hud 로 옮겨감)
 */
public final class Mc {
    private Mc() {}

    /** 마우스 버튼 번호를 0=왼쪽, 1=오른쪽, 2=가운데 로 통일 (26.3 부터 SDL 번호라 왼쪽=1, 오른쪽=3) */
    public static int mouseButton(int raw) {
        if (raw == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return 0;
        if (raw == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) return 1;
        if (raw == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE) return 2;
        return raw < 3 ? raw + 3 : raw; // 그 밖의 버튼은 왼/오/가운데와 안 겹치게
    }

    public static long windowHandle() {
        //#if MC >= 1.21.9
        return mc().getWindow().handle();
        //#else
        return mc().getWindow().getWindow();
        //#endif
    }

    public static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public static Screen screen() {
        //#if MC >= 26.2
        return mc().gui.screen();
        //#else
        return mc().screen;
        //#endif
    }

    public static void setScreen(Screen s) {
        //#if MC >= 26.2
        mc().gui.setScreen(s);
        //#else
        mc().setScreen(s);
        //#endif
    }

    /** 게임 HUD (체력바·채팅 등). 26.2+ 에서는 Hud 클래스 */
    //#if MC >= 26.2
    public static net.minecraft.client.gui.Hud hud() {
        return mc().gui.hud;
    }
    //#else
    public static net.minecraft.client.gui.Gui hud() {
        return mc().gui;
    }
    //#endif

    /** F1 로 HUD를 숨겼는지 */
    public static boolean hudHidden() {
        //#if MC >= 26.2
        return mc().gui.hud.isHidden();
        //#else
        return mc().options.hideGui;
        //#endif
    }

    /** F3 디버그 화면이 켜져 있는지 */
    public static boolean debugShown() {
        //#if MC >= 1.20.2
        return mc().getDebugOverlay().showDebugScreen();
        //#else
        return mc().options.renderDebug;
        //#endif
    }

    /** 키보드 키가 눌려 있는지 (InputConstants 키 번호) */
    public static boolean keyDown(int key) {
        if (key < 0) return false;
        //#if MC >= 26.3
        return InputConstants.isKeyDown(key);
        //#elif MC >= 1.21.9
        return InputConstants.isKeyDown(mc().getWindow(), key);
        //#else
        return InputConstants.isKeyDown(mc().getWindow().getWindow(), key);
        //#endif
    }

    /** 키 이벤트가 이 단축키와 같은지 */
    public static boolean matches(KeyMapping k, int key, int scanCode, int modifiers) {
        //#if MC >= 1.21.9
        //#if MC >= 26.4
        return k.matches(new net.minecraft.client.input.KeyEvent(key, scanCode, modifiers, false));
        //#else
        return k.matches(new net.minecraft.client.input.KeyEvent(key, scanCode, modifiers));
        //#endif
        //#else
        return k.matches(key, scanCode);
        //#endif
    }

    /** Cwo 단축키 만들기 (1.21.9 부터 분류가 문자열 → Category 객체) */
    public static KeyMapping keyMapping(String name, int defaultKey) {
        //#if MC >= 1.21.9
        //#if MC >= 26.3
        return new KeyMapping(name, InputConstants.Type.KEYBOARD, defaultKey, CATEGORY);
        //#else
        return new KeyMapping(name, InputConstants.Type.KEYSYM, defaultKey, CATEGORY);
        //#endif
        //#else
        return new KeyMapping(name, InputConstants.Type.KEYSYM, defaultKey, "key.categories.cwoclient");
        //#endif
    }

    //#if MC >= 1.21.9
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(dev.cwoclient.gui.Draw.id("cwoclient", "main"));
    //#endif

    // ---------- 카메라 ----------
    public static net.minecraft.client.Camera camera() {
        //#if MC >= 26.2
        return mc().gameRenderer.mainCamera();
        //#else
        return mc().gameRenderer.getMainCamera();
        //#endif
    }

    public static float camYaw() {
        //#if MC >= 1.21.11
        return camera().yRot();
        //#else
        return camera().getYRot();
        //#endif
    }

    public static float camPitch() {
        //#if MC >= 1.21.11
        return camera().xRot();
        //#else
        return camera().getXRot();
        //#endif
    }

    /** 월드 시간 (틱). 26.1 부터는 "시계" 구조로 바뀜 */
    public static long dayTime() {
        if (mc().level == null) return 0;
        //#if MC >= 26.1
        return mc().level.getOverworldClockTime();
        //#else
        return mc().level.getDayTime();
        //#endif
    }

    // ---------- 화면 / 소리 / 계정 ----------
    public static Screen optionsScreen(Screen parent) {
        //#if MC >= 26.3
        return new net.minecraft.client.gui.screens.options.OptionsScreen(parent, mc().options);
        //#elif MC >= 26.1
        return new net.minecraft.client.gui.screens.options.OptionsScreen(parent, mc().options, false);
        //#elif MC >= 1.21
        return new net.minecraft.client.gui.screens.options.OptionsScreen(parent, mc().options);
        //#else
        return new net.minecraft.client.gui.screens.OptionsScreen(parent, mc().options);
        //#endif
    }

    public static Screen languageScreen(Screen parent) {
        //#if MC >= 1.21
        return new net.minecraft.client.gui.screens.options.LanguageSelectScreen(parent, mc().options, mc().getLanguageManager());
        //#else
        return new net.minecraft.client.gui.screens.LanguageSelectScreen(parent, mc().options, mc().getLanguageManager());
        //#endif
    }

    public static String versionName() {
        //#if MC >= 1.21.6
        return net.minecraft.SharedConstants.getCurrentVersion().name();
        //#else
        return net.minecraft.SharedConstants.getCurrentVersion().getName();
        //#endif
    }

    public static void clickSound() {
        //#if MC >= 26.4
        mc().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK));
        //#else
        mc().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
        //#endif
    }

    /** 내 스킨 얼굴 그리기. 못 그리면 false */
    public static boolean drawOwnFace(net.minecraft.client.gui.GuiGraphics g, int x, int y, int size) {
        try {
            //#if MC >= 1.20.2
            return drawFace(g, mc().getGameProfile(), x, y, size);
            //#else
            var p = new com.mojang.authlib.GameProfile(mc().getUser().getProfileId(), mc().getUser().getName());
            p.getProperties().putAll(((dev.cwoclient.mixin.MinecraftSessionAccessor) mc()).cwoclient$profileProperties());
            return drawFace(g, p, x, y, size);
            //#endif
        } catch (Throwable e) {
            return false;
        }
    }

    /** 스킨 얼굴 그리기. 못 그리면 false */
    public static boolean drawFace(net.minecraft.client.gui.GuiGraphics g, com.mojang.authlib.GameProfile profile, int x, int y, int size) {
        if (profile == null) return false;
        try {
            //#if MC >= 1.21.9
            var skin = mc().getSkinManager().get(profile).getNow(java.util.Optional.empty());
            if (skin.isEmpty()) return false;
            //#if MC >= 26.1
            net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, skin.get(), x, y, size);
            //#else
            net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, skin.get(), x, y, size);
            //#endif
            //#elif MC >= 1.20.2
            net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, mc().getSkinManager().getInsecureSkin(profile), x, y, size);
            //#else
            net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, mc().getSkinManager().getInsecureSkinLocation(profile), x, y, size);
            //#endif
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    /** 다른 계정의 스킨 정보 받기 (인터넷 필요 — 게임 스레드에서 부르지 말 것). 못 받으면 null */
    public static com.mojang.authlib.GameProfile fetchProfile(java.util.UUID id, String name) {
        try {
            //#if MC >= 1.21.9
            var r = mc().services().sessionService().fetchProfile(id, false);
            return r == null ? null : r.profile();
            //#elif MC >= 1.20.2
            var r = mc().getMinecraftSessionService().fetchProfile(id, false);
            return r == null ? null : r.profile();
            //#else
            return mc().getMinecraftSessionService().fillProfileProperties(new com.mojang.authlib.GameProfile(id, name), false);
            //#endif
        } catch (Exception e) {
            return null;
        }
    }

    /** 나에게만 보이는 채팅 글 */
    public static void chat(net.minecraft.network.chat.Component text) {
        if (mc().player == null) return;
        //#if MC >= 26.1
        mc().player.sendSystemMessage(text);
        //#else
        mc().player.displayClientMessage(text, false);
        //#endif
    }

    public static boolean fullscreen() { return mc().options.fullscreen().get(); }
    public static void setFullscreen(boolean on) { mc().options.fullscreen().set(on); }

    /** 화면 사진 (자동 검사용). gameDir/screenshots 에 저장 */
    public static void screenshot() {
        //#if MC >= 26.2
        net.minecraft.client.Screenshot.grab(mc(), false);
        //#else
        net.minecraft.client.Screenshot.grab(mc().gameDirectory, mc().getMainRenderTarget(), msg -> {});
        //#endif
    }
}
