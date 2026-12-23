package ru.containmentprotocol.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import ru.containmentprotocol.block.ModBlocks;

/**
 * BIO-08 "Носитель". A former employee that imitates staff: loiters near terminals and doors, tries door handles,
 * then either strikes suddenly or flees. A motion-detector scan exposes it (it drops the act and glows).
 */
public class Bio08Entity extends BioBase {
    public static final int STAFF = 0, DOORS = 1, STRIKE = 2, FLEE = 3, EXPOSED = 4;
    private int revealTicks;
    private int fleeTicks;
    private int decide = 80;
    private int doorTimer;

    public Bio08Entity(EntityType<? extends ZombieEntity> type, World world) { super(type, world); }

    /** Called by the motion detector: the act is broken for a few seconds. */
    public void reveal(int ticks) {
        revealTicks = ticks;
        addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.GLOWING, ticks, 0, false, false));
    }

    @Override
    protected void brain() {
        if (revealTicks > 0) revealTicks--;
        if (fleeTicks > 0) fleeTicks--;
        if (decide > 0) decide--;
        PlayerEntity near = nearestEmployee(16.0);

        if (revealTicks > 0 && near != null) {
            // Exposed by a scan: the Carrier stops pretending and attacks (or runs if hurt).
            if (getHealth() <= getMaxHealth() * 0.35f) { runFrom(near); return; }
            setBioState(STRIKE);
            goTo(near.getPos(), 1.35);
            meleeIfClose(near, 2.3, 20);
            return;
        }
        if (fleeTicks > 0 && near != null) { runFrom(near); return; }

        if (near == null) { act(); return; }
        double d = Math.sqrt(squaredDistanceTo(near));

        if (bioState() == STRIKE) {
            goTo(near.getPos(), 1.3);
            meleeIfClose(near, 2.3, 20);
            if (getHealth() <= getMaxHealth() * 0.35f) fleeTicks = 140;
            if (d > 14.0) setBioState(STAFF);
            return;
        }
        // Close inspection breaks the disguise: a sudden strike, or a nervous retreat.
        if (d <= 3.5 && decide <= 0) {
            decide = 100;
            if (random.nextInt(3) == 0) fleeTicks = 100; else setBioState(STRIKE);
            return;
        }
        if (d <= 3.5) { look(near.getEyePos()); getNavigation().stop(); setBioState(STAFF); return; }
        act();
    }

    /** The staff impersonation: stand by a terminal, wander to a door and try its handle. */
    private void act() {
        BlockPos terminal = find(true, 12);
        BlockPos door = find(false, 10);
        if (door != null && (terminal == null || random.nextInt(400) == 0 || doorTimer > 0)) {
            setBioState(DOORS);
            Vec3d dv = Vec3d.ofBottomCenter(door);
            if (getPos().squaredDistanceTo(dv) > 3.0) { goTo(dv, 0.7); return; }
            getNavigation().stop();
            if (++doorTimer % 30 == 0) toggle(door);
            if (doorTimer > 120) doorTimer = 0;
            return;
        }
        setBioState(STAFF);
        if (terminal != null) {
            Vec3d tv = Vec3d.ofBottomCenter(terminal);
            if (getPos().squaredDistanceTo(tv) > 4.0) goTo(tv, 0.6); else { getNavigation().stop(); look(tv.add(0, 1.2, 0)); }
        }
    }

    private void runFrom(PlayerEntity p) {
        setBioState(FLEE);
        Vec3d away = getPos().subtract(p.getPos()).multiply(1, 0, 1);
        if (away.lengthSquared() < 0.01) away = new Vec3d(1, 0, 0);
        goTo(getPos().add(away.normalize().multiply(10)), 1.4);
    }

    private void toggle(BlockPos pos) {
        BlockState s = getWorld().getBlockState(pos);
        if (s.getBlock() instanceof DoorBlock && s.contains(DoorBlock.OPEN) && s.getBlock() != net.minecraft.block.Blocks.IRON_DOOR) {
            boolean open = s.get(DoorBlock.OPEN);
            getWorld().setBlockState(pos, s.with(DoorBlock.OPEN, !open), 10);
            getWorld().playSound(null, pos, open ? SoundEvents.BLOCK_WOODEN_DOOR_CLOSE : SoundEvents.BLOCK_WOODEN_DOOR_OPEN, SoundCategory.BLOCKS, 1f, 1f);
        }
    }

    private BlockPos find(boolean terminal, int r) {
        BlockPos o = getBlockPos();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 2, r))) {
            BlockState s = getWorld().getBlockState(p);
            boolean match = terminal ? s.isOf(ModBlocks.FACILITY_TERMINAL) : (s.getBlock() instanceof DoorBlock && s.get(DoorBlock.HALF) == net.minecraft.block.enums.DoubleBlockHalf.LOWER);
            if (!match) continue;
            double d = p.getSquaredDistance(o);
            if (d < bd) { bd = d; best = p.toImmutable(); }
        }
        return best;
    }
}
