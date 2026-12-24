package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.Freelook;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * 프리룩 중에는 카메라 각도를 플레이어 대신 프리룩 각도로.
 * 1.21.2 부터는 첫 번째 setRotation 이 "움직이는 광산 수레에 탔을 때"용이고 평소에는 두 번째가 쓰여서, 둘 다 바꿔야 함.
 * (그다음 setRotation 은 앞에서 보기 / 침대용이라 그대로 둠)
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    //#if MC >= 26.1
    private static final String SETUP = "alignWithEntity";
    //#else
    private static final String SETUP = "setup";
    //#endif

    @Shadow private float yRot;

    @ModifyArgs(method = SETUP, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0))
    private void cwoclient$freelookRotation(Args args) { cwoclient$look(args); }

    //#if MC >= 1.21.2
    @ModifyArgs(method = SETUP, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1))
    private void cwoclient$freelookRotation2(Args args) { cwoclient$look(args); }
    //#endif

    @Unique
    private static void cwoclient$look(Args args) {
        if (CwoClient.modules() == null) return;
        Freelook fl = CwoClient.modules().get(Freelook.class);
        if (fl.isActive()) {
            args.set(0, fl.getYaw());
            args.set(1, fl.getPitch());
        }
    }

    @Inject(method = SETUP, at = @At("TAIL"))
    private void cwoclient$remember(CallbackInfo ci) { Freelook.cameraYaw = yRot; }
}
