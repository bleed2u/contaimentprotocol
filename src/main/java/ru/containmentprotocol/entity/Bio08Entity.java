package ru.containmentprotocol.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;
import ru.containmentprotocol.expedition.NoiseLureSystem;

/** BIO-08 "Носитель": imitates facility staff near terminals, then attacks or retreats. */
public class Bio08Entity extends ZombieEntity {
    private int decisionCooldown = 0;
    private boolean fleeing;

    public Bio08Entity(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        setCanPickUpLoot(false);
    }

    @Override
    protected boolean burnsInDaylight() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || !isAlive() || !(getWorld() instanceof ServerWorld world)) return;
        DownedPlayerAvoidance.tick(this);
        NoiseLureSystem.redirect(this);

        if (decisionCooldown > 0) decisionCooldown--;
        PlayerEntity nearest = world.getPlayers().stream()
                .filter(p -> p.isAlive() && !p.isSpectator()
                        && !DownedPlayerAvoidance.shouldAvoid(this, p))
                .filter(p -> squaredDistanceTo(p) <= 12.0 * 12.0)
                .min((a, b) -> Double.compare(squaredDistanceTo(a), squaredDistanceTo(b)))
                .orElse(null);

        if (nearest == null) {
            if (getTarget() != null) setTarget(null);
            if (isNearTerminal()) getNavigation().stop();
            fleeing = false;
            return;
        }

        // A convincing staff-like pause near a terminal; close approach breaks the act.
        if (squaredDistanceTo(nearest) > 4.0 * 4.0 && isNearTerminal()) {
            setTarget(null);
            getNavigation().stop();
            return;
        }

        if (decisionCooldown <= 0 && squaredDistanceTo(nearest) <= 8.0 * 8.0) {
            if (getHealth() <= getMaxHealth() * 0.35f && world.random.nextBoolean()) {
                fleeing = true;
            } else {
                fleeing = false;
            }
            decisionCooldown = 80;
        }

        if (fleeing) {
            setTarget(null);
            getNavigation().startMovingTo(nearest.getX(), nearest.getY(), nearest.getZ(), 1.35);
            if (squaredDistanceTo(nearest) > 14.0 * 14.0) fleeing = false;
        } else {
            setTarget(nearest);
            openNearbyOrdinaryDoor(world, nearest);
        }
    }

    private boolean isNearTerminal() {
        BlockPos origin = getBlockPos();
        for (BlockPos pos : BlockPos.iterate(origin.add(-3, -2, -3), origin.add(3, 2, 3))) {
            if (getWorld().getBlockState(pos).isOf(ModBlocks.FACILITY_TERMINAL)) return true;
        }
        return false;
    }

    private void openNearbyOrdinaryDoor(ServerWorld world, PlayerEntity target) {
        if (squaredDistanceTo(target) > 5.0 * 5.0) return;
        BlockPos base = getBlockPos();
        for (BlockPos pos : BlockPos.iterate(base.add(-1, -1, -1), base.add(1, 2, 1))) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock && state.contains(DoorBlock.OPEN)
                    && !state.get(DoorBlock.OPEN)) {
                world.setBlockState(pos, state.with(DoorBlock.OPEN, true), 10);
                return;
            }
        }
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        return super.tryAttack(target);
    }
}
