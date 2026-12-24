package dev.cwoclient.module.hud;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.util.FontUtil;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ArmorStatusHud extends HudModule {
    private static final int ROW = 17;

    private final ModeSetting layout = add(new ModeSetting("layout", "Layout", "Vertical", "Vertical", "Horizontal"));
    private final ModeSetting mode = add(new ModeSetting("mode", "Durability Text", "Number", "Number", "Percent", "Left/Max", "Hidden"));
    private final BoolSetting bar = add(new BoolSetting("bar", "Durability Bar", true));
    private final BoolSetting mainHand = add(new BoolSetting("mainHand", "Main Hand Item", true));
    private final BoolSetting offHand = add(new BoolSetting("offHand", "Offhand Item", false));
    private final BoolSetting warn = add(new BoolSetting("warn", "Blink on Low Durability", true));
    private final NumberSetting warnAt = add(new NumberSetting("warnAt", "Warn Below", 15, 5, 50, 5).unit("%")).showIf(warn::isOn);
    private final BoolSetting reverse = add(new BoolSetting("reverse", "Reverse Order", false));

    private final List<ItemStack> stacks = new ArrayList<>();
    private int cellW;

    public ArmorStatusHud() {
        super("armor", "Armor Status", "Durability of armor and held items", true, 0f, 1f);
    }

    @Override
    protected void prepare(boolean editor) {
        stacks.clear();
        if (mc.player != null) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack s = mc.player.getItemBySlot(slot);
                if (!s.isEmpty()) stacks.add(s);
            }
            if (mainHand.isOn() && !mc.player.getMainHandItem().isEmpty()) stacks.add(mc.player.getMainHandItem());
            if (offHand.isOn() && !mc.player.getOffhandItem().isEmpty()) stacks.add(mc.player.getOffhandItem());
        }
        if (stacks.isEmpty() && editor) {
            stacks.add(new ItemStack(Items.DIAMOND_HELMET));
            stacks.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
            stacks.add(new ItemStack(Items.DIAMOND_LEGGINGS));
            stacks.add(new ItemStack(Items.DIAMOND_BOOTS));
        }
        if (reverse.isOn()) java.util.Collections.reverse(stacks);
        int max = 0;
        for (ItemStack s : stacks) max = Math.max(max, FontUtil.width(label(s)));
        cellW = 16 + (max > 0 ? 4 + max : 0) + 6;
    }

    private String label(ItemStack s) {
        if (mode.is("Hidden")) return "";
        if (s.isDamageableItem()) {
            int left = s.getMaxDamage() - s.getDamageValue();
            return switch (mode.get()) {
                case "Percent" -> (left * 100 / s.getMaxDamage()) + "%";
                case "Left/Max" -> left + "/" + s.getMaxDamage();
                default -> String.valueOf(left);
            };
        }
        return s.getCount() > 1 ? String.valueOf(s.getCount()) : "";
    }

    private float pct(ItemStack s) {
        return s.isDamageableItem() ? (s.getMaxDamage() - s.getDamageValue()) / (float) s.getMaxDamage() : 1f;
    }

    private int pctColor(float pct) {
        if (pct > 0.6f) return 0xFF7EE2A8;
        if (pct > 0.25f) return 0xFFFFD166;
        return 0xFFFF6B6B;
    }

    private boolean horizontal() { return layout.is("Horizontal"); }

    @Override
    public int getWidth() {
        if (stacks.isEmpty()) return 0;
        return horizontal() ? stacks.size() * cellW : cellW;
    }

    @Override
    public int getHeight() {
        if (stacks.isEmpty()) return 0;
        return horizontal() ? ROW + 3 : stacks.size() * ROW + 3;
    }

    @Override
    protected void draw(GuiGraphics ctx, boolean editor) {
        if (stacks.isEmpty()) return;
        box(ctx, 0, 0, getWidth(), getHeight());
        boolean blinkOff = (System.currentTimeMillis() / 300) % 2 == 0;
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack s = stacks.get(i);
            int x = horizontal() ? i * cellW + 3 : 3;
            int y = horizontal() ? 2 : 2 + i * ROW;
            float p = pct(s);
            boolean low = warn.isOn() && s.isDamageableItem() && p * 100 < warnAt.get();
            if (!(low && blinkOff)) Draw.item(ctx, s, x, y);
            String l = label(s);
            if (!l.isEmpty()) text(ctx, l, x + 20, y + 2, s.isDamageableItem() ? pctColor(p) : textColor.color());
            if (bar.isOn() && s.isDamageableItem()) {
                int bw = cellW - 26;
                dev.cwoclient.gui.Ui.rect(ctx, x + 20, y + 12, x + 20 + bw, y + 14, 1, 0x33FFFFFF);
                dev.cwoclient.gui.Ui.rect(ctx, x + 20, y + 12, x + 20 + Math.max(2, Math.round(bw * p)), y + 14, 1, pctColor(p));
            }
        }
    }
}
