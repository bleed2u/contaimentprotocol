package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;
import ru.containmentprotocol.expedition.NoiseLureSystem;

/** BIO-05 "Пустой": imitates a motionless human figure and repositions when unseen. */
public class Bio05Entity extends ZombieEntity {
    private int repositionCooldown = 80;

    public Bio05Entity(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        setCanPickUpLoot(false);
        setAiDisabled(false);
    }

    @Override
    protected boolean burnsInDaylight() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || !isAlive()) return;

        DownedPlayerAvoidance.tick(this);
        NoiseLureSystem.redirect(this);

        PlayerEntity watcher = getWorld().getPlayers().stream()
                .filter(p -> p.isAlive() && !p.isSpectator()
                        && !DownedPlayerAvoidance.shouldAvoid(this, p))
                .filter(p -> p.squaredDistanceTo(this) <= 20.0 * 20.0 && p.canSee(this))
                .findFirst().orElse(null);

        if (watcher != null) {
            // The Empty copies a motionless mannequin while directly observed.
            setTarget(null);
            getNavigation().stop();
            setVelocity(0.0, getVelocity().y, 0.0);
            setSprinting(false);
            repositionCooldown = Math.max(repositionCooldown, 30);
            return;
        }

        if (repositionCooldown > 0) {
            repositionCooldown--;
            return;
        }

        if (getWorld() instanceof ServerWorld serverWorld) {
            PlayerEntity nearest = serverWorld.getPlayers().stream()
                    .filter(p -> p.isAlive() && !p.isSpectator()
                            && !DownedPlayerAvoidance.shouldAvoid(this, p))
                    .filter(p -> p.squaredDistanceTo(this) <= 24.0 * 24.0)
                    .min((a, b) -> Double.compare(squaredDistanceTo(a), squaredDistanceTo(b)))
                    .orElse(null);

            // It changes position only while nobody has line of sight.
            for (int attempt = 0; attempt < 12; attempt++) {
                int dx = serverWorld.random.nextBetween(-8, 8);
                int dz = serverWorld.random.nextBetween(-8, 8);
                BlockPos candidate = getBlockPos().add(dx, 0, dz);
                BlockPos floor = candidate.down();
                if (!serverWorld.getBlockState(floor).isSolidBlock(serverWorld, floor)
                        || !serverWorld.getBlockState(candidate).isAir()
                        || !serverWorld.getBlockState(candidate.up()).isAir()) continue;
                if (nearest != null && candidate.getSquaredDistance(nearest.getBlockPos()) < 8.0 * 8.0) continue;
                refreshPositionAndAngles(candidate.getX() + 0.5, candidate.getY(),
                        candidate.getZ() + 0.5, getYaw(), getPitch());
                break;
            }
            repositionCooldown = 100 + serverWorld.random.nextInt(100);
        }
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        return super.tryAttack(target);
    }
}
