package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.entity.Bio08Entity;

public class Bio08EntityRenderer extends MobEntityRenderer<Bio08Entity, ZombieEntityModel<Bio08Entity>> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/entity/zombie_villager/zombie_villager.png");
    public Bio08EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)), 0.6f);
    }
    @Override public Identifier getTexture(Bio08Entity entity) { return TEXTURE; }
}
