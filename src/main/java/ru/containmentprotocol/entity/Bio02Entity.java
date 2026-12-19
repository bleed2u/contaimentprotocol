package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.world.World;

public class Bio02Entity extends ZombieEntity {
    public Bio02Entity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
        setCanPickUpLoot(false);
    }

    @Override
    protected boolean burnsInDaylight() {
        return false;
    }
}
