package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.FlashlightSystem;

/**
 * BIO-07 "Инкубатор". Large and stationary; reacts to approach, light and noise by releasing parasites. May cling to
 * a ceiling (variant 1).
 */
public class Bio07Entity extends BioBase {
    public static final int DORMANT = 0, ALERT = 1, SPAWNING = 2;
    private int releaseCooldown = 100;
    private boolean placed;

    public Bio07Entity(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        setAiDisabled(true);
    }

    public boolean onCeiling() { return variant() == 1; }

    @Override protected boolean lureable() { return false; }
    @Override protected boolean opensDoors() { return false; }
    @Override public boolean isPushable() { return false; }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("CpVariant", variant());
        nbt.putBoolean("CpPlaced", placed);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setVariant(nbt.getInt("CpVariant"));
        placed = nbt.getBoolean("CpPlaced");
        if (onCeiling()) setNoGravity(true);
    }

    private void placeOnce(ServerWorld w) {
        placed = true;
        if (random.nextInt(3) != 0) return;
        // Look for a ceiling within reach above the spawn point.
        for (int dy = 3; dy <= 7; dy++) {
            BlockPos c = getBlockPos().up(dy);
            if (w.getBlockState(c).isSolidBlock(w, c)) {
                setVariant(1);
                setNoGravity(true);
                refreshPositionAndAngles(getX(), c.getY() - getHeight(), getZ(), getYaw(), 0f);
                return;
            }
            if (!w.getBlockState(c).isAir()) return;
        }
    }

    @Override
    protected void brain() {
        ServerWorld w = (ServerWorld) getWorld();
        setAiDisabled(true);
        getNavigation().stop();
        setVelocity(0.0, 0.0, 0.0);
        if (!placed) placeOnce(w);

        if (releaseCooldown > 0) releaseCooldown--;
        PlayerEntity trigger = null;
        for (PlayerEntity p : employees(24.0)) {
            double d = Math.sqrt(squaredDistanceTo(p));
            boolean near = d <= 10.0;
            boolean noise = hears(p) && d <= noiseRadius(p) * 0.8;
            boolean light = FlashlightSystem.isOn(p.getMainHandStack()) && d <= 18.0 && isLookingAt(p, getPos().add(0, getHeight() / 2, 0), 18.0);
            if (near || noise || light) { trigger = p; break; }
        }
        if (trigger == null) { setBioState(DORMANT); return; }
        setBioState(releaseCooldown <= 0 ? SPAWNING : ALERT);
        look(trigger.getEyePos());
        if (releaseCooldown > 0) return;

        long nearby = w.getEntitiesByClass(BioParasiteEntity.class, getBoundingBox().expand(18.0), e -> e.isAlive()).size();
        if (nearby < 2) release(w, trigger);
        releaseCooldown = 300 + random.nextInt(200);
    }

    private void release(ServerWorld w, PlayerEntity target) {
        BlockPos base = getBlockPos();
        if (onCeiling()) {
            // find the floor beneath the ceiling pod
            for (int dy = 0; dy < 10; dy++) {
                if (w.getBlockState(base.down(dy + 1)).isSolidBlock(w, base.down(dy + 1))) { base = base.down(dy); break; }
            }
        }
        for (int i = 0; i < 12; i++) {
            BlockPos pos = base.add(random.nextBetween(-2, 2), 0, random.nextBetween(-2, 2));
            if (!w.getBlockState(pos.down()).isSolidBlock(w, pos.down()) || !w.getBlockState(pos).isAir() || !w.getBlockState(pos.up()).isAir()) continue;
            BioParasiteEntity parasite = ModEntities.BIO_PARASITE.create(w);
            if (parasite == null) return;
            parasite.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360f, 0f);
            w.spawnEntity(parasite);
            parasite.setTarget(target);
            w.playSound(null, getBlockPos(), SoundEvents.ENTITY_SILVERFISH_HURT, SoundCategory.HOSTILE, 0.8f, 0.65f);
            return;
        }
    }
}
