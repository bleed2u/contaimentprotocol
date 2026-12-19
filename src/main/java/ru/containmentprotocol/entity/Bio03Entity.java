package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;
import ru.containmentprotocol.expedition.NoiseLureSystem;

public class Bio03Entity extends ZombieEntity {
    private int soundMemory;

    public Bio03Entity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
        setCanPickUpLoot(false);
    }

    @Override
    protected boolean burnsInDaylight() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && isAlive() && age % 5 == 0) {
            PlayerEntity loudest = getWorld().getPlayers().stream()
                    .filter(p -> p.isAlive() && !p.isSpectator() && !DownedPlayerAvoidance.shouldAvoid(this, p))
                    .filter(p -> p.squaredDistanceTo(this) <= 18.0 * 18.0)
                    .filter(p -> {
                        double distance = p.squaredDistanceTo(this);
                        boolean moving = p.getVelocity().horizontalLengthSquared() > 0.0025;
                        return p.isSneaking() ? distance <= 3.0 * 3.0 : moving || distance <= 4.0 * 4.0;
                    })
                    .min((a, b) -> Double.compare(squaredDistanceTo(a), squaredDistanceTo(b)))
                    .orElse(null);

            if (loudest != null) {
                setTarget(loudest);
                soundMemory = 40;
            } else if (soundMemory > 0) {
                soundMemory -= 5;
            } else {
                setTarget(null);
            }
        }
        DownedPlayerAvoidance.tick(this);
        NoiseLureSystem.redirect(this);
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        return super.tryAttack(target);
    }
}
