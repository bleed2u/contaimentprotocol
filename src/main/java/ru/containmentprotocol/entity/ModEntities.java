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
    public static final EntityType<Bio01Entity> BIO_01 = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(ContainmentProtocol.MOD_ID, "bio_01"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio01Entity::new)
                    .dimensions(EntityDimensions.fixed(0.7f, 2.0f)).trackRangeBlocks(8).trackedUpdateRate(3).build());
    public static final EntityType<Bio02Entity> BIO_02 = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(ContainmentProtocol.MOD_ID, "bio_02"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio02Entity::new)
                    .dimensions(EntityDimensions.fixed(0.7f, 2.0f)).trackRangeBlocks(8).trackedUpdateRate(3).build());
    public static final EntityType<Bio03Entity> BIO_03 = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(ContainmentProtocol.MOD_ID, "bio_03"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio03Entity::new)
                    .dimensions(EntityDimensions.fixed(0.9f, 2.2f)).trackRangeBlocks(8).trackedUpdateRate(3).build());
    public static final EntityType<Bio04Entity> BIO_04 = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(ContainmentProtocol.MOD_ID, "bio_04"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio04Entity::new)
                    .dimensions(EntityDimensions.fixed(1.15f, 2.35f)).trackRangeBlocks(8).trackedUpdateRate(3).build());
    public static final EntityType<Bio05Entity> BIO_05 = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(ContainmentProtocol.MOD_ID, "bio_05"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, Bio05Entity::new)
                    .dimensions(EntityDimensions.fixed(0.7f, 2.0f)).trackRangeBlocks(8).trackedUpdateRate(3).build());

    private ModEntities() {}

    public static void register() {
        registerAttributes(BIO_01, 20.0, 0.25, 3.0, 28.0);
        registerAttributes(BIO_02, 32.0, 0.30, 5.0, 32.0);
        registerAttributes(BIO_03, 55.0, 0.22, 9.0, 36.0);
        registerAttributes(BIO_04, 70.0, 0.17, 11.0, 30.0);
        registerAttributes(BIO_05, 26.0, 0.28, 7.0, 28.0);
        ContainmentProtocol.LOGGER.info("Registered BIO-01 through BIO-05 threat types.");
    }

    private static void registerAttributes(EntityType<? extends HostileEntity> type,
                                           double health, double speed, double damage, double range) {
        FabricDefaultAttributeRegistry.register(type, HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, range));
    }
}
