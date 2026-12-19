package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.Bio03Entity;

public class Bio03EntityRenderer extends MobEntityRenderer<Bio03Entity, ZombieEntityModel<Bio03Entity>> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/entity/zombie/zombie.png");

    public Bio03EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)), 0.65f);
    }

    @Override
    public Identifier getTexture(Bio03Entity entity) {
        return TEXTURE;
    }
}
