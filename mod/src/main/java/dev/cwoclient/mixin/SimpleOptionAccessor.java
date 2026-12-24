package dev.cwoclient.mixin;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 범위 검사를 건너뛰고 옵션 값을 직접 넣기 위한 접근자 (밝기 15, FOV 10 같은 값) */
@Mixin(OptionInstance.class)
public interface SimpleOptionAccessor {
    @Accessor("value")
    void cwoclient$setValueRaw(Object value);
}
