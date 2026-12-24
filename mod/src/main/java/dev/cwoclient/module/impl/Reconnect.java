package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.util.Mc;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/** 서버에서 끊겼을 때 그 화면에서 바로 다시 들어가는 버튼 */
public class Reconnect extends Module {
    /** 마지막으로 들어갔던 서버 */
    public static ServerData last;

    public Reconnect() {
        super("reconnect", "Reconnect Button", "Rejoin the server right from the disconnect screen", Category.UTILITY, true);
    }

    /** 꺼져 있어도 기억은 해 둠 (매 틱) */
    public static void remember() {
        ServerData s = mc.getCurrentServer();
        if (s != null) last = s;
    }

    /** 끊김 화면의 버튼 목록에 추가 */
    public void addButton(List<AbstractWidget> widgets, int screenW, int screenH) {
        if (last == null) return;
        int x = screenW / 2 - 100, y = screenH / 2 + 30, w = 200, h = 20;
        for (AbstractWidget b : widgets) { // 맨 아래 버튼 바로 밑
            if (!(b instanceof Button) || b.getY() + b.getHeight() + 4 <= y && y != screenH / 2 + 30) continue;
            x = b.getX();
            w = b.getWidth();
            y = b.getY() + b.getHeight() + 4;
        }
        if (y + h > screenH - 4) y = screenH - h - 4;
        ServerData server = last;
        widgets.add(Button.builder(Component.literal("Reconnect"), b -> join(server)).bounds(x, y, w, h).build());
    }

    private static void join(ServerData server) {
        var back = new JoinMultiplayerScreen(new TitleScreen());
        //#if MC >= 1.20.5
        ConnectScreen.startConnecting(back, Mc.mc(), ServerAddress.parseString(server.ip), server, false, null);
        //#else
        ConnectScreen.startConnecting(back, Mc.mc(), ServerAddress.parseString(server.ip), server, false);
        //#endif
    }
}
