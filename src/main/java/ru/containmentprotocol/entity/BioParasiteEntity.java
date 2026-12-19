package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.SilverfishEntity;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;

/** Small parasite released by BIO-07. */
public class BioParasiteEntity extends SilverfishEntity {
    public BioParasiteEntity(EntityType<? extends SilverfishEntity> type, World world) {
        super(type, world);
        setCanPickUpLoot(false);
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
