package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;

/** BIO-07 "Инкубатор": a stationary organism that releases parasites when approached. */
public class Bio07Entity extends ZombieEntity {
    private int releaseCooldown = 100;

    public Bio07Entity(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        setCanPickUpLoot(false);
        setAiDisabled(true);
        setPersistent();
    }

    @Override
    protected boolean burnsInDaylight() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || !isAlive() || !(getWorld() instanceof ServerWorld world)) return;
        setAiDisabled(true);
        getNavigation().stop();
        setVelocity(0.0, 0.0, 0.0);

        if (releaseCooldown > 0) releaseCooldown--;
        PlayerEntity nearby = world.getPlayers().stream()
                .filter(p -> p.isAlive() && !p.isSpectator()
                        && !DownedPlayerAvoidance.shouldAvoid(this, p))
                .filter(p -> squaredDistanceTo(p) <= 10.0 * 10.0)
                .min((a, b) -> Double.compare(squaredDistanceTo(a), squaredDistanceTo(b)))
                .orElse(null);

        if (nearby != null && releaseCooldown <= 0) {
            long nearbyParasites = world.getEntitiesByClass(BioParasiteEntity.class,
                    getBoundingBox().expand(18.0), e -> e.isAlive()).size();
            if (nearbyParasites < 2) releaseParasite(world, nearby);
            releaseCooldown = 300 + world.random.nextInt(200);
        }
    }

    private void releaseParasite(ServerWorld world, PlayerEntity target) {
        BlockPos base = getBlockPos();
        for (int i = 0; i < 12; i++) {
            BlockPos pos = base.add(world.random.nextBetween(-2, 2), 0,
                    world.random.nextBetween(-2, 2));
            if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                    || !world.getBlockState(pos).isAir()
                    || !world.getBlockState(pos.up()).isAir()) continue;
            BioParasiteEntity parasite = ModEntities.BIO_PARASITE.create(world);
            if (parasite == null) return;
            parasite.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(),
                    pos.getZ() + 0.5, world.random.nextFloat() * 360.0f, 0.0f);
            world.spawnEntity(parasite);
            parasite.setTarget(target);
            world.playSound(null, getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_SILVERFISH_HURT,
                    net.minecraft.sound.SoundCategory.HOSTILE, 0.8f, 0.65f);
            return;
        }
    }
}
