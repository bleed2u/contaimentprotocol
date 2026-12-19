package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;
import ru.containmentprotocol.expedition.NoiseLureSystem;

public class Bio01Entity extends ZombieEntity {
    public Bio01Entity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
        this.setCanPickUpLoot(false);
    }

    @Override
    protected boolean burnsInDaylight() {
        return false;
    }

    @Override
    public void tick() {
        DownedPlayerAvoidance.tick(this);
        super.tick();
        DownedPlayerAvoidance.tick(this);
        NoiseLureSystem.redirect(this);
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        return super.tryAttack(target);
    }
}
