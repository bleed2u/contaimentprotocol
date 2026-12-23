package ru.containmentprotocol.client.model;

import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;

/** Entity model layers for all CONTAINMENT PROTOCOL organisms. */
public final class ModelLayers {
    public static final EntityModelLayer BIO_01 = layer("bio_01");
    public static final EntityModelLayer BIO_02 = layer("bio_02");
    public static final EntityModelLayer BIO_03 = layer("bio_03");
    public static final EntityModelLayer BIO_04 = layer("bio_04");
    public static final EntityModelLayer BIO_05 = layer("bio_05");
    public static final EntityModelLayer BIO_07 = layer("bio_07");
    public static final EntityModelLayer BIO_08 = layer("bio_08");
    public static final EntityModelLayer BIO_09 = layer("bio_09");
    public static final EntityModelLayer MASK = layer("protective_mask");
    public static final EntityModelLayer PARASITE = layer("bio_parasite");
    public static final EntityModelLayer UNIFORM = layer("uniform");
    public static final EntityModelLayer UNIFORM_SLIM = layer("uniform_slim");
    public static final EntityModelLayer BAG = layer("eidos_bag");

    private ModelLayers() {}

    private static EntityModelLayer layer(String id) {
        return new EntityModelLayer(new Identifier(ContainmentProtocol.MOD_ID, id), "main");
    }
}
