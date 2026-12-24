package dev.cwoclient.module.hud;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.util.FontUtil;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.RenderUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

public class PotionEffectsHud extends HudModule {
    private static final int PAD = 5, LINE = 10;

    public final BoolSetting hideVanilla = add(new BoolSetting("hideVanilla", "Hide Vanilla Effect Icons", true));
    private final ModeSetting sort = add(new ModeSetting("sort", "Sort By", "Time Left", "Time Left", "Name", "Order Received"));
    private final BoolSetting showLevel = add(new BoolSetting("level", "Show Level (II, III)", true));
    private final BoolSetting effectColor = add(new BoolSetting("effectColor", "Effect Colors", false));
    private final BoolSetting icons = add(new BoolSetting("icons", "Effect Icons", true));
    private final BoolSetting colorBar = add(new BoolSetting("colorBar", "Color Bar", false)).showIf(() -> !icons.isOn());
    private final BoolSetting hideInfinite = add(new BoolSetting("hideInfinite", "Hide Infinite Effects", false));
    private final BoolSetting blink = add(new BoolSetting("blink", "Blink When Ending", true));
    private final NumberSetting blinkAt = add(new NumberSetting("blinkAt", "Blink Below", 10, 3, 30, 1).unit("s")).showIf(blink::isOn);

    private record Line(String name, String time, int color, boolean ending, int duration, net.minecraft.resources.ResourceLocation icon) {}
    private final List<Line> lines = new ArrayList<>();
    private int width, timeW;

    public PotionEffectsHud() {
        super("potions", "Potion Effects", "Active effects and time left", true, 1f, 0.3f);
    }

    @Override
    protected void prepare(boolean editor) {
        lines.clear();
        if (mc.player != null) {
            for (MobEffectInstance inst : mc.player.getActiveEffects()) {
                if (hideInfinite.isOn() && inst.isInfiniteDuration()) continue;
                //#if MC >= 1.20.5
                var effect = inst.getEffect().value();
                var key = inst.getEffect().unwrapKey().map(k -> k.location());
                //#else
                var effect = inst.getEffect();
                var key = java.util.Optional.ofNullable(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(effect));
                //#endif
                String name = effect.getDisplayName().getString();
                if (showLevel.isOn() && inst.getAmplifier() > 0) name += " " + RenderUtil.roman(inst.getAmplifier() + 1);
                String time;
                int dur = inst.isInfiniteDuration() ? Integer.MAX_VALUE : inst.getDuration();
                if (inst.isInfiniteDuration()) time = "∞";
                else {
                    int sec = inst.getDuration() / 20;
                    time = String.format("%d:%02d", sec / 60, sec % 60);
                }
                int color = effectColor.isOn() ? 0xFF000000 | effect.getColor() : textColor.color();
                boolean ending = !inst.isInfiniteDuration() && inst.getDuration() < blinkAt.get() * 20;
                net.minecraft.resources.ResourceLocation icon = key.isPresent()
                        ? dev.cwoclient.gui.Draw.id(key.get().getNamespace(), "textures/mob_effect/" + key.get().getPath() + ".png")
                        : null;
                lines.add(new Line(name, time, color, ending, dur, icon));
            }
        }
        if (lines.isEmpty() && editor) {
            lines.add(new Line("Speed II", "1:30", 0xFF33EBFF, false, 1800, dev.cwoclient.gui.Draw.id("minecraft", "textures/mob_effect/speed.png")));
            lines.add(new Line("Strength", "0:45", 0xFFFFC700, false, 900, dev.cwoclient.gui.Draw.id("minecraft", "textures/mob_effect/strength.png")));
        }
        switch (sort.get()) {
            case "Time Left" -> lines.sort(Comparator.comparingInt(Line::duration));
            case "Name" -> lines.sort(Comparator.comparing(Line::name));
            default -> {}
        }
        int nameW = 0;
        timeW = 0;
        for (Line l : lines) {
            nameW = Math.max(nameW, FontUtil.width(l.name));
            timeW = Math.max(timeW, FontUtil.width(l.time));
        }
        int bar = icons.isOn() ? 12 : colorBar.isOn() ? 5 : 0;
        width = lines.isEmpty() ? 0 : PAD * 2 + bar + nameW + 10 + timeW;
    }

    @Override public int getWidth() { return width; }
    @Override public int getHeight() { return lines.isEmpty() ? 0 : PAD * 2 + lines.size() * LINE - 2; }

    @Override
    protected void draw(GuiGraphics ctx, boolean editor) {
        if (lines.isEmpty()) return;
        box(ctx, 0, 0, getWidth(), getHeight());
        boolean blinkOff = blink.isOn() && (System.currentTimeMillis() / 300) % 2 == 0;
        int bar = icons.isOn() ? 12 : colorBar.isOn() ? 5 : 0;
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            int y = PAD + i * LINE;
            if (icons.isOn() && l.icon != null) {
                // 바닐라 효과 아이콘 (18px 원본을 9px로)
                Draw.tex(ctx, l.icon, PAD, y - 1, 0f, 0f, 9, 9, 18, 18, 18, 18, 0xFFFFFFFF);
            } else if (colorBar.isOn()) {
                dev.cwoclient.gui.Ui.rect(ctx, PAD, y, PAD + 2, y + 8, 1, l.color | 0xFF000000);
            }
            if (l.ending && blinkOff) continue;
            text(ctx, l.name, PAD + bar, y, effectColor.isOn() ? l.color : textColor.color());
            text(ctx, l.time, width - PAD - FontUtil.width(l.time), y, labelColor.color());
        }
    }
}
