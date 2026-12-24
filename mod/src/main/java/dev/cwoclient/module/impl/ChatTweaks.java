package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** 채팅 편의: 시간 표시, 더 긴 기록, 서버를 옮겨도 채팅 유지 */
public class ChatTweaks extends Module {
    public final BoolSetting timestamps = add(new BoolSetting("timestamps", "Timestamps", true));
    public final ModeSetting format = add(new ModeSetting("format", "Time Format", "24-hour", "24-hour", "12-hour", "With Seconds"))
            .showIf(timestamps::isOn);
    public final NumberSetting history = add(new NumberSetting("history", "Chat History", 500, 100, 1000, 50).unit(" lines"))
            .desc("How many messages you can scroll back through. Vanilla keeps 100");
    public final BoolSetting keep = add(new BoolSetting("keep", "Keep Chat on Leave", true))
            .desc("Don't clear chat when you switch servers or worlds");

    /** 서버를 나가는 중인지 (disconnect / InGameHud.clear 안이면 0보다 큼) */
    public static int leaving;

    public ChatTweaks() {
        super("chat", "Chat", "Timestamps, longer chat history and keep chat between servers", Category.UTILITY, false);
    }

    public Component stamp(Component message) {
        if (!timestamps.isOn() || message == null) return message;
        String pattern = switch (format.get()) {
            case "12-hour" -> "h:mm";
            case "With Seconds" -> "HH:mm:ss";
            default -> "HH:mm";
        };
        String t = LocalTime.now().format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH));
        MutableComponent prefix = Component.literal("[" + t + "] ").withStyle(ChatFormatting.GRAY);
        return prefix.append(message);
    }

    public int historyLimit() {
        return history.intValue();
    }
}
