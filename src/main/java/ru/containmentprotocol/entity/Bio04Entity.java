package ru.containmentprotocol.entity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;

/**
 * BIO-04 "Грузчик". Slowly patrols large rooms, investigates noise, smashes weak (wooden) doors and throws debris.
 * Starts a chase only after it actually sees somebody.
 */
public class Bio04Entity extends BioBase {
    public static final int PATROL = 0, INVESTIGATE = 1, CHASE = 2, THROW = 3, SMASH = 4;
    private Vec3d noise;
    private int noiseAge;
    private int throwCooldown = 60;
    private int smash;
    private int loseSight;

    public Bio04Entity(EntityType<? extends ZombieEntity> type, World world) { super(type, world); }

    private boolean sees(PlayerEntity p) {
        Vec3d to = p.getEyePos().subtract(getEyePos());
        double d = to.length();
        if (d > 26.0 || d < 0.01) return d < 0.01;
        if (getRotationVec(1f).dotProduct(to.normalize()) < 0.2) return false;
        return clearLine(getWorld(), getEyePos(), p.getEyePos(), this);
    }

    @Override
    protected void brain() {
        if (throwCooldown > 0) throwCooldown--;
        if (noiseAge > 0 && --noiseAge == 0) noise = null;

        PlayerEntity seen = null;
        for (PlayerEntity p : employees(26.0)) if (sees(p)) { seen = p; break; }
        if (seen == null) {
            for (PlayerEntity p : employees(30.0)) if (hears(p)) { noise = p.getPos(); noiseAge = 200; break; }
            Vec3d item = droppedItemNoise(20.0);
            if (item != null) { noise = item; noiseAge = 200; }
        }

        if (seen != null) {
            loseSight = 100;
        } else if (loseSight > 0) loseSight--;

        if (seen != null || (loseSight > 0 && bioState() == CHASE)) {
            PlayerEntity t = seen != null ? seen : nearestEmployee(26.0);
            if (t == null) { setBioState(PATROL); return; }
            double d = Math.sqrt(squaredDistanceTo(t));
            if (d > 5.0 && d < 15.0 && throwCooldown <= 0 && seen != null && random.nextInt(25) == 0) {
                setBioState(THROW);
                throwDebris(t);
                throwCooldown = 110 + random.nextInt(60);
                return;
            }
            setBioState(CHASE);
            goTo(t.getPos(), 1.5);
            meleeIfClose(t, 2.6, 24);
            breakDoorsAhead();
            return;
        }

        if (noise != null) {
            if (squaredDistanceTo(noise) < 3.0 * 3.0) { noise = null; getNavigation().stop(); return; }
            setBioState(INVESTIGATE);
            goTo(noise, 1.0);
            breakDoorsAhead();
            return;
        }

        setBioState(PATROL);
        smash = 0;
        if (getNavigation().isIdle() && age % 80 == 0) {
            BlockPos p = standableNear(getBlockPos(), 14, 10, 0);
            if (p != null) goTo(Vec3d.ofBottomCenter(p), 0.7);
        }
    }

    private void breakDoorsAhead() {
        if (age % 5 != 0) return;
        Vec3d f = getRotationVec(1f).multiply(1, 0, 1).normalize();
        for (int dy = 0; dy <= 1; dy++) {
            BlockPos p = BlockPos.ofFloored(getX() + f.x * 1.1, getY() + dy, getZ() + f.z * 1.1);
            BlockState s = getWorld().getBlockState(p);
            Block b = s.getBlock();
            if (isDoor(s) && b != Blocks.IRON_DOOR) {   // only weak (wooden) doors
                if (++smash >= 8) {
                    getWorld().breakBlock(p, false, this);
                    getWorld().playSound(null, p, SoundEvents.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, SoundCategory.HOSTILE, 1.0f, 0.7f);
                    smash = 0;
                } else {
                    setBioState(SMASH);
                    getNavigation().stop();
                    swingHand(net.minecraft.util.Hand.MAIN_HAND);
                    getWorld().playSound(null, p, SoundEvents.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, SoundCategory.HOSTILE, 0.8f, 0.6f);
                }
                return;
            }
        }
        smash = 0;
    }

    private void throwDebris(PlayerEntity target) {
        final BioBase self = this;
        SnowballEntity debris = new SnowballEntity(getWorld(), this) {
            @Override
            protected void onEntityHit(EntityHitResult hit) {
                if (hit.getEntity() == self || DownedPlayerAvoidance.shouldAvoid(self, hit.getEntity())) return;
                hit.getEntity().damage(getDamageSources().mobProjectile(this, self), 5.0f);
            }
        };
        debris.setItem(new ItemStack(Items.COBBLESTONE));
        Vec3d to = target.getEyePos().subtract(debris.getPos());
        debris.setVelocity(to.x, to.y + Math.sqrt(to.x * to.x + to.z * to.z) * 0.18, to.z, 1.3f, 3.0f);
        getWorld().spawnEntity(debris);
        swingHand(net.minecraft.util.Hand.MAIN_HAND);
        getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.HOSTILE, 1.0f, 0.5f);
    }
}
