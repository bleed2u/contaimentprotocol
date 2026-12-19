package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;
import ru.containmentprotocol.expedition.NoiseLureSystem;

/** BIO-04 "Грузчик": slow, sound-reactive heavy mutant. */
public class Bio04Entity extends ZombieEntity {
    private int doorBreakTicks;
    private int throwCooldown = 100;

    public Bio04Entity(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        setCanPickUpLoot(false);
    }

    @Override
    protected boolean burnsInDaylight() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || !isAlive()) return;

        DownedPlayerAvoidance.tick(this);
        NoiseLureSystem.redirect(this);

        if (throwCooldown > 0) throwCooldown--;
        if (age % 5 == 0) {
            PlayerEntity soundSource = getWorld().getPlayers().stream()
                    .filter(p -> p.isAlive() && !p.isSpectator()
                            && !DownedPlayerAvoidance.shouldAvoid(this, p))
                    .filter(p -> squaredDistanceTo(p) <= 22.0 * 22.0)
                    .filter(p -> p.getVelocity().horizontalLengthSquared() > 0.012
                            || p.isSprinting() || p.isOnGround() && p.getVelocity().y < -0.08)
                    .min((a, b) -> Double.compare(squaredDistanceTo(a), squaredDistanceTo(b)))
                    .orElse(null);
            if (soundSource != null) setTarget(soundSource);
        }

        PlayerEntity target = getTarget() instanceof PlayerEntity p ? p : null;
        if (target != null && target.isAlive() && !DownedPlayerAvoidance.shouldAvoid(this, target)) {
            tryBreakWeakDoor(target);
            if (squaredDistanceTo(target) >= 36.0 && squaredDistanceTo(target) <= 18.0 * 18.0
                    && throwCooldown <= 0) {
                throwDebris(target);
                throwCooldown = 100;
            }
        } else {
            doorBreakTicks = 0;
        }
    }

    private void tryBreakWeakDoor(PlayerEntity target) {
        Vec3d direction = target.getPos().subtract(getPos()).normalize();
        BlockPos doorPos = getBlockPos().add((int)Math.round(direction.x), 0,
                (int)Math.round(direction.z));
        var state = getWorld().getBlockState(doorPos);
        boolean weakDoor = state.isOf(Blocks.OAK_DOOR) || state.isOf(Blocks.SPRUCE_DOOR)
                || state.isOf(Blocks.BIRCH_DOOR) || state.isOf(Blocks.JUNGLE_DOOR)
                || state.isOf(Blocks.ACACIA_DOOR) || state.isOf(Blocks.DARK_OAK_DOOR);
        if (!weakDoor) {
            doorBreakTicks = 0;
            return;
        }
        doorBreakTicks++;
        if (doorBreakTicks >= 60 && getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.breakBlock(doorPos, true, this);
            doorBreakTicks = 0;
        }
    }

    private void throwDebris(PlayerEntity target) {
        if (!(getWorld() instanceof ServerWorld)) return;
        SnowballEntity projectile = new SnowballEntity(getWorld(), this);
        projectile.setItem(new ItemStack(Items.COBBLESTONE));
        projectile.setPosition(getX(), getBodyY(0.65), getZ());
        projectile.setVelocity(target.getX() - getX(),
                target.getBodyY(0.45) - getBodyY(0.65),
                target.getZ() - getZ(), 1.15f, 3.0f);
        getWorld().spawnEntity(projectile);
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        return super.tryAttack(target);
    }
}
