package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;
import dev.cwoclient.util.Mc;
import dev.cwoclient.util.Toasts;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 도구나 갑옷이 곧 부서질 때 한 번 알려줌 */
public class DurabilityAlert extends Module {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final NumberSetting below = add(new NumberSetting("below", "Warn Below", 10, 1, 50, 1).unit("%"));
    private final BoolSetting tools = add(new BoolSetting("tools", "Tools and Weapons", true));
    private final BoolSetting armor = add(new BoolSetting("armor", "Armor", true));
    private final BoolSetting sound = add(new BoolSetting("sound", "Play Sound", true));

    /** 칸마다 이미 알려준 아이템 (같은 도구로 계속 울리지 않게) */
    private final Map<EquipmentSlot, Item> warned = new EnumMap<>(EquipmentSlot.class);

    public DurabilityAlert() {
        super("durability", "Durability Alert", "Warns you before a tool or armor piece breaks", Category.UTILITY, false);
    }

    @Override
    public void onTick() {
        if (mc.player == null) { warned.clear(); return; }
        for (EquipmentSlot slot : SLOTS) {
            boolean hand = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
            if (hand ? !tools.isOn() : !armor.isOn()) continue;
            ItemStack s = mc.player.getItemBySlot(slot);
            if (s.isEmpty() || !s.isDamageableItem()) continue; // 다른 것을 들었다 다시 들어도 또 울리지 않게 기억은 유지
            int left = s.getMaxDamage() - s.getDamageValue();
            if (left * 100.0 / s.getMaxDamage() >= below.get()) {
                if (warned.get(slot) == s.getItem()) warned.remove(slot); // 고쳤거나 새것으로 바꿈
                continue;
            }
            if (warned.get(slot) == s.getItem()) continue;
            warned.put(slot, s.getItem());
            Toasts.show("alert", s.getHoverName().getString(), left == 1 ? "1 use left" : left + " uses left", 0xFFFFD166);
            if (sound.isOn()) Mc.clickSound();
        }
    }
}
