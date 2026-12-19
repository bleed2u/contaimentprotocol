package ru.containmentprotocol.entity;

import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.List;

/**
 * Allows a BIO creature that has detected a player to alert nearby BIO units.
 * This is deliberately species-agnostic so the original BIO roster can be
 * restored without rewriting the coordination system.
 */
public final class BioAlertSystem {
    private static final double ALERT_RADIUS = 18.0;
    private static final int UPDATE_INTERVAL = 10;

    private int ticks;

    public void tick(MinecraftServer server) {
        if (++ticks < UPDATE_INTERVAL) return;
        ticks = 0;

        for (ServerWorld world : server.getWorlds()) {
            List<HostileEntity> bioUnits = world.getEntitiesByClass(
                    HostileEntity.class,
                    new Box(
                            world.getWorldBorder().getBoundWest(), world.getBottomY(),
                            world.getWorldBorder().getBoundNorth(),
                            world.getWorldBorder().getBoundEast(), world.getTopY(),
                            world.getWorldBorder().getBoundSouth()
                    ),
                    BioAlertSystem::isBio
            );

            for (HostileEntity spotter : bioUnits) {
                if (!spotter.isAlive() || spotter.getTarget() == null
                        || !spotter.getTarget().isAlive()
                        || !(spotter.getTarget() instanceof PlayerEntity)) {
                    continue;
                }

                PlayerEntity target = (PlayerEntity) spotter.getTarget();
                Box alertArea = spotter.getBoundingBox().expand(ALERT_RADIUS);
                for (HostileEntity ally : world.getEntitiesByClass(
                        HostileEntity.class, alertArea, BioAlertSystem::isBio)) {
                    if (ally == spotter || !ally.isAlive()) continue;
                    if (ally.getTarget() == null || !ally.getTarget().isAlive()) {
                        ally.setTarget(target);
                    }
                }
            }
        }
    }

    private static boolean isBio(HostileEntity entity) {
        return entity instanceof Bio01Entity
                || entity instanceof Bio02Entity
                || entity instanceof Bio03Entity;
    }
}
