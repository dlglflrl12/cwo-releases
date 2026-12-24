package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import net.minecraft.client.CameraType;

/**
 * 왼쪽 Alt를 누르는 동안 몸은 그대로 두고 카메라만 돌려 주변을 봅니다.
 * (EntityMixin이 마우스 회전을 가로채고, CameraMixin이 카메라 각도를 바꿉니다)
 */
public class Freelook extends Module {
    private final ModeSetting mode = add(new ModeSetting("mode", "Activation", "Hold", "Hold", "Toggle"));
    private final ModeSetting view = add(new ModeSetting("view", "Camera", "Behind", "Behind", "Front"));
    private final NumberSetting sensitivity = add(new NumberSetting("sensitivity", "Sensitivity", 1.0, 0.3, 2.0, 0.1).unit("x"));
    private final BoolSetting invertPitch = add(new BoolSetting("invertPitch", "Invert Vertical", false));
    private final BoolSetting snapBack = add(new BoolSetting("snapBack", "Return to Body Direction", true));

    /** 카메라가 실제로 보고 있는 방향 (자동 검사용) */
    public static float cameraYaw;

    private boolean active;
    private boolean hasAngle;
    private float yaw, pitch;
    private CameraType previous;

    public Freelook() {
        super("freelook", "Freelook", "Hold Left Alt to look around without turning", Category.VISUAL, true);
    }

    public boolean isActive() { return active; }
    public float getYaw() { return yaw; }
    public float getPitch() { return pitch; }

    /** keyDown: 지금 눌려 있는지, pressedOnce: 이번 틱에 새로 눌렸는지 */
    public void update(boolean keyDown, boolean pressedOnce) {
        if (!isEnabled() || mc.player == null) {
            if (active) stop();
            return;
        }
        if (mode.is("Toggle")) {
            if (pressedOnce) { if (active) stop(); else start(); }
        } else {
            if (keyDown && !active) start();
            else if (!keyDown && active) stop();
        }
    }

    private void start() {
        if (snapBack.isOn() || !hasAngle) {
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
            hasAngle = true;
        }
        previous = mc.options.getCameraType();
        mc.options.setCameraType(view.is("Front") ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
        active = true;
    }

    private void stop() {
        active = false;
        if (previous != null) mc.options.setCameraType(previous);
        previous = null;
    }

    /** 마우스 이동량 → 카메라 회전 (바닐라와 같은 0.15 배율에 감도 곱하기) */
    public void rotate(double dx, double dy) {
        float s = 0.15f * sensitivity.floatValue();
        yaw += (float) dx * s;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * s * (invertPitch.isOn() ? -1 : 1)));
    }

    @Override
    protected void onDisable() {
        if (active) stop();
    }
}
