package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.Bio02Entity;

public class Bio02EntityRenderer extends MobEntityRenderer<Bio02Entity, ZombieEntityModel<Bio02Entity>> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/entity/husk/husk.png");

    public Bio02EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public Identifier getTexture(Bio02Entity entity) {
        return TEXTURE;
    }
}
