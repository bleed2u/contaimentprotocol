package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.mob.SilverfishEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;

/** Small parasite released by BIO-07. */
public class BioParasiteEntity extends SilverfishEntity {
    public BioParasiteEntity(EntityType<? extends SilverfishEntity> type, World world) {
        super(type, world);
        setCanPickUpLoot(false);
    }

    /** No block infesting / block breaking (silverfish goals removed): the parasite only hunts players. */
    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(3, new PounceAtTargetGoal(this, 0.4f));
        goalSelector.add(4, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.add(5, new WanderAroundFarGoal(this, 1.0));
        targetSelector.add(1, new RevengeGoal(this).setGroupRevenge());
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient) DownedPlayerAvoidance.tick(this);
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        return super.tryAttack(target);
    }
}
