package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;

/**
 * C키로 확대.
 * FOV 설정은 건드리지 않고, 화면을 그릴 때마다(초당 수백 번) 지금 배율을 시간으로 계산해 화각만 바꿉니다.
 * (예전에는 초당 20번, 정수 FOV로 바꿔서 뚝뚝 끊겨 보였음) — 화각은 ZoomFovMixin, 마우스 속도는 EntityMixin
 */
public class Zoom extends Module {
    private final ModeSetting mode = add(new ModeSetting("mode", "Activation", "Hold", "Hold", "Toggle"));
    private final NumberSetting factor = add(new NumberSetting("factor", "Zoom Level", 4, 1.5, 20, 0.5).unit("x"));
    private final BoolSetting animate = add(new BoolSetting("animate", "Smooth Transition", true));
    private final NumberSetting animSpeed = add(new NumberSetting("animSpeed", "Transition Speed", 5, 1, 10, 1)).showIf(animate::isOn);
    private final BoolSetting smooth = add(new BoolSetting("smooth", "Cinematic Camera", true))
            .desc("Makes the camera glide while zoomed in. Looks cinematic but reacts late to your mouse");
    private final BoolSetting scroll = add(new BoolSetting("scroll", "Scroll to Adjust", true));
    private final NumberSetting scrollStep = add(new NumberSetting("scrollStep", "Scroll Step", 25, 5, 50, 5).unit("%")).showIf(scroll::isOn);
    private final BoolSetting resetScroll = add(new BoolSetting("resetScroll", "Reset Scroll on Release", true)).showIf(scroll::isOn);
    private final BoolSetting lowerSens = add(new BoolSetting("sens", "Lower Sensitivity", true))
            .desc("Slows the mouse to match the zoom, so aiming stays steady");

    private boolean wanted;      // 사용자가 줌을 원하는 상태 (키)
    private boolean active;      // 확대 중이거나 되돌아가는 중
    private boolean savedSmooth, smoothOn;
    private double scrollFactor = -1;

    // 배율의 로그 값을 스프링처럼 움직임: 부드럽게 출발하고 부드럽게 멈추며, 1→2배와 2→4배가 같은 빠르기로 느껴짐
    private double pos, vel;
    private long last;

    /** 자동 테스트용: 키를 누르고 있는 것처럼 */
    public boolean testHold;

    public Zoom() {
        super("zoom", "Zoom", "Hold C to zoom in, scroll to adjust", Category.VISUAL, true);
    }

    /** CwoClient에서 매 틱 키 상태를 넘겨줍니다 */
    public void update(boolean keyDown, boolean pressedOnce) {
        if (!isEnabled() || mc.player == null) {
            wanted = false;
        } else if (mode.is("Toggle")) {
            if (pressedOnce) wanted = !wanted;
        } else {
            wanted = keyDown || testHold;
        }
        if (wanted && !active) {
            active = true;
            pos = vel = 0;
            last = System.nanoTime();
            if (resetScroll.isOn() || scrollFactor < 0) scrollFactor = factor.get();
        }
        // 시네마틱 카메라는 확대하는 동안만
        boolean glide = wanted && smooth.isOn();
        if (glide && !smoothOn) {
            savedSmooth = mc.options.smoothCamera;
            mc.options.smoothCamera = true;
        } else if (!glide && smoothOn) {
            mc.options.smoothCamera = savedSmooth;
        }
        smoothOn = glide;
    }

    /** 지금 배율 (1 = 확대 안 함). 화면을 그릴 때마다 부름 */
    public double current() {
        if (!active) return 1;
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - last) / 1e9);
        last = now;
        double target = wanted ? Math.log(scrollFactor) : 0;
        if (animate.isOn()) { // 임계 감쇠 스프링 (넘치거나 흔들리지 않음). 프레임 수와 상관없이 결과가 같음
            double w = 6 + animSpeed.get() * 3.2;
            double d = pos - target, t = (vel + w * d) * dt, e = Math.exp(-w * dt);
            vel = (vel - w * t) * e;
            pos = target + (d + t) * e;
        } else {
            pos = target;
            vel = 0;
        }
        if (!wanted && Math.abs(pos) < 0.001 && Math.abs(vel) < 0.02) {
            active = false;
            pos = vel = 0;
            return 1;
        }
        return Math.exp(pos);
    }

    /** 원래 화각 → 확대한 화각 (탄젠트로 계산해야 4x가 정확히 4배로 보임) */
    public double apply(double fov) {
        double z = current();
        if (z == 1) return fov;
        return Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(fov) / 2) / z));
    }

    /** 확대했을 때 마우스 움직임에 곱할 값 */
    public double mouseScale() {
        return active && lowerSens.isOn() ? Math.exp(-0.7 * pos) : 1;
    }

    /** 줌 중 스크롤 → 배율 변경. 처리했으면 true (핫바 스크롤 막기) */
    public boolean onScroll(double vertical) {
        if (!active || !wanted || !scroll.isOn() || vertical == 0) return false;
        double step = 1 + scrollStep.get() / 100.0;
        scrollFactor = Math.max(1.5, Math.min(50, scrollFactor * (vertical > 0 ? step : 1 / step)));
        return true;
    }

    @Override
    protected void onDisable() { restore(); }

    /** 바로 원래대로 (끄거나 게임을 끝낼 때) */
    public void restore() {
        wanted = active = false;
        pos = vel = 0;
        if (smoothOn) mc.options.smoothCamera = savedSmooth;
        smoothOn = false;
    }
}
