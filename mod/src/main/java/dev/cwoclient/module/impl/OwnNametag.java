package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/** 3인칭에서 내 이름표 보기 */
public class OwnNametag extends Module {
    public OwnNametag() {
        super("ownnametag", "Own Nametag", "See your own nametag in third person view", Category.VISUAL, false);
    }

    public boolean show(LivingEntity entity) {
        return entity == mc.player && entity == mc.getCameraEntity() && !mc.options.getCameraType().isFirstPerson()
                && !entity.isInvisible() && !dev.cwoclient.util.Mc.hudHidden();
    }
}
