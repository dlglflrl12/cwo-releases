package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.Freelook;
import dev.cwoclient.module.impl.Zoom;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 프리룩 중에는 마우스 움직임이 몸이 아니라 카메라만 돌리도록. 확대 중에는 마우스를 느리게 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Unique private static boolean cwoclient$scaled;

    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void cwoclient$freelook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if (CwoClient.modules() == null) return;
        if ((Object) this != Minecraft.getInstance().player) return;
        Zoom zoom = CwoClient.active(Zoom.class);
        double k = zoom == null || cwoclient$scaled ? 1 : zoom.mouseScale();
        if (k != 1) { // 확대한 만큼 마우스를 느리게 (게임 감도 설정은 그대로)
            cwoclient$scaled = true;
            ((Entity) (Object) this).turn(cursorDeltaX * k, cursorDeltaY * k);
            cwoclient$scaled = false;
            ci.cancel();
            return;
        }
        Freelook fl = CwoClient.modules().get(Freelook.class);
        if (fl.isActive()) {
            fl.rotate(cursorDeltaX, cursorDeltaY);
            ci.cancel();
        }
    }
}
