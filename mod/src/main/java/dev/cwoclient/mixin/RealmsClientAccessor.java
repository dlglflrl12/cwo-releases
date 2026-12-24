package dev.cwoclient.mixin;

import com.mojang.realmsclient.client.RealmsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.21.5 부터 Realms 접속기가 한 번 만들어지면 계속 쓰여서, 계정을 바꿀 때 비워 줘야 함 */
@Mixin(RealmsClient.class)
public interface RealmsClientAccessor {
    //#if MC >= 1.21.5
    @Accessor("realmsClientInstance")
    static void cwoclient$setInstance(RealmsClient client) {
        throw new AssertionError();
    }
    //#endif
}
