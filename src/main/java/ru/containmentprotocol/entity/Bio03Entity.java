package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.NoiseLureSystem;

public class Bio03Entity extends ZombieEntity {
    public Bio03Entity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
        setCanPickUpLoot(false);
    }

    @Override
    protected boolean burnsInDaylight() {
        return false;
    }
    @Override
    public void tick() {
        super.tick();
        NoiseLureSystem.redirect(this);
    }
}
