package ru.containmentprotocol.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;
import ru.containmentprotocol.expedition.NoiseLureSystem;
import ru.containmentprotocol.expedition.VisitMemory;

import java.util.ArrayList;
import java.util.List;

/**
 * Common base of BIO-01..08. The vanilla zombie goal set (which simply runs at the nearest player) is removed;
 * every organism runs its own state machine in {@link #brain()}. The state is synchronised to clients so that models
 * can play matching animations.
 */
public abstract class BioBase extends ZombieEntity {
    protected static final TrackedData<Integer> STATE = DataTracker.registerData(BioBase.class, TrackedDataHandlerRegistry.INTEGER);
    protected static final TrackedData<Integer> VARIANT = DataTracker.registerData(BioBase.class, TrackedDataHandlerRegistry.INTEGER);

    protected int stateTicks;
    private Vec3d alertPos;
    private int alertTicks;
    protected int attackCooldown;
    private Vec3d stuckPos = Vec3d.ZERO;
    private int stuckTicks;

    protected BioBase(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        setCanPickUpLoot(false);
        setPersistent();
        if (getNavigation() instanceof MobNavigation nav) nav.setCanPathThroughDoors(true);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(STATE, 0);
        dataTracker.startTracking(VARIANT, 0);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(9, new LookAroundGoal(this));
    }

    protected boolean opensDoors() { return true; }
    protected boolean lureable() { return true; }
    /** True while the organism must stay motionless (watched Observer / Hollow): noise lures are ignored. */
    protected boolean holdsStill() { return false; }

    @Override
    protected boolean burnsInDaylight() { return false; }

    // ------------------------------------------------------------------ state
    public int bioState() { return dataTracker.get(STATE); }
    public int variant() { return dataTracker.get(VARIANT); }
    protected void setVariant(int v) { dataTracker.set(VARIANT, v); }

    protected void setBioState(int s) {
        if (dataTracker.get(STATE) == s) return;
        dataTracker.set(STATE, s);
        stateTicks = 0;
        onStateChanged(s);
    }

    /** External lure (e.g. an unpacked infected core): head towards the position for a few seconds. */
    public void alertTo(Vec3d pos) { alertPos = pos; alertTicks = 200; }

