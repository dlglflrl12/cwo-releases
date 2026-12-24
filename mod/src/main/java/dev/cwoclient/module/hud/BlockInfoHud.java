package dev.cwoclient.module.hud;

import dev.cwoclient.gui.Draw;
import dev.cwoclient.gui.Ui;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.util.FontUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** 보고 있는 블록(또는 몹)의 이름과, 지금 든 도구로 캐면 아이템이 나오는지 */
public class BlockInfoHud extends HudModule {
    private final BoolSetting icon = add(new BoolSetting("icon", "Block Icon", true));
    private final BoolSetting harvest = add(new BoolSetting("harvest", "Tool Check", true))
            .desc("Tells you if the block drops something with the tool in your hand");
    private final BoolSetting entities = add(new BoolSetting("entities", "Mobs and Players", true));

    private String name = "", note = "";
    private boolean good;
    private ItemStack stack = ItemStack.EMPTY;
    private int width;

    public BlockInfoHud() {
        super("blockinfo", "Block Info", "Name of the block or mob you're looking at", false, 0.5f, 0.08f);
    }

    @Override
    protected void prepare(boolean editor) {
        name = note = "";
        stack = ItemStack.EMPTY;
        HitResult hit = mc.hitResult;
        if (mc.level != null && mc.player != null && hit != null) {
            if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) {
                BlockState state = mc.level.getBlockState(b.getBlockPos());
                name = state.getBlock().getName().getString();
                stack = new ItemStack(state.getBlock());
                if (harvest.isOn() && state.requiresCorrectToolForDrops()) {
                    good = mc.player.hasCorrectToolForDrops(state);
                    note = good ? "Drops with this tool" : "Needs a better tool";
                }
            } else if (entities.isOn() && hit instanceof EntityHitResult e) {
                name = e.getEntity().getName().getString();
            }
        }
        if (name.isEmpty() && editor) {
            name = "Diamond Ore";
            stack = new ItemStack(Items.DIAMOND_ORE);
            good = true;
            note = harvest.isOn() ? "Drops with this tool" : "";
        }
        int text = Math.max(FontUtil.width(name), Math.round(Ui.width(note, 0.8f, false)));
        width = name.isEmpty() ? 0 : 6 + (hasIcon() ? 20 : 0) + text + 6;
    }

    private boolean hasIcon() { return icon.isOn() && !stack.isEmpty(); }

    @Override public int getWidth() { return width; }
    @Override public int getHeight() { return name.isEmpty() ? 0 : note.isEmpty() && !hasIcon() ? 16 : 22; }

    @Override
    protected void draw(GuiGraphics ctx, boolean editor) {
        if (name.isEmpty()) return;
        int h = getHeight();
        box(ctx, 0, 0, width, h);
        int x = 6;
        if (hasIcon()) {
            Draw.item(ctx, stack, 4, 3);
            x = 26;
        }
        text(ctx, name, x, note.isEmpty() ? (h - 8) / 2 : 3, textColor.color());
        if (!note.isEmpty()) Ui.text(ctx, note, x, 13, good ? Ui.SUCCESS : Ui.DANGER, 0.8f, false);
    }
}
