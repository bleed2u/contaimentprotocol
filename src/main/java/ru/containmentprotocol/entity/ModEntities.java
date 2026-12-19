package ru.containmentprotocol.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;

public final class ModEntities {
    public static final EntityType<Bio01Entity> BIO_01 = Registry.register(
            Registries.ENTITY_TYPE, new Identifier(ContainmentProtocol.MOD_ID, "bio_01"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio01Entity::new)
                    .dimensions(EntityDimensions.fixed(0.7f, 2.0f))
                    .trackRangeBlocks(8).trackedUpdateRate(3).build()
    );

    public static final EntityType<Bio02Entity> BIO_02 = Registry.register(
            Registries.ENTITY_TYPE, new Identifier(ContainmentProtocol.MOD_ID, "bio_02"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio02Entity::new)
                    .dimensions(EntityDimensions.fixed(0.7f, 2.0f))
                    .trackRangeBlocks(8).trackedUpdateRate(3).build()
    );

    public static final EntityType<Bio03Entity> BIO_03 = Registry.register(
            Registries.ENTITY_TYPE, new Identifier(ContainmentProtocol.MOD_ID, "bio_03"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio03Entity::new)
                    .dimensions(EntityDimensions.fixed(0.9f, 2.2f))
                    .trackRangeBlocks(8).trackedUpdateRate(3).build()
    );

    private ModEntities() {}

    public static void register() {
        FabricDefaultAttributeRegistry.register(BIO_01,
                HostileEntity.createHostileAttributes()
                        .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                        .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
                        .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3.0)
                        .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 28.0));

        FabricDefaultAttributeRegistry.register(BIO_02,
                HostileEntity.createHostileAttributes()
                        .add(EntityAttributes.GENERIC_MAX_HEALTH, 32.0)
                        .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.30)
                        .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
                        .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0));

        FabricDefaultAttributeRegistry.register(BIO_03,
                HostileEntity.createHostileAttributes()
                        .add(EntityAttributes.GENERIC_MAX_HEALTH, 55.0)
                        .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22)
                        .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 9.0)
                        .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 36.0));

        ContainmentProtocol.LOGGER.info("Registered BIO-01, BIO-02 and BIO-03 threat types.");
    }
}
