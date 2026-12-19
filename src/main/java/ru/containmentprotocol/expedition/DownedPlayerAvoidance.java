package ru.containmentprotocol.expedition;

import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Prevents hostile facility organisms from attacking employees in critical condition.
 */
public final class DownedPlayerAvoidance {
    private DownedPlayerAvoidance() {}

    public static boolean shouldAvoid(MobEntity mob, net.minecraft.entity.Entity target) {
        return target instanceof ServerPlayerEntity player && PlayerInjurySystem.isDowned(player);
    }

    public static void tick(MobEntity mob) {
        if (shouldAvoid(mob, mob.getTarget())) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }
}
