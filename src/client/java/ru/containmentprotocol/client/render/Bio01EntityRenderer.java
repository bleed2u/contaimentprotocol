package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.ModelLayers;
import net.minecraft.client.render.entity.model.ZombieModel;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.Bio01Entity;

public class Bio01EntityRenderer extends BipedEntityRenderer<Bio01Entity, ZombieModel<Bio01Entity>> {
    private static final Identifier TEXTURE =
            new Identifier("minecraft", "textures/entity/zombie/zombie.png");

    public Bio01EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ZombieModel<>(context.getPart(ModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public Identifier getTexture(Bio01Entity entity) {
        return TEXTURE;
    }
}
