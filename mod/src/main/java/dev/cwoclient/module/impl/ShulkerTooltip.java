package dev.cwoclient.module.impl;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.gui.Ui;
import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.util.Mc;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** 셜커 상자(또는 안에 물건이 든 상자)에 마우스를 올리면 안에 든 것을 칸 그대로 보여줌 */
public class ShulkerTooltip extends Module {
    private static final int CELL = 18, PAD = 5, SLOTS = 27;
    /** 셜커 상자 색 (하양, 주황, 자홍, 하늘, 노랑, 연두, 분홍, 회색, 밝은 회색, 청록, 보라, 파랑, 갈색, 초록, 빨강, 검정). 어두운 배경에서 보이게 조금 밝힘 */
    private static final int[] DYES = {0xF4F4F5, 0xF98B2B, 0xD15BC6, 0x5CB8E8, 0xFFD23F, 0x8FD14F, 0xF59BB8, 0x6B7280, 0xA8ACB3, 0x2BA7AD, 0x9B59D0, 0x5566D6, 0x9A6B42, 0x6E9140, 0xD0453E, 0x55555F};

    private final ModeSetting show = add(new ModeSetting("show", "Show", "Always", "Always", "Holding Shift"));
    private final BoolSetting hideList = add(new BoolSetting("hideList", "Hide Text List", true))
            .desc("Remove the vanilla list of the first five items, since the preview already shows everything");
    private final BoolSetting color = add(new BoolSetting("color", "Shulker Color", true))
            .desc("Tint the border with the color of the shulker box");
    private final BoolSetting compact = add(new BoolSetting("compact", "Stack Same Items", false))
            .desc("Add up equal items into one slot with the total count");

    public ShulkerTooltip() {
        super("shulkertooltip", "Shulker Preview", "See what's inside a shulker box by pointing at it", Category.UTILITY, true);
    }

    private boolean showNow() {
        return show.is("Always") || Mc.keyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT) || Mc.keyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT);
    }

    /** 안에 든 27칸. 든 것이 없거나 상자가 아니면 null */
    public static List<ItemStack> contents(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) return null;
        NonNullList<ItemStack> out = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        //#if MC >= 1.20.5
        var c = stack.get(net.minecraft.core.component.DataComponents.CONTAINER);
        if (c == null) return null;
        c.copyInto(out);
        //#else
        var tag = BlockItem.getBlockEntityData(stack);
        if (tag == null || !tag.contains("Items", 9)) return null;
        net.minecraft.world.ContainerHelper.loadAllItems(tag, out);
        //#endif
        for (ItemStack s : out) if (!s.isEmpty()) return out;
        return null;
    }

    private static List<ItemStack> merge(List<ItemStack> in) {
        List<ItemStack> out = new ArrayList<>();
        next:
        for (ItemStack s : in) {
            if (s.isEmpty()) continue;
            for (ItemStack o : out) {
                //#if MC >= 1.20.5
                if (ItemStack.isSameItemSameComponents(o, s)) {
                //#else
                if (ItemStack.isSameItemSameTags(o, s)) {
                //#endif
                    o.setCount(o.getCount() + s.getCount());
                    continue next;
                }
            }
            out.add(s.copy());
        }
        return out;
    }

    /** 화면을 다 그린 뒤에 부름 (ContainerPreviewMixin) */
    public void draw(GuiGraphics g, Screen screen, int mx, int my) {
        ItemStack stack = pointed;
        pointed = ItemStack.EMPTY;
        if (!(screen instanceof AbstractContainerScreen<?> cs) || !cs.getMenu().getCarried().isEmpty() || !showNow()) return;
        //#if MC < 26.4
        var slot = ((dev.cwoclient.mixin.ContainerScreenAccessor) cs).cwoclient$hoveredSlot();
        if (slot != null && slot.hasItem()) stack = slot.getItem();
        //#endif
        List<ItemStack> items = contents(stack);
        if (items == null) return;
        if (compact.isOn()) items = merge(items);
        int rows = compact.isOn() ? (items.size() + 8) / 9 : 3, cols = compact.isOn() ? Math.min(9, items.size()) : 9;
        int w = cols * CELL + PAD * 2, h = rows * CELL + PAD * 2;

        // 바닐라 설명 상자(마우스 오른쪽 위에서 시작) 바로 위에. 자리가 없으면 아래에
        int x = Math.max(4, Math.min(mx + 8, screen.width - w - 4));
        int y = my - 20 - h;
        if (y < 4) y = Math.min(my + lines * 10 + 6, screen.height - h - 4);

        int edge = Ui.accentAlpha(0xB0);
        if (color.isOn() && stack.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock box) {
            DyeColor d = box.getColor();
            if (d != null) edge = 0xC0000000 | DYES[d.getId() & 15];
        }
        Draw.raise(g);
        Draw.raise(g);
        Ui.shadow(g, x, y, w, h, 10, 0xA0);
        Ui.rect(g, x, y, x + w, y + h, Ui.R_CARD, 0xF5131219);
        Ui.outline(g, x, y, x + w, y + h, Ui.R_CARD, edge);
        for (int i = 0; i < rows * cols; i++) {
            int cx = x + PAD + i % cols * CELL, cy = y + PAD + i / cols * CELL;
            Ui.rect(g, cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, 2, 0x12FFFFFF);
            if (i >= items.size() || items.get(i).isEmpty()) continue;
            Draw.item(g, items.get(i), cx + 1, cy + 1);
            Draw.itemDecorations(g, items.get(i), cx + 1, cy + 1);
        }
        Draw.lower(g);
        Draw.lower(g);
    }

    private ItemStack pointed = ItemStack.EMPTY; // 이번 프레임에 설명을 보여 준 아이템
    private int lines = 2; // 방금 그린 설명의 줄 수

    /** 바닐라 설명에서 "아이템 x64 … 그리고 3개 더" 줄 빼기 */
    public List<Component> filter(ItemStack stack, List<Component> tooltip) {
        pointed = stack;
        if (hideList.isOn() && showNow() && contents(stack) != null) {
            List<Component> out = new ArrayList<>(tooltip);
            for (int i = out.size() - 1; i > 0; i--) if (isListLine(out.get(i))) out.remove(i);
            tooltip = out;
        }
        lines = tooltip.size();
        return tooltip;
    }

    private static boolean isListLine(Component c) {
        if (c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t) {
            String k = t.getKey();
            if (k.startsWith("container.shulkerBox.") || k.startsWith("item.container.")) return true;
        }
        // 1.20.4 이하: 이름 뒤에 " x64" 를 붙인 줄
        return !c.getSiblings().isEmpty() && c.getSiblings().get(0).getString().equals(" x");
    }

    /** 자동 검사용: 물건이 든 셜커 상자 */
    public static ItemStack testStack() {
        ItemStack box = new ItemStack(net.minecraft.world.item.Items.SHULKER_BOX);
        NonNullList<ItemStack> in = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        in.set(0, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 64));
        in.set(1, new ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE, 12));
        in.set(4, new ItemStack(net.minecraft.world.item.Items.OAK_LOG, 64));
        in.set(5, new ItemStack(net.minecraft.world.item.Items.OAK_LOG, 32));
        in.set(13, new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
        in.set(20, new ItemStack(net.minecraft.world.item.Items.TORCH, 64));
        in.set(26, new ItemStack(net.minecraft.world.item.Items.ENDER_PEARL, 16));
        //#if MC >= 1.20.5
        box.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(in));
        //#else
        net.minecraft.world.ContainerHelper.saveAllItems(box.getOrCreateTagElement("BlockEntityTag"), in);
        //#endif
        return box;
    }
}
