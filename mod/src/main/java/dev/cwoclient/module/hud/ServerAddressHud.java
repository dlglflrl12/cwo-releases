package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;

import java.util.List;
import java.util.Locale;

public class ServerAddressHud extends TextHudModule {
    private final BoolSetting hidePort = add(new BoolSetting("hidePort", "Hide Port", true));
    private final BoolSetting lowercase = add(new BoolSetting("lowercase", "Lowercase", true));
    private final BoolSetting showName = add(new BoolSetting("showName", "Use Server List Name", false));

    public ServerAddressHud() {
        super("server", "Server Address", "Address of the current server", false, 0.5f, 0.13f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        var entry = mc.getCurrentServer();
        if (entry == null) return editor ? List.of("play.example.net") : null;
        String s = showName.isOn() ? entry.name : entry.ip;
        if (hidePort.isOn() && !showName.isOn()) s = s.replaceFirst(":\\d+$", "");
        if (lowercase.isOn() && !showName.isOn()) s = s.toLowerCase(Locale.ROOT);
        return List.of(s);
    }
}
