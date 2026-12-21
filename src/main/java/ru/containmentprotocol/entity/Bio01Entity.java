package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

/**
 * BIO-01 "Наблюдатель". Motionless while any living employee watches it. Out of sight it moves in unnatural jerks,
 * can reappear behind glass or in rooms the team already visited, and kills at close range.
 */
public class Bio01Entity extends BioBase {
    public static final int STALK = 0, FROZEN = 1, BURST = 2, STRIKE = 3;
    private boolean frozen;
    private int relocateCooldown = 300;

    public Bio01Entity(EntityType<? extends ZombieEntity> type, World world) { super(type, world); }

    @Override protected boolean holdsStill() { return frozen; }

    @Override
    protected void brain() {
        PlayerEntity target = nearestEmployee(44.0);
        frozen = target != null && watched(36.0);
        if (frozen) {
            setBioState(FROZEN);
            stopMoving();
            setSprinting(false);
            return;
        }
        if (target == null) { setBioState(STALK); getNavigation().stop(); return; }

        if (relocateCooldown > 0) relocateCooldown--;
        if (relocateCooldown <= 0 && squaredDistanceTo(target) > 14.0 * 14.0) {
            relocateCooldown = 360 + random.nextInt(360);
            if (relocateUnseen(target, true, true)) return;
        }

        double d2 = squaredDistanceTo(target);
        if (d2 <= 2.6 * 2.6) {
            setBioState(STRIKE);
            meleeIfClose(target, 2.6, 18);
            return;
        }
        // Unnatural gait: short bursts of fast movement separated by dead stops.
        int phase = (age + getId() * 7) % 16;
        if (phase < 6) {
            setBioState(BURST);
            goTo(target.getPos(), 1.9);
        } else {
            setBioState(STALK);
            stopMoving();
            look(target.getEyePos());
        }
    }
}
