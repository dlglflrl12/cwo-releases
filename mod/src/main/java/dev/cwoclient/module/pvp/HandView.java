package dev.cwoclient.module.pvp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;
import net.minecraft.world.entity.HumanoidArm;

/**
 * 1인칭 손에 든 아이템 위치·회전·크기 (루나의 Item Position / Hand View 비슷하게).
 * 바닐라가 아이템을 "손 자리"로 옮긴 직후(applyEquipOffset 끝)에 적용해서, 그 자리를 기준으로 움직입니다.
 */
public class HandView extends Module {
    public final NumberSetting x = add(new NumberSetting("x", "Offset X", 0, -1, 1, 0.02)).desc("Left / right");
    public final NumberSetting y = add(new NumberSetting("y", "Offset Y", 0, -1, 1, 0.02)).desc("Down / up");
    public final NumberSetting z = add(new NumberSetting("z", "Offset Z", 0, -1, 1, 0.02)).desc("Closer / farther");
    public final NumberSetting scale = add(new NumberSetting("scale", "Item Scale", 1, 0.1, 2, 0.05).unit("x"));
    public final NumberSetting rotX = add(new NumberSetting("rotX", "Rotation X", 0, -180, 180, 1).unit("°"));
    public final NumberSetting rotY = add(new NumberSetting("rotY", "Rotation Y", 0, -180, 180, 1).unit("°"));
    public final NumberSetting rotZ = add(new NumberSetting("rotZ", "Rotation Z", 0, -180, 180, 1).unit("°"));
    public final BoolSetting sameOffhand = add(new BoolSetting("sameOffhand", "Same for Offhand", true))
            .desc("Use the same position for the item in your other hand (mirrored)");
    public final NumberSetting offX = add(new NumberSetting("offX", "Offhand X", 0, -1, 1, 0.02)).showIf(() -> !sameOffhand.isOn());
    public final NumberSetting offY = add(new NumberSetting("offY", "Offhand Y", 0, -1, 1, 0.02)).showIf(() -> !sameOffhand.isOn());
    public final NumberSetting offZ = add(new NumberSetting("offZ", "Offhand Z", 0, -1, 1, 0.02)).showIf(() -> !sameOffhand.isOn());
    public final NumberSetting offScale = add(new NumberSetting("offScale", "Offhand Scale", 1, 0.1, 2, 0.05).unit("x")).showIf(() -> !sameOffhand.isOn());
    public final BoolSetting hideOffhand = add(new BoolSetting("hideOffhand", "Hide Offhand Item", false))
            .desc("Don't draw the item in your offhand (shields, totems...)");
    public final BoolSetting emptyHand = add(new BoolSetting("emptyHand", "Move Empty Hand Too", true))
            .desc("Also move your bare arm when you hold nothing");
    public final BoolSetting equipAnim = add(new BoolSetting("equipAnim", "Equip Animation", true))
            .desc("Turn off to stop the item dipping down when you switch items or after a hit");

    public HandView() {
        super("handview", "Hand View", "Move, rotate and resize the item in your hand", Category.PVP, false);
    }

    private boolean isMain(HumanoidArm arm) {
        return mc.player == null || arm == mc.player.getMainArm();
    }

    /** 아이템이 손 자리로 옮겨진 직후 */
    public void applyItem(PoseStack m, HumanoidArm arm) {
        float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
        boolean main = isMain(arm) || sameOffhand.isOn();
        float px = (main ? x : offX).floatValue(), py = (main ? y : offY).floatValue(), pz = (main ? z : offZ).floatValue();
        float s = (main ? scale : offScale).floatValue();
        m.translate(px * side, py, -pz);
        if (main) {
            if (rotX.get() != 0) m.mulPose(Axis.XP.rotationDegrees(rotX.floatValue()));
            if (rotY.get() != 0) m.mulPose(Axis.YP.rotationDegrees(rotY.floatValue() * side));
            if (rotZ.get() != 0) m.mulPose(Axis.ZP.rotationDegrees(rotZ.floatValue() * side));
        }
        if (s != 1f) m.scale(s, s, s);
    }

    /** 맨손 팔 (위치만) */
    public void applyArm(PoseStack m, HumanoidArm arm) {
        if (!emptyHand.isOn()) return;
        float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
        boolean main = isMain(arm) || sameOffhand.isOn();
        m.translate((main ? x : offX).floatValue() * side, (main ? y : offY).floatValue(), -(main ? z : offZ).floatValue());
    }
}
