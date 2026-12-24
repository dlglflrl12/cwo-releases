package dev.cwoclient.util;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

/**
 * 다른 기능과 키가 겹쳐도 작동하는 단축키.
 * 마인크래프트 1.21.8 까지는 키 하나에 기능 하나만 연결되어서, 줌(C)이 바닐라의 "핫바 저장"(C)에 밀려 눌리지 않았음.
 * 그래서 바닐라가 알려 주는 상태에 더해, 키가 실제로 눌려 있는지도 직접 확인합니다.
 */
public final class Hotkey {
    private static final Set<Integer> MOUSE = new HashSet<>();

    private final KeyMapping key;
    private boolean down, pressed, wasHeld, wasFree;

    public Hotkey(KeyMapping key) { this.key = key; }

    /** 마우스 버튼을 누르고 뗄 때 (MouseMixin) */
    public static void mouse(int button, boolean isDown) {
        if (isDown) MOUSE.add(button);
        else MOUSE.remove(button);
    }

    /** 매 틱 한 번 */
    public void tick() {
        boolean free = Mc.screen() == null, held = held();
        pressed = false;
        while (key.consumeClick()) pressed = true;
        // 화면이 닫힌 바로 그 순간에 눌린 키는 화면을 닫은 키이므로 세지 않음
        if (held && !wasHeld && free && wasFree) pressed = true;
        down = key.isDown() || held && free;
        wasHeld = held;
        wasFree = free;
    }

    private boolean held() {
        InputConstants.Key k = KeyBindingHelper.getBoundKeyOf(key);
        if (k == null || key.isUnbound()) return false;
        if (k.getType() == InputConstants.Type.MOUSE) return MOUSE.contains(k.getValue());
        //#if MC < 26.3
        if (k.getType() != InputConstants.Type.KEYSYM) return false;
        //#endif
        return Mc.keyDown(k.getValue());
    }

    /** 누르고 있는지 */
    public boolean down() { return down; }
    /** 이번 틱에 새로 눌렀는지 */
    public boolean pressed() { return pressed; }
    /** 바닐라만 믿었을 때의 상태 (자동 검사용) */
    public boolean vanillaDown() { return key.isDown(); }
}
