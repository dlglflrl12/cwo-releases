package dev.cwoclient.module.pvp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.NumberSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** 맞았을 때 화면이 기울어지는 정도. 바닐라 코드를 그대로 따라 하되 세기만 바꿉니다. */
public class HurtCam extends Module {
    public final NumberSetting intensity = add(new NumberSetting("intensity", "Shake Intensity", 30, 0, 200, 5).unit("%"))
            .desc("0% = no shake when you get hit, 100% = vanilla");
    public final BoolSetting deathTilt = add(new BoolSetting("deathTilt", "Death Tilt", true))
            .desc("Tilt the camera sideways when you die");

    public HurtCam() {
        super("hurtcam", "Hurt Cam", "Change or remove the screen shake when you take damage", Category.PVP, false);
    }

    public void apply(PoseStack matrices, float tickDelta) {
        if (!(mc.getCameraEntity() instanceof LivingEntity e)) return;
        float f = e.hurtTime - tickDelta;
        if (e.isDeadOrDying() && deathTilt.isOn()) {
            float g = Math.min(e.deathTime + tickDelta, 20f);
            matrices.mulPose(Axis.ZP.rotationDegrees(40f - 8000f / (g + 200f)));
        }
        if (f < 0f || e.hurtDuration <= 0) return;
        f /= e.hurtDuration;
        f = Mth.sin(f * f * f * f * (float) Math.PI);
        float yaw = e.getHurtDir();
        matrices.mulPose(Axis.YN.rotationDegrees(-yaw));
        matrices.mulPose(Axis.ZP.rotationDegrees(-f * 14f * intensity.floatValue() / 100f));
        matrices.mulPose(Axis.YN.rotationDegrees(yaw));
    }
}
