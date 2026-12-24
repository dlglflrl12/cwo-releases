package dev.cwoclient.util;

import dev.cwoclient.mixin.SimpleOptionAccessor;
import net.minecraft.client.OptionInstance;

public final class OptionUtil {
    private OptionUtil() {}

    /** 바닐라 범위 제한 없이 값 설정 */
    public static <T> void setRaw(OptionInstance<T> option, T value) {
        ((SimpleOptionAccessor) (Object) option).cwoclient$setValueRaw(value);
    }
}
