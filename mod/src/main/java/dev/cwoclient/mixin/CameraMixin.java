package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.Freelook;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** 프리룩 중에는 카메라 각도를 플레이어 대신 프리룩 각도로 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    //#if MC >= 26.1
    private static final String SETUP = "alignWithEntity";
    //#else
    private static final String SETUP = "setup";
    //#endif

    @ModifyArgs(method = SETUP, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0))
    private void cwoclient$freelookRotation(Args args) {
        if (CwoClient.modules() == null) return;
        Freelook fl = CwoClient.modules().get(Freelook.class);
        if (fl.isActive()) {
            args.set(0, fl.getYaw());
            args.set(1, fl.getPitch());
        }
    }
}
