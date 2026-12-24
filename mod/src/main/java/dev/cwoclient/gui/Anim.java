package dev.cwoclient.gui;

import java.util.HashMap;
import java.util.Map;

/**
 * 시간 기반 부드러운 값. 키마다 현재 값을 기억해 두고, 매 프레임 목표 값으로 다가갑니다.
 * (프레임 수와 상관없이 같은 속도 — Client 설정에서 애니메이션을 끄면 바로 목표 값)
 */
public final class Anim {
    private static final class State {
        float value;
        long time;

        State(float value, long time) {
            this.value = value;
            this.time = time;
        }
    }

    private static final Map<String, State> values = new HashMap<>();

    private Anim() {}

    /** @param speed 클수록 빠름 (10이면 약 0.1초에 63% 도달) */
    public static float to(String key, float target, float speed) {
        long now = System.nanoTime();
        State s = values.get(key);
        if (s == null || !Ui.animations()) {
            values.put(key, new State(target, now));
            return target;
        }
        float dt = Math.min(0.1f, (now - s.time) / 1e9f);
        s.value += (target - s.value) * (1f - (float) Math.exp(-speed * dt));
        if (Math.abs(target - s.value) < 0.002f) s.value = target;
        s.time = now;
        return s.value;
    }

    public static void reset(String prefix) {
        values.keySet().removeIf(k -> k.startsWith(prefix));
    }

    /** 0~1 → 부드러운 곡선 */
    public static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }
}
