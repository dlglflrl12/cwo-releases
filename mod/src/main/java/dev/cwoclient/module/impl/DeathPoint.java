package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.util.Mc;
import dev.cwoclient.util.WaypointManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** 죽은 자리를 채팅에 알려 주고 웨이포인트로 남김 */
public class DeathPoint extends Module {
    public static final String NAME = "Last Death";

    private final BoolSetting chat = add(new BoolSetting("chat", "Coordinates in Chat", true)).desc("Only you can see the message");
    private final BoolSetting waypoint = add(new BoolSetting("waypoint", "Save Waypoint", true))
            .desc("Keeps one waypoint called Last Death. Turn on Waypoints to see it on screen");

    private boolean dead;

    public DeathPoint() {
        super("deathpoint", "Death Point", "Remembers where you died", Category.UTILITY, true);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return; // 부활하는 순간 잠깐 없을 수 있어서 dead 는 그대로 둠
        boolean now = mc.player.isDeadOrDying();
        if (now && !dead) {
            int x = mc.player.getBlockX(), y = mc.player.getBlockY(), z = mc.player.getBlockZ();
            if (waypoint.isOn()) WaypointManager.add(NAME, x, y, z);
            if (chat.isOn()) {
                String dim = WaypointManager.currentDimension().replaceFirst("^.*:", "").replace('_', ' ');
                Mc.chat(Component.literal("You died at ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(x + ", " + y + ", " + z).withStyle(ChatFormatting.WHITE))
                        .append(Component.literal(" (" + dim + ")").withStyle(ChatFormatting.GRAY)));
            }
        }
        dead = now;
    }
}
