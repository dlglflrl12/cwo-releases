package dev.cwoclient.module.hud;

import dev.cwoclient.util.Mc;
import com.mojang.blaze3d.platform.InputConstants;
import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.KeySetting;

import java.util.List;

/** 스톱워치. 키 하나로 시작/멈춤, 다른 키로 초기화 */
public class StopwatchHud extends TextHudModule {
    private final KeySetting startKey = add(new KeySetting("startKey", "Start / Stop Key", InputConstants.KEY_ADD))
            .desc("Starts and pauses the stopwatch");
    private final KeySetting resetKey = add(new KeySetting("resetKey", "Reset Key", InputConstants.KEY_MINUS));

    private long startedAt = -1, stored;
    private boolean startDown, resetDown;

    public StopwatchHud() {
        super("stopwatch", "Stopwatch", "A stopwatch you control with keys", false, 0.5f, 0.12f);
    }

    @Override
    public void onTick() {
        boolean free = Mc.screen() == null;
        boolean s = free && startKey.isBound() && Mc.keyDown(startKey.key());
        boolean r = free && resetKey.isBound() && Mc.keyDown(resetKey.key());
        if (s && !startDown) {
            if (startedAt < 0) startedAt = System.currentTimeMillis();
            else { stored += System.currentTimeMillis() - startedAt; startedAt = -1; }
        }
        if (r && !resetDown) { stored = 0; startedAt = -1; }
        startDown = s;
        resetDown = r;
    }

    private long elapsed() {
        return stored + (startedAt < 0 ? 0 : System.currentTimeMillis() - startedAt);
    }

    @Override
    protected List<String> lines(boolean editor) {
        long ms = editor && elapsed() == 0 ? 83_450 : elapsed();
        long cs = (ms / 10) % 100, sec = (ms / 1000) % 60, min = ms / 60000;
        String t = min >= 60
                ? String.format("%d:%02d:%02d", min / 60, min % 60, sec)
                : String.format("%d:%02d.%02d", min, sec, cs);
        boolean paused = !editor && startedAt < 0 && ms > 0;
        return List.of(paused ? t + " " + L("Paused") : t);
    }
}
