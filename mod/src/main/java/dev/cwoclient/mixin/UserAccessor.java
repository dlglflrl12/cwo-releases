package dev.cwoclient.mixin;

import java.util.Optional;
import net.minecraft.client.User;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 로그인 정보를 제자리에서 바꾸기 위한 접근자. 객체를 새로 만들지 않고 안의 값만 바꾸는 이유:
 * 서버 리소스팩 받는 부분처럼 게임을 켤 때 받은 User를 계속 들고 있는 곳도 같이 바뀌어야 해서.
 */
@Mixin(User.class)
public interface UserAccessor {
    @Mutable @Accessor("name") void cwoclient$setName(String name);
    //#if MC >= 1.20.2
    @Mutable @Accessor("uuid") void cwoclient$setUuid(java.util.UUID uuid);
    //#else
    @Mutable @Accessor("uuid") void cwoclient$setUuid(String uuid);
    //#endif
    @Mutable @Accessor("accessToken") void cwoclient$setAccessToken(String token);
    @Mutable @Accessor("xuid") void cwoclient$setXuid(Optional<String> xuid);
    //#if MC < 1.21.9
    @Mutable @Accessor("type") void cwoclient$setType(User.Type type);
    //#endif
}
