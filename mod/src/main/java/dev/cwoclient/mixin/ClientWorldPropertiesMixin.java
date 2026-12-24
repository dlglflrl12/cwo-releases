package dev.cwoclient.mixin;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.impl.TimeChanger;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//#if MC >= 26.1
@Mixin(net.minecraft.client.multiplayer.ClientLevel.class)
public abstract class ClientWorldPropertiesMixin {
}
//#else
/** Time Changer: 내 화면의 시간 */
@Mixin(ClientLevel.ClientLevelData.class)
public abstract class ClientWorldPropertiesMixin {
    @Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true)
    private void cwoclient$time(CallbackInfoReturnable<Long> cir) {
        TimeChanger t = CwoClient.active(TimeChanger.class);
        if (t != null) cir.setReturnValue(t.timeOfDay(cir.getReturnValueJ()));
    }
}
//#endif
