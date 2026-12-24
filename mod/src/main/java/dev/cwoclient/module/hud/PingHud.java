package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import java.util.List;
import net.minecraft.client.multiplayer.PlayerInfo;

public class PingHud extends TextHudModule {
    private final ModeSetting format = add(new ModeSetting("format", "Format", "42 ms", "42 ms", "Ping: 42", "42"));
    private final BoolSetting colorByPing = add(new BoolSetting("colorByPing", "Color by Ping", true));
    private final BoolSetting hideSingle = add(new BoolSetting("hideSingle", "Hide in Singleplayer", true));

    private int ping;

    public PingHud() {
        super("ping", "Ping", "Latency to the server in ms", false, 1f, 0.62f);
    }

    @Override
    protected List<String> lines(boolean editor) {
        if (mc.player == null || mc.getConnection() == null) {
            if (!editor) return null;
            ping = 42;
        } else if (mc.isLocalServer() && hideSingle.isOn()) {
            if (!editor) return null;
            ping = 0;
        } else {
            PlayerInfo e = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            ping = e == null ? 0 : e.getLatency();
        }
        return List.of(switch (format.get()) {
            case "Ping: 42" -> L("Ping") + " " + ping;
            case "42" -> String.valueOf(ping);
            default -> ping + " " + L("ms");
        });
    }

    @Override
    protected int lineColor(int index, String line) {
        if (!colorByPing.isOn()) return super.lineColor(index, line);
        if (ping < 80) return 0xFF7EE2A8;
        if (ping < 160) return 0xFFFFD166;
        return 0xFFFF6B6B;
    }
}
