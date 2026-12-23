package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Remembers where every employee has already been, so that organisms (BIO-01, BIO-05) can show up in rooms the team
 * has "already cleared".
 */
public final class VisitMemory {
    private record Visit(RegistryKey<World> world, BlockPos pos) {}

    private static final int MAX = 48;
    private static final Map<UUID, ArrayDeque<Visit>> VISITED = new HashMap<>();

    private VisitMemory() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 60 != 0) return;
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (p.isSpectator() || !p.isAlive() || !p.isOnGround()) continue;
                ArrayDeque<Visit> list = VISITED.computeIfAbsent(p.getUuid(), k -> new ArrayDeque<>());
                BlockPos here = p.getBlockPos();
                boolean near = false;
                int checked = 0;
                for (Visit v : list) {
                    if (v.world() == p.getWorld().getRegistryKey() && v.pos().getSquaredDistance(here) < 25.0) { near = true; break; }
                    if (++checked > 6) break;
                }
                if (near) continue;
                list.addFirst(new Visit(p.getWorld().getRegistryKey(), here.toImmutable()));
                while (list.size() > MAX) list.removeLast();
            }
        });
    }

    /** A random place that {@code player} visited earlier and that is between minDist and maxDist away from him now. */
    public static BlockPos pick(ServerWorld world, PlayerEntity player, double minDist, double maxDist) {
        ArrayDeque<Visit> list = VISITED.get(player.getUuid());
        if (list == null || list.isEmpty()) return null;
        List<BlockPos> ok = new ArrayList<>();
        for (Visit v : list) {
            if (v.world() != world.getRegistryKey()) continue;
            double d = v.pos().getSquaredDistance(player.getPos());
            if (d >= minDist * minDist && d <= maxDist * maxDist) ok.add(v.pos());
        }
        if (ok.isEmpty()) return null;
        return ok.get(world.random.nextInt(ok.size()));
    }
}
