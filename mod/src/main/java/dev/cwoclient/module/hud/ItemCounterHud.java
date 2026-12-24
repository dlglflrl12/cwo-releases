package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 아이템이 인벤토리 전체에 몇 개 있는지 (손에 든 것 또는 정해둔 아이템) */
public class ItemCounterHud extends TextHudModule {
    private final ModeSetting target = add(new ModeSetting("target", "Item to Count", "Held Item", "Held Item", "Arrows", "Totem", "Golden Apple", "Ender Pearl", "Firework", "XP Bottle"));
    private final BoolSetting hideZero = add(new BoolSetting("hideZero", "Hide When Zero", true));
    private final BoolSetting stacks = add(new BoolSetting("stacks", "Show Stacks of 64", false));

    public ItemCounterHud() {
        super("itemcounter", "Item Counter", "How many of an item you carry", false, 0.38f, 0.80f);
    }

    private Item fixedItem() {
        return switch (target.get()) {
            case "Arrows" -> Items.ARROW;
            case "Totem" -> Items.TOTEM_OF_UNDYING;
            case "Golden Apple" -> Items.GOLDEN_APPLE;
            case "Ender Pearl" -> Items.ENDER_PEARL;
            case "Firework" -> Items.FIREWORK_ROCKET;
            case "XP Bottle" -> Items.EXPERIENCE_BOTTLE;
            default -> null;
        };
    }

    @Override
    protected List<String> lines(boolean editor) {
        if (mc.player == null) return editor ? List.of(L(target.get()) + " 64") : null;
        Item item = fixedItem();
        String name;
        if (item == null) {
            ItemStack held = mc.player.getMainHandItem();
            if (held.isEmpty()) return editor ? List.of("Empty hand") : null;
            item = held.getItem();
            name = held.getHoverName().getString();
        } else {
            name = target.get();
        }
        Inventory inv = mc.player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        if (total == 0 && hideZero.isOn() && !editor) return null;
        String text = L(name) + " " + total;
        if (stacks.isOn() && total >= 64) text += "  " + total / 64 + "×64" + (total % 64 > 0 ? " + " + total % 64 : "");
        return List.of(text);
    }
}
