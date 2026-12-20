package ru.containmentprotocol.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SilverfishEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;

public final class ModEntities {
    public static final EntityType<Bio01Entity> BIO_01 = register("bio_01", Bio01Entity::new, 0.7f, 2.4f);
    public static final EntityType<Bio02Entity> BIO_02 = register("bio_02", Bio02Entity::new, 0.7f, 2.0f);
    public static final EntityType<Bio03Entity> BIO_03 = register("bio_03", Bio03Entity::new, 0.95f, 1.3f);
    public static final EntityType<Bio04Entity> BIO_04 = register("bio_04", Bio04Entity::new, 1.15f, 2.35f);
    public static final EntityType<Bio05Entity> BIO_05 = register("bio_05", Bio05Entity::new, 0.7f, 2.0f);
    public static final EntityType<Bio07Entity> BIO_07 = register("bio_07", Bio07Entity::new, 2.0f, 2.8f);
    public static final EntityType<Bio09Entity> BIO_09 = register("bio_09", Bio09Entity::new, 3.6f, 4.6f);
    public static final EntityType<Bio08Entity> BIO_08 = register("bio_08", Bio08Entity::new, 0.7f, 2.0f);
    public static final EntityType<BioParasiteEntity> BIO_PARASITE = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(ContainmentProtocol.MOD_ID, "bio_parasite"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, BioParasiteEntity::new)
                    .dimensions(EntityDimensions.fixed(0.45f, 0.35f)).trackRangeBlocks(8).trackedUpdateRate(2).build());

    private ModEntities() {}

    private static <T extends HostileEntity> EntityType<T> register(String id,
            EntityType.EntityFactory<T> factory,
            float width, float height) {
        return Registry.register(Registries.ENTITY_TYPE, new Identifier(ContainmentProtocol.MOD_ID, id),
                FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, factory)
                        .dimensions(EntityDimensions.fixed(width, height))
                        .trackRangeBlocks(8).trackedUpdateRate(3).build());
    }

    public static void register() {
        registerAttributes(BIO_01, 20.0, 0.25, 3.0, 28.0);
        registerAttributes(BIO_02, 32.0, 0.30, 5.0, 32.0);
        registerAttributes(BIO_03, 55.0, 0.22, 9.0, 36.0);
        registerAttributes(BIO_04, 70.0, 0.17, 11.0, 30.0);
        registerAttributes(BIO_05, 26.0, 0.28, 7.0, 28.0);
        registerAttributes(BIO_07, 160.0, 0.0, 0.0, 16.0);
        registerAttributes(BIO_08, 38.0, 0.27, 6.0, 28.0);
        FabricDefaultAttributeRegistry.register(BIO_09, HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 400.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 7.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0));
        FabricDefaultAttributeRegistry.register(BIO_PARASITE, SilverfishEntity.createSilverfishAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 8.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 18.0));
        ContainmentProtocol.LOGGER.info("Registered BIO-01 through BIO-09 and BIO parasite.");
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
