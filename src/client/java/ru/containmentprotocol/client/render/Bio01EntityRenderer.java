package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.Bio01Entity;

public class Bio01EntityRenderer extends MobEntityRenderer<Bio01Entity, ZombieEntityModel<Bio01Entity>> {
    private static final Identifier TEXTURE =
            new Identifier("minecraft", "textures/entity/zombie/zombie.png");

    public Bio01EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public Identifier getTexture(Bio01Entity entity) {
        return TEXTURE;
    }
}
