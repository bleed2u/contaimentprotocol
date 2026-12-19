package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.SilverfishEntityModel;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.BioParasiteEntity;

public class BioParasiteRenderer extends MobEntityRenderer<BioParasiteEntity, SilverfishEntityModel<BioParasiteEntity>> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/entity/silverfish.png");

    public BioParasiteRenderer(EntityRendererFactory.Context context) {
        super(context, new SilverfishEntityModel<>(context.getPart(EntityModelLayers.SILVERFISH)), 0.25f);
    }

    @Override
    public Identifier getTexture(BioParasiteEntity entity) {
        return TEXTURE;
    }
}
