package dev.cwoclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** 리치 표시/콤보 카운터용: 내가 때린 거리와 연속 타격 수를 기록합니다. */
public final class CombatTracker {
    private static double lastReach = -1;
    private static long lastHitTime = 0;
    private static int combo = 0;
    private static int lastOwnHurtTime = 0;

    private CombatTracker() {}

    /** 클라이언트에서 엔티티를 공격했을 때 (AttackEntityCallback) */
    public static void onAttack(Player player, Entity target) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = player.getEyePosition();
        Vec3 hit;
        if (mc.hitResult instanceof EntityHitResult ehr && ehr.getEntity() == target) {
            hit = ehr.getLocation();
        } else {
            AABB b = target.getBoundingBox();
            hit = new Vec3(
                    Math.max(b.minX, Math.min(eye.x, b.maxX)),
                    Math.max(b.minY, Math.min(eye.y, b.maxY)),
                    Math.max(b.minZ, Math.min(eye.z, b.maxZ)));
        }
        lastReach = eye.distanceTo(hit);
        lastHitTime = System.currentTimeMillis();

        // 무적 시간 중인 대상을 때린 건 콤보로 치지 않음
        if (!(target instanceof LivingEntity living) || living.hurtTime == 0) combo++;
    }

    /** 매 틱: 내가 맞으면 콤보 초기화 */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { combo = 0; return; }
        int hurt = mc.player.hurtTime;
        if (hurt > lastOwnHurtTime) combo = 0;
        lastOwnHurtTime = hurt;
    }

    /** 마지막 타격 거리, holdMs 지나면 -1 */
    public static double reach(long holdMs) {
        return System.currentTimeMillis() - lastHitTime > holdMs ? -1 : lastReach;
    }

    /** 현재 콤보, timeoutMs 동안 못 때리면 0 */
    public static int combo(long timeoutMs) {
        if (System.currentTimeMillis() - lastHitTime > timeoutMs) combo = 0;
        return combo;
    }
}
