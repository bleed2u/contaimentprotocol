package ru.containmentprotocol.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;

public final class ModEntities {
    public static final EntityType<Bio01Entity> BIO_01 = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(ContainmentProtocol.MOD_ID, "bio_01"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio01Entity::new)
                    .dimensions(EntityDimensions.fixed(0.7f, 2.0f))
                    .trackRangeBlocks(8)
                    .trackedUpdateRate(3)
                    .build()
    );

    private ModEntities() {}

    public static void register() {
        FabricDefaultAttributeRegistry.register(BIO_01,
                HostileEntity.createHostileAttributes()
                        .add(EntityAttributes.GENERIC_MAX_HEALTH, 28.0)
                        .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.29)
                        .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                        .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0));
        ContainmentProtocol.LOGGER.info("Registered BIO-01: Containment Stalker.");
    }
}
