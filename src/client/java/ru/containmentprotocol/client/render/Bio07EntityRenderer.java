package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.Bio07Entity;

public class Bio07EntityRenderer extends MobEntityRenderer<Bio07Entity, ZombieEntityModel<Bio07Entity>> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/entity/zombie/husk.png");
    public Bio07EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)), 1.0f);
    }
    @Override public Identifier getTexture(Bio07Entity entity) { return TEXTURE; }
    @Override protected void scale(Bio07Entity entity, MatrixStack matrices, float amount) {
        matrices.scale(1.8f, 2.0f, 1.8f);
    }
}
