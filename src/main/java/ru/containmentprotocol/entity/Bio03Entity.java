package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * BIO-03 "Слепой". Has no sight: it reacts only to footsteps and dropped items. Crouching or standing still hides
 * the player. Climbs walls while pursuing a sound and guards doors afterwards.
 */
public class Bio03Entity extends BioBase {
    public static final int WANDER = 0, SEARCH = 1, STRIKE = 2, GUARD = 3;
    private Vec3d noise;
    private int noiseAge;
    private int guardTicks;
    private BlockPos door;

    public Bio03Entity(EntityType<? extends ZombieEntity> type, World world) { super(type, world); }

    @Override
    public boolean isClimbing() {
        return horizontalCollision && (bioState() == SEARCH || bioState() == STRIKE);
    }

    @Override
    protected void brain() {
        if (noiseAge > 0 && --noiseAge == 0) noise = null;

        // Hearing: the loudest audible player, or a freshly dropped item.
        PlayerEntity loud = null;
        double best = 0;
        for (PlayerEntity p : employees(40.0)) {
            if (!hears(p)) continue;
            double score = noiseRadius(p) - Math.sqrt(squaredDistanceTo(p));
            if (loud == null || score > best) { best = score; loud = p; }
        }
        if (loud != null) { noise = loud.getPos(); noiseAge = 160; }
        else {
            Vec3d item = droppedItemNoise(18.0);
            if (item != null) { noise = item; noiseAge = 160; }
        }

        // Touch: anyone standing right next to it is felt even when crouching.
        PlayerEntity touched = nearestEmployee(1.6);
        if (touched != null) {
            setBioState(STRIKE);
            meleeIfClose(touched, 2.0, 16);
            return;
        }

        if (noise != null) {
            if (squaredDistanceTo(noise) <= 2.5 * 2.5) {
                // Reached the source: listen.
                getNavigation().stop();
                door = null;
                guardTicks = 120;
                setBioState(GUARD);
                if (loud != null && squaredDistanceTo(loud) <= 3.0 * 3.0) { setBioState(STRIKE); meleeIfClose(loud, 2.2, 16); }
            } else {
                setBioState(SEARCH);
                goTo(noise, 1.35);
            }
            return;
        }

        if (guardTicks > 0) {
            guardTicks--;
            setBioState(GUARD);
            if (door == null) door = nearestDoor(10);
            if (door != null && getPos().squaredDistanceTo(Vec3d.ofBottomCenter(door)) > 6.0) goTo(Vec3d.ofBottomCenter(door), 0.8);
            else getNavigation().stop();
            return;
        }
        setBioState(WANDER);
        if (age % 160 == 0 && getNavigation().isIdle()) {
            BlockPos p = standableNear(getBlockPos(), 8, 8, 0);
            if (p != null) goTo(Vec3d.ofBottomCenter(p), 0.6);
        }
    }

    private BlockPos nearestDoor(int r) {
        BlockPos o = getBlockPos();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.iterate(o.add(-r, -1, -r), o.add(r, 2, r))) {
            if (!isDoor(getWorld().getBlockState(p))) continue;
            double d = p.getSquaredDistance(o);
            if (d < bd) { bd = d; best = p.toImmutable(); }
        }
        return best;
    }
}
