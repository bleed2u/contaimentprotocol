package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.Bio05Entity;

public class Bio05EntityRenderer extends MobEntityRenderer<Bio05Entity, ZombieEntityModel<Bio05Entity>> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/entity/zombie_villager/zombie_villager.png");
    public Bio05EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)), 0.5f);
    }
    @Override public Identifier getTexture(Bio05Entity entity) { return TEXTURE; }
}
