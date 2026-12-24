package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;

/** 게임 종료 메시지를 감지하면 채팅에 gg를 보냅니다. */
public class AutoGG extends Module {
    private static final String[] TRIGGERS = {
            "1st Killer", "1st Place", "Winner:", "WINNER!", "VICTORY!", "Victory!",
            "won the game", "Top Survivors", "Your team won", "#1 Victory"
    };

    private final ModeSetting message = add(new ModeSetting("message", "Message", "gg", "gg", "GG", "gg wp", "Good game"));
    private final NumberSetting delay = add(new NumberSetting("delay", "Delay", 1, 0, 5, 0.5).unit("s"));
    private final NumberSetting cooldown = add(new NumberSetting("cooldown", "Cooldown", 10, 5, 60, 5).unit("s"));
    private final BoolSetting secondMessage = add(new BoolSetting("second", "Send Second Message", false));
    private final ModeSetting second = add(new ModeSetting("secondText", "Second Message", "Have a good day!", "Have a good day!", "Good luck next game", "Thanks for the game")).showIf(secondMessage::isOn);

    private int countdown = -1;
    private int secondCountdown = -1;
    private long lastSent = 0;

    public AutoGG() {
        super("autogg", "Auto GG", "Say gg automatically when a game ends", Category.UTILITY, false);
    }

    /** ClientReceiveMessageEvents에서 호출 */
    public void onMessage(String text) {
        if (!isEnabled() || countdown >= 0 || mc.isLocalServer()) return;
        if (System.currentTimeMillis() - lastSent < cooldown.get() * 1000) return;
        for (String t : TRIGGERS) {
            if (text.contains(t)) {
                countdown = (int) Math.round(delay.get() * 20);
                return;
            }
        }
    }

    @Override
    public void onTick() {
        if (countdown >= 0 && countdown-- == 0) {
            send(message.get());
            lastSent = System.currentTimeMillis();
            if (secondMessage.isOn()) secondCountdown = 30;
        }
        if (secondCountdown >= 0 && secondCountdown-- == 0) send(second.get());
    }

    private void send(String msg) {
        if (mc.getConnection() != null) mc.getConnection().sendChat(msg);
    }
}