    protected void onStateChanged(int newState) {}

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || !isAlive() || !(getWorld() instanceof ServerWorld)) return;
        stateTicks++;
        if (attackCooldown > 0) attackCooldown--;
        DownedPlayerAvoidance.tick(this);
        brain();
        if (lureable() && !holdsStill()) {
            NoiseLureSystem.redirect(this);
            if (alertTicks > 0) {
                alertTicks--;
                if (alertPos != null && squaredDistanceTo(alertPos) > 9.0 && bioState() != 2 && !(this instanceof Bio03Entity)) goTo(alertPos, 1.1);
            }
        }
        detectStuck();
        if (opensDoors() && age % 5 == 0 && !getNavigation().isIdle()) openDoorAhead();
    }

    /** Opens an ordinary closed door right in front of the organism (iron doors stay shut). */
    private void openDoorAhead() {
        Vec3d f = getRotationVec(1f).multiply(1, 0, 1);
        if (f.lengthSquared() < 0.01) return;
        f = f.normalize();
        for (int dy = 0; dy <= 1; dy++) {
            BlockPos p = BlockPos.ofFloored(getX() + f.x * 0.9, getY() + dy, getZ() + f.z * 0.9);
            BlockState s = getWorld().getBlockState(p);
            if (s.getBlock() instanceof DoorBlock && s.getBlock() != net.minecraft.block.Blocks.IRON_DOOR
                    && s.contains(DoorBlock.OPEN) && !s.get(DoorBlock.OPEN)) {
                getWorld().setBlockState(p, s.with(DoorBlock.OPEN, true), 10);
                getWorld().playSound(null, p, net.minecraft.sound.SoundEvents.BLOCK_WOODEN_DOOR_OPEN, net.minecraft.sound.SoundCategory.HOSTILE, 0.8f, 0.9f);
                return;
            }
        }
    }

    /** The organism's decision logic. Runs on the server every tick. */
    protected abstract void brain();

    // ------------------------------------------------------------------ players, sight, sound
    protected List<PlayerEntity> employees(double range) {
        List<PlayerEntity> out = new ArrayList<>();
        for (PlayerEntity p : getWorld().getPlayers()) {
            if (!p.isAlive() || p.isSpectator() || DownedPlayerAvoidance.shouldAvoid(this, p)) continue;
            if (p.squaredDistanceTo(this) <= range * range) out.add(p);
        }
        return out;
    }

    protected PlayerEntity nearestEmployee(double range) {
        PlayerEntity best = null;
        double bd = Double.MAX_VALUE;
        for (PlayerEntity p : employees(range)) {
            double d = p.squaredDistanceTo(this);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    /** True when the player is looking towards {@code target} (about 100 degrees field of view) with a clear line. */
    public static boolean isLookingAt(PlayerEntity p, Vec3d target, double maxDist) {
        Vec3d eye = p.getEyePos();
        Vec3d to = target.subtract(eye);
        double dist = to.length();
        if (dist > maxDist || dist < 0.001) return dist < 0.001;
        if (p.getRotationVec(1.0f).dotProduct(to.normalize()) < 0.5) return false;
        return clearLine(p.getWorld(), eye, target, p);
    }

    public static boolean clearLine(World world, Vec3d from, Vec3d to, Entity ctx) {
        return world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, ctx)).getType() == HitResult.Type.MISS;
    }

    /** Is any live employee within range looking at this organism? */
    protected boolean watched(double range) {
        Vec3d mid = getPos().add(0, getHeight() * 0.7, 0);
        for (PlayerEntity p : employees(range)) if (isLookingAt(p, mid, range)) return true;
        return false;
    }

    /** Could any employee see this position right now (used before relocating)? */
    protected boolean anyoneCouldSee(Vec3d pos, double range) {
        for (PlayerEntity p : getWorld().getPlayers()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            if (isLookingAt(p, pos.add(0, 1.0, 0), range)) return true;
        }
        return false;
    }

    /** Radius (blocks) at which the player can currently be heard. */
    public static double noiseRadius(PlayerEntity p) {
        double speed = p.getVelocity().horizontalLengthSquared();
        boolean moving = speed > 0.0016;
        double r = 0;
        if (moving) r = p.isSneaking() ? 3.0 : (p.isSprinting() ? 20.0 : 11.0);
        if (p.hurtTime > 0) r = Math.max(r, 16.0);
        if (!p.isOnGround() && p.getVelocity().y > 0.1) r = Math.max(r, 8.0);   // jump
        if (p.handSwinging) r = Math.max(r, 7.0);
        return r;
    }

    protected boolean hears(PlayerEntity p) {
        double r = noiseRadius(p);
        return r > 0 && p.squaredDistanceTo(this) <= r * r;
    }

    /** Freshly dropped items make noise too (BIO-03 / BIO-04). */
    protected Vec3d droppedItemNoise(double range) {
        for (ItemEntity item : getWorld().getEntitiesByClass(ItemEntity.class, getBoundingBox().expand(range), i -> i.getItemAge() < 30)) {
            if (!item.isOnGround()) continue;
            return item.getPos();
        }
        return null;
    }

    // ------------------------------------------------------------------ movement helpers
    protected void goTo(Vec3d pos, double speed) {
        if (age % 4 == 0 || getNavigation().isIdle()) getNavigation().startMovingTo(pos.x, pos.y, pos.z, speed);
    }

    protected void stopMoving() {
        getNavigation().stop();
        setVelocity(0.0, getVelocity().y, 0.0);
    }

    protected void look(Vec3d pos) { getLookControl().lookAt(pos.x, pos.y, pos.z); }

    protected boolean meleeIfClose(Entity target, double range, int cooldown) {
        if (target == null || DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        if (squaredDistanceTo(target) > range * range || attackCooldown > 0) return false;
        look(target.getEyePos());
        swingHand(net.minecraft.util.Hand.MAIN_HAND);
        boolean hit = tryAttack(target);
        attackCooldown = cooldown;
        return hit;
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        return super.tryAttack(target);
    }

    /** Nearest standable spot (solid floor, two air blocks) around {@code centre}. */
    protected BlockPos standableNear(BlockPos centre, int radius, int tries, double minFromPlayersSq) {
        ServerWorld w = (ServerWorld) getWorld();
        for (int i = 0; i < tries; i++) {
            BlockPos c = centre.add(w.random.nextBetween(-radius, radius), w.random.nextBetween(-2, 2), w.random.nextBetween(-radius, radius));
            if (!standable(w, c)) continue;
            boolean tooClose = false;
            for (PlayerEntity p : w.getPlayers()) if (!p.isSpectator() && p.getBlockPos().getSquaredDistance(c) < minFromPlayersSq) { tooClose = true; break; }
            if (!tooClose) return c;
        }
        return null;
    }

    protected static boolean standable(ServerWorld w, BlockPos c) {
        BlockPos floor = c.down();
        return w.getBlockState(floor).isSolidBlock(w, floor) && w.getBlockState(c).isAir() && w.getBlockState(c.up()).isAir();
    }

    protected void relocate(BlockPos pos) {
        refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, getYaw(), 0f);
        getNavigation().stop();
        setVelocity(Vec3d.ZERO);
    }

    protected boolean isDoor(BlockState s) { return s.getBlock() instanceof DoorBlock; }

    /** Prevents getting stuck in blocks / doors: jump, then give the state machine a chance to re-plan. */
    private void detectStuck() {
        if (age % 10 != 0) return;
        if (!getNavigation().isIdle() && getPos().squaredDistanceTo(stuckPos) < 0.04) stuckTicks += 10; else stuckTicks = 0;
        stuckPos = getPos();
        if (stuckTicks >= 30 && isOnGround()) getJumpControl().setActive();
        if (stuckTicks >= 80) { getNavigation().stop(); stuckTicks = 0; onStuck(); }
    }

    protected void onStuck() {}

    /**
     * Teleports the organism to a spot nobody can see: behind glass near the target, or into a room the target
     * visited before. Returns true when it actually moved.
     */
    protected boolean relocateUnseen(PlayerEntity target, boolean glass, boolean visited) {
        if (!(getWorld() instanceof ServerWorld w) || target == null) return false;
        BlockPos dest = null;
        if (glass && w.random.nextInt(3) != 0) dest = findBehindGlass(w, target);
        if (dest == null && visited) {
            BlockPos memo = VisitMemory.pick(w, target, 9.0, 40.0);
            if (memo != null) dest = standableNear(memo, 3, 12, 0);
        }
        if (dest == null) return false;
        if (anyoneCouldSee(Vec3d.ofBottomCenter(dest), 48.0)) return false;
        for (PlayerEntity p : w.getPlayers()) if (!p.isSpectator() && p.getBlockPos().getSquaredDistance(dest) < 36.0) return false;
        relocate(dest);
        return true;
    }

    private BlockPos findBehindGlass(ServerWorld w, PlayerEntity target) {
        BlockPos o = target.getBlockPos();
        for (int i = 0; i < 40; i++) {
            BlockPos g = o.add(w.random.nextBetween(-10, 10), w.random.nextBetween(-1, 3), w.random.nextBetween(-10, 10));
            net.minecraft.block.Block b = w.getBlockState(g).getBlock();
            if (!(b instanceof net.minecraft.block.AbstractGlassBlock) && !(b instanceof net.minecraft.block.PaneBlock)) continue;
            double dg = g.getSquaredDistance(target.getPos());
            if (dg < 9.0) continue;
            for (net.minecraft.util.math.Direction d : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                BlockPos c = g.offset(d);
                if (c.getSquaredDistance(target.getPos()) > dg && standable(w, c)) return c;
            }
        }
        return null;
    }

}
