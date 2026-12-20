package ru.containmentprotocol.entity;

import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import java.util.List;

/** Allows detected BIO units to alert nearby organisms. */
public final class BioAlertSystem {
    private static final double ALERT_RADIUS = 18.0;
    private static final int UPDATE_INTERVAL = 10;
    private int ticks;

    public void tick(MinecraftServer server) {
        if (++ticks < UPDATE_INTERVAL) return;
        ticks = 0;
        for (ServerWorld world : server.getWorlds()) {
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isSpectator()) continue;
                List<HostileEntity> units = world.getEntitiesByClass(HostileEntity.class,
                        player.getBoundingBox().expand(64.0), BioAlertSystem::isBio);
                for (HostileEntity spotter : units) {
                    if (!spotter.isAlive() || spotter.getTarget() == null
                            || !spotter.getTarget().isAlive()
                            || !(spotter.getTarget() instanceof PlayerEntity target)) continue;
                    for (HostileEntity ally : world.getEntitiesByClass(HostileEntity.class,
                            spotter.getBoundingBox().expand(ALERT_RADIUS), BioAlertSystem::isBio)) {
                        if (ally != spotter && ally.isAlive()
                                && (ally.getTarget() == null || !ally.getTarget().isAlive())) ally.setTarget(target);
                    }
                }
            }
        }
    }

    public static boolean isBio(HostileEntity entity) {
        return entity instanceof Bio01Entity || entity instanceof Bio02Entity
                || entity instanceof Bio03Entity || entity instanceof Bio04Entity
                || entity instanceof Bio05Entity || entity instanceof Bio07Entity
                || entity instanceof Bio08Entity || entity instanceof Bio09Entity || entity instanceof BioParasiteEntity;
    }
}
