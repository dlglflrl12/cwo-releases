package dev.cwoclient.module.hud;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.gui.Ui;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.setting.BoolSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 인벤토리(핫바 위 27칸)를 열지 않고 보기 */
public class InventoryHud extends HudModule {
    private static final int CELL = 18, PAD = 3;

    private final BoolSetting slots = add(new BoolSetting("slots", "Slot Boxes", true));
    private final BoolSetting counts = add(new BoolSetting("counts", "Counts and Durability", true));
    private final BoolSetting hideEmpty = add(new BoolSetting("hideEmpty", "Hide When Empty", true));

    private boolean empty;

    public InventoryHud() {
        super("inventory", "Inventory", "See your inventory without opening it", false, 1f, 1f);
    }

    @Override
    protected void prepare(boolean editor) {
        empty = true;
        if (mc.player == null) return;
        for (int i = 9; i < 36 && empty; i++) empty = mc.player.getInventory().getItem(i).isEmpty();
    }

    private boolean hidden() { return empty && hideEmpty.isOn(); }

    @Override public boolean shouldRender() { return mc.player != null; }
    @Override public int getWidth() { return CELL * 9 + PAD * 2; }
    @Override public int getHeight() { return CELL * 3 + PAD * 2; }

    @Override
    protected void draw(GuiGraphics ctx, boolean editor) {
        if (hidden() && !editor) return;
        box(ctx, 0, 0, getWidth(), getHeight());
        for (int i = 0; i < 27; i++) {
            int x = PAD + (i % 9) * CELL, y = PAD + (i / 9) * CELL;
            if (slots.isOn()) Ui.rect(ctx, x + 1, y + 1, x + CELL - 1, y + CELL - 1, rounded.isOn() ? 2 : 0, 0x14FFFFFF);
            ItemStack s = mc.player == null ? ItemStack.EMPTY : mc.player.getInventory().getItem(i + 9);
            if (empty && editor) s = i == 0 ? new ItemStack(Items.BREAD, 12) : i == 1 ? new ItemStack(Items.TORCH, 64) : i == 10 ? new ItemStack(Items.IRON_INGOT, 5) : ItemStack.EMPTY;
            if (s.isEmpty()) continue;
            Draw.item(ctx, s, x + 1, y + 1);
            if (counts.isOn()) Draw.itemDecorations(ctx, s, x + 1, y + 1);
        }
    }
}
