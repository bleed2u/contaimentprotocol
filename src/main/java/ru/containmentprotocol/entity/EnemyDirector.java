package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.expedition.FacilityProfile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side director for ambient hostile encounters during expeditions.
 * Enemy identities remain separate from encounter scheduling so the roster
 * can be replaced when the original design specification is restored.
 */
public final class EnemyDirector {
    private static final int INITIAL_DELAY = 100;
    private static final int RETRY_DELAY = 60;
    private static final int BASE_INTERVAL = 400;
    private static final double TRACK_RADIUS = 96.0;
    private static final double MIN_SPAWN_DISTANCE_SQUARED = 10.0 * 10.0;
    private static final double MAX_SPAWN_DISTANCE_SQUARED = 24.0 * 24.0;

    private int ticksUntilSpawn = INITIAL_DELAY;
    private boolean wasExploring;

    public void tick(MinecraftServer server) {
        ProtocolState state = ProtocolState.get(server);
        if (state.getPhase() != ExpeditionPhase.EXPLORATION) {
            wasExploring = false;
            ticksUntilSpawn = INITIAL_DELAY;
            return;
        }

        if (!wasExploring) {
            wasExploring = true;
            ticksUntilSpawn = INITIAL_DELAY;
        }

        if (--ticksUntilSpawn > 0) return;

        int threat = state.getThreatLevel();
        int maxActive = 3 + threat / 25 + (state.isFacilityPowerOnline() ? 0 : 1);
        Set<UUID> activeIds = collectActiveEnemies(server);

        if (activeIds.size() < maxActive && !spawnEncounter(server, state.getFacilityProfile())) {
            // Failed placement is retried soon instead of silently waiting
            // another full encounter interval.
            ticksUntilSpawn = RETRY_DELAY;
            return;
        }

        int interval = Math.max(160, BASE_INTERVAL - threat * 2);
        if (!state.isFacilityPowerOnline()) interval = Math.max(120, interval * 3 / 4);
        ticksUntilSpawn = interval;
    }

    private Set<UUID> collectActiveEnemies(MinecraftServer server) {
        Set<UUID> ids = new HashSet<>();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player.isSpectator()) continue;
            Box area = player.getBoundingBox().expand(TRACK_RADIUS);
            for (HostileEntity hostile : player.getServerWorld().getEntitiesByClass(
                    HostileEntity.class, area, EnemyDirector::isProtocolEnemy)) {
                if (hostile.isAlive()) ids.add(hostile.getUuid());
            }
        }
        return ids;
    }

    private static boolean isProtocolEnemy(HostileEntity entity) {
        return BioAlertSystem.isBio(entity);
    }

    private boolean spawnEncounter(MinecraftServer server, FacilityProfile profile) {
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList().stream()
                .filter(player -> !player.isSpectator() && !player.isCreative() && player.isAlive())
                .toList();
        if (players.isEmpty()) return false;

        ServerPlayerEntity target = players.get(server.getOverworld().getRandom().nextInt(players.size()));
        ServerWorld world = target.getServerWorld();
        EntityType<? extends HostileEntity> type = selectEnemy(profile, world.getRandom());
        Entity entity = type.create(world);
        if (entity == null) return false;

        BlockPos spawnPos = findSpawnPosition(world, target, entity);
        if (spawnPos == null) return false;

        entity.refreshPositionAndAngles(
                spawnPos.getX() + 0.5,
                spawnPos.getY(),
                spawnPos.getZ() + 0.5,
                world.getRandom().nextFloat() * 360.0f,
                0.0f
        );

        if (!world.spawnEntity(entity)) return false;

        target.sendMessage(Text.literal(
                "§4[CP] §7В комплексе раздался подозрительный звук..."), true);
        return true;
    }

    private EntityType<? extends HostileEntity> selectEnemy(FacilityProfile profile, net.minecraft.util.math.random.Random random) {
        return switch (profile) {
            case BIOS -> random.nextBoolean() ? ModEntities.BIO_01 : ModEntities.BIO_05;
            case GENESIS -> switch (random.nextInt(3)) {
                case 0 -> ModEntities.BIO_03;
                case 1 -> ModEntities.BIO_04;
                default -> ModEntities.BIO_07;
            };
            case MEDEA -> switch (random.nextInt(3)) {
                case 0 -> ModEntities.BIO_02;
                case 1 -> ModEntities.BIO_05;
                default -> ModEntities.BIO_08;
            };
            case ZERO -> switch (random.nextInt(4)) {
                case 0 -> ModEntities.BIO_01;
                case 1 -> ModEntities.BIO_05;
                case 2 -> ModEntities.BIO_07;
                default -> ModEntities.BIO_03;
            };
        };
    }

    private BlockPos findSpawnPosition(ServerWorld world, ServerPlayerEntity player, Entity entity) {
        BlockPos origin = player.getBlockPos();
        for (int attempt = 0; attempt < 80; attempt++) {
            int dx = world.getRandom().nextBetween(-20, 20);
            int dz = world.getRandom().nextBetween(-20, 20);
            double distanceSquared = (double) dx * dx + (double) dz * dz;
            if (distanceSquared < MIN_SPAWN_DISTANCE_SQUARED
                    || distanceSquared > MAX_SPAWN_DISTANCE_SQUARED) continue;

            for (int dy = -4; dy <= 4; dy++) {
                BlockPos candidate = origin.add(dx, dy, dz);
                BlockPos floor = candidate.down();
                if (!world.isChunkLoaded(candidate) || !world.getWorldBorder().contains(candidate)) continue;
                if (!world.getBlockState(floor).isSolidBlock(world, floor)) continue;
                if (!world.getBlockState(candidate).isAir()
                        || !world.getBlockState(candidate.up()).isAir()
                        || !world.getBlockState(candidate.up(2)).isAir()) continue;
                if (!world.getBlockState(candidate).getFluidState().isEmpty()) continue;

                entity.refreshPositionAndAngles(
                        candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5, 0.0f, 0.0f);
                Box entityBox = entity.getBoundingBox();
                if (!world.isSpaceEmpty(entity, entityBox)) continue;
                return candidate;
            }
        }
        return null;
    }
}
