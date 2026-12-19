package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;
import ru.containmentprotocol.expedition.NoiseLureSystem;

public class Bio01Entity extends ZombieEntity {
    public Bio01Entity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
        setCanPickUpLoot(false);
    }

    @Override
    protected boolean burnsInDaylight() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && isAlive()) {
            PlayerEntity watcher = getWorld().getPlayers().stream()
                    .filter(p -> p.isAlive() && !p.isSpectator() && !DownedPlayerAvoidance.shouldAvoid(this, p))
                    .filter(p -> p.squaredDistanceTo(this) <= 18.0 * 18.0 && p.canSee(this))
                    .findFirst().orElse(null);

            if (watcher != null) {
                // The Observer must remain perfectly still while any living employee watches it.
                setTarget(null);
                getNavigation().stop();
                setVelocity(0.0, getVelocity().y, 0.0);
                setSprinting(false);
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
