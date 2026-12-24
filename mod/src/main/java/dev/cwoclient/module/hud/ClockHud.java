package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClockHud extends TextHudModule {
    private final ModeSetting format = add(new ModeSetting("format", "Format", "24-hour", "24-hour", "12-hour"));
    private final BoolSetting seconds = add(new BoolSetting("seconds", "Show Seconds", false));
    private final BoolSetting date = add(new BoolSetting("date", "Show Date", false));
    private final ModeSetting dateFormat = add(new ModeSetting("dateFormat", "Date Format", "Dec 13 (Sun)", "Dec 13 (Sun)", "2026-12-13", "12/13")).showIf(date::isOn);

    public ClockHud() {
        super("clock", "Clock", "Real-world time", false, 1f, 0f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        LocalDateTime now = LocalDateTime.now();
        String pattern = format.is("24-hour") ? (seconds.isOn() ? "HH:mm:ss" : "HH:mm") : (seconds.isOn() ? "h:mm:ss a" : "h:mm a");
        List<String> out = new ArrayList<>();
        out.add(now.format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)));
        if (date.isOn()) {
            String dp = switch (dateFormat.get()) {
                case "2026-12-13" -> "yyyy-MM-dd";
                case "12/13" -> "MM/dd";
                default -> "MMM d (EEE)";
            };
            out.add(now.format(DateTimeFormatter.ofPattern(dp, Locale.ENGLISH)));
        }
        return out;
    }
}
