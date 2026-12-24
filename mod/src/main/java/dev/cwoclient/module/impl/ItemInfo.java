package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** 아이템 설명에 쓸모 있는 숫자 더하기: 남은 내구도, 음식이 채워 주는 양 */
public class ItemInfo extends Module {
    private final BoolSetting durability = add(new BoolSetting("durability", "Durability", true));
    private final BoolSetting food = add(new BoolSetting("food", "Food Values", true))
            .desc("Hunger and saturation you get from eating it");

    public ItemInfo() {
        super("iteminfo", "Item Info", "Shows durability and food values when you point at an item", Category.UTILITY, true);
    }

    public List<Component> add(ItemStack stack, List<Component> tooltip) {
        List<Component> extra = new ArrayList<>();
        if (durability.isOn() && stack.isDamageableItem() && !(mc.options.advancedItemTooltips && stack.getDamageValue() > 0)) { // F3+H 면 바닐라가 이미 보여줌
            int max = stack.getMaxDamage(), left = max - stack.getDamageValue();
            ChatFormatting c = left * 5 <= max ? ChatFormatting.RED : left * 2 <= max ? ChatFormatting.YELLOW : ChatFormatting.GREEN;
            extra.add(line("Durability ", left + " / " + max, c));
        }
        if (food.isOn()) {
            //#if MC >= 1.20.5
            var f = stack.get(net.minecraft.core.component.DataComponents.FOOD);
            if (f != null) extra.add(foodLine(f.nutrition(), f.saturation()));
            //#else
            var f = stack.getItem().getFoodProperties();
            if (f != null) extra.add(foodLine(f.getNutrition(), f.getNutrition() * f.getSaturationModifier() * 2f));
            //#endif
        }
        if (extra.isEmpty()) return tooltip;
        List<Component> out = new ArrayList<>(tooltip);
        out.addAll(Math.min(1, out.size()), extra); // 이름 바로 아래
        return out;
    }

    private static Component foodLine(int hunger, float saturation) {
        String s = String.format(Locale.ROOT, "%.1f", saturation).replace(".0", "");
        return line("Food ", "+" + hunger, ChatFormatting.GOLD)
                .append(Component.literal("  Saturation ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("+" + s).withStyle(ChatFormatting.YELLOW));
    }

    private static net.minecraft.network.chat.MutableComponent line(String label, String value, ChatFormatting color) {
        return Component.empty().append(Component.literal(label).withStyle(ChatFormatting.GRAY)).append(Component.literal(value).withStyle(color));
    }
}
