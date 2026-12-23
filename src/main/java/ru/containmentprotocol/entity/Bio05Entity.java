package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * BIO-05 "Пустой". Poses as a motionless human figure (three pose variants), copies a nearby player's movement,
 * repositions to rooms already visited when unobserved and lunges if approached.
 */
public class Bio05Entity extends BioBase {
    public static final int POSE = 0, COPY = 1, SHIFT = 2, LUNGE = 3;
    private boolean frozen;
    private int unwatchedTicks;

    public Bio05Entity(EntityType<? extends ZombieEntity> type, World world) { super(type, world); }

    @Override protected boolean holdsStill() { return frozen; }
    @Override protected boolean opensDoors() { return false; }

    @Override
    protected void brain() {
        PlayerEntity target = nearestEmployee(40.0);
        if (target == null) { frozen = true; setBioState(POSE); stopMoving(); return; }
        double d = Math.sqrt(squaredDistanceTo(target));
        boolean seen = watched(36.0);

        if (d <= 3.2 && (seen || bioState() == LUNGE)) {
            frozen = false;
            setBioState(LUNGE);
            goTo(target.getPos(), 1.7);
            meleeIfClose(target, 2.3, 16);
            return;
        }
        if (bioState() == LUNGE && d > 7.0) setBioState(POSE);

        if (seen) {
            unwatchedTicks = 0;
            frozen = true;
            if (d < 14.0 && d > 4.0) {
                // Imitate the watcher: same heading, shadow-like step.
                setBioState(COPY);
                setYaw(target.getYaw());
                setHeadYaw(target.getHeadYaw());
                setBodyYaw(target.getYaw());
                Vec3d v = target.getVelocity();
                if (v.horizontalLengthSquared() > 0.002) {
                    setVelocity(v.x * 0.8, getVelocity().y, v.z * 0.8);
                    velocityModified = true;
                } else stopMoving();
            } else {
                setBioState(POSE);
                stopMoving();
            }
            return;
        }

        frozen = false;
        setBioState(POSE);
        stopMoving();
        if (++unwatchedTicks >= 100 && random.nextInt(60) == 0) {
            unwatchedTicks = 0;
            if (relocateUnseen(target, false, true) || relocateRandom(target)) {
                setVariant(random.nextInt(3));
                setBioState(SHIFT);
            }
        }
    }

    private boolean relocateRandom(PlayerEntity target) {
        net.minecraft.util.math.BlockPos p = standableNear(target.getBlockPos(), 14, 12, 64.0);
        if (p == null || anyoneCouldSee(Vec3d.ofBottomCenter(p), 48.0)) return false;
        relocate(p);
        return true;
    }
}
