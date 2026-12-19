package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import ru.containmentprotocol.item.ModItems;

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
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!getWorld().isClient && !this.isRemoved()) {
            int roll = random.nextInt(100);
            if (roll < 45) dropStack(new ItemStack(ModItems.SAMPLE_TISSUE, 1 + random.nextInt(2)));
            else if (roll < 75) dropStack(new ItemStack(ModItems.SAMPLE_BLOOD));
            else if (roll < 92) dropStack(new ItemStack(ModItems.SAMPLE_PARASITE));
            else dropStack(new ItemStack(ModItems.SAMPLE_INFECTED_CORE));
        }
    }
}