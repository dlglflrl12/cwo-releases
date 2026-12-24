package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import java.util.List;

/** 얼마나 플레이했는지 */
public class SessionHud extends TextHudModule {
    private static final long GAME_START = System.currentTimeMillis();
    private static long joined;

    private final ModeSetting since = add(new ModeSetting("since", "Count From", "Joining World", "Joining World", "Game Start"));
    private final BoolSetting seconds = add(new BoolSetting("seconds", "Show Seconds", false));

    public SessionHud() {
        super("session", "Session Time", "How long you've been playing", false, 0f, 0.3f);
    }

    /** 매 틱 호출 (HUD가 꺼져 있어도 들어온 시각은 기억) */
    public static void track(boolean inWorld) {
        if (!inWorld) joined = 0;
        else if (joined == 0) joined = System.currentTimeMillis();
    }

    @Override
    protected List<String> lines(boolean editor) {
        long from = since.is("Game Start") || joined == 0 ? GAME_START : joined;
        long s = (System.currentTimeMillis() - from) / 1000;
        String t = seconds.isOn() ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : s >= 3600 ? s / 3600 + "h " + s / 60 % 60 + "m" : s / 60 + "m";
        return List.of(L("Session") + " " + t);
    }
}
