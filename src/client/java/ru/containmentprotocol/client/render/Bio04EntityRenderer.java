package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.Bio04Entity;

public class Bio04EntityRenderer extends MobEntityRenderer<Bio04Entity, ZombieEntityModel<Bio04Entity>> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/entity/zombie/husk.png");
    public Bio04EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)), 0.65f);
    }
    @Override public Identifier getTexture(Bio04Entity entity) { return TEXTURE; }
}
